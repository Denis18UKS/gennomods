package dev.dawnvision;
import java.util.Map;
public final class VoxelRay {
 private VoxelRay(){}
 public record V(double x,double y,double z){
 V add(V o){return new V(x+o.x,y+o.y,z+o.z);}V mul(double a){return new V(x*a,y*a,z*a);}
 V norm(){double l=Math.sqrt(x*x+y*y+z*z);return l<1e-8?new V(0,0,1):mul(1/l);}
 }
 public record View(V center,double yaw,double pitch,double eyeX,double eyeY,double depth,double windowW,double windowH){}
 static V forward(double yaw,double pitch){double y=Math.toRadians(yaw),p=Math.toRadians(pitch);return new V(-Math.sin(y)*Math.cos(p),-Math.sin(p),Math.cos(y)*Math.cos(p));}
 static V right(double yaw){double y=Math.toRadians(yaw);return new V(-Math.cos(y),0,-Math.sin(y));}
 static V up(double yaw,double pitch){double y=Math.toRadians(yaw),p=Math.toRadians(pitch);return new V(-Math.sin(y)*Math.sin(p),Math.cos(p),Math.cos(y)*Math.sin(p));}
 public static int[] render(VisionData data,View v,int w,int h,Map<Integer,int[]> textures){
 int[] pixels=new int[w*h];V f=forward(v.yaw,v.pitch),r=right(v.yaw),u=up(v.yaw,v.pitch);
 double depth=Math.max(.15,v.depth);
 V eye=v.center.add(r.mul(v.eyeX)).add(u.mul(v.eyeY)).add(f.mul(-depth));
 for(int y=0;y<h;y++)for(int x=0;x<w;x++){
  V plane=v.center.add(r.mul(((x+.5)/w-.5)*v.windowW)).add(u.mul((.5-(y+.5)/h)*v.windowH));
  V ray=plane.add(eye.mul(-1)).norm();V origin=plane.add(ray.mul(.001));
  pixels[y*w+x]=cast(data,origin,ray,textures);
 }
 return pixels;
 }
 static int floor(double x){return (int)Math.floor(x);}
 static double frac(double x){return x-Math.floor(x);}
 static double inv(double v){return Math.abs(v)<1e-10?Double.POSITIVE_INFINITY:Math.abs(1/v);}
 static double edge(double o,int i,double d){return d>1e-10?(i+1-o)/d:d< -1e-10?(i-o)/d:Double.POSITIVE_INFINITY;}
 public static int cast(VisionData d,V o,V ray,Map<Integer,int[]> tex){
 int x=floor(o.x),y=floor(o.y),z=floor(o.z),sx=ray.x>=0?1:-1,sy=ray.y>=0?1:-1,sz=ray.z>=0?1:-1;
 double tx=edge(o.x,x,ray.x),ty=edge(o.y,y,ray.y),tz=edge(o.z,z,ray.z),ix=inv(ray.x),iy=inv(ray.y),iz=inv(ray.z),t=0;
 int axis=2;int sky=sky(d,ray.y);double sunlight=sun(d);
 for(int steps=0;steps<200&&t<80;steps++){
  if(!d.contains(x,y,z))return sky;
  int value=d.cell(x,y,z);if(value!=0){
   int id=VisionData.id(value);int rgb=d.colors().getOrDefault(id,0x999999)|0xff000000;
   int[] a=tex.get(id);
   if(a!=null){double px=o.x+ray.x*t,py=o.y+ray.y*t,pz=o.z+ray.z*t;
    double u=axis==0?frac(pz):frac(px),v=axis==1?frac(pz):1-frac(py);
    int ui=Math.min(15,(int)(u*16)),vi=Math.min(15,(int)(v*16));rgb=a[vi*16+ui];
   }
   if((rgb>>>24)>=80){
    double shade=axis==1?(sy<0?1:.52):axis==0?.76:.88;
    double block=VisionData.light(value)/15.0;
    double light=Math.min(1.15,Math.max(.15,sunlight*shade+block*.88));
    int c=shade(rgb,light);double fog=Math.max(0,Math.min(.92,(t-30)/55));
    return mix(c,sky,fog);
   }
  }
  if(tx<=ty&&tx<=tz){t=tx;tx+=ix;x+=sx;axis=0;}else if(ty<=tz){t=ty;ty+=iy;y+=sy;axis=1;}else{t=tz;tz+=iz;z+=sz;axis=2;}
 }
 return sky;
 }
 static double sun(VisionData d){if(!d.sky())return .35;double day=.5+.5*Math.cos((Math.floorMod(d.time(),24000)-6000)*Math.PI/12000.0);return (.18+.82*day)*(d.thunder()?.52:d.rain()?.72:1);}
 static int sky(VisionData d,double y){if(!d.sky())return 0xff29262e;double s=sun(d);int high=d.rain()?0xff7b8290:0xff69a5e8,low=d.rain()?0xffa0a5aa:0xffc7d9e8;return shade(mix(low,high,Math.max(0,Math.min(1,y))),Math.max(.14,s));}
 static int shade(int c,double s){return 0xff000000|(Math.min(255,(int)(((c>>16)&255)*s))<<16)|(Math.min(255,(int)(((c>>8)&255)*s))<<8)|Math.min(255,(int)((c&255)*s));}
 static int mix(int a,int b,double t){double s=1-t;return 0xff000000|(((int)(((a>>16)&255)*s+((b>>16)&255)*t))<<16)|(((int)(((a>>8)&255)*s+((b>>8)&255)*t))<<8)|(int)((a&255)*s+(b&255)*t);}
}