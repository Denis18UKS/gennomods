package dev.zunserz.amulets;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
public final class GuideItem extends Item{
 public GuideItem(){super(new Properties().stacksTo(1));}
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  if(level.isClientSide)dev.zunserz.amulets.client.GuideScreen.open();
  return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
 }
 @Override public void appendHoverText(ItemStack s,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
  lines.add(Component.translatable("tooltip.modularamulets.guide").withStyle(ChatFormatting.GRAY));
 }
}
