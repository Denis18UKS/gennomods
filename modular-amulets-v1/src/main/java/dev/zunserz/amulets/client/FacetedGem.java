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
 private static final Vector3f[][] RINGS={ring(1.26f,2.62f,0),ring(1.78f,1.93f,.12f),ring(2.65f,.55f,0),ring(2.65f,-.55f,0),ring(1.78f,-1.93f,.12f),ring(1.26f,-2.62f,0)};
 private static final Vector3f[] CENTER={new Vector3f(0,3.55f/16,2.62f/16),new Vector3f(0,3.55f/16,-2.62f/16)};
 static void render(PoseStack pose,VertexConsumer b,int light,int overlay,int color){
  pose.pushPose();pose.translate(0,3.55/16,0);pose.scale(.72f,.72f,.72f);pose.translate(0,-3.55/16,0);shell(pose,b,light,overlay,0x42000000|(color&0xffffff));pose.popPose();shell(pose,b,light,overlay,color);
 }
 private static void shell(PoseStack pose,VertexConsumer b,int light,int overlay,int color){
  for(int r=0;r<RINGS.length-1;r++)for(int i=0;i<8;i++){
   int j=(i+1)%8;Vector3f a=RINGS[r][i],q=RINGS[r][j],c=RINGS[r+1][j],d=RINGS[r+1][i];
   // Subdivide sloping crown surfaces into two contrasting brilliant facets.
   if(r!=2){facet(pose,b,light,overlay,color,a,q,c,c,.82f+(i%3)*.06f);facet(pose,b,light,overlay,color,a,c,d,d,.95f-(i%3)*.075f);}
   else facet(pose,b,light,overlay,color,a,q,c,d,.86f);
  }
  for(int i=0;i<8;i++){int j=(i+1)%8;facet(pose,b,light,overlay,color,RINGS[0][i],RINGS[0][j],CENTER[0],CENTER[0],1f);facet(pose,b,light,overlay,color,RINGS[5][j],RINGS[5][i],CENTER[1],CENTER[1],1f);}
 }
 private static void facet(PoseStack pose,VertexConsumer b,int light,int overlay,int color,Vector3f a,Vector3f q,Vector3f c,Vector3f d,float brightness){
  Vector3f n=new Vector3f(q).sub(a).cross(new Vector3f(c).sub(a)).normalize();
  // Flip inward faces, keep each facet's normal independent.
  Vector3f mid=new Vector3f(a).add(q).add(c).div(3).sub(0,3.55f/16,0);
  boolean reverse=n.dot(mid)<0;
  if(reverse)n.negate();
  Vector3f normal=pose.last().normal().transform(new Vector3f(n)).normalize();
  float spec=(float)Math.pow(Math.max(0,normal.dot(new Vector3f(-.42f,.60f,-.68f).normalize())),12);
  float reflection=.04f+spec*.74f;
  int rgb=color&0xff000000;
  for(int shift:new int[]{16,8,0}){int ch=(color>>shift)&255;int v=(int)Math.clamp(ch*brightness*(1-reflection)+255*reflection,0,255);rgb|=v<<shift;}
  Matrix4f m=pose.last().pose();
  for(Vector3f v:reverse?new Vector3f[]{d,c,q,a}:new Vector3f[]{a,q,c,d}){Vector3f pos=m.transformPosition(new Vector3f(v));b.addVertex(pos.x,pos.y,pos.z,rgb,63.5f/64,63.5f/64,overlay,light,normal.x,normal.y,normal.z);}
 }
}
