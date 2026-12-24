package dev.zunserz.amulets;

import java.math.BigInteger;
import java.util.*;

public record CrystalData(BigInteger mass, BigInteger r, BigInteger g, BigInteger b,
                          Map<String,Integer> effects, int repel, int frame) {
 public CrystalData {
  Objects.requireNonNull(mass);
  if(mass.signum()<=0 || r.signum()<0 || g.signum()<0 || b.signum()<0 ||
     r.compareTo(mass.multiply(BigInteger.valueOf(255)))>0 ||
     g.compareTo(mass.multiply(BigInteger.valueOf(255)))>0 ||
     b.compareTo(mass.multiply(BigInteger.valueOf(255)))>0) throw new IllegalArgumentException("Invalid pigment");
  TreeMap<String,Integer> clean=new TreeMap<>();
  effects.forEach((id,level)->{if(level>0)clean.put(id,Math.min(256,level));});
  effects=Collections.unmodifiableMap(clean);
  repel=Math.clamp(repel,0,32); frame &= 0xffffff;
 }
 public static CrystalData of(int color,Map<String,Integer> effects,int repel) {
  return new CrystalData(BigInteger.ONE,BigInteger.valueOf((color>>16)&255),
   BigInteger.valueOf((color>>8)&255),BigInteger.valueOf(color&255),effects,repel,0x353039);
 }
 public int color(){return (r.add(mass.shiftRight(1)).divide(mass).intValue()<<16)|
  (g.add(mass.shiftRight(1)).divide(mass).intValue()<<8)|b.add(mass.shiftRight(1)).divide(mass).intValue();}
 public CrystalData fuse(CrystalData other) {
  TreeMap<String,Integer> e=new TreeMap<>(effects);
  other.effects.forEach((id,n)->e.merge(id,n,(a,b)->Math.min(256,a+b)));
  return new CrystalData(mass.add(other.mass),r.add(other.r),g.add(other.g),b.add(other.b),e,
    Math.max(repel,other.repel),frame);
 }
 public CrystalData effect(String id,int level){TreeMap<String,Integer> m=new TreeMap<>(effects);if(level==0)m.remove(id);else m.put(id,level);return new CrystalData(mass,r,g,b,m,repel,frame);}
 public CrystalData pigment(int rgb){return new CrystalData(mass,mass.multiply(BigInteger.valueOf((rgb>>16)&255)),mass.multiply(BigInteger.valueOf((rgb>>8)&255)),mass.multiply(BigInteger.valueOf(rgb&255)),effects,repel,frame);}
 public CrystalData withRepel(int radius){return new CrystalData(mass,r,g,b,effects,radius,frame);}
 public CrystalData withFrame(int rgb){return new CrystalData(mass,r,g,b,effects,repel,rgb);}
}
