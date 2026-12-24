package dev.zunserz.amulets.client;
public final class AmuletMotion {
 private int last=-1;private double px,py,pz,vx,vy,vz;private float pitch,roll,dp,dr,oldPitch,oldRoll,oldYaw;
 public void sample(int tick,double x,double y,double z,float yaw,float bodyTilt,boolean flying){
  if(tick==last)return;
  float rest=Math.clamp(bodyTilt,0,45);
  if(last<0||tick<last||tick-last>6||Math.abs(x-px)+Math.abs(y-py)+Math.abs(z-pz)>5){last=tick;px=x;py=y;pz=z;vx=vy=vz=0;pitch=oldPitch=rest;roll=dp=dr=oldRoll=0;oldYaw=yaw;return;}
  int dt=tick-last;double nx=(x-px)/dt,ny=(y-py)/dt,nz=(z-pz)/dt,angle=Math.toRadians(yaw);
  double forward=-(nx-vx)*Math.sin(angle)+(nz-vz)*Math.cos(angle),lateral=(nx-vx)*Math.cos(angle)+(nz-vz)*Math.sin(angle);
  float turn=(yaw-oldYaw+540)%360-180;
  float gravity=(float)Math.clamp(1+(ny-vy)*2,.1,2.2);
  float impulse=(float)Math.clamp(-forward*150-(ny-vy)*65,-22,22);
  float side=(float)Math.clamp(lateral*145+turn*.12,-20,20);
  oldPitch=pitch;oldRoll=roll;dp+=impulse;dr+=side;
  for(int i=0;i<dt*4;i++){
   dp+=(-((float)Math.sin(Math.toRadians(pitch-rest)))*55*gravity-dp*.45f)*.25f;
   dr+=(-((float)Math.sin(Math.toRadians(roll)))*45-dr*.55f)*.25f;
   pitch+=dp*.25f;roll+=dr*.25f;
   // Chest is a unilateral contact constraint, with restitution.
   if(pitch<0){pitch=0;if(dp<0)dp=-dp*.42f;}
   if(pitch>62){pitch=62;dp=Math.min(0,dp);}
   if(Math.abs(roll)>23){roll=Math.copySign(23,roll);dr=0;}
  }
  last=tick;px=x;py=y;pz=z;vx=nx;vy=ny;vz=nz;oldYaw=yaw;
 }
 public float pitch(float t){return Math.max(0,oldPitch+(pitch-oldPitch)*t);}
 public float roll(float t){return oldRoll+(roll-oldRoll)*t;}
}
