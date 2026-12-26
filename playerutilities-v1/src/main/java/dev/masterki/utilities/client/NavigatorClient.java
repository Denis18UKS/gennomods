package dev.masterki.utilities.client;
import java.awt.image.BufferedImage;
import java.util.*;
import com.mojang.blaze3d.platform.*;
import net.minecraft.client.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import dev.masterki.utilities.*;
import static dev.masterki.utilities.NavigatorNetwork.*;
public final class NavigatorClient{
 private static final KeyMapping KEY=new KeyMapping("key.playerutilities.navigator",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_H,"key.categories.playerutilities");
 static State state;static boolean lastWarp;static String lastDimension="";
 private static Action pending;private static NavigatorScreen returnScreen;private static boolean previousHud;private static int frames;
 private record Cached(long revision,ResourceLocation texture){}
 private static final LinkedHashMap<UUID,Cached> textures=new LinkedHashMap<>(32,.75f,true);
 private static final Map<UUID,Long> requested=new HashMap<>();private static long lastRequest;
 @EventBusSubscriber(modid="playerutilities",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
 public static class ModEvents{@SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(KEY);}}
 @EventBusSubscriber(modid="playerutilities",value=Dist.CLIENT)
 public static class GameEvents{
  @SubscribeEvent public static void tick(ClientTickEvent.Post e){
   Minecraft mc=Minecraft.getInstance();while(KEY.consumeClick())if(mc.player!=null&&mc.screen==null&&pending==null)send(new Action("open",lastWarp,Navigator.NONE,"","","",new byte[0]));
   if(pending!=null&&(mc.player==null||mc.level==null)){mc.options.hideGui=previousHud;pending=null;returnScreen=null;}
  }
  @SubscribeEvent public static void hand(RenderHandEvent e){if(pending!=null)e.setCanceled(true);}
  @SubscribeEvent public static void post(RenderFrameEvent.Post e){if(pending!=null&&++frames>=2)capture();}
  @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();}
 }
 static void send(Action a){PacketDistributor.sendToServer(a);}
 static void action(String op,boolean warp,UUID id){send(new Action(op,warp,id,"","","",new byte[0]));}
 public static void receive(State s){
  state=s;Minecraft mc=Minecraft.getInstance();
  Set<UUID> allowed=new HashSet<>();s.points().forEach(p->allowed.add(p.id()));
  for(var it=textures.entrySet().iterator();it.hasNext();){var entry=it.next();if(!allowed.contains(entry.getKey())){mc.getTextureManager().release(entry.getValue().texture);it.remove();}}
  requested.keySet().retainAll(allowed);
  if(s.open()){lastWarp=s.warp();mc.setScreen(new NavigatorScreen(s.warp()));}
  else if(mc.screen instanceof NavigatorScreen screen){screen.refresh(s);if(s.message().equals("teleported"))mc.setScreen(null);}
 }
 static ResourceLocation texture(Point p){
  if(p.revision()==0)return null;Cached c=textures.get(p.id());if(c!=null&&c.revision==p.revision())return c.texture();
  long now=System.currentTimeMillis();if(now-lastRequest>145&&now-requested.getOrDefault(p.id(),0L)>3000){lastRequest=now;requested.put(p.id(),now);action("photo_get",p.warp(),p.id());}return null;
 }
 public static void receivePhoto(Photo p){
  if(state==null||state.points().stream().noneMatch(q->q.id().equals(p.id())&&q.revision()==p.revision()))return;
  Minecraft mc=Minecraft.getInstance();
  try{
   BufferedImage image=PhotoCodec.decode(p.bytes());NativeImage ni=new NativeImage(PhotoCodec.WIDTH,PhotoCodec.HEIGHT,false);
   for(int y=0;y<PhotoCodec.HEIGHT;y++)for(int x=0;x<PhotoCodec.WIDTH;x++){int rgb=image.getRGB(x,y);ni.setPixelRGBA(x,y,0xff000000|((rgb&255)<<16)|(rgb&0xff00)|((rgb>>>16)&255));}
   Cached old=textures.remove(p.id());if(old!=null)mc.getTextureManager().release(old.texture);
   ResourceLocation id=ResourceLocation.fromNamespaceAndPath("playerutilities","photos/"+p.id().toString());mc.getTextureManager().register(id,new DynamicTexture(ni));textures.put(p.id(),new Cached(p.revision(),id));
   while(textures.size()>48){var it=textures.entrySet().iterator();var first=it.next();mc.getTextureManager().release(first.getValue().texture);it.remove();}
  }catch(Exception ignored){}
 }
 static void photograph(NavigatorScreen screen,Action action){
  if(pending!=null)return;Minecraft mc=Minecraft.getInstance();if(mc.player==null)return;
  pending=action;returnScreen=screen;previousHud=mc.options.hideGui;frames=0;mc.setScreen(null);mc.options.hideGui=true;
 }
 private static void capture(){
  Minecraft mc=Minecraft.getInstance();Action a=pending;NavigatorScreen screen=returnScreen;pending=null;returnScreen=null;
  byte[] data=new byte[0];try(NativeImage n=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
   int sw=n.getWidth(),sh=n.getHeight();double ratio=16.0/9;int cropW=Math.min(sw,(int)(sh*ratio)),cropH=Math.min(sh,(int)(sw/ratio));int sx=(sw-cropW)/2,sy=(sh-cropH)/2;
   BufferedImage img=new BufferedImage(PhotoCodec.WIDTH,PhotoCodec.HEIGHT,BufferedImage.TYPE_INT_RGB);
   for(int y=0;y<PhotoCodec.HEIGHT;y++)for(int x=0;x<PhotoCodec.WIDTH;x++){int c=n.getPixelRGBA(sx+x*cropW/PhotoCodec.WIDTH,sy+y*cropH/PhotoCodec.HEIGHT);img.setRGB(x,y,((c&255)<<16)|(c&0xff00)|((c>>>16)&255));}
   data=PhotoCodec.encode(img);
  }catch(Exception ignored){}finally{mc.options.hideGui=previousHud;}
  if(mc.player==null)return;mc.setScreen(screen);
  if(data.length==0){screen.notice("photo_error");return;}
  send(new Action(a.op(),a.warp(),a.id(),a.name(),a.description(),a.icon(),data));
 }
 private static void clear(){
  Minecraft mc=Minecraft.getInstance();if(pending!=null)mc.options.hideGui=previousHud;pending=null;returnScreen=null;
  textures.values().forEach(c->mc.getTextureManager().release(c.texture));textures.clear();requested.clear();state=null;lastDimension="";lastWarp=false;
 }
}
