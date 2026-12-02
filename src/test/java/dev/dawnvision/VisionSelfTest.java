package dev.dawnvision;
import java.util.*;
public class VisionSelfTest {
 static void require(boolean value,String what){if(!value)throw new AssertionError(what);}
 public static void main(String[] args)throws Exception{
 int[] cells=new int[9*9*9];int index=(4*9+6)*9+4;cells[index]=VisionData.pack(5,15);
 var scene=new VisionData(-4,-4,-4,9,9,9,6000,false,false,true,cells,Map.of(5,0xff0000));
 var round=VisionData.decode(scene.encode());require(Arrays.equals(cells,round.cells()),"RLE roundtrip");
 require(round.cell(0,0,2)==VisionData.pack(5,15),"voxel coordinates");
 int pixel=VoxelRay.cast(round,new VoxelRay.V(.5,.5,.5),new VoxelRay.V(0,0,1),Map.of());require(((pixel>>16)&255)>200&&(pixel&255)<20,"visible red block");
 int[] a=VoxelRay.render(round,new VoxelRay.View(new VoxelRay.V(.5,.5,.5),0,0,0,0,3,2,2),48,48,Map.of());
 int[] b=VoxelRay.render(round,new VoxelRay.View(new VoxelRay.V(.5,.5,.5),0,0,1,0,3,2,2),48,48,Map.of());
 require(!Arrays.equals(a,b),"parallax");
 int[] texture=new int[256];Arrays.fill(texture,0xff00ff00);int green=VoxelRay.cast(round,new VoxelRay.V(.5,.5,.5),new VoxelRay.V(0,0,1),Map.of(5,texture));require(((green>>8)&255)>200,"texture sampling");
 require(Geometry.lightChance(12000)>Geometry.lightChance(6000),"lighting schedule");
 require(Geometry.Rect.of(0,0,0,4,2,0,"north").width()==5,"screen geometry");
 System.out.println("Dawn Vision: snapshot codec, raycast, parallax, texture, schedule and geometry passed");
 }
}