package dev.dawnvision;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;
import javax.sound.sampled.*;
public final class MediaDecoder implements AutoCloseable {
 public final int width,height;
 private final AtomicReference<byte[]> latest=new AtomicReference<>();
 private volatile Process video,audio;
 private volatile SourceDataLine line;
 private volatile boolean closed,finished;
 private volatile String error="";
 private volatile float volume=.8f;
 public MediaDecoder(Path source,int width,int height,int fps,double start,boolean loop){
 this.width=width;this.height=height;
 String exe=Ffmpeg.resolve(source.toAbsolutePath().getParent().getParent().getParent());
 if(exe==null){error="FFmpeg не найден. Dev-GUI → Телевизоры → Декодер. Установите или выберите ffmpeg.exe.";finished=true;return;}
 String[] common={exe,"-nostdin","-hide_banner","-loglevel","error","-re","-stream_loop",loop?"-1":"0","-ss",Double.toString(Math.max(0,start)),"-i",source.toAbsolutePath().toString()};
 Thread.ofVirtual().start(()->{try{
 Process p=new ProcessBuilder(append(common,"-an","-vf","scale="+width+":"+height+":force_original_aspect_ratio=decrease,pad="+width+":"+height+":(ow-iw)/2:(oh-ih)/2,fps="+fps,"-pix_fmt","rgb24","-f","rawvideo","pipe:1")).redirectError(ProcessBuilder.Redirect.DISCARD).start();video=p;if(closed){p.destroyForcibly();return;}try(InputStream in=p.getInputStream()){int n=width*height*3;while(!closed){byte[] frame=in.readNBytes(n);if(frame.length!=n)break;latest.set(frame);}}if(!closed&&p.waitFor()!=0)error="FFmpeg: ошибка декодирования";
 }catch(Exception e){if(!closed)error=e.toString();}finally{finished=true;}});
 Thread.ofVirtual().start(()->{try{
 Process p=new ProcessBuilder(append(common,"-vn","-ac","2","-ar","48000","-f","s16le","pipe:1")).redirectError(ProcessBuilder.Redirect.DISCARD).start();audio=p;if(closed){p.destroyForcibly();return;}
 AudioFormat format=new AudioFormat(48000,16,2,true,false);
 try(SourceDataLine l=AudioSystem.getSourceDataLine(format);InputStream in=p.getInputStream()){l.open(format,8192);line=l;if(closed)return;l.start();byte[] buf=new byte[4096];int n;while(!closed&&(n=in.readNBytes(buf,0,buf.length))>0){n-=n%4;float gain=volume;for(int i=0;i<n;i+=2){int sample=(short)((buf[i]&255)|(buf[i+1]<<8));int v=(int)(sample*gain);buf[i]=(byte)v;buf[i+1]=(byte)(v>>8);}l.write(buf,0,n);}}
 }catch(Exception ignored){}finally{if(audio!=null)audio.destroyForcibly();}});
 }
 private static String[] append(String[] a,String... b){String[] r=java.util.Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,r,a.length,b.length);return r;}
 public byte[] take(){return latest.getAndSet(null);}public boolean finished(){return finished;}public String error(){return error;}public void volume(float v){volume=Math.max(0,Math.min(1,v));}
 public void close(){closed=true;if(line!=null)line.close();if(video!=null)video.destroyForcibly();if(audio!=null)audio.destroyForcibly();latest.set(null);}
}