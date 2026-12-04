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
 var big=Geometry.Rect.of(0,0,0,127,127,0,"north");
 require(Geometry.distanceSquared(big,127.5,120,-2)<5,"large window edge distance");
 require(Geometry.closestBlock(127.9,0,127)==127,"large window nearest loaded tile");
 int[] wallCells=new int[9*9*9];wallCells[(4*9+4)*9+3]=VisionData.pack(5,0);
 var wallScene=new VisionData(-4,-4,-4,9,9,9,6000,false,false,true,wallCells,Map.of(5,0x777777));
 var offsetEye=new VoxelRay.View(new VoxelRay.V(.5,.5,.5),0,0,10,0,3,100,100);
 require(VoxelRay.safeSourceEye(wallScene,offsetEye).x()>=0,"parallax eye must not enter wall");

 var tvRect=Geometry.Rect.of(-1,-1,2,1,1,2,"north");
 byte[] tvPixels={(byte)0,(byte)255,(byte)0};
 var remoteTv=new WindowVideo(tvRect,1,1,tvPixels);
 var origin=new VoxelRay.V(.5,.5,.5);var direction=new VoxelRay.V(0,0,1);
 require(remoteTv.intersect(origin,direction)!=null,"TV front intersection");
 require(remoteTv.intersect(new VoxelRay.V(.5,.5,4),new VoxelRay.V(0,0,-1))==null,"TV back hidden");
 int television=VoxelRay.castModels(round,origin,direction,Map.of(),Map.of(),List.of(remoteTv));
 require((television&0xffffff)==0x00ff00,"TV video in remote window");
 int[] blocked=cells.clone();blocked[(4*9+5)*9+4]=VisionData.pack(5,15);
 var blockedScene=new VisionData(-4,-4,-4,9,9,9,6000,false,false,true,blocked,Map.of(5,0xff0000));
 require((VoxelRay.castModels(blockedScene,origin,direction,Map.of(),Map.of(),List.of(remoteTv))&0xff00)==0,"wall occludes TV");

 int dayOn=0,eveningOn=0,nightOn=0,morningOn=0;
 for(int i=0;i<1000;i++){long seed=LifeSchedule.seed(i,0,1);if(LifeSchedule.lit(6000,seed))dayOn++;if(LifeSchedule.lit(13000,seed))eveningOn++;if(LifeSchedule.lit(21000,seed))nightOn++;if(LifeSchedule.lit(1000,seed))morningOn++;
 int switches=0;boolean previous=LifeSchedule.lit(22000,seed);for(int dt=1;dt<24000;dt++){boolean current=LifeSchedule.lit(22000L+dt,seed);if(current!=previous)switches++;previous=current;}require(switches<=6,"no flicker");}
 require(eveningOn>dayOn*4&&eveningOn>nightOn*2&&morningOn>dayOn,"daily schedule population");
 require(LifeSchedule.phase(0).equals("morning")&&LifeSchedule.phase(6000).equals("day")&&LifeSchedule.phase(12000).equals("evening")&&LifeSchedule.phase(18000).equals("night"),"clock phases");
 for(String face:List.of("north","south","east","west")){
 var rect=Geometry.Rect.of(0,0,0,0,2,0,face);
 double depth=(rect.videoX()-.5)*rect.nx()+(rect.videoZ()-.5)*rect.nz();
 require(depth>.53&&depth<.54,"video plane outside solid block "+face);
 }
 var l=new Model.Library();var g=new Model.Group();g.id="g";g.name="Test";l.groups.add(g);
 for(int i=0;i<4;i++){var s=new Model.Surface();s.id="tv"+i;s.kind="tv";l.surfaces.add(s);}
 BroadcastGroups.setMembers(l,g,List.of("tv0","tv1","tv2","tv3","tv0"));require(g.members.size()==4,"unique members");
 var rq=new Model.Request();rq.media="test.mp4";BroadcastGroups.start(BroadcastGroups.members(l,g),rq,1234);
 require(l.surfaces.stream().map(BroadcastGroups::stream).distinct().count()==1,"group shared timeline");
 BroadcastGroups.pause(BroadcastGroups.members(l,g),3234);require(l.surfaces.stream().allMatch(s->!s.playing&&s.offset==2),"group pause");
 BroadcastGroups.resume(BroadcastGroups.members(l,g),4234);require(l.surfaces.stream().allMatch(s->s.playing&&s.start==4234),"group resume");
 BroadcastGroups.stop(BroadcastGroups.members(l,g));require(l.surfaces.stream().noneMatch(s->s.playing),"group stop");
 var gains=BroadcastGroups.audioGains(Map.of("a",.2f,"b",.8f,"c",.7f,"d",.6f),Map.of("a","clip","b","clip","c","clip","d","clip"));
 require(gains.values().stream().filter(v->v>0).count()==1&&gains.get("b")==.8f,"single audio owner");
 require(Math.abs(Geometry.fitVideo(8,8)[0]/Geometry.fitVideo(8,8)[1]-16f/9)<.001,"video aspect");
 System.out.println("Dawn Vision: group timeline, four screens single audio owner, render geometry passed");
 require(TvVolume.combined(.8f,0f,1f)==0f,"TV mute");
 require(TvVolume.combined(.8f,1f,0f)==0f,"master mute");
 require(Math.abs(TvVolume.combined(.8f,.5f,.5f)-.2f)<.0001f,"volume multiplication");
 java.nio.file.Path cfg=java.nio.file.Files.createTempDirectory("dawn-tv-volume");try{var p=cfg.resolve("volume.txt");TvVolume.write(p,.37f);require(Math.abs(TvVolume.read(p)-.37f)<.0001f,"volume persisted");java.nio.file.Files.delete(p);}finally{java.nio.file.Files.delete(cfg);}
 System.out.println("Dawn Vision: TV volume, master mute and saved preference passed");
 Set<CornerGeometry.Cell> compact=new HashSet<>(),legacy=new HashSet<>();
 for(int i=0;i<18;i++){if(CornerGeometry.used(i,true))require(compact.add(CornerGeometry.cell(i,true)),"compact unique position");legacy.add(CornerGeometry.cell(i,false));}
 require(compact.size()==15&&legacy.size()==18,"compact and legacy size");
 for(int v=-1;v<=1;v++)for(int u=0;u<3;u++){require(compact.contains(new CornerGeometry.Cell(u,v,0)),"first full face");require(compact.contains(new CornerGeometry.Cell(0,v,u)),"second full face");}
 java.nio.file.Path libDir=java.nio.file.Files.createTempDirectory("dawn-media-library");
 try{var clip=libDir.resolve("clip.mp4");java.nio.file.Files.writeString(clip,"test");
 var lib=new Model.Library();var tv=new Model.Surface();tv.kind="tv";tv.media="clip.mp4";tv.playing=true;lib.surfaces.add(tv);
 boolean denied=false;try{MediaLibrary.remove(libDir,"clip.mp4",lib);}catch(java.io.IOException expected){denied=true;}require(denied&&java.nio.file.Files.exists(clip),"active video protected");
 tv.playing=false;denied=false;try{MediaLibrary.remove(libDir,"../clip.mp4",lib);}catch(java.io.IOException expected){denied=true;}require(denied,"path traversal rejected");
 MediaLibrary.remove(libDir,"clip.mp4",lib);require(!java.nio.file.Files.exists(clip),"local media removed");
 }finally{java.nio.file.Files.deleteIfExists(libDir.resolve("clip.mp4"));java.nio.file.Files.delete(libDir);}
 System.out.println("Dawn Vision: compact corner geometry and safe media deletion passed");
 for(int h=180;h<=800;h++){
 for(int[] layout:new int[][]{{140,h-29},{166,h-29},{142,h-74},{116,h-88}}){
 int rows=DevLayout.rows(layout[0],layout[1],12);
 require(rows==0||layout[0]+(rows-1)*DevLayout.ROW+DevLayout.BUTTON<=layout[1],"list never overlaps footer");
 require(DevLayout.clampPage(999,25,rows)<DevLayout.pageCount(25,rows),"page clamped");
 }}
 require(DevLayout.rows(140,242,12)==4,"small GUI fits four rows");
 System.out.println("Dawn Vision: adaptive GUI pagination layout passed");
 var view=new VoxelRay.View(new VoxelRay.V(.5,.5,.5),0,0,0,0,3,14,4);
 require(VoxelRay.sourceEye(view).equals(view.center()),"saved center is eye");
 require(VoxelRay.rayDirection(view,0,0).z()>.99,"center ray faces saved yaw");
 int[] transparent=new int[]{0x4000ff00};
 var aa=new RayModel.Vertex(0,0,0,0,0);var bb=new RayModel.Vertex(1,0,0,1,0);var cc=new RayModel.Vertex(1,1,0,1,1);var dd=new RayModel.Vertex(0,1,0,0,1);
 var glass=new RayModel.Mesh(List.of(new RayModel.Triangle(aa,bb,cc,transparent,1,0xffffff,2,false),new RayModel.Triangle(aa,cc,dd,transparent,1,0xffffff,2,false)));
 require(glass.hit(.5,.5,-1,0,0,1,0,2).color()>>>24==64,"texture alpha preserved");
 int[] testCells=new int[9*9*9];testCells[(4*9+5)*9+4]=VisionData.pack(6,15);testCells[(4*9+6)*9+4]=VisionData.pack(5,15);
 var scene2=new VisionData(-4,-4,-4,9,9,9,6000,false,false,true,testCells,Map.of(5,0xff0000,6,0x00ff00));
 int blended=VoxelRay.castModels(scene2,new VoxelRay.V(.5,.5,.5),new VoxelRay.V(0,0,1),Map.of(6,glass),Map.of());
 require(((blended>>16)&255)>140&&((blended>>8)&255)>40,"glass reveals red block behind it");
 require(glass.hit(1.2,.5,-1,0,0,1,0,2)==null,"model geometry not a whole cube");
 require(VisionData.R>=80,"city viewing distance");
 System.out.println("Dawn Vision: saved-eye projection, baked geometry and transparent glass passed");
 System.out.println("Light schedule sample: morning="+morningOn+" day="+dayOn+" evening="+eveningOn+" night="+nightOn);
 System.out.println("Dawn Vision: snapshot codec, raycast, parallax, texture, schedule and geometry passed");
 }
}