package dev.zunserz.amulets;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
public final class AmuletExtraction {
 private AmuletExtraction(){}
 public record Parts(ItemStack pendant,ItemStack crystal){}
 public static Parts split(ItemStack held){
  if(!CrystalStacks.isAmulet(held)||held.getCount()!=1)throw new IllegalArgumentException("Expected one assembled amulet");
  CrystalData d=CrystalStacks.read(held);
  ItemStack gem=CrystalStacks.write(new ItemStack(ModularAmulets.CRYSTAL.get()),d);
  ItemStack pendant=CrystalStacks.write(new ItemStack(ModularAmulets.PENDANT.get()),ModularAmulets.BLANK.withFrame(d.frame()));
  var name=held.get(DataComponents.CUSTOM_NAME);if(name!=null)gem.set(DataComponents.CUSTOM_NAME,name);
  return new Parts(pendant,gem);
 }
 // Single authoritative operation used by the command, keybind and sneak-use.
 public static boolean extract(Player p){
  if(p.level().isClientSide)return false;
  ItemStack held=p.getMainHandItem();
  if(!CrystalStacks.isAmulet(held)||held.getCount()!=1){
   p.displayClientMessage(Component.translatable("message.modularamulets.extract_hold"),true);return false;
  }
  Parts parts=split(held);
  // Replace original first: repeated requests cannot duplicate the crystal.
  p.setItemInHand(InteractionHand.MAIN_HAND,parts.pendant());
  ItemStack crystal=parts.crystal();
  if(!p.addItem(crystal)&&!crystal.isEmpty())p.drop(crystal,false);
  p.displayClientMessage(Component.translatable("message.modularamulets.extract_success"),true);
  return true;
 }
}
