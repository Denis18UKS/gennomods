package com.denis.newdawn.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Consumer;
public final class AnimationPicker extends Screen{
 private final Screen parent;private final Consumer<String> callback;private String search="";private int page;private EditBox query;
 public AnimationPicker(Screen p,Consumer<String> c){super(Component.literal("Библиотека анимаций"));parent=p;callback=c;}
 private Button button(String t,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(t),b->r.run()).bounds(x,y,w,20).build());}
 private void rebuild(){clearWidgets();init();}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2,rows=Math.max(1,(height-88)/22);query=new EditBox(font,x,20,w-70,20,Component.literal("Поиск"));query.setValue(search);addRenderableWidget(query);button("Поиск",x+w-66,20,66,()->{search=query.getValue();page=0;rebuild();});
 var all=new TreeSet<String>(NpcAssetPack.animations(""));try{for(String file:NpcAssetPack.files("animations",".animation.json",""))all.addAll(NpcAssetPack.animations(file));}catch(Exception ignored){}
 var list=all.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();page=Math.max(0,Math.min(page,Math.max(0,(list.size()-1)/rows)));for(int i=0;i<rows&&i+page*rows<list.size();i++){String a=list.get(i+page*rows);button(font.plainSubstrByWidth(a,w-8),x,43+i*22,w,()->{callback.accept(a);onClose();});}
 button("<",x,height-25,30,()->{page--;rebuild();});button(">",x+34,height-25,30,()->{page++;rebuild();});button("Назад",x+68,height-25,w-68,this::onClose);}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,6,0xffffff);}
 @Override public void onClose(){Minecraft.getInstance().setScreen(parent);}
 @Override public boolean isPauseScreen(){return false;}
}