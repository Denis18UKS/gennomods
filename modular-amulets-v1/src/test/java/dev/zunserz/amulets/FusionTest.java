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
  var off=purple.toggle("minecraft:strength",false);
  if(off.active("minecraft:strength")||!off.active("minecraft:water_breathing")||off.color()!=purple.color()||!off.effects().equals(purple.effects()))throw new AssertionError("toggle preserves composition");
  if(off.all(false).disabled().size()!=2||!off.all(true).disabled().isEmpty())throw new AssertionError("all toggle");
  if(off.fuse(green).active("minecraft:strength")||!off.fuse(red).active("minecraft:strength"))throw new AssertionError("fusion respects disabled state");
  if(green.toggle(CrystalData.CREEPER,false).active(CrystalData.CREEPER))throw new AssertionError("repel toggle");
  String strength="minecraft:strength";var five=CrystalData.of(0xff0000,Map.of(strength,5),0);var two=five.selectLevel(strength,2);
  if(two.maxLevel(strength)!=5||two.effectiveLevel(strength)!=2||two.toggle(strength,false).effectiveLevel(strength)!=0||two.toggle(strength,false).toggle(strength,true).effectiveLevel(strength)!=2)throw new AssertionError("independent level");
  if(!two.selectLevel(strength,5).equals(five)||two.selectLevel(strength,0).active(strength))throw new AssertionError("restore or disable");
  try{two.selectLevel(strength,6);throw new AssertionError("invalid level accepted");}catch(IllegalArgumentException expected){}
  var combined=two.fuse(five);if(combined.maxLevel(strength)!=10||combined.selectedLevel(strength)!=7)throw new AssertionError("fusion selection");
  var radius=green.selectLevel(CrystalData.CREEPER,3);if(radius.repel()!=12||radius.effectiveLevel(CrystalData.CREEPER)!=3||radius.withFrame(0xff0000).selectedLevel(CrystalData.CREEPER)!=3)throw new AssertionError("radius selection");
  if(two.pigment(0x123456).selectedLevel(strength)!=2||two.all(false).all(true).selectedLevel(strength)!=2||two.effect(strength,1).selectedLevel(strength)!=1)throw new AssertionError("selection retention");
  System.out.println("PASS: independent selected levels, limits, toggles, fusion and radius");
  System.out.println("PASS: pigment/effect separation, recursive compression, arbitrary precision mass, level cap and repel");
 }
}
