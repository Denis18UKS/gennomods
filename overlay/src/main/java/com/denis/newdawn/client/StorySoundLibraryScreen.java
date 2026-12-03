package com.denis.newdawn.client;
import com.denis.newdawn.resource.StoryAssets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class StorySoundLibraryScreen extends Screen{
 private String selected="",search="";private int page,volume=100;private boolean loop;private EditBox query,vol;private List<String> files=List.of();
 public StorySoundLibraryScreen(){super(Component.literal("Библиотека звуков NewDawn"));}
 private Button button(String text,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(text),b->r.run()).bounds(x,y,w,20).build());}
 private void rebuild(){clearWidgets();init();}
 private int rows(){return Math.max(1,(height-125)/21);}
 private void readVol(){try{volume=Math.max(0,Math.min(100,Integer.parseInt(vol.getValue())));}catch(Exception e){}}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2;var keys=new TreeSet<String>(StoryAssets.snapshot().keySet());keys.addAll(ClientStoryAssets.remote().keySet());files=keys.stream().filter(s->s.startsWith("sounds/")&&s.contains(search.toLowerCase(Locale.ROOT))).toList();
 query=new EditBox(font,x,20,w-70,20,Component.literal("Поиск"));query.setValue(search);addRenderableWidget(query);button("Поиск",x+w-66,20,66,()->{search=query.getValue();page=0;rebuild();});
 page=Math.max(0,Math.min(page,Math.max(0,(files.size()-1)/rows())));for(int i=0;i<rows()&&i+page*rows()<files.size();i++){String s=files.get(i+page*rows());button(font.plainSubstrByWidth((s.equals(selected)?"✓ ":"")+s.substring(7),w-10),x,43+i*21,w,()->{readVol();selected=s;rebuild();});}
 int y=height-80;button("<",x,y,30,()->{readVol();page--;rebuild();});button(">",x+34,y,30,()->{readVol();page++;rebuild();});vol=new EditBox(font,x+70,y,52,20,Component.literal("Громкость"));vol.setValue(""+volume);vol.setMaxLength(3);addRenderableWidget(vol);button("Повтор: "+(loop?"да":"нет"),x+126,y,w-126,()->{readVol();loop=!loop;rebuild();});
 button("Слушать",x,height-57,w/3,()->{readVol();if(!selected.isBlank())ClientStoryAssets.play(selected,volume/100f,loop);});button("Стоп",x+w/3,height-57,w/3,()->{if(!selected.isBlank())ClientStoryAssets.stop(selected);});button("Копировать",x+w/3*2,height-57,w-w/3*2,()->{readVol();if(!selected.isBlank())Minecraft.getInstance().keyboardHandler.setClipboard("/newdawn sound play @s \""+selected+"\" "+volume+" "+loop);});
 button("Импорт…",x,height-32,w/3,()->Minecraft.getInstance().setScreen(new ImportScreen(this,"sounds/replics",true)));button("Обновить",x+w/3,height-32,w/3,()->{readVol();try{NpcAssetPack.refresh();Minecraft.getInstance().reloadResourcePacks();}catch(Exception ignored){}rebuild();});button("Закрыть",x+w/3*2,height-32,w-w/3*2,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,5,0xffffff);g.drawCenteredString(font,"Громкость 0–100; выбери .ogg",width/2,height-9,0xdddddd);}
 @Override public boolean isPauseScreen(){return false;}
}