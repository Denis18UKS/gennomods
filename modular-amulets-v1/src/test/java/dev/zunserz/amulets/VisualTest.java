package dev.zunserz.amulets;
import dev.zunserz.amulets.client.*;
import java.util.Map;
public final class VisualTest{
 public static void main(String[] args){
  var d=CrystalData.of(0xff0000,Map.of("minecraft:strength",1,"minecraft:speed",1),0);
  if(d.activeFraction()!=1||d.toggle("minecraft:strength",false).activeFraction()!=.5f||d.all(false).activeFraction()!=0)throw new AssertionError("activity");
  if(GemVisual.strength(false,1)!=0||GemVisual.light(0,0,1)!=0)throw new AssertionError("inactive emission");
  if(GemVisual.color(0xaaff0000,true,0,0,.8f,.1f)!=GemVisual.color(0xaaff0000,true,0,1,.8f,.1f))throw new AssertionError("inactive shimmer");
  if(GemVisual.color(0xaaff0000,false,1,0,.8f,.1f)==GemVisual.color(0xaaff0000,false,1,1,.8f,.1f))throw new AssertionError("ordinary active shimmer");
  for(int p=0;p<=62;p++)for(int r=-23;r<=23;r++){float z=MountGeometry.depth(p,r,false);if(!Float.isFinite(z)||z>-.149f)throw new AssertionError("mount");}
  if(MountGeometry.depth(0,0,false)<-.21f||MountGeometry.depth(0,0,true)>=MountGeometry.depth(0,0,false))throw new AssertionError("close chest and armor clearance");
  System.out.println("PASS: active-only shimmer, partial/off states, thinner mount and armor clearance");
 }
}
