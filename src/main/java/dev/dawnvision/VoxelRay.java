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
 /** Source position is the saved eye, not a wide plane cutting through the source building. */
 public static V rayDirection(View v,double nx,double ny){
  V f=forward(v.yaw,v.pitch),r=right(v.yaw),u=up(v.yaw,v.pitch);
  return f.mul(Math.max(.18,v.depth)).add(r.mul(nx*v.windowW/2-v.eyeX)).add(u.mul(ny*v.windowH/2-v.eyeY)).norm();
 }
 public static V sourceEye(View v){
  V r=right(v.yaw),u=up(v.yaw,v.pitch);
  return v.center.add(r.mul(Math.max(-2,Math.min(2,v.eyeX*.35)))).add(u.mul(Math.max(-1.5,Math.min(1.5,v.eyeY*.35))));
 }
 /** Never move the virtual camera through a wall when the viewer walks beside a large screen. */
 static V safeSourceEye(VisionData data,View v){
  V desired=sourceEye(v),delta=desired.add(v.center.mul(-1)),last=v.center;
  for(int i=1;i<=16;i++){
   V next=v.center.add(delta.mul(i/16.0));
   if(!data.contains(floor(next.x),floor(next.y),floor(next.z))||data.cell(floor(next.x),floor(next.y),floor(next.z))!=0)break;
   last=next;
  }
  return last;
 }
 public static int[] renderModels(VisionData data,View v,int w,int h,Map<Integer,RayModel.Mesh> meshes,Map<Integer,int[]> textures){
  return renderModels(data,v,w,h,meshes,textures,java.util.List.of());
 }
 public static int[] renderModels(VisionData data,View v,int w,int h,Map<Integer,RayModel.Mesh> meshes,Map<Integer,int[]> textures,java.util.List<WindowVideo> videos){
  int[] out=new int[w*h];V eye=safeSourceEye(data,v);
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){
   V ray=rayDirection(v,2*(x+.5)/w-1,1-2*(y+.5)/h);
   out[y*w+x]=castModels(data,eye,ray,meshes,textures,videos);
  }
  return out;
 }
 public static int castModels(VisionData d,V origin,V ray,Map<Integer,RayModel.Mesh> meshes,Map<Integer,int[]> tex){
 return castModels(d,origin,ray,meshes,tex,java.util.List.of());
 }
 public static int castModels(VisionData d,V origin,V ray,Map<Integer,RayModel.Mesh> meshes,Map<Integer,int[]> tex,java.util.List<WindowVideo> videos){
 V o=origin.add(ray.mul(.06));
 WindowVideo.Hit video=null;
 for(WindowVideo screen:videos){WindowVideo.Hit h=screen.intersect(o,ray);if(h!=null&&(video==null||h.t()<video.t()))video=h;}
 int x=floor(o.x),y=floor(o.y),z=floor(o.z),sx=ray.x>=0?1:-1,sy=ray.y>=0?1:-1,sz=ray.z>=0?1:-1;
 double tx=edge(o.x,x,ray.x),ty=edge(o.y,y,ray.y),tz=edge(o.z,z,ray.z),ix=inv(ray.x),iy=inv(ray.y),iz=inv(ray.z),t=0;
 int axis=2,sky=sky(d,ray.y);double sunlight=sun(d),remaining=1,rr=0,gg=0,bb=0;
 for(int steps=0;steps<500&&t<140&&remaining>.015;steps++){
  if(!d.contains(x,y,z))break;
  double end=Math.min(tx,Math.min(ty,tz));
  int value=d.cell(x,y,z);
  if(value!=0){
   int id=VisionData.id(value);
   RayModel.Mesh mesh=meshes.get(id);RayModel.Hit hit=null;
   if(mesh!=null)hit=mesh.hit(o.x-x,o.y-y,o.z-z,ray.x,ray.y,ray.z,t,end);
   else {
    int rgb=d.colors().getOrDefault(id,0x999999)|0xff000000;int[] a=tex.get(id);
    if(a!=null){double px=o.x+ray.x*t,py=o.y+ray.y*t,pz=o.z+ray.z*t;
     double u=axis==0?frac(pz):frac(px),vv=axis==1?frac(pz):1-frac(py);
     rgb=a[Math.min(15,(int)(vv*16))*16+Math.min(15,(int)(u*16))];}
    if((rgb>>>24)>=16)hit=new RayModel.Hit(t,rgb,axis,sy<0);
   }
   if(video!=null&&video.t()<=end&&(hit==null||video.t()<=hit.t())){
    int c=video.rgb();rr+=((c>>16)&255)*remaining;gg+=((c>>8)&255)*remaining;bb+=(c&255)*remaining;remaining=0;break;
   }
   if(hit!=null){
    int rgb=hit.color();double alpha=(rgb>>>24)/255.0;
    double side=hit.axis()==1?(hit.top()?1:.68):hit.axis()==0?.83:.92;
    double light=Math.min(1.22,Math.max(.32,Math.pow(sunlight,.62)*side+.12+VisionData.light(value)/15.0*.90));
    int color=shade(rgb,light);
    double fog=Math.max(0,Math.min(.4,(hit.t()-70)/100));color=mix(color,sky,fog);
    double weight=remaining*alpha;rr+=((color>>16)&255)*weight;gg+=((color>>8)&255)*weight;bb+=(color&255)*weight;remaining*=1-alpha;
   }
  }
  if(video!=null&&video.t()<=end){int c=video.rgb();rr+=((c>>16)&255)*remaining;gg+=((c>>8)&255)*remaining;bb+=(c&255)*remaining;remaining=0;break;}
  if(tx<=ty&&tx<=tz){t=tx;tx+=ix;x+=sx;axis=0;}else if(ty<=tz){t=ty;ty+=iy;y+=sy;axis=1;}else{t=tz;tz+=iz;z+=sz;axis=2;}
 }
 rr+=((sky>>16)&255)*remaining;gg+=((sky>>8)&255)*remaining;bb+=(sky&255)*remaining;
 return 0xff000000|((int)Math.min(255,rr+.5)<<16)|((int)Math.min(255,gg+.5)<<8)|(int)Math.min(255,bb+.5);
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
 static double sun(VisionData d){if(!d.sky())return .35;double t=Math.floorMod(d.time(),24000);double day=t<11500?1:t<14000?1-(t-11500)/2500:t<22000?0:(t-22000)/2000;return (.18+.82*day)*(d.thunder()?.52:d.rain()?.72:1);}
 static int sky(VisionData d,double y){if(!d.sky())return 0xff29262e;double s=sun(d);int high=d.rain()?0xff7b8290:0xff69a5e8,low=d.rain()?0xffa0a5aa:0xffc7d9e8;return shade(mix(low,high,Math.max(0,Math.min(1,y))),Math.max(.14,s));}
 static int shade(int c,double s){return 0xff000000|(Math.min(255,(int)(((c>>16)&255)*s))<<16)|(Math.min(255,(int)(((c>>8)&255)*s))<<8)|Math.min(255,(int)((c&255)*s));}
 static int mix(int a,int b,double t){double s=1-t;return 0xff000000|(((int)(((a>>16)&255)*s+((b>>16)&255)*t))<<16)|(((int)(((a>>8)&255)*s+((b>>8)&255)*t))<<8)|(int)((a&255)*s+(b&255)*t);}
}