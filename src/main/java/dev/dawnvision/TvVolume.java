package dev.dawnvision;
import java.nio.file.*;
import java.io.IOException;
/** Local client preferences. No access to Minecraft classes from the PCM worker. */
public final class TvVolume {
 private static volatile float television=1f,master=1f;
 private static Path file;
 private TvVolume(){}
 static float clamp(double v){return Double.isFinite(v)?(float)Math.max(0,Math.min(1,v)):1f;}
 static float read(Path p){try{return clamp(Double.parseDouble(Files.readString(p).strip()));}catch(IOException|NumberFormatException e){return 1f;}}
 static void write(Path p,float v)throws IOException{
  Files.createDirectories(p.getParent());Path tmp=p.resolveSibling(p.getFileName()+".tmp");Files.writeString(tmp,Float.toString(clamp(v)));
  try{Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}
 }
 public static synchronized void load(Path game){Path p=game.resolve("config").resolve("dawnvision-client-volume.txt").toAbsolutePath().normalize();if(p.equals(file))return;file=p;television=read(p);}
 public static float get(){return television;}
 public static synchronized void set(double value){television=clamp(value);if(file!=null)try{write(file,television);}catch(IOException e){System.err.println("[Dawn Vision] Cannot save television volume: "+e);}}
 public static void master(float value){master=clamp(value);}
 public static float combined(float source,float tv,float overall){return clamp(source)*clamp(tv)*clamp(overall);}
 public static float gain(float source){return combined(source,television,master);}
}