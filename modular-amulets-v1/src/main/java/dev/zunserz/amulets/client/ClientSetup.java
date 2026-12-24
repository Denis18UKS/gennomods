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
  private final AmuletRenderer renderer=new AmuletRenderer();
  @Override public <T extends LivingEntity,M extends EntityModel<T>> void render(ItemStack stack,SlotContext ctx,PoseStack pose,RenderLayerParent<T,M> parent,MultiBufferSource buffer,int light,float limbSwing,float limbAmount,float partial,float age,float headYaw,float headPitch){
   if(!(parent.getModel() instanceof HumanoidModel<?> human))return;
   LivingEntity entity=ctx.entity();
   if(!ModularAmulets.isPrimarySlot(entity,ctx.identifier(),ctx.index()))return;
   AmuletMotion m=motions.computeIfAbsent(entity,e->new AmuletMotion());
   m.sample(entity.tickCount,entity.getX(),entity.getY(),entity.getZ(),entity.yBodyRot,entity.isShiftKeyDown(),entity.isFallFlying());
   pose.pushPose();
   human.body.translateAndRotate(pose);
   // Model Y points upward, humanoid body Y downward. Rotate Z, not X.
   // Reserve clearance for the rear crown and swinging pendant, outside armor.
   pose.translate(0,0.48,entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()?-0.32:-0.39);
   pose.mulPose(Axis.ZP.rotationDegrees(180));
   pose.scale(0.50f,0.50f,0.50f);
   // Cancel GeckoLib item-origin translation; no vanilla FIXED transform.
   pose.translate(-0.5,-0.51,-0.5);
   AmuletRenderer.WORN_POSE.set(new float[]{m.pitch(partial),m.roll(partial)});
   try{renderer.renderByItem(stack,ItemDisplayContext.FIXED,pose,buffer,light,OverlayTexture.NO_OVERLAY);}
   finally{AmuletRenderer.WORN_POSE.remove();pose.popPose();}
  }
 }
}
