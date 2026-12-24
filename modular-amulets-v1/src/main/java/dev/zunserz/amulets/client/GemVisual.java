package dev.zunserz.amulets.client;
// Pure visual state. No artificial emission or animated color in the off state.
public final class GemVisual {
 private GemVisual(){}
 public static float strength(boolean equipped,float fraction){return equipped?Math.clamp(fraction,0f,1f):0f;}
 public static float wave(double seconds,float x,float y,float z){
  double angle=seconds*(2*Math.PI/6.5)+x*12+y*9+z*13;
  return (float)(.5+.5*Math.cos(angle));
 }
 public static int light(int packed,float active,float wave){
  if(active<=0)return packed;
  int original=(packed>>>4)&15;
  int level=Math.max(original,Math.round(15*active*(.72f+.28f*wave)));
  return (packed&~240)|(level<<4);
 }
 public static int color(int rgb,boolean mixed,float active,float wave,float brightness,float reflection){
  int base=rgb&0xffffff;
  if(active>0&&mixed){
   float[] hsv=java.awt.Color.RGBtoHSB((base>>16)&255,(base>>8)&255,base&255,null);
   base=java.awt.Color.HSBtoRGB(hsv[0]+(wave-.5f)*.16f*active,hsv[1],hsv[2])&0xffffff;
  }
  float shimmer=active*(.035f+.37f*wave*wave*wave);
  float reflect=Math.clamp(reflection+shimmer,0f,.88f);
  int result=rgb&0xff000000;
  for(int shift:new int[]{16,8,0}){int ch=(base>>shift)&255;int v=(int)Math.clamp(ch*brightness*(1-reflect)+255*reflect,0,255);result|=v<<shift;}
  return result;
 }
}
