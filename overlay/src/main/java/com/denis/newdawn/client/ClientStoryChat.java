package com.denis.newdawn.client;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.chat.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import java.util.*;
@EventBusSubscriber(modid=NewDawn.MOD_ID,value=Dist.CLIENT)
public final class ClientStoryChat{
 private static final MessageQueue<StoryChatNetwork.Message> queue=new MessageQueue<>();
 private static StoryChatNetwork.Message current;private static int age;
 private static boolean enabled,dev;private static int duration=100,fade=8;
 public static boolean hideVanilla(boolean focused){return enabled&&!(dev&&focused);}
 public static void mode(StoryChatNetwork.Mode p){enabled=true;dev=p.dev();duration=Math.max(20,Math.min(7200,p.duration()));fade=Math.max(0,Math.min(40,p.fade()));}
 public static void receive(StoryChatNetwork.Message p){enabled=true;queue.offer(p.id(),p,true);}
 @SubscribeEvent(priority=EventPriority.LOWEST) public static void chat(ClientChatReceivedEvent.Player e){
  if(!enabled||e.isCanceled()||!e.getBoundChatType().chatType().is(ChatType.CHAT))return;
  // Only normal public player chat. Vanilla delivery, filtering and chat-type routing stay intact.
  Component displayed=e.getMessage();String text=displayed.getString();
  if(displayed.getContents() instanceof TranslatableContents t&&t.getKey().equals("chat.type.text")&&t.getArgs().length>=2){Object arg=t.getArgs()[1];text=arg instanceof Component c?c.getString():String.valueOf(arg);}
  else{String name=e.getBoundChatType().name().getString(),prefix="<"+name+"> ";if(text.startsWith(prefix))text=text.substring(prefix.length());}
  if(!text.isBlank())queue.offer(UUID.randomUUID(),new StoryChatNetwork.Message(UUID.randomUUID(),StorySpeaker.player(e.getSender()),text.substring(0,Math.min(4096,text.length())),false,0xB57EDC,duration,fade),false);
  e.setCanceled(true);
 }
 private static boolean blocked(){var m=Minecraft.getInstance();return m.player==null||m.level==null||m.getOverlay()!=null||m.isPaused()||ClientStoryAssets.busy()||(m.screen!=null&&!(m.screen instanceof ChatScreen));}
 @SubscribeEvent public static void tick(ClientTickEvent.Post e){if(!enabled||blocked())return;if(current!=null&&++age>=Math.max(1,current.duration())){current=null;age=0;}if(current==null){current=queue.poll();age=0;}}
 @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){enabled=false;dev=false;current=null;age=0;queue.clear();StoryHead.clear();ClientSkinOverrides.clear();}
 public static void render(GuiGraphics g,DeltaTracker delta){if(current==null||blocked())return;var mc=Minecraft.getInstance();var font=mc.font;int w=Math.min(480,g.guiWidth()-24);if(w<70)return;
 int d=Math.max(1,current.duration()),f=Math.min(Math.max(0,current.fade()),d/2);double alpha=f==0?1:Math.min(1,Math.min((age+1.0)/f,(d-age)/(double)f));int a=(int)Math.round(alpha*255);if(a<8)return;
 int px=StoryHead.prefixWidth(font);var text=Component.literal(current.text()).withStyle(s->s.withItalic(current.thought()));var lines=font.split(text,Math.max(20,w-24-px));
 int maxLines=Math.max(1,Math.min(8,(g.guiHeight()-100)/11));int pages=Math.max(1,(lines.size()+maxLines-1)/maxLines);int page=Math.min(pages-1,age*pages/d);int start=page*maxLines,end=Math.min(lines.size(),start+maxLines);int h=Math.max(24,(end-start)*11+12),x=(g.guiWidth()-w)/2,y=Math.max(6,g.guiHeight()-65-h);
 StoryWindowStyle.drawChatPlate(g,x,y,w,h,a);StoryHead.prefix(g,font,current.speaker(),x+10,y+5,current.color(),a);
 int ty=y+9;for(int i=start;i<end;i++){g.drawString(font,lines.get(i),x+10+px,ty,(a<<24)|0xffffff,false);ty+=11;}
 }
}