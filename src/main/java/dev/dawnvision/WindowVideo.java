package dev.dawnvision;
/** Immutable frame reference; ClientEvents replaces, never mutates, the pixel array. */
public record WindowVideo(Geometry.Rect rect,int width,int height,byte[] pixels){
 public record Hit(double t,int rgb){}
 public Hit intersect(VoxelRay.V o,VoxelRay.V ray){
  double den=ray.x()*rect.nx()+ray.z()*rect.nz();
  if(den>=-1e-8)return null;
  double t=((rect.videoX()-o.x())*rect.nx()+(rect.videoZ()-o.z())*rect.nz())/den;
  if(t<0||t>140)return null;
  double u=(o.x()+ray.x()*t-rect.cx())*rect.ux()+(o.z()+ray.z()*t-rect.cz())*rect.uz();
  double v=o.y()+ray.y()*t-rect.cy();
  float[] size=Geometry.fitVideo(rect.width()/2f-.005f,rect.height()/2f-.005f);
  if(Math.abs(u)>size[0]||Math.abs(v)>size[1])return null;
  int x=Math.max(0,Math.min(width-1,(int)((.5-u/(2*size[0]))*width)));
  int y=Math.max(0,Math.min(height-1,(int)((.5-v/(2*size[1]))*height)));
  int i=(y*width+x)*3;return new Hit(t,0xff000000|((pixels[i]&255)<<16)|((pixels[i+1]&255)<<8)|(pixels[i+2]&255));
 }
}
