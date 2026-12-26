package dev.zunserz.amulets.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;
import org.joml.Matrix4f;

// Symmetric double brilliant octagonal cut with identical front and rear crowns.
// Geometry is rendered under the GeckoLib gem_core bone, so it inherits animation.
final class FacetedGem {
 private static final float[][] OUTLINE={{-.56f,-1},{.56f,-1},{1,-.56f},{1,.56f},{.56f,1},{-.56f,1},{-1,.56f},{-1,-.56f}};
 private static Vector3f[] ring(float radius,float z,float rotate){
  Vector3f[] r=new Vector3f[8];float cs=(float)Math.cos(rotate),sn=(float)Math.sin(rotate);
  for(int i=0;i<8;i++){float x=OUTLINE[i][0]*radius,y=OUTLINE[i][1]*radius;r[i]=new Vector3f((x*cs-y*sn)/16,(3.55f+x*sn+y*cs)/16,z/16);}
  return r;
 }
 private static final Vector3f[][] RINGS={ring(1.26f,1.48f,0),ring(1.78f,1.04f,.12f),ring(2.65f,.40f,0),ring(2.65f,-.40f,0),ring(1.78f,-1.04f,.12f),ring(1.26f,-1.48f,0)};
 private static final Vector3f[] CENTER={new Vector3f(0,3.55f/16,1.48f/16),new Vector3f(0,3.55f/16,-1.48f/16)};
 static void render(PoseStack pose,VertexConsumer b,int light,int overlay,int color,float active,boolean mixed,double seconds){
  pose.pushPose();pose.translate(0,3.55/16,0);pose.scale(.72f,.72f,.72f);pose.translate(0,-3.55/16,0);shell(pose,b,light,overlay,0x35000000|(color&0xffffff),active,mixed,seconds);pose.popPose();shell(pose,b,light,overlay,color,active,mixed,seconds);
 }
 private static void shell(PoseStack pose,VertexConsumer b,int light,int overlay,int color,float active,boolean mixed,double seconds){
  for(int r=0;r<RINGS.length-1;r++)for(int i=0;i<8;i++){
   int j=(i+1)%8;Vector3f a=RINGS[r][i],q=RINGS[r][j],c=RINGS[r+1][j],d=RINGS[r+1][i];
   // Subdivide sloping crown surfaces into two contrasting brilliant facets.
   if(r!=2){facet(pose,b,light,overlay,color,active,mixed,seconds,a,q,c,c,.82f+(i%3)*.06f);facet(pose,b,light,overlay,color,active,mixed,seconds,a,c,d,d,.95f-(i%3)*.075f);}
   else facet(pose,b,light,overlay,color,active,mixed,seconds,a,q,c,d,.86f);
  }
  for(int i=0;i<8;i++){int j=(i+1)%8;facet(pose,b,light,overlay,color,active,mixed,seconds,RINGS[0][i],RINGS[0][j],CENTER[0],CENTER[0],1f);facet(pose,b,light,overlay,color,active,mixed,seconds,RINGS[5][j],RINGS[5][i],CENTER[1],CENTER[1],1f);}
 }
 static void emissive(PoseStack pose,VertexConsumer b,int overlay,int color,float active,boolean mixed,double seconds){
  // Separate additive render pass, restricted to crystal facets; no world light.
  for(int layer=0;layer<2;layer++){
   float scale=layer==0?1.012f:1.075f;
   pose.pushPose();pose.translate(0,3.55/16,0);pose.scale(scale,scale,scale);pose.translate(0,-3.55/16,0);
   for(int r=0;r<RINGS.length-1;r++)for(int i=0;i<8;i++){
    int j=(i+1)%8;glowFace(pose,b,overlay,color,active,mixed,seconds,layer,RINGS[r][i],RINGS[r][j],RINGS[r+1][j],RINGS[r+1][i]);
   }
   for(int i=0;i<8;i++){int j=(i+1)%8;glowFace(pose,b,overlay,color,active,mixed,seconds,layer,RINGS[0][i],RINGS[0][j],CENTER[0],CENTER[0]);glowFace(pose,b,overlay,color,active,mixed,seconds,layer,RINGS[5][j],RINGS[5][i],CENTER[1],CENTER[1]);}
   pose.popPose();
  }
 }
 private static void glowFace(PoseStack pose,VertexConsumer b,int overlay,int color,float active,boolean mixed,double seconds,int layer,Vector3f a,Vector3f q,Vector3f c,Vector3f d){
  Vector3f n=new Vector3f(q).sub(a).cross(new Vector3f(c).sub(a)).normalize();
  boolean reverse=n.dot(new Vector3f(a).add(q).add(c).div(3).sub(0,3.55f/16,0))<0;
  if(reverse)n.negate();Vector3f normal=pose.last().normal().transform(n).normalize();
  for(Vector3f v:reverse?new Vector3f[]{d,c,q,a}:new Vector3f[]{a,q,c,d}){
   float wave=GemVisual.wave(seconds,v.x,v.y,v.z);
   float strength=active*(layer==0?.09f+.58f*wave*wave*wave:.025f+.07f*wave*wave);
   int tint=GemVisual.color(color,mixed,active,wave,1f,.02f);
   // Premultiply RGB as additive eyes blend may ignore source alpha.
   int rgb=0xff000000;
   for(int shift:new int[]{16,8,0})rgb|=Math.round(((tint>>shift)&255)*strength)<<shift;
   Vector3f pos=pose.last().pose().transformPosition(new Vector3f(v));
   b.addVertex(pos.x,pos.y,pos.z,rgb,63.5f/64,63.5f/64,overlay,0x00f000f0,normal.x,normal.y,normal.z);
  }
 }
 static void facet(PoseStack pose,VertexConsumer b,int light,int overlay,int color,float active,boolean mixed,double seconds,Vector3f a,Vector3f q,Vector3f c,Vector3f d,float brightness){
  Vector3f n=new Vector3f(q).sub(a).cross(new Vector3f(c).sub(a)).normalize();
  // Flip inward faces, keep each facet's normal independent.
  Vector3f mid=new Vector3f(a).add(q).add(c).div(3).sub(0,3.55f/16,0);
  boolean reverse=n.dot(mid)<0;
  if(reverse)n.negate();
  Vector3f normal=pose.last().normal().transform(new Vector3f(n)).normalize();
  float spec=(float)Math.pow(Math.max(0,normal.dot(new Vector3f(-.42f,.60f,-.68f).normalize())),12);
  float reflection=.04f+spec*.74f;
  Matrix4f m=pose.last().pose();
  for(Vector3f v:reverse?new Vector3f[]{d,c,q,a}:new Vector3f[]{a,q,c,d}){
   float wave=active>0?GemVisual.wave(seconds,v.x,v.y,v.z):0;
   int rgb=GemVisual.color(color,mixed,active,wave,brightness,reflection);
   int packed=GemVisual.light(light,active,wave);
   Vector3f pos=m.transformPosition(new Vector3f(v));
   b.addVertex(pos.x,pos.y,pos.z,rgb,63.5f/64,63.5f/64,overlay,packed,normal.x,normal.y,normal.z);
  }
 }
}
