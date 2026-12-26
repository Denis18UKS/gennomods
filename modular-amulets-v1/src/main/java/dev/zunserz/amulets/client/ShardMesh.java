package dev.zunserz.amulets.client;
import com.mojang.blaze3d.vertex.*;
import org.joml.Vector3f;
// Irregular closed broken gemstone, with a different silhouette per base pigment.
final class ShardMesh{
 private static Vector3f v(float x,float y,float z){return new Vector3f(x/16,(3.55f+y)/16,z/16);}
 static void render(PoseStack p,VertexConsumer b,int light,int overlay,int color){
  int form=Math.floorMod(color&0xffffff,3);
  float[] xs={-1.1f,-.35f,.86f,1.18f,.25f,-.88f},zs={-.22f,-.72f,-.47f,.2f,.77f,.54f},ys={-.1f,.34f,.08f,-.42f,-.15f,.23f};
  Vector3f[] middle=new Vector3f[6],upper=new Vector3f[6];
  for(int i=0;i<6;i++){float scale=form==1?1.13f:form==2?.82f:1f;middle[i]=v(xs[i]*scale,ys[i],zs[i]);upper[i]=v(xs[i]*.57f+.13f,ys[i]*.2f+.62f+(i%2)*.23f,zs[i]*.63f-.08f);}
  Vector3f top=v(.22f,form==2?1.52f:1.13f,-.12f),bottom=v(-.42f,-1.34f,.13f);
  for(int i=0;i<6;i++){int j=(i+1)%6;float k=.68f+(i%4)*.085f;
   FacetedGem.facet(p,b,light,overlay,color,0,false,0,middle[i],middle[j],upper[j],upper[i],k);
   FacetedGem.facet(p,b,light,overlay,color,0,false,0,upper[i],upper[j],top,top,.94f);
   FacetedGem.facet(p,b,light,overlay,color,0,false,0,middle[j],middle[i],bottom,bottom,k+.08f);
  }
 }
}
