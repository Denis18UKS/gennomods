package dev.zunserz.amulets.client;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import dev.zunserz.amulets.*;

public final class AmuletRenderer extends GeoItemRenderer<AmuletItem> {
 private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(ModularAmulets.ID,path);}
 static final ThreadLocal<float[]> WORN_POSE=new ThreadLocal<>();
 public AmuletRenderer(){super(new GeoModel<AmuletItem>(){
  @Override public ResourceLocation getModelResource(AmuletItem a){return id("geo/"+a.kind().name().toLowerCase(java.util.Locale.ROOT)+".geo.json");}
  @Override public ResourceLocation getTextureResource(AmuletItem a){return id("textures/item/amulet_atlas.png");}
  @Override public ResourceLocation getAnimationResource(AmuletItem a){return id("animations/amulet.animation.json");}
 });}
 @Override public void renderRecursively(PoseStack pose,AmuletItem item,GeoBone bone,RenderType type,MultiBufferSource buffers,VertexConsumer buffer,boolean rerender,float partial,int light,int overlay,int color){
  var stack=getCurrentItemStack();
  if(stack!=null){
   CrystalData d=CrystalStacks.read(stack);
   if(bone.getName().startsWith("gem")){color=0xff000000|d.color();light=Math.max(light,0x00b000b0);}
   else if(bone.getName().startsWith("frame")||bone.getName().startsWith("chain"))color=0xff000000|d.frame();
  }
  float rx=bone.getRotX(),rz=bone.getRotZ();
  float[] motion=WORN_POSE.get();
  if(motion!=null&&bone.getName().equals("sway")){
   bone.setRotX(rx+(float)Math.toRadians(motion[0]));
   bone.setRotZ(rz+(float)Math.toRadians(motion[1]));
  }
  try{super.renderRecursively(pose,item,bone,type,buffers,buffer,rerender,partial,light,overlay,color);}
  finally{bone.setRotX(rx);bone.setRotZ(rz);}
 }
 @Override public void renderCubesOfBone(PoseStack pose,GeoBone bone,VertexConsumer buffer,int light,int overlay,int color){
  if(bone.getName().equals("gem_core")&&!bone.isHidden()){
   FacetedGem.render(pose,buffer,light,overlay,color);return;
  }
  super.renderCubesOfBone(pose,bone,buffer,light,overlay,color);
 }
}
