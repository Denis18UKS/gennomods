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
   if(bone.getName().startsWith("gem")){
    color=0xaa000000|d.color();
    if(d.mass().compareTo(java.math.BigInteger.ONE)>0){float[] h=java.awt.Color.RGBtoHSB((color>>16)&255,(color>>8)&255,color&255,null);float t=(float)(System.nanoTime()%8000000000L)/8000000000f;int rgb=java.awt.Color.HSBtoRGB(h[0]+.055f*(float)Math.sin(t*6.283),h[1],h[2]);color=0xaa000000|(rgb&0xffffff);}
    type=RenderType.entityTranslucent(getTextureLocation(item));buffer=buffers.getBuffer(type);light=Math.max(light,0x00b000b0);
   }
   else if(bone.getName().startsWith("frame")||bone.getName().startsWith("chain"))color=0xff000000|d.frame();
  }
  if(WORN_POSE.get()!=null&&bone.getName().equals("chain_fixed"))return;
  float rx=bone.getRotX(),rz=bone.getRotZ();
  float[] motion=WORN_POSE.get();
  if(motion!=null&&bone.getName().equals("sway")){
   bone.setRotX(0);bone.setRotZ(0);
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
