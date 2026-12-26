package dev.zunserz.amulets;

import java.math.BigInteger;
import java.util.*;

public record CrystalData(BigInteger mass, BigInteger r, BigInteger g, BigInteger b,
                          Map<String,Integer> effects, int repel, int frame, Set<String> disabled, Map<String,Integer> selected) {
 public CrystalData(BigInteger mass,BigInteger r,BigInteger g,BigInteger b,Map<String,Integer> effects,int repel,int frame){this(mass,r,g,b,effects,repel,frame,Set.of());}
 public CrystalData(BigInteger mass,BigInteger r,BigInteger g,BigInteger b,Map<String,Integer> effects,int repel,int frame,Set<String> disabled){this(mass,r,g,b,effects,repel,frame,disabled,Map.of());}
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
  TreeSet<String> off=new TreeSet<>(disabled==null?Set.of():disabled);off.retainAll(keys(effects,repel));disabled=Collections.unmodifiableSet(off);
  TreeMap<String,Integer> choices=new TreeMap<>();
  if(selected!=null)for(var entry:selected.entrySet()){String id=entry.getKey();int max=CREEPER.equals(id)?repel:effects.getOrDefault(id,0);if(max>0&&entry.getValue()!=null){int v=Math.clamp(entry.getValue(),1,max);if(v<max)choices.put(id,v);}}
  selected=Collections.unmodifiableMap(choices);
 }
 public static CrystalData of(int color,Map<String,Integer> effects,int repel) {
  return new CrystalData(BigInteger.ONE,BigInteger.valueOf((color>>16)&255),
   BigInteger.valueOf((color>>8)&255),BigInteger.valueOf(color&255),effects,repel,0x353039);
 }
 public int color(){return (r.add(mass.shiftRight(1)).divide(mass).intValue()<<16)|
  (g.add(mass.shiftRight(1)).divide(mass).intValue()<<8)|b.add(mass.shiftRight(1)).divide(mass).intValue();}
 public static final String CREEPER="modularamulets:repel_creepers";
 private static Set<String> keys(Map<String,Integer> effects,int repel){TreeSet<String> out=new TreeSet<>(effects.keySet());if(repel>0)out.add(CREEPER);return out;}
 public Set<String> keys(){return keys(effects,repel);}
 public int maxLevel(String id){return CREEPER.equals(id)?repel:effects.getOrDefault(id,0);}
 public int selectedLevel(String id){return selected.getOrDefault(id,maxLevel(id));}
 public int effectiveLevel(String id){return active(id)?selectedLevel(id):0;}
 public CrystalData selectLevel(String id,int level){int max=maxLevel(id);if(max==0||level<0||level>max)throw new IllegalArgumentException("Level outside available range");if(level==0)return toggle(id,false);TreeMap<String,Integer> choice=new TreeMap<>(selected);if(level==max)choice.remove(id);else choice.put(id,level);TreeSet<String> off=new TreeSet<>(disabled);off.remove(id);return new CrystalData(mass,r,g,b,effects,repel,frame,off,choice);}
 public boolean active(String id){return keys().contains(id)&&!disabled.contains(id);}
 public float activeFraction(){int total=keys().size();return total==0?0f:(total-disabled.size())/(float)total;}
 public CrystalData toggle(String id,boolean on){TreeSet<String> off=new TreeSet<>(disabled);if(on)off.remove(id);else if(keys().contains(id))off.add(id);return new CrystalData(mass,r,g,b,effects,repel,frame,off,selected);}
 public CrystalData all(boolean on){return new CrystalData(mass,r,g,b,effects,repel,frame,on?Set.of():keys(),selected);}
 public CrystalData fuse(CrystalData other) {
  TreeMap<String,Integer> e=new TreeMap<>(effects);
  other.effects.forEach((id,n)->e.merge(id,n,(a,b)->Math.min(256,a+b)));
  return new CrystalData(mass.add(other.mass),r.add(other.r),g.add(other.g),b.add(other.b),e,
    Math.max(repel,other.repel),frame,mergedDisabled(other),mergedSelection(other,e));
 }
 private Map<String,Integer> mergedSelection(CrystalData other,Map<String,Integer> maxima){TreeMap<String,Integer> out=new TreeMap<>();for(var e:maxima.entrySet()){String id=e.getKey();int v=Math.min(e.getValue(),selectedLevel(id)+other.selectedLevel(id));if(v>0&&v<e.getValue())out.put(id,v);}int radius=Math.max(selectedLevel(CREEPER),other.selectedLevel(CREEPER));if(radius>0&&radius<Math.max(repel,other.repel))out.put(CREEPER,radius);return out;}
 private Set<String> mergedDisabled(CrystalData other){TreeSet<String> all=new TreeSet<>(disabled);all.addAll(other.disabled);all.removeIf(id->active(id)||other.active(id));return all;}
 public CrystalData effect(String id,int level){TreeMap<String,Integer> m=new TreeMap<>(effects);if(level==0)m.remove(id);else m.put(id,level);return new CrystalData(mass,r,g,b,m,repel,frame,disabled,selected);}
 public CrystalData pigment(int rgb){return new CrystalData(mass,mass.multiply(BigInteger.valueOf((rgb>>16)&255)),mass.multiply(BigInteger.valueOf((rgb>>8)&255)),mass.multiply(BigInteger.valueOf(rgb&255)),effects,repel,frame,disabled,selected);}
 public CrystalData withRepel(int radius){return new CrystalData(mass,r,g,b,effects,radius,frame,disabled,selected);}
 public CrystalData withFrame(int rgb){return new CrystalData(mass,r,g,b,effects,repel,rgb,disabled,selected);}
}
