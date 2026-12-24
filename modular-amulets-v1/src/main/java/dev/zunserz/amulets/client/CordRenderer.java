package dev.zunserz.amulets.client;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import dev.zunserz.amulets.ModularAmulets;
final class CordRenderer {
 private static final ResourceLocation TEX=ResourceLocation.fromNamespaceAndPath(ModularAmulets.ID,"textures/item/amulet_atlas.png");
 static void render(PoseStack pose,MultiBufferSource buffers,int light,float front,Vector3f end){
  var b=buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
  Vector3f left=new Vector3f(-.132f,-.007f,-.065f),right=new Vector3f(.132f,-.007f,-.065f);
  Vector3f backL=new Vector3f(-.132f,-.007f,.085f),backR=new Vector3f(.132f,-.007f,.085f);
  Vector3f chestL=new Vector3f(-.087f,.055f,front-.006f),chestR=new Vector3f(.087f,.055f,front-.006f);
  tube(pose,b,light,left,backL);tube(pose,b,light,backL,backR);tube(pose,b,light,backR,right);tube(pose,b,light,left,chestL);tube(pose,b,light,right,chestR);tube(pose,b,light,chestL,end);tube(pose,b,light,chestR,end);
 }
 private static void tube(PoseStack pose,VertexConsumer b,int light,Vector3f a,Vector3f c){
  Vector3f axis=new Vector3f(c).sub(a).normalize(),u=new Vector3f(axis).cross(Math.abs(axis.y)>.9?new Vector3f(1,0,0):new Vector3f(0,1,0)).normalize(),v=new Vector3f(axis).cross(u).normalize();
  for(int i=0;i<6;i++){double t=i*Math.PI/3,t2=(i+1)*Math.PI/3;Vector3f n=new Vector3f(u).mul((float)Math.cos(t)).add(new Vector3f(v).mul((float)Math.sin(t))),m=new Vector3f(u).mul((float)Math.cos(t2)).add(new Vector3f(v).mul((float)Math.sin(t2)));
   vertex(pose,b,light,a,n);vertex(pose,b,light,c,n);vertex(pose,b,light,c,m);vertex(pose,b,light,a,m);
  }
 }
 private static void vertex(PoseStack p,VertexConsumer b,int light,Vector3f at,Vector3f n){Vector3f pos=p.last().pose().transformPosition(new Vector3f(at).add(new Vector3f(n).mul(.0065f)));Vector3f normal=p.last().normal().transform(new Vector3f(n)).normalize();b.addVertex(pos.x,pos.y,pos.z,0xff73573c,63.5f/64,63.5f/64,OverlayTexture.NO_OVERLAY,light,normal.x,normal.y,normal.z);}
}
