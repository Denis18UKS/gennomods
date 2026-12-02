package dev.dawnvision;
import java.nio.file.*;
import java.util.*;
public final class MediaSelfTest {
 static void require(boolean value,String what){if(!value)throw new AssertionError(what);}
 static void run(String... args)throws Exception{Process p=new ProcessBuilder(args).inheritIO().start();if(p.waitFor()!=0)throw new AssertionError("FFmpeg fixture generation failed");}
 public static void main(String[] args)throws Exception{
 require(MediaTiming.startOffset(0,1000,2600)==0,"fresh start skips beginning");
 require(MediaTiming.startOffset(5,1000,2600)==5,"resume offset");
 require(MediaTiming.startOffset(0,1000,11000)==10,"late joining");
 Path dir=Files.createTempDirectory("dawn-media-test");
 Path clip=dir.resolve("end.mp4");
 try{
 run("ffmpeg","-v","error","-y","-f","lavfi","-i","color=c=red:s=64x48:r=30:d=2","-f","lavfi","-i","color=c=blue:s=64x48:r=30:d=1","-filter_complex","[0:v][1:v]concat=n=2:v=1:a=0[v]","-map","[v]","-c:v","libx264","-pix_fmt","yuv420p",clip.toString());
 long start=System.nanoTime();byte[] last=null;
 try(var decoder=new MediaDecoder(clip,64,48,30,0,false,"ffmpeg",false)){
 while(!decoder.finished()&&(System.nanoTime()-start)<15_000_000_000L){byte[] p=decoder.take();if(p!=null)last=p;Thread.sleep(8);}
 byte[] p=decoder.take();if(p!=null)last=p;
 require(decoder.finished(),"decoder timeout");require(decoder.error().isEmpty(),decoder.error());
 require(decoder.frames()==90,"expected 90 frames, got "+decoder.frames());
 require((System.nanoTime()-start)>=2_900_000_000L,"finished too soon");
 require(last!=null&&(last[2]&255)>200&&(last[0]&255)<40,"last frame must be blue");
 System.out.println("Dawn Vision media: all 90 frames delivered, final scene verified, elapsed "+((System.nanoTime()-start)/1e9)+" seconds");
 }
 }finally{Files.deleteIfExists(clip);Files.deleteIfExists(dir);}
 }
}