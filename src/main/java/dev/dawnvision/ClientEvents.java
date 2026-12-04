package dev.dawnvision;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.*;
import java.nio.file.*;
import java.util.*;
@EventBusSubscriber(modid="dawnvision",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
public final class ClientEvents {
 static BlockPos a,b;static Direction face;static String selectionDim="";static int tick=0;
 static Path mediaDir(){return Minecraft.getInstance().gameDirectory.toPath().resolve("dawnvision").resolve("media");}
 @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered e){
 Minecraft m=Minecraft.getInstance();if(m.player==null||!m.player.hasPermissions(2)||!m.player.getMainHandItem().is(DawnVision.TOOL.get()))return;
 if(e.getHand()!=InteractionHand.MAIN_HAND)return;
 if(e.isUseItem()&&m.player.isShiftKeyDown()){e.setCanceled(true);e.setSwingHand(false);m.setScreen(new DevScreen());return;}
 if(m.hitResult instanceof BlockHitResult hit&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK&&(e.isAttack()||e.isUseItem())){
 e.setCanceled(true);e.setSwingHand(false);String dim=m.level.dimension().location().toString();if(!dim.equals(selectionDim)){a=null;b=null;selectionDim=dim;}
 if(e.isAttack()){a=hit.getBlockPos();face=hit.getDirection();}else{b=hit.getBlockPos();if(face==null)face=hit.getDirection();}
 m.player.displayClientMessage(Component.literal((e.isAttack()?"Точка 1: ":"Точка 2: ")+hit.getBlockPos().toShortString()),true);
 }else if(e.isUseItem()){e.setCanceled(true);e.setSwingHand(false);m.setScreen(new DevScreen());}
 }
 record Key(String media,long start,double offset,boolean loop,int width,int height){}
 static final Map<Key,Player> players=new HashMap<>();
 static final class Player implements AutoCloseable{
 final MediaDecoder decoder;final ScreenTexture texture;final ResourceLocation id;int[] frame;boolean ready=false;boolean errorShown=false;boolean audioWarningShown=false;long finishedAt=0;
 Player(Key k){decoder=new MediaDecoder(mediaDir().resolve(k.media),k.width,k.height,30,MediaTiming.startOffset(k.offset,k.start,System.currentTimeMillis()),k.loop);texture=new ScreenTexture(k.width,k.height);id=Minecraft.getInstance().getTextureManager().register("dawnvision_video",texture);}
 void update(){byte[] p=decoder.take();if(p!=null){NativeImage im=texture.getPixels();if(im==null)return;int n=0;int[] fresh=new int[decoder.width*decoder.height];for(int y=0;y<decoder.height;y++)for(int x=0;x<decoder.width;x++){int r=p[n++]&255,g=p[n++]&255,b=p[n++]&255;fresh[y*decoder.width+x]=0xff000000|(r<<16)|(g<<8)|b;im.setPixelRGBA(x,y,0xff000000|(b<<16)|(g<<8)|r);}frame=fresh;texture.uploadFrame();ready=true;}if(decoder.finished()&&finishedAt==0)finishedAt=System.nanoTime();if(!audioWarningShown&&!decoder.audioWarning().isEmpty()){audioWarningShown=true;var pl=Minecraft.getInstance().player;if(pl!=null)pl.displayClientMessage(Component.literal(decoder.audioWarning()),false);}if(!errorShown&&!decoder.error().isEmpty()){errorShown=true;var pl=Minecraft.getInstance().player;if(pl!=null)pl.displayClientMessage(Component.literal(decoder.error()),false);}}
 boolean visible(){return ready&&(finishedAt==0||System.nanoTime()-finishedAt<1_000_000_000L);}
 public void close(){decoder.close();Minecraft.getInstance().getTextureManager().release(id);}
 }
 static Key key(Model.Surface s){return new Key(s.media,s.start,s.offset,s.loop,640,360);}
 static double distanceSquared(Model.Surface s,Minecraft m){var r=s.rect;double x=m.player.getX(),y=m.player.getEyeY(),z=m.player.getZ();double dx=x-Math.max(r.x1(),Math.min(r.x2()+1.0,x)),dy=y-Math.max(r.y1(),Math.min(r.y2()+1.0,y)),dz=z-Math.max(r.z1(),Math.min(r.z2()+1.0,z));return dx*dx+dy*dy+dz*dz;}
 static boolean near(Model.Surface s,Minecraft m){return s.playing&&s.kind.equals("tv")&&s.dimension.equals(m.level.dimension().location().toString())&&distanceSquared(s,m)<Math.pow(Math.max(128,s.radius),2);}
 @SubscribeEvent public static void tick(ClientTickEvent.Post event){Minecraft m=Minecraft.getInstance();TvSoundOptions.refresh(m);WindowRenderer.tick(m);if(m.level==null||m.player==null){clear();return;}
 if(tick++%2!=0)return;Map<Key,Float> wanted=new HashMap<>();for(var s:ClientState.library.surfaces)if(near(s,m)&&Files.isRegularFile(mediaDir().resolve(s.media))){double distance=Math.sqrt(distanceSquared(s,m));float v=(float)(s.volume*Math.max(0,1-distance/s.radius));wanted.merge(key(s),v,Math::max);}
 // Remote windows share the same playback timeline and decoder as direct televisions.
 for(var s:WindowRenderer.remoteTelevisions(m))if(Files.isRegularFile(mediaDir().resolve(s.media)))wanted.putIfAbsent(key(s),0f);
 players.entrySet().removeIf(x->{if(wanted.containsKey(x.getKey()))return false;x.getValue().close();return true;});
 for(var x:wanted.entrySet()){if(players.size()>=8&&!players.containsKey(x.getKey()))continue;Player current=players.get(x.getKey());if(current!=null&&current.decoder.finished()&&!current.decoder.error().isEmpty()&&Ffmpeg.resolve(m.gameDirectory.toPath())!=null&&current.decoder.error().startsWith("FFmpeg не найден")){current.close();players.remove(x.getKey());}players.computeIfAbsent(x.getKey(),Player::new);}
 // One audible copy per media file, even for separately started screens.
 Map<String,Float> candidate=new HashMap<>();Map<String,String> media=new HashMap<>();Map<String,Key> keys=new HashMap<>();
 for(var e:players.entrySet()){Key k=e.getKey();String id=k.toString();keys.put(id,k);media.put(id,k.media);candidate.put(id,e.getValue().decoder.finished()?0f:wanted.getOrDefault(k,0f));}
 var gain=BroadcastGroups.audioGains(candidate,media);
 for(var e:gain.entrySet())players.get(keys.get(e.getKey())).decoder.volume(e.getValue());
 for(Player player:players.values())player.update();
 }
 static void releaseMedia(String name){if(MediaLibrary.inUse(ClientState.library,name))return;players.entrySet().removeIf(e->{if(!name.equals(e.getKey().media))return false;e.getValue().close();return true;});}
 static void clear(){players.values().forEach(Player::close);players.clear();}
 @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();WindowRenderer.clear();ClientState.library=new Model.Library();a=null;b=null;}
 @SubscribeEvent public static void render(RenderLevelStageEvent e){
 if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES&&e.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS)return;Minecraft m=Minecraft.getInstance();if(m.level==null||m.player==null)return;
 var camera=e.getCamera().getPosition();PoseStack pose=e.getPoseStack();if(pose==null)return;
 if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS){WindowRenderer.render(m,camera,pose,e.getFrustum());return;}
 var buffers=m.renderBuffers().bufferSource();for(var s:ClientState.library.surfaces){if(!near(s,m))continue;Player p=players.get(key(s));if(p==null)continue;if(!p.visible())continue;Geometry.Rect r=s.rect;double dx=camera.x-r.cx(),dz=camera.z-r.cz();if(dx*r.nx()+dz*r.nz()<=0)continue;
 pose.pushPose();pose.translate(r.videoX()-camera.x,r.cy()-camera.y,r.videoZ()-camera.z);var mat=pose.last();VertexConsumer v=buffers.getBuffer(RenderType.entityCutoutNoCullZOffset(p.id,false));float w=r.width()/2f-.005f,h=r.height()/2f-.005f;float[] fit=Geometry.fitVideo(w,h);w=fit[0];h=fit[1];
 vertex(v,mat,r.ux()*w,h,r.uz()*w,0,0,r);vertex(v,mat,r.ux()*w,-h,r.uz()*w,0,1,r);vertex(v,mat,-r.ux()*w,-h,-r.uz()*w,1,1,r);vertex(v,mat,-r.ux()*w,h,-r.uz()*w,1,0,r);pose.popPose();buffers.endBatch(RenderType.entityCutoutNoCullZOffset(p.id,false));}
 }
 static void vertex(VertexConsumer v,PoseStack.Pose p,float x,float y,float z,float u,float vv,Geometry.Rect r){v.addVertex(p.pose(),x,y,z).setColor(255,255,255,255).setUv(u,vv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p,r.nx(),0,r.nz());}
}