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
 static final ThreadLocal<Boolean> ACTIVE_PREVIEW=new ThreadLocal<>();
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
    type=RenderType.entityTranslucent(getTextureLocation(item));
    buffer=buffers.getBuffer(type);
   }
   else if(bone.getName().startsWith("frame")||bone.getName().startsWith("chain"))color=0xff000000|d.frame();
  }
  if(WORN_POSE.get()!=null&&bone.getName().equals("chain_fixed"))return;
  float rx=bone.getRotX(),rz=bone.getRotZ(),sx=bone.getScaleX(),sy=bone.getScaleY(),sz=bone.getScaleZ();
  if(bone.getName().equals("gem_core")){bone.setScaleX(1);bone.setScaleY(1);bone.setScaleZ(1);}
  float[] motion=WORN_POSE.get();
  if(motion!=null&&bone.getName().equals("sway")){
   bone.setRotX(0);bone.setRotZ(0);
  }
  try{super.renderRecursively(pose,item,bone,type,buffers,buffer,rerender,partial,light,overlay,color);
   if(!rerender&&stack!=null&&bone.getName().equals("gem_core")&&(WORN_POSE.get()!=null||Boolean.TRUE.equals(ACTIVE_PREVIEW.get()))){
    CrystalData data=CrystalStacks.read(stack);float active=data.activeFraction();
    if(active>0){pose.pushPose();try{software.bernie.geckolib.util.RenderUtil.prepMatrixForBone(pose,bone);FacetedGem.emissive(pose,buffers.getBuffer(RenderType.eyes(getTextureLocation(item))),overlay,0xff000000|data.color(),active,data.mass().compareTo(java.math.BigInteger.ONE)>0,System.nanoTime()*1e-9);}finally{pose.popPose();}}
   }
  }
  finally{bone.setRotX(rx);bone.setRotZ(rz);bone.setScaleX(sx);bone.setScaleY(sy);bone.setScaleZ(sz);}
 }
 @Override public void renderCubesOfBone(PoseStack pose,GeoBone bone,VertexConsumer buffer,int light,int overlay,int color){
  if(bone.getName().equals("gem_core")&&!bone.isHidden()){
   var stack=getCurrentItemStack();
   CrystalData data=stack==null?ModularAmulets.BLANK:CrystalStacks.read(stack);
   boolean active=WORN_POSE.get()!=null||Boolean.TRUE.equals(ACTIVE_PREVIEW.get());
   float strength=GemVisual.strength(active,data.activeFraction());
   boolean blank=getCurrentItemStack()!=null&&getCurrentItemStack().getItem() instanceof AmuletItem a&&a.kind()==AmuletItem.Kind.BLANK;
   if(blank){pose.pushPose();pose.translate(0,3.55/16,0);pose.scale(.87f,1.30f,1.7f);pose.translate(0,-3.55/16,0);}
   boolean shard=stack!=null&&stack.getItem() instanceof AmuletItem a&&a.kind()==AmuletItem.Kind.SHARD;
   try{if(shard)ShardMesh.render(pose,buffer,light,overlay,color);else FacetedGem.render(pose,buffer,light,overlay,color,strength,data.mass().compareTo(java.math.BigInteger.ONE)>0,System.nanoTime()*1e-9);}finally{if(blank)pose.popPose();}return;
  }
  super.renderCubesOfBone(pose,bone,buffer,light,overlay,color);
 }
}
