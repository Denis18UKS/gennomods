package dev.dawnvision;
import java.util.*;
/** Immutable CPU copy of baked block geometry, with texture UVs and alpha. */
public final class RayModel {
 private RayModel(){}
 public record Vertex(double x,double y,double z,double u,double v){}
 public record Hit(double t,int color,int axis,boolean top){}
 public record Triangle(Vertex a,Vertex b,Vertex c,int[] pixels,int size,int tint,int axis,boolean top){
  Hit intersect(double ox,double oy,double oz,double dx,double dy,double dz,double lo,double hi){
   double ex=b.x-a.x,ey=b.y-a.y,ez=b.z-a.z,fx=c.x-a.x,fy=c.y-a.y,fz=c.z-a.z;
   double px=dy*fz-dz*fy,py=dz*fx-dx*fz,pz=dx*fy-dy*fx,det=ex*px+ey*py+ez*pz;
   if(Math.abs(det)<1e-9)return null;
   double inv=1/det,tx=ox-a.x,ty=oy-a.y,tz=oz-a.z,s=(tx*px+ty*py+tz*pz)*inv;
   if(s< -1e-6||s>1.000001)return null;
   double qx=ty*ez-tz*ey,qy=tz*ex-tx*ez,qz=tx*ey-ty*ex;
   double r=(dx*qx+dy*qy+dz*qz)*inv;if(r< -1e-6||s+r>1.000001)return null;
   double t=(fx*qx+fy*qy+fz*qz)*inv;if(t<lo-1e-5||t>hi+1e-5)return null;
   double u=a.u+(b.u-a.u)*s+(c.u-a.u)*r,v=a.v+(b.v-a.v)*s+(c.v-a.v)*r;
   int x=Math.max(0,Math.min(size-1,(int)(u*size))),y=Math.max(0,Math.min(size-1,(int)(v*size)));
   int color=pixels[y*size+x],alpha=color>>>24;
   if(alpha<16)return null;
   int rgb=alpha<<24|(((color>>16)&255)*((tint>>16)&255)/255)<<16|(((color>>8)&255)*((tint>>8)&255)/255)<<8|(color&255)*(tint&255)/255;
   return new Hit(t,rgb,axis,top);
  }
 }
 public record Mesh(List<Triangle> triangles){
  public Hit hit(double ox,double oy,double oz,double dx,double dy,double dz,double lo,double hi){
   Hit best=null;for(Triangle tri:triangles){Hit h=tri.intersect(ox,oy,oz,dx,dy,dz,lo, best==null?hi:Math.min(hi,best.t));if(h!=null&&(best==null||h.t<best.t))best=h;}return best;
  }
 }
}