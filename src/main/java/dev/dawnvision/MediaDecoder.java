package dev.dawnvision;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.LockSupport;
import javax.sound.sampled.*;
/** Decodes actual media; video uses a monotonic presentation clock rather than input packet timing. */
public final class MediaDecoder implements AutoCloseable {
 public final int width,height;
 private final AtomicReference<byte[]> latest=new AtomicReference<>();
 private final AtomicLong presented=new AtomicLong();
 private final CountDownLatch firstFrame=new CountDownLatch(1);
 private volatile Process video,audio;
 private volatile SourceDataLine line;
 private volatile boolean closed,videoEnded,audioEnded,finished;
 private volatile String error="",audioWarning="";
 private volatile float volume=0f;
 public MediaDecoder(Path source,int width,int height,int fps,double start,boolean loop){
 this(source,width,height,fps,start,loop,Ffmpeg.resolve(source.toAbsolutePath().getParent().getParent().getParent()),true);
 }
 MediaDecoder(Path source,int width,int height,int fps,double start,boolean loop,String exe,boolean withAudio){
 this.width=width;this.height=height;audioEnded=!withAudio;
 if(exe==null){error="FFmpeg не найден. Dev-GUI → Телевизоры → Декодер. Установите или выберите ffmpeg.exe.";finished=true;return;}
 String[] common={exe,"-nostdin","-hide_banner","-loglevel","error","-stream_loop",loop?"-1":"0","-ss",Double.toString(Math.max(0,start)),"-i",source.toAbsolutePath().toString()};
 Thread.ofVirtual().start(()->decodeVideo(common,fps));
 if(withAudio)Thread.ofVirtual().start(()->decodeAudio(common));
 }
 private static class Diagnostics {
 final ByteArrayOutputStream data=new ByteArrayOutputStream();
 Diagnostics(Process p){Thread.ofVirtual().start(()->{try(InputStream in=p.getErrorStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){synchronized(data){if(data.size()+n>16384)data.reset();data.write(b,0,n);}}}catch(IOException ignored){}});}
 String message(){synchronized(data){String s=data.toString(java.nio.charset.StandardCharsets.UTF_8).replaceAll("[\\r\\n]+"," ").strip();return s.length()>350?s.substring(s.length()-350):s;}}
 }
 private void decodeVideo(String[] common,int fps){
 Diagnostics diag=null;
 try{
 // Explicit mapping avoids attached album art; scale preserves aspect ratio.
 Process p=new ProcessBuilder(append(common,"-map","0:V:0","-an","-sn","-dn","-vf","scale="+width+":"+height+":force_original_aspect_ratio=decrease,pad="+width+":"+height+":(ow-iw)/2:(oh-ih)/2,setsar=1,fps="+fps,"-pix_fmt","rgb24","-f","rawvideo","pipe:1")).start();
 video=p;diag=new Diagnostics(p);if(closed){p.destroyForcibly();return;}
 long interval=1_000_000_000L/fps,deadline=0;
 try(InputStream in=p.getInputStream()){
  int n=Math.multiplyExact(Math.multiplyExact(width,height),3);
  while(!closed){
   byte[] frame=in.readNBytes(n);if(frame.length==0)break;if(frame.length!=n)throw new EOFException("Неполный видеокадр");
   if(deadline==0)deadline=System.nanoTime();
   // Slow decoding should slow playback rather than racing through the remaining frames.
   if(System.nanoTime()-deadline>interval*2)deadline=System.nanoTime();
   await(deadline);if(closed)break;
   latest.set(frame);presented.incrementAndGet();firstFrame.countDown();deadline+=interval;
  }
  if(deadline!=0&&!closed)await(deadline);
 }
 if(!closed){int exit=p.waitFor();if(exit!=0)error="FFmpeg ("+exit+"): "+diag.message();else if(presented.get()==0)error="FFmpeg: видео не содержит доступных кадров (проверьте файл или позицию запуска).";}
 }catch(Exception e){if(!closed)error="Видео: "+e.getMessage()+(diag==null?"":" "+diag.message());}
 finally{videoEnded=true;firstFrame.countDown();if(!error.isEmpty()&&audio!=null)audio.destroyForcibly();complete();}
 }
 private void decodeAudio(String[] common){
 Diagnostics diag=null;
 try{
 Process p=new ProcessBuilder(append(common,"-map","0:a:0","-vn","-sn","-dn","-ac","2","-ar","48000","-f","s16le","pipe:1")).start();
 audio=p;diag=new Diagnostics(p);if(closed){p.destroyForcibly();return;}
 AudioFormat format=new AudioFormat(48000,16,2,true,false);
 try(SourceDataLine l=AudioSystem.getSourceDataLine(format);InputStream in=p.getInputStream()){
  l.open(format,8192);line=l;
  firstFrame.await();if(closed||presented.get()==0)return;l.start();
  byte[] buf=new byte[4096];int n;
  while(!closed&&(n=in.readNBytes(buf,0,buf.length))>0){
   n-=n%4;float gain=TvVolume.gain(volume);
   for(int i=0;i<n;i+=2){int sample=(short)((buf[i]&255)|(buf[i+1]<<8));int v=(int)(sample*gain);buf[i]=(byte)v;buf[i+1]=(byte)(v>>8);}
   l.write(buf,0,n);
  }
  if(!closed)l.drain();
 }
 if(!closed&&p.waitFor()!=0){String msg=diag.message();if(!msg.contains("matches no streams")&&!msg.contains("does not contain any stream"))audioWarning="Звук FFmpeg: "+msg;}
 }catch(Exception e){if(!closed)audioWarning="Звук: "+e.getMessage();}
 finally{if(audio!=null)audio.destroyForcibly();audioEnded=true;complete();}
 }
 private synchronized void complete(){if(videoEnded&&audioEnded)finished=true;}
 private void await(long deadline){while(!closed){long remaining=deadline-System.nanoTime();if(remaining<=0)return;LockSupport.parkNanos(Math.min(remaining,10_000_000L));}}
 private static String[] append(String[] a,String... b){String[] r=java.util.Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,r,a.length,b.length);return r;}
 public byte[] take(){return latest.getAndSet(null);}
 public long frames(){return presented.get();}
 public boolean finished(){return finished;}
 public String error(){return error;}
 public String audioWarning(){return audioWarning;}
 public void volume(float v){volume=Math.max(0,Math.min(1,v));}
 public void close(){closed=true;firstFrame.countDown();if(line!=null)line.close();if(video!=null)video.destroyForcibly();if(audio!=null)audio.destroyForcibly();latest.set(null);}
}