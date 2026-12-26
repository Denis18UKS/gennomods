package dev.zunserz.amulets;
import java.math.BigInteger;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class CrystalStacks {
 private static final String KEY="modularamulets";
 private CrystalStacks(){}
 public static CrystalData read(ItemStack stack){
  CompoundTag n=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getCompound(KEY);
  if(n.contains("mass")){
   try{
    TreeMap<String,Integer> effects=new TreeMap<>();
    CompoundTag e=n.getCompound("effects");
    for(String id:e.getAllKeys())effects.put(id,e.getInt(id));
    TreeMap<String,Integer> choices=new TreeMap<>();CompoundTag chosen=n.getCompound("selected");for(String id:chosen.getAllKeys())choices.put(id,chosen.getInt(id));
    return new CrystalData(new BigInteger(n.getString("mass")),new BigInteger(n.getString("r")),
       new BigInteger(n.getString("g")),new BigInteger(n.getString("b")),effects,n.getInt("repel"),n.getInt("frame"),new TreeSet<>(n.getCompound("disabled").getAllKeys()),choices);
   }catch(RuntimeException ignored){}
  }
  if(stack.getItem() instanceof AmuletItem a)return a.preset();
  return CrystalData.of(0xdddddd,Map.of(),0);
 }
 public static ItemStack write(ItemStack stack,CrystalData d){
  CompoundTag root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag(),n=new CompoundTag(),e=new CompoundTag();
  n.putString("mass",d.mass().toString());n.putString("r",d.r().toString());n.putString("g",d.g().toString());n.putString("b",d.b().toString());
  d.effects().forEach(e::putInt);n.put("effects",e);n.putInt("repel",d.repel());n.putInt("frame",d.frame());CompoundTag off=new CompoundTag();d.disabled().forEach(k->off.putBoolean(k,true));n.put("disabled",off);CompoundTag chosen=new CompoundTag();d.selected().forEach(chosen::putInt);n.put("selected",chosen);root.put(KEY,n);
  stack.set(DataComponents.CUSTOM_DATA,CustomData.of(root));return stack;
 }
 public static boolean isCrystal(ItemStack stack){return stack.getItem() instanceof AmuletItem a&&a.kind()==AmuletItem.Kind.CRYSTAL;}
 public static boolean isAmulet(ItemStack stack){return stack.is(ModularAmulets.AMULET.get());}
 public static ItemStack fuse(ItemStack a,ItemStack b){
  if(!isCrystal(a)||!isCrystal(b))return ItemStack.EMPTY;
  return write(new ItemStack(ModularAmulets.CRYSTAL.get()),read(a).fuse(read(b)));
 }
}
