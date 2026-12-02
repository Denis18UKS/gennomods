package com.denis.newdawn.client;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
public final class NpcLibraryScreen extends Screen{
 private final List<NpcNetwork.Entry> entries;private String search="",id="";private int selected=-1,page;private EditBox query,idBox;
 private NpcLibraryScreen(NpcNetwork.Library l){super(Component.literal("Новый рассвет — персонажи"));entries=l.entries();}
 public static void open(NpcNetwork.Data d){Minecraft.getInstance().setScreen(new NpcLibraryScreen(NpcNetwork.decodeLibrary(d.json())));}
 private Button button(String text,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(text),b->r.run()).bounds(x,y,w,20).build());}
 private void send(String op,int target,String value){PacketDistributor.sendToServer(new NpcNetwork.Data(op,target,value));}
 private void rebuild(){if(idBox!=null)id=idBox.getValue();clearWidgets();init();}
 private int rows(){return Math.max(1,(height-112)/22);}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2;
 query=new EditBox(font,x,20,w-70,20,Component.literal("Поиск"));query.setValue(search);addRenderableWidget(query);button("Поиск",x+w-66,20,66,()->{search=query.getValue();page=0;rebuild();});
 var list=entries.stream().filter(e->(e.id()+" "+e.name()).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();page=Math.max(0,Math.min(page,Math.max(0,(list.size()-1)/rows())));
 for(int i=0;i<rows()&&i+page*rows()<list.size();i++){var e=list.get(i+page*rows());button(font.plainSubstrByWidth((e.entity()==selected?"✓ ":"")+e.name()+" ["+e.id()+"]",w-8),x,43+i*22,w,()->{selected=e.entity();rebuild();});}
 int y=height-67;button("<",x,y,30,()->{page--;rebuild();});button(">",x+34,y,30,()->{page++;rebuild();});button("Редактировать",x+68,y,w-68,()->{if(selected>=0)send("edit",selected,"");});
 idBox=new EditBox(font,x,height-44,w,20,Component.literal("ID нового NPC"));idBox.setMaxLength(48);idBox.setValue(id);idBox.setHint(Component.literal("ID нового персонажа"));addRenderableWidget(idBox);
 button("Создать",x,height-21,w/3,()->send("create",0,idBox.getValue()));button("Копировать",x+w/3,height-21,w/3,()->{if(selected>=0)send("copy",selected,idBox.getValue());});button("Закрыть",x+w/3*2,height-21,w-w/3*2,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,6,0xffffff);}
 @Override public boolean isPauseScreen(){return false;}
}