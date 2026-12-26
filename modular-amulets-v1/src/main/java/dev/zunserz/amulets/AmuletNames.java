package dev.zunserz.amulets;
import java.util.*;
import net.minecraft.network.chat.Component;
public final class AmuletNames {
 private AmuletNames(){}
 public static String baseId(CrystalData d){
  for(var gem:ModularAmulets.GEMS){CrystalData base=gem.item().get().preset();if(d.keys().equals(base.keys()))return gem.id();}
  return "";
 }
 private static final Map<Set<String>,String> SPECIAL=Map.of(
 Set.of("minecraft:strength","minecraft:resistance"),"warrior",
 Set.of("minecraft:night_vision",CrystalData.CREEPER,"minecraft:speed"),"night_wanderer",
 Set.of("minecraft:water_breathing","modularamulets:swim"),"ocean_lord",
 Set.of(CrystalData.CREEPER,"modularamulets:repel_phantoms"),"tranquility",
 Set.of("minecraft:luck","minecraft:haste"),"prospector",
 Set.of("minecraft:strength","minecraft:regeneration","minecraft:resistance"),"guardian");
 public static Component name(CrystalData d,boolean amulet){
  String prefix=amulet?"amulet.modularamulets.":"crystal.modularamulets.";
  String id=baseId(d);
  if(!id.isEmpty())return Component.translatable(amulet?prefix+id:"item.modularamulets."+id);
  String special=SPECIAL.get(d.keys());
  if(special!=null)return Component.translatable(prefix+special);
  if(d.keys().isEmpty())return Component.translatable(prefix+"dormant");
  var keys=new ArrayList<>(d.keys());var label=SpecialNames.label(keys.get(0));
  if(keys.size()==1)return Component.translatable(prefix+"single",label);
  if(keys.size()==2)return Component.translatable(prefix+"pair",label,SpecialNames.label(keys.get(1)));
  return Component.translatable(prefix+"many",label,SpecialNames.label(keys.get(1)),keys.size()-2);
 }
}
