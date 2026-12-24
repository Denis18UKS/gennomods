package dev.zunserz.amulets.client;
public final class AmuletMotion {
 private int last=-1;private double px,py,pz,vx,vy,vz;private float pitch,roll,dp,dr,oldPitch,oldRoll,oldYaw;
 public void sample(int tick,double x,double y,double z,float yaw,boolean sneak,boolean flying){
  if(tick==last)return;
  if(last<0||tick<last||tick-last>6||Math.abs(x-px)+Math.abs(y-py)+Math.abs(z-pz)>5){last=tick;px=x;py=y;pz=z;vx=vy=vz=0;pitch=roll=dp=dr=oldPitch=oldRoll=0;oldYaw=yaw;return;}
  int dt=tick-last;double nx=(x-px)/dt,ny=(y-py)/dt,nz=(z-pz)/dt,angle=Math.toRadians(yaw);
  double forward=-(nx-vx)*Math.sin(angle)+(nz-vz)*Math.cos(angle);
  double lateral=(nx-vx)*Math.cos(angle)+(nz-vz)*Math.sin(angle);
  float targetP=(float)Math.clamp(-forward*220+(ny-vy)*100+(sneak?10:0)+(flying?12:0),-35,35);
  float turn=(yaw-oldYaw+540)%360-180;
  float targetR=(float)Math.clamp(lateral*220+turn*0.16,-28,28);
  oldPitch=pitch;oldRoll=roll;
  for(int i=0;i<dt;i++){dp=(dp+(targetP-pitch)*0.20f)*0.76f;dr=(dr+(targetR-roll)*0.19f)*0.76f;pitch+=dp;roll+=dr;}
  pitch=Math.clamp(pitch,-40,40);roll=Math.clamp(roll,-35,35);
  last=tick;px=x;py=y;pz=z;vx=nx;vy=ny;vz=nz;oldYaw=yaw;
 }
 public float pitch(float t){return oldPitch+(pitch-oldPitch)*t;}
 public float roll(float t){return oldRoll+(roll-oldRoll)*t;}
}
