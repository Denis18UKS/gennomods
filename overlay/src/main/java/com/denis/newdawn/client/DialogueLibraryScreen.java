package com.denis.newdawn.client;
import com.denis.newdawn.npc.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
public final class DialogueLibraryScreen extends Screen{
 private final DirectorNetwork.BindingLibrary data;private String search="";private int page,selected=-1;private EditBox query;
 public DialogueLibraryScreen(DirectorNetwork.BindingLibrary d){super(Component.literal(d.npc().isBlank()?"Привязка диалогов — NPC":"Диалоги: "+d.npc()));data=d;}
 private Button button(String t,int x,int y,int w,Runnable a){return addRenderableWidget(Button.builder(Component.literal(t),b->a.run()).bounds(x,y,w,20).build());}
 private void send(String op,String key,String json){PacketDistributor.sendToServer(new DirectorNetwork.Packet(op,key,json));}
 private void rebuild(){clearWidgets();init();}
 private int rows(){return Math.max(1,(height-100)/22);}
 @Override protected void init(){int w=Math.min(520,width-16),x=(width-w)/2;query=new EditBox(font,x,20,w-70,20,Component.literal("Поиск"));query.setValue(search);addRenderableWidget(query);button("Поиск",x+w-66,20,66,()->{search=query.getValue();page=0;selected=-1;rebuild();});
 var entries=data.npc().isBlank()?data.npcs():data.dialogs().stream().map(d->new DirectorNetwork.Entry(d.id(),d.title()+" ["+d.trigger()+"]")).toList();var list=entries.stream().filter(e->(e.id()+" "+e.name()).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();page=Math.max(0,Math.min(page,Math.max(0,(list.size()-1)/rows())));
 for(int i=0;i<rows()&&i+page*rows()<list.size();i++){int idx=i+page*rows();var e=list.get(idx);button(font.plainSubstrByWidth((idx==selected?"✓ ":"")+e.name()+" ["+e.id()+"]",w-8),x,43+i*22,w,()->{if(data.npc().isBlank())send("library",e.id(),"");else{selected=idx;rebuild();}});}
 int y=height-48;button("<",x,y,30,()->{page--;rebuild();});button(">",x+34,y,30,()->{page++;rebuild();});
 if(!data.npc().isBlank()){button("Редактировать",x+68,y,w-68,()->{if(selected>=0&&selected<list.size()){String id=list.get(selected).id();data.dialogs().stream().filter(d->d.id().equals(id)).findFirst().ifPresent(d->Minecraft.getInstance().setScreen(new DialogueEditScreen(data,d)));}});
 button("+ Диалог",x,height-25,w/3,()->Minecraft.getInstance().setScreen(new DialogueEditScreen(data,null)));button("Удалить (Shift)",x+w/3,height-25,w/3,()->{if(hasShiftDown()&&selected>=0&&selected<list.size())send("delete_dialog",data.npc(),list.get(selected).id());});button("NPC",x+2*(w/3),height-25,w-2*(w/3),()->send("library","",""));}
 else{button("Закрыть",x+68,y,w-68,this::onClose);}
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,6,0xffffff);}
 @Override public boolean isPauseScreen(){return false;}
}