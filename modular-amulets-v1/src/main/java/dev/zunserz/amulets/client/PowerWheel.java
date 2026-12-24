package dev.zunserz.amulets.client;
import java.util.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import dev.zunserz.amulets.*;

public final class PowerWheel extends Screen {
 private static final KeyMapping KEY=new KeyMapping("key.modularamulets.radial",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.modularamulets");
 @EventBusSubscriber(modid=ModularAmulets.ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
 public static class ModEvents {@SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(KEY);}}
 @EventBusSubscriber(modid=ModularAmulets.ID,value=Dist.CLIENT)
 public static class GameEvents {@SubscribeEvent public static void tick(ClientTickEvent.Post e){var mc=Minecraft.getInstance();while(KEY.consumeClick())if(mc.player!=null&&mc.screen==null&&ModularAmulets.primary(mc.player).isPresent())mc.setScreen(new PowerWheel());}}
 private CrystalData data;private final List<String> keys=new ArrayList<>();private int page;private final int PAGE=8;
 private PowerWheel(){super(Component.translatable("gui.modularamulets.title"));}
 @Override protected void init(){
  if(data==null){data=ModularAmulets.primary(minecraft.player).map(s->CrystalStacks.read(s.stack())).orElse(ModularAmulets.BLANK);keys.addAll(data.keys());}
  int cy=height/2-8;int bottom=Math.min(height-26,cy+100);
  addRenderableWidget(Button.builder(Component.translatable("gui.modularamulets.on"),b->all(true)).bounds(width/2-102,bottom,100,20).build());
  addRenderableWidget(Button.builder(Component.translatable("gui.modularamulets.off"),b->all(false)).bounds(width/2+2,bottom,100,20).build());
  addRenderableWidget(Button.builder(Component.literal("<"),b->page=Math.max(0,page-1)).bounds(width/2-22,14,20,20).build());
  addRenderableWidget(Button.builder(Component.literal(">"),b->page=Math.min(Math.max(0,(keys.size()-1)/PAGE),page+1)).bounds(width/2+2,14,20,20).build());
 }
 private void send(String id,boolean on){if(minecraft.getConnection()!=null)minecraft.getConnection().sendCommand("amulet_toggle "+id+" "+on);}
 private void all(boolean on){data=data.all(on);send("all",on);}
 private int count(){return Math.min(PAGE,keys.size()-page*PAGE);}
 private int radius(){return Math.max(34,Math.min(78,Math.min(width/2-38,height/2-46)));}
 private double angle(int i){return -Math.PI/2+2*Math.PI*i/Math.max(1,count());}
 private int x(int i){return width/2+(int)(Math.cos(angle(i))*radius());}
 private int y(int i){return height/2-8+(int)(Math.sin(angle(i))*radius());}
 @Override public boolean mouseClicked(double mx,double my,int button){if(button==0)for(int i=0;i<count();i++)if(Math.hypot(mx-x(i),my-y(i))<=21){String id=keys.get(page*PAGE+i);boolean on=!data.active(id);data=data.toggle(id,on);send(id,on);return true;}return super.mouseClicked(mx,my,button);}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){
  renderBackground(g,mx,my,partial);super.render(g,mx,my,partial);
  int cx=width/2,cy=height/2-8;g.drawCenteredString(font,title,cx,3,0xffffff);
  g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(keys.size()+PAGE-1)/PAGE),cx,35,0xdddddd);
  ModularAmulets.primary(minecraft.player).ifPresent(s->{g.pose().pushPose();g.pose().translate(cx,cy,100);g.pose().scale(2.5f,2.5f,2.5f);g.renderItem(s.stack(),-8,-8);g.pose().popPose();});
  for(int i=0;i<count();i++){
   String id=keys.get(page*PAGE+i);int x=x(i),y=y(i);boolean active=data.active(id);boolean hover=Math.hypot(mx-x,my-y)<=21;
   int color=active?0xff609c72:0xff666675;
   for(int dy=-20;dy<=20;dy++){int dx=(int)Math.sqrt(400-dy*dy);g.fill(x-dx,y+dy,x+dx+1,y+dy+1,hover?0xffd0af70:color);}
   g.drawCenteredString(font,active?"ON":"OFF",x,y-8,0xffffff);
   g.drawCenteredString(font,id.equals(CrystalData.CREEPER)?Integer.toString(data.repel()):Integer.toString(data.effects().getOrDefault(id,1)),x,y+3,0xffffff);
   String label=font.plainSubstrByWidth(SpecialNames.label(id).getString(),80);g.drawCenteredString(font,label,x,y+22,0xffffff);
   if(hover)g.renderTooltip(font,SpecialNames.label(id),mx,my);
  }
 }
 @Override public boolean isPauseScreen(){return false;}
}
