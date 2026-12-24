package dev.zunserz.amulets.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.*;
import dev.zunserz.amulets.ModularAmulets;

@EventBusSubscriber(modid=ModularAmulets.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
 @SubscribeEvent public static void setup(FMLClientSetupEvent event){
  event.enqueueWork(()->CuriosRendererRegistry.register(ModularAmulets.AMULET.get(),NeckRenderer::new));
 }
 static final class NeckRenderer implements ICurioRenderer {
  private final Map<LivingEntity,AmuletMotion> motions=new WeakHashMap<>();
  @Override public <T extends LivingEntity,M extends EntityModel<T>> void render(ItemStack stack,SlotContext ctx,PoseStack pose,RenderLayerParent<T,M> parent,MultiBufferSource buffer,int light,float limbSwing,float limbAmount,float partial,float age,float headYaw,float headPitch){
   if(!(parent.getModel() instanceof HumanoidModel<?> human))return;
   LivingEntity entity=ctx.entity();
   AmuletMotion m=motions.computeIfAbsent(entity,e->new AmuletMotion());
   m.sample(entity.tickCount,entity.getX(),entity.getY(),entity.getZ(),entity.yBodyRot,entity.isShiftKeyDown(),entity.isFallFlying());
   pose.pushPose();
   human.body.translateAndRotate(pose);
   pose.translate(0,0.12,-0.175);
   pose.mulPose(Axis.XP.rotationDegrees(180));
   pose.scale(0.65f,0.65f,0.65f);
   AmuletRenderer.WORN_POSE.set(new float[]{m.pitch(partial),m.roll(partial)});
   try{Minecraft.getInstance().getItemRenderer().renderStatic(entity,stack,ItemDisplayContext.FIXED,false,pose,buffer,entity.level(),light,OverlayTexture.NO_OVERLAY,entity.getId());}
   finally{AmuletRenderer.WORN_POSE.remove();pose.popPose();}
  }
 }
}
