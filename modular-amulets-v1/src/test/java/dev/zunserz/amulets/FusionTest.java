package dev.zunserz.amulets;
import java.util.*;
public class FusionTest {
 public static void main(String[] args){
  var red=CrystalData.of(0xff0000,Map.of("minecraft:strength",1),0);
  var blue=CrystalData.of(0x0000ff,Map.of("minecraft:water_breathing",1),0);
  var purple=red.fuse(blue);
  if(purple.color()!=0x800080||purple.effects().containsKey("minecraft:night_vision")||purple.effects().size()!=2)throw new AssertionError("independent effects");
  if(red.fuse(red).effects().get("minecraft:strength")!=2)throw new AssertionError("level");
  var green=CrystalData.of(0x00ff00,Map.of(),12);
  if(!red.fuse(blue).fuse(green).equals(red.fuse(blue.fuse(green))))throw new AssertionError("associativity");
  var deep=red;for(int i=0;i<200;i++)deep=deep.fuse(deep);
  if(deep.mass().bitLength()!=201||deep.color()!=0xff0000||deep.effects().get("minecraft:strength")!=256)throw new AssertionError("deep fusion");
  if(purple.fuse(green).repel()!=12)throw new AssertionError("repel");
  System.out.println("PASS: pigment/effect separation, recursive compression, arbitrary precision mass, level cap and repel");
 }
}
