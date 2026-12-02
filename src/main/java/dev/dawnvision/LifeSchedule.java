package dev.dawnvision;
/** Daily apartment-specific schedule, based on the actual world day clock.
 * Cycle starts at 05:00 (Minecraft tick 22000), not wall-clock time.
 * No random redraw of the on/off state during scheduled block ticks.
 */
public final class LifeSchedule {
 private LifeSchedule(){}
 static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
 static int roll(long seed,int salt,int bound){return (int)Math.floorMod(mix(seed+salt*0x9e3779b97f4a7c15L),bound);}
 public static long seed(long position,long world,int dimension){return mix(position^world^((long)dimension<<32));}
 public static boolean lit(long time,long seed){
  int t=(int)Math.floorMod(time+2000,24000);
  long day=Math.floorDiv(time+2000,24000);
  long s=mix(seed+day*0x9e3779b97f4a7c15L);
  // A small number of homes stay active through the night.
  boolean night=roll(seed,1,100)<8;
  if(night) return t<3600+roll(seed,2,1000)||t>=12500+roll(seed,3,2000);
  // Morning: wake and leave at different times; midday only a few occupied.
  boolean morning=roll(s,4,100)<48;
  int wake=100+roll(s,5,2200),leave=3000+roll(s,6,1800);
  boolean homeDay=roll(s,7,100)<10;
  int homeStart=4500+roll(s,8,2000),homeEnd=10000+roll(s,9,1800);
  boolean evening=roll(s,10,100)<88;
  int arrive=12500+roll(s,11,2200),sleep=17700+roll(s,12,5800);
  return (morning&&t>=wake&&t<leave)||(homeDay&&t>=homeStart&&t<homeEnd)||(evening&&t>=arrive&&t<sleep);
 }
 public static String phase(long time){long t=Math.floorMod(time,24000);return t>=22000||t<2000?"morning":t<11000?"day":t<14000?"evening":"night";}
}