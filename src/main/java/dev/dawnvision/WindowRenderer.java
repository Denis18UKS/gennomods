package dev.dawnvision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import java.util.concurrent.*;
public final class WindowRenderer {
 private static final Map<String,View> views=new HashMap<>();
 private static final Map<Integer,int[]> textures=new HashMap<>();
 private static final Set<Integer> missing=new HashSet<>();
 private static final ExecutorService pool=Executors.newFixedThreadPool(2,r->{Thread t=new Thread(r,"Dawn Vision raycast");t.setDaemon(true);return t;});
 private static int requestTick,renderCursor;
 static final class View {
  final int w,h;final ScreenTexture texture;final ResourceLocation id;
  CompletableFuture<int[]> job;long lastFrame=0;boolean ready=false;
  View(int w,int h){this.w=w;this.h=h;texture=new ScreenTexture(w,h);id=Minecraft.getInstance().getTextureManager().register("dawnvision_window",texture);}
  void close(){if(job!=null)job.cancel(false);Minecraft.getInstance().getTextureManager().release(id);}
  void update(){if(job==null||!job.isDone())return;try{int[] p=job.join();NativeImage im=texture.getPixels();if(im==null)return;for(int y=0;y<h;y++)for(int x=0;x<w;x++){int c=p[y*w+x];im.setPixelRGBA(x,y,0xff000000|((c&255)<<16)|(c&0xff00)|((c>>16)&255));}texture.uploadFrame();ready=true;}catch(Exception ignored){}finally{job=null;}}
 }
 static boolean exists(Model.Surface s,Minecraft m){return m.level!=null&&m.player!=null&&"window".equals(s.kind)&&s.dimension.equals(m.level.dimension().location().toString())&&Geometry.distanceSquared(s.rect,m.player.getX(),m.player.getEyeY(),m.player.getZ())<=48*48&&m.level.getBlockState(new BlockPos(Geometry.closestBlock(m.player.getX(),s.rect.x1(),s.rect.x2()),Geometry.closestBlock(m.player.getEyeY(),s.rect.y1(),s.rect.y2()),Geometry.closestBlock(m.player.getZ(),s.rect.z1(),s.rect.z2()))).is(DawnVision.WINDOW.get());}
 static java.util.List<Model.Surface> near(Minecraft m){return ClientState.library.surfaces.stream().filter(s->exists(s,m)).sorted(Comparator.comparingDouble(s->Geometry.distanceSquared(s.rect,m.player.getX(),m.player.getEyeY(),m.player.getZ()))).limit(3).toList();}
 static List<Model.Surface> remoteTelevisions(Minecraft m){
  if(m.level==null||m.player==null)return List.of();
  var visible=near(m);
  return ClientState.library.surfaces.stream().filter(s->"tv".equals(s.kind)&&s.playing&&s.media!=null&&!s.media.isBlank()&&visible.stream().anyMatch(w->ClientState.library.points.stream().anyMatch(p->p.id.equals(w.point)&&p.dimension.equals(s.dimension)&&Geometry.distanceSquared(s.rect,p.x,p.y,p.z)<100*100))).limit(8).toList();
 }
 static List<WindowVideo> videoFrames(Model.Point point){
  List<WindowVideo> result=new ArrayList<>();
  for(var s:ClientState.library.surfaces){
   if(!"tv".equals(s.kind)||!s.playing||!point.dimension.equals(s.dimension)||Geometry.distanceSquared(s.rect,point.x,point.y,point.z)>100*100)continue;
   var player=ClientEvents.players.get(ClientEvents.key(s));
   if(player!=null&&player.visible()&&player.frame!=null){
    result.add(new WindowVideo(s.rect,player.decoder.width,player.decoder.height,player.frame));
    if(result.size()>=8)break;
   }
  }
  return List.copyOf(result);
 }
 static void tick(Minecraft m){
 if(m.level==null||m.player==null){clear();return;}if(requestTick++%10!=0)return;
 var visible=near(m);Set<String> ids=new HashSet<>(),points=new HashSet<>();
 for(var s:visible){ids.add(s.id);points.add(s.point);}
 if(!visible.isEmpty()){var s=visible.get((requestTick/10)%visible.size());Model.Request r=new Model.Request();r.action="view";r.id=s.id;ClientState.send(r);}
 views.entrySet().removeIf(e->{if(ids.contains(e.getKey()))return false;e.getValue().close();return true;});
 ClientState.snapshots.keySet().retainAll(points);
 }
 static void clear(){views.values().forEach(View::close);views.clear();WindowModels.clear();textures.clear();missing.clear();ClientState.snapshots.clear();}
 static void sampleTextures(VisionData data,Minecraft m){
 int budget=12;
 for(int id:data.colors().keySet()){
  if(budget<=0)break;if(textures.containsKey(id)||missing.contains(id))continue;budget--;
  try{var state=Block.stateById(id);var sprite=m.getBlockRenderer().getBlockModel(state).getParticleIcon();var name=sprite.contents().name();
   var loc=ResourceLocation.fromNamespaceAndPath(name.getNamespace(),"textures/"+name.getPath()+".png");
   var resource=m.getResourceManager().getResource(loc);if(resource.isEmpty()){missing.add(id);continue;}
   try(var stream=resource.get().open();NativeImage image=NativeImage.read(stream)){
    int sw=Math.min(image.getWidth(),sprite.contents().width()),sh=Math.min(image.getHeight(),sprite.contents().height());
    if(sw<1||sh<1){missing.add(id);continue;}int[] out=new int[256];for(int y=0;y<16;y++)for(int x=0;x<16;x++){int c=image.getPixelRGBA(x*sw/16,y*sh/16);out[y*16+x]=(c&0xff00ff00)|((c&255)<<16)|((c>>16)&255);}
    textures.put(id,out);
   }
  }catch(Exception e){missing.add(id);}
 }
 if(textures.size()>2048){textures.clear();missing.clear();}
 }
 static void render(Minecraft m,Vec3 camera,PoseStack pose,net.minecraft.client.renderer.culling.Frustum frustum){
 var visible=new ArrayList<>(near(m));if(!visible.isEmpty())Collections.rotate(visible,-Math.floorMod(renderCursor++,visible.size()));
 for(var s:visible){
  Geometry.Rect r=s.rect;double dx=camera.x-r.cx(),dy=camera.y-r.cy(),dz=camera.z-r.cz();double depth=dx*r.nx()+dz*r.nz();if(depth<=.04)continue;
  if(frustum!=null&&!frustum.isVisible(new AABB(r.x1(),r.y1(),r.z1(),r.x2()+1,r.y2()+1,r.z2()+1)))continue;
  VisionData data=ClientState.snapshots.get(s.point);if(data==null)continue;Model.Point q=null;for(var p:ClientState.library.points)if(p.id.equals(s.point)){q=p;break;}if(q==null)continue;
  double ratio=(double)r.width()/r.height();int w=ratio>=1?256:Math.max(48,(int)(192*ratio));int h=ratio>=1?Math.max(48,(int)(256/ratio)):192;
  View view=views.get(s.id);if(view==null){view=new View(w,h);views.put(s.id,view);}
  view.update();long now=System.nanoTime();if(view.job==null&&now-view.lastFrame>180_000_000L&&views.values().stream().filter(v->v.job!=null&&!v.job.isDone()).count()<2){
   sampleTextures(data,m);WindowModels.sample(data,m);var tex=Map.copyOf(textures);var meshes=Map.copyOf(WindowModels.meshes);
   var projection=new VoxelRay.View(new VoxelRay.V(q.x,q.y,q.z),q.yaw,q.pitch,-dx*r.ux()-dz*r.uz(),dy,depth,r.width(),r.height());
   var videos=videoFrames(q);view.lastFrame=now;view.job=CompletableFuture.supplyAsync(()->VoxelRay.renderModels(data,projection,w,h,meshes,tex,videos),pool);
  }
  if(!view.ready)continue;
  var buffers=m.renderBuffers().bufferSource();var rt=RenderType.entityTranslucentEmissive(view.id,false);var v=buffers.getBuffer(rt);pose.pushPose();pose.translate(r.videoX()-camera.x,r.cy()-camera.y,r.videoZ()-camera.z);
  var mat=pose.last();float ww=r.width()/2f,hh=r.height()/2f;
  ClientEvents.vertex(v,mat,r.ux()*ww,hh,r.uz()*ww,0,0,r);
  ClientEvents.vertex(v,mat,r.ux()*ww,-hh,r.uz()*ww,0,1,r);
  ClientEvents.vertex(v,mat,-r.ux()*ww,-hh,-r.uz()*ww,1,1,r);
  ClientEvents.vertex(v,mat,-r.ux()*ww,hh,-r.uz()*ww,1,0,r);
  pose.popPose();buffers.endBatch(rt);
 }
 }
}