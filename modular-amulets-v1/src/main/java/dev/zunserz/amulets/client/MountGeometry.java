package dev.zunserz.amulets.client;
// Coordinates in the humanoid torso's local space (Y down, front = -Z).
public final class MountGeometry {
 private MountGeometry(){}
 public static final float SCALE=.48f, HINGE=8.5f, CLEARANCE=.006f;
 public static float chest(boolean armor){return armor?.165f:.143f;}
 public static float depth(float pitch,float roll,boolean armor){
  double p=Math.toRadians(Math.clamp(pitch,0,62)),r=Math.toRadians(roll+180);
  double rear=Double.NEGATIVE_INFINITY;
  // Conservative bounding boxes of frame and crystal, including its rear crown.
  double[][] boxes={{-3.5,3.5,0,9,-.55,.55},{-2.65,2.65,.90,6.20,-1.48,1.48}};
  for(double[] b:boxes)for(int x=0;x<2;x++)for(int y=0;y<2;y++)for(int z=0;z<2;z++){
   double lx=b[x],ly=b[2+y]-HINGE,lz=b[4+z];
   double down=lx*Math.sin(r)+ly*Math.cos(r);
   double rearZ=(lz*Math.cos(p)-down*Math.sin(p))*SCALE/16;
   rear=Math.max(rear,rearZ);
  }
  // Upper connector and cord cannot move inside the chest either.
  return -(float)(chest(armor)+CLEARANCE+Math.max(0,rear));
 }
}
