package dev.dawnvision;
public final class Geometry {
 private Geometry(){}
 public record Rect(int x1,int y1,int z1,int x2,int y2,int z2,String face){
 public static Rect of(int ax,int ay,int az,int bx,int by,int bz,String face){
 int x=Math.min(ax,bx),y=Math.min(ay,by),z=Math.min(az,bz),X=Math.max(ax,bx),Y=Math.max(ay,by),Z=Math.max(az,bz);
 if(!java.util.Set.of("north","south","east","west").contains(face))throw new IllegalArgumentException("Вертикальная поверхность обязательна");
 if((face.equals("north")||face.equals("south"))?z!=Z:x!=X)throw new IllegalArgumentException("Область должна быть плоской");
 Rect r=new Rect(x,y,z,X,Y,Z,face);if(r.width()>128||r.height()>128)throw new IllegalArgumentException("Максимум 128×128");return r;
 }
 public int width(){return face.equals("north")||face.equals("south")?x2-x1+1:z2-z1+1;}
 public int height(){return y2-y1+1;}
 public double cx(){return (x1+x2+1)/2.0+nx()*.501;}
 public double cy(){return (y1+y2+1)/2.0;}
 public double cz(){return (z1+z2+1)/2.0+nz()*.501;}
 public double videoX(){return cx()+nx()*.03125;}
 public double videoZ(){return cz()+nz()*.03125;}
 public int nx(){return face.equals("east")?1:face.equals("west")?-1:0;}
 public int nz(){return face.equals("south")?1:face.equals("north")?-1:0;}
 public int ux(){return -nz();} public int uz(){return nx();}
 }
 public static int closestBlock(double v,int lo,int hi){return Math.max(lo,Math.min(hi,(int)Math.floor(v)));}
 public static double distanceSquared(Rect r,double x,double y,double z){
 double dx=x-Math.max(r.x1(),Math.min(r.x2()+1.0,x)),dy=y-Math.max(r.y1(),Math.min(r.y2()+1.0,y)),dz=z-Math.max(r.z1(),Math.min(r.z2()+1.0,z));
 return dx*dx+dy*dy+dz*dz;
 }
 public static float[] fitVideo(float w,float h){float aspect=16f/9f;return w/h>aspect?new float[]{h*aspect,h}:new float[]{w,w/aspect};}
 public static double lightChance(long tick){long t=Math.floorMod(tick,24000);return t<2000?.45:t<10500?.08:t<13500?.8:t<17500?.65:.22;}
}