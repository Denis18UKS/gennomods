package dev.zunserz.amulets.client;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import dev.zunserz.amulets.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.minecraft.commands.Commands;

@EventBusSubscriber(modid=ModularAmulets.ID,value=Dist.CLIENT)
public final class AmuletEditor extends Screen {
 private EditBox color,frame,effect,level,repel,name,template;
 private String status="";
 private ItemStack preview;
 private AmuletEditor(){super(Component.literal("Amulet Creator"));}
 @SubscribeEvent public static void register(RegisterClientCommandsEvent event){
  event.getDispatcher().register(Commands.literal("amulets_editor").executes(c->{Minecraft mc=Minecraft.getInstance();mc.execute(()->mc.setScreen(new AmuletEditor()));return 1;}));
 }
 private EditBox field(int x,int y,int w,String value,int max){
  EditBox e=new EditBox(font,x,y,w,20,Component.empty());e.setMaxLength(max);e.setValue(value);addRenderableWidget(e);return e;
 }
 private void button(String label,int x,int y,int w,Runnable fn){addRenderableWidget(Button.builder(Component.literal(label),b->fn.run()).bounds(x,y,w,20).build());}
 @Override protected void init(){
  int x=width/2-145,y=Math.max(26,height/2-110);
  ItemStack held=minecraft.player==null?ItemStack.EMPTY:minecraft.player.getMainHandItem();
  CrystalData d=held.getItem() instanceof AmuletItem?CrystalStacks.read(held):ModularAmulets.AMETHYST.get().preset();
  color=field(x,y,100,String.format("%06X",d.color()),7);frame=field(x+105,y,100,String.format("%06X",d.frame()),7);
  button("Color",x+210,y,80,()->send("color "+hex(color)));
  button("Frame",x+210,y+25,80,()->send("frame "+hex(frame)));
  effect=field(x,y+47,180,"minecraft:night_vision",100);level=field(x+185,y+47,40,"1",3);
  button("Effect",x+230,y+47,60,()->send("effect "+effect.getValue()+" "+level.getValue()));
  repel=field(x,y+86,45,Integer.toString(d.repel()),2);button("Repel",x+50,y+86,85,()->send("repel "+repel.getValue()));
  name=field(x,y+124,145,"My amulet",64);button("Name",x+150,y+124,65,()->send("name "+name.getValue()));
  template=field(x,y+163,125,"my_amulet",64);button("Save",x+130,y+163,75,()->send("template save "+template.getValue()));button("Load",x+210,y+163,80,()->send("template load "+template.getValue()));
  button("Create",x,y+190,100,()->send("create "+hex(color)));
  button("Close",x+110,y+190,100,this::onClose);
  preview=CrystalStacks.write(new ItemStack(ModularAmulets.AMULET.get()),d);
 }
 private String hex(EditBox e){String s=e.getValue().replace("#","");if(!s.matches("[0-9a-fA-F]{6}"))return "invalid";return s;}
 private void send(String command){
  if(minecraft.player==null||minecraft.getConnection()==null)return;
  // GUI sends ordinary server commands; the server enforces OP level 2.
  minecraft.getConnection().sendCommand("amulets "+command);status="Sent: /amulets "+command;
 }
 @Override public void render(GuiGraphics g,int mx,int my,float partial){
  renderBackground(g,mx,my,partial);super.render(g,mx,my,partial);
  int x=width/2-145,y=Math.max(26,height/2-110);
  g.drawCenteredString(font,title,width/2,9,0xffeee0c8);
  g.drawString(font,"Gem HEX / frame HEX",x,y-11,0xffeeeeee);
  g.drawString(font,"Registry effect ID / level (0 removes)",x,y+35,0xffeeeeee);
  g.drawString(font,"Creeper repel radius",x,y+75,0xffeeeeee);
  g.drawString(font,"Custom name",x,y+113,0xffeeeeee);
  g.drawString(font,"JSON template",x,y+152,0xffeeeeee);
  try{
   CrystalData d=CrystalStacks.read(preview).pigment(Integer.parseInt(hex(color),16)).withFrame(Integer.parseInt(hex(frame),16));
   CrystalStacks.write(preview,d);
   g.pose().pushPose();g.pose().translate(x+243,y+104,100);g.pose().scale(3,3,3);g.renderItem(preview,-8,-8);g.pose().popPose();
  }catch(RuntimeException ignored){}
  g.drawString(font,"OP only · Hold item to edit",x,y+215,0xffeeeeee);
  if(!status.isEmpty())g.drawString(font,font.plainSubstrByWidth(status,290),x,y+226,0xffb5c5b5);
 }
 @Override public boolean isPauseScreen(){return false;}
}
