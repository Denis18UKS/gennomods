package com.denis.newdawn.client;
import com.denis.newdawn.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
public final class RouteEditor extends Screen{
 private final int entity;private final List<RoutePoint> points;private final int px,py,pz;private boolean loop,running;private int selected=-1,page;private EditBox xBox,yBox,zBox,wait,speed,animation,ticks;private String error="";
 public static void open(NpcNetwork.Data d){Minecraft.getInstance().setScreen(new RouteEditor(d.entity(),NpcNetwork.decodeRoute(d.json())));}
 private RouteEditor(int id,NpcNetwork.RouteForm f){super(Component.literal("Маршрут NPC"));entity=id;points=new ArrayList<>(f.points());loop=f.loop();running=f.running();px=f.x();py=f.y();pz=f.z();if(!points.isEmpty())selected=0;}
 private Button button(String t,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(t),b->r.run()).bounds(x,y,w,20).build());}
 private EditBox field(String v,int x,int y,int w,int max){var e=new EditBox(font,x,y,w,20,Component.empty());e.setMaxLength(max);e.setValue(v);return addRenderableWidget(e);}
 private void send(String op,String json){PacketDistributor.sendToServer(new NpcNetwork.Data(op,entity,json));}
 private boolean capture(){if(selected<0||xBox==null)return true;try{var p=new RoutePoint(Integer.parseInt(xBox.getValue()),Integer.parseInt(yBox.getValue()),Integer.parseInt(zBox.getValue()),Integer.parseInt(wait.getValue()),Double.parseDouble(speed.getValue().replace(',','.')),animation.getValue(),Integer.parseInt(ticks.getValue()));p.validate();points.set(selected,p);error="";return true;}catch(Exception ex){error="Проверь координаты, скорость, паузу и анимацию";return false;}}
 private void rebuild(){clearWidgets();xBox=null;init();}
 private void move(int delta){if(selected<0||selected+delta<0||selected+delta>=points.size()||!capture())return;Collections.swap(points,selected,selected+delta);selected+=delta;rebuild();}
 private void save(boolean run){if(!capture())return;running=run;send("save_route",NpcNetwork.encodeRoute(new NpcNetwork.RouteForm(List.copyOf(points),loop,running,px,py,pz)));}
 @Override protected void init(){int w=Math.min(560,width-12),x=(width-w)/2,left=Math.max(100,w*2/5),right=x+left+8,rw=w-left-8,rows=Math.max(1,(height-102)/22);
 page=Math.max(0,Math.min(page,Math.max(0,(points.size()-1)/rows)));for(int i=0;i<rows&&i+page*rows<points.size();i++){int j=i+page*rows;var p=points.get(j);button(font.plainSubstrByWidth((selected==j?"✓ ":"")+(j+1)+". "+p.x()+" "+p.y()+" "+p.z(),left-8),x,31+i*22,left,()->{if(capture()){selected=j;rebuild();}});}
 int y=height-67,h=left/4;button("<",x,y,h,()->{if(capture()){page--;rebuild();}});button(">",x+h,y,h,()->{if(capture()){page++;rebuild();}});button("↑",x+h*2,y,h,()->move(-1));button("↓",x+h*3,y,left-h*3,()->move(1));
 button("+ Здесь",x,height-43,left/2,()->{if(capture()&&points.size()<128){var p=Minecraft.getInstance().player;var b=p==null?new net.minecraft.core.BlockPos(px,py,pz):p.blockPosition();points.add(RoutePoint.at(b));selected=points.size()-1;page=selected/rows;rebuild();}});button("Удалить",x+left/2,height-43,left-left/2,()->{if(selected>=0){points.remove(selected);selected=points.isEmpty()?-1:Math.min(selected,points.size()-1);rebuild();}});
 if(selected>=0){var p=points.get(selected);int c=rw/3;xBox=field(""+p.x(),right,43,c-2,10);yBox=field(""+p.y(),right+c,43,c-2,6);zBox=field(""+p.z(),right+c*2,43,rw-c*2,10);wait=field(""+p.waitTicks(),right,75,rw/2-2,6);speed=field(""+p.speed(),right+rw/2,75,rw-rw/2,5);animation=field(p.animation(),right,107,rw*2/3-2,128);ticks=field(""+p.animationTicks(),right+rw*2/3,107,rw-rw*2/3,6);if(height>=250)button("Выбрать анимацию",right,130,rw,()->{if(capture())Minecraft.getInstance().setScreen(new AnimationPicker(this,value->{var old=points.get(selected);points.set(selected,new RoutePoint(old.x(),old.y(),old.z(),old.waitTicks(),old.speed(),value,Math.max(1,old.animationTicks())));}));});}
 int b=rw/2;button(loop?"Цикл: да":"Цикл: нет",right,height-89,rw,()->{if(capture()){loop=!loop;rebuild();}});button("Запись в мире",right,height-67,b,()->{send("route_record","");onClose();});button("Показать",right+b,height-67,rw-b,()->{send("preview_route","");onClose();});button("Старт",right,height-43,b,()->save(true));button("Стоп",right+b,height-43,rw-b,()->save(false));
 button("Сохранить",x,height-21,w/2,()->save(running));button("К NPC",x+w/2,height-21,w-w/2,()->send("edit",""));
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){int w=Math.min(560,width-12),x=(width-w)/2,left=Math.max(100,w*2/5),right=x+left+8,rw=w-left-8;g.fill(x-3,3,x+w+3,height-1,0xe91c1714);g.fill(x-3,3,x+w+3,24,StoryWindowStyle.WOOD_LIGHT);super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,9,StoryWindowStyle.PARCHMENT);if(selected>=0){g.drawString(font,"X / Y / Z",right,32,0xd7bfa1);g.drawString(font,"Пауза (тики)",right,64,0xd7bfa1);g.drawString(font,"Скорость",right+rw/2,64,0xd7bfa1);g.drawString(font,"Анимация / тики",right,96,0xd7bfa1);}if(!error.isBlank())g.drawCenteredString(font,font.plainSubstrByWidth(error,w),width/2,height-99,0xff9999);}
 @Override public void resize(Minecraft mc,int w,int h){capture();super.resize(mc,w,h);}
 @Override public boolean isPauseScreen(){return false;}
}