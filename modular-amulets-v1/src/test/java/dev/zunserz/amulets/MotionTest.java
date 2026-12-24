package dev.zunserz.amulets;
import dev.zunserz.amulets.client.AmuletMotion;
public final class MotionTest{
 public static void main(String[] args){
  AmuletMotion m=new AmuletMotion();
  for(int i=0;i<100;i++)m.sample(i,0,0,0,0,30,false);
  if(Math.abs(m.pitch(1)-30)>1)throw new AssertionError("crouch hangs vertically");
  for(int i=100;i<160;i++)m.sample(i,0,0,0,0,0,false);
  if(Math.abs(m.pitch(1))>1)throw new AssertionError("returns to rest");
  float max=0;
  for(int i=160;i<210;i++){
   double y=i<170?Math.sin((i-160)*Math.PI/10):0;
   m.sample(i,0,y,0,0,0,false);
   float p=m.pitch(1);if(p<0||p>62||!Float.isFinite(p))throw new AssertionError("contact constraint");
   max=Math.max(max,p);
  }
  if(max<1)throw new AssertionError("jump response");
  System.out.println("PASS: crouch gravity, jump response and outward contact constraint");
 }
}
