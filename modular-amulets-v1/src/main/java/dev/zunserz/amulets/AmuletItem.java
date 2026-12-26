package dev.zunserz.amulets;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import dev.zunserz.amulets.client.AmuletRenderer;

public final class AmuletItem extends Item implements GeoItem {
 public enum Kind {PENDANT, CRYSTAL, AMULET, BLANK, SHARD}
 private final Kind kind;private final CrystalData preset;
 private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
 public AmuletItem(Kind kind,CrystalData preset){super(new Item.Properties().stacksTo((kind==Kind.CRYSTAL||kind==Kind.BLANK||kind==Kind.SHARD)?64:1));this.kind=kind;this.preset=preset;}
 public Kind kind(){return kind;} public CrystalData preset(){return preset;}
 @Override public Component getName(ItemStack stack){if(kind==Kind.AMULET||kind==Kind.CRYSTAL&&stack.is(ModularAmulets.CRYSTAL.get()))return AmuletNames.name(CrystalStacks.read(stack),kind==Kind.AMULET);return super.getName(stack);}
 @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
 @Override public boolean isPerspectiveAware(){return true;}
 @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
  c.add(new AnimationController<>(this,"idle",3,s->s.setAndContinue(RawAnimation.begin().thenLoop("animation.modularamulets.idle"))));
 }
 @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer){
  consumer.accept(new GeoRenderProvider(){private AmuletRenderer renderer;@Override public BlockEntityWithoutLevelRenderer getGeoItemRenderer(){if(renderer==null)renderer=new AmuletRenderer();return renderer;}});
 }
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  ItemStack held=player.getItemInHand(hand);
  if(hand!=InteractionHand.MAIN_HAND)return InteractionResultHolder.pass(held);
  ItemStack off=player.getOffhandItem();
  if(kind==Kind.PENDANT&&CrystalStacks.isCrystal(off)){
   if(!level.isClientSide){
    CrystalData d=CrystalStacks.read(off).withFrame(CrystalStacks.read(held).frame());
    ItemStack result=CrystalStacks.write(new ItemStack(ModularAmulets.AMULET.get()),d);
    var name=off.get(DataComponents.CUSTOM_NAME);if(name!=null)result.set(DataComponents.CUSTOM_NAME,name);
    off.shrink(1);return InteractionResultHolder.success(result);
   }
   return InteractionResultHolder.success(held);
  }
  if(kind==Kind.AMULET&&player.isShiftKeyDown()){
   if(!level.isClientSide){
    if(AmuletExtraction.extract(player))return InteractionResultHolder.success(player.getMainHandItem());
    return InteractionResultHolder.fail(held);
   }
   return InteractionResultHolder.success(held);
  }
  return InteractionResultHolder.pass(held);
 }
 @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
  CrystalData d=CrystalStacks.read(s);
  if(kind==Kind.SHARD){lines.add(Component.translatable("tooltip.modularamulets.shard").withStyle(ChatFormatting.GRAY));return;}
  if(kind==Kind.BLANK){lines.add(Component.translatable("tooltip.modularamulets.blank").withStyle(ChatFormatting.AQUA));lines.add(Component.translatable("tooltip.modularamulets.blank_use").withStyle(ChatFormatting.GRAY));return;}
  if(kind==Kind.PENDANT){lines.add(Component.translatable("tooltip.modularamulets.assemble").withStyle(ChatFormatting.GRAY));return;}
  lines.add(Component.literal(String.format("#%06X",d.color())).withColor(d.color()));
  d.effects().forEach((id,n)->lines.add(SpecialNames.label(id).append(" "+d.selectedLevel(id)+" / "+n).withStyle(d.active(id)?ChatFormatting.AQUA:ChatFormatting.DARK_GRAY)));
  if(d.repel()>0)lines.add(SpecialNames.label(CrystalData.CREEPER).append(" "+d.selectedLevel(CrystalData.CREEPER)+" / "+d.repel()+" m").withStyle(d.active(CrystalData.CREEPER)?ChatFormatting.GREEN:ChatFormatting.DARK_GRAY));
  if(kind==Kind.AMULET){lines.add(Component.translatable("tooltip.modularamulets.equip").withStyle(ChatFormatting.GRAY));lines.add(Component.translatable("tooltip.modularamulets.extract",Component.keybind("key.modularamulets.extract")).withStyle(ChatFormatting.AQUA));}
 }
}
