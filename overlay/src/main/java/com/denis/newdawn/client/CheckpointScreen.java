package com.denis.newdawn.client;
import com.denis.newdawn.npc.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
public final class CheckpointScreen extends Screen{
 private final List<CheckpointData.Entry> entries;private String search="",name="",selected="";private int page,mask=15;private boolean confirm;private EditBox query,nameBox;
 public CheckpointScreen(List<CheckpointData.Entry> e){super(Component.literal("Карточка сохранений"));entries=e;}
 private Button button(String t,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(t),b->r.run()).bounds(x,y,w,20).build());}
 private void send(String op,String key){PacketDistributor.sendToServer(new DirectorNetwork.Packet(op,key,DirectorNetwork.JSON.toJson(new DirectorNetwork.SaveRequest(selected,nameBox.getValue(),mask))));}
 private void rebuild(){if(nameBox!=null)name=nameBox.getValue();clearWidgets();init();}
 @Override protected void init(){int w=Math.min(520,width-16),x=(width-w)/2;query=new EditBox(font,x,20,w-70,20,Component.literal("Поиск"));query.setValue(search);addRenderableWidget(query);button("Поиск",x+w-66,20,66,()->{search=query.getValue();page=0;rebuild();});
 var list=entries.stream().filter(v->v.name().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();int rows=Math.max(1,(height-158)/22);page=Math.max(0,Math.min(page,Math.max(0,(list.size()-1)/rows)));for(int i=0;i<rows&&i+page*rows<list.size();i++){var e=list.get(i+page*rows);button(font.plainSubstrByWidth((e.id().equals(selected)?"✓ ":"")+e.name(),w-8),x,43+i*22,w,()->{selected=e.id();confirm=false;rebuild();});}
 int y=height-111;button("<",x,y,30,()->{page--;rebuild();});button(">",x+34,y,30,()->{page++;rebuild();});nameBox=new EditBox(font,x+68,y,w-68,20,Component.literal("Имя"));nameBox.setMaxLength(80);nameBox.setValue(name);nameBox.setHint(Component.literal("Название сохранения"));addRenderableWidget(nameBox);
 int q=w/2;String[] parts={"Флаги и репутация","Отношения и память","Первый вход","Загруженные NPC"};for(int i=0;i<4;i++){final int bit=1<<i;button(((mask&bit)!=0?"✓ ":"○ ")+parts[i],x+(i%2)*q,y+23+(i/2)*22,q,()->{mask^=bit;confirm=false;rebuild();});}
 int h=w/3;button("Создать",x,height-43,h,()->send("checkpoint_create",""));button("Копировать",x+h,height-43,h,()->{if(!selected.isBlank())send("checkpoint_copy","");});button("Удалить (Shift)",x+h*2,height-43,w-h*2,()->{if(hasShiftDown()&&!selected.isBlank())send("checkpoint_delete",selected);});button(confirm?"Подтвердить загрузку":"Загрузить",x,height-21,q,()->{if(selected.isBlank()||mask==0)return;if(confirm)send("checkpoint_load","");else{confirm=true;rebuild();}});button("Закрыть",x+q,height-21,w-q,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,6,0xffffff);}
 @Override public boolean isPauseScreen(){return false;}
}