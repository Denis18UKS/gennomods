package com.denis.newdawn.client;
import com.denis.newdawn.resource.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.nio.file.*;
import java.util.*;
/** Select files by native dialog, path or Minecraft file-drop callback. */
public final class ImportScreen extends Screen{
 private final Screen parent;private String category,source="",status="";private final boolean sound;private EditBox path;
 private static final String[] NPC={"npc/skins","npc/models","npc/animations"};
 private static final String[] NPC_LABEL={"Скины PNG","Модели GEO.JSON","Анимации JSON"};
 public ImportScreen(Screen p,String cat,boolean snd){super(Component.literal("Импорт ресурсов"));parent=p;category=cat;sound=snd;}
 private Button button(String t,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(t),b->r.run()).bounds(x,y,w,20).build());}
 private List<String> categories(){if(!sound)return List.of(NPC);return Arrays.stream(StoryResourceLibrary.SOUND_CATEGORIES).map(s->"sounds/"+s).toList();}
 private void cycle(){source=path.getValue();var c=categories();category=c.get((Math.max(0,c.indexOf(category))+1)%c.size());clearWidgets();init();}
 private String suffix(){return category.startsWith("sounds/")?".ogg":category.endsWith("skins")?".png":category.endsWith("models")?".geo.json":".animation.json";}
 private String clean(String name){return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]","_").replaceAll("\\.\\.+","_");}
 private void importPath(Path p){try{if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)>StoryAssets.MAX_FILE)throw new java.io.IOException("Нужен файл до 4 МиБ");String filename=clean(p.getFileName().toString());if(!filename.endsWith(suffix()))throw new java.io.IOException("Нужен формат "+suffix());String dest=category+"/"+filename;byte[] b=Files.readAllBytes(p);ResourceImport.validate(dest,b);String hash=StoryAssets.sha(b);PacketDistributor.sendToServer(new ResourceImport.Packet(0,dest,0,b.length,hash,new byte[0]));for(int i=0;i<b.length;i+=StoryAssets.CHUNK)PacketDistributor.sendToServer(new ResourceImport.Packet(1,dest,i,b.length,"",Arrays.copyOfRange(b,i,Math.min(b.length,i+StoryAssets.CHUNK))));PacketDistributor.sendToServer(new ResourceImport.Packet(2,dest,b.length,b.length,hash,new byte[0]));status="Передано серверу: "+filename+" (результат в чате)";}catch(Exception e){status=String.valueOf(e.getMessage());}}
 @Override public void onFilesDrop(List<Path> paths){if(paths.size()!=1){status="Перетащи один файл за раз";return;}importPath(paths.get(0));}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2;button("Категория: "+category,x,30,w,this::cycle);path=new EditBox(font,x,82,w,20,Component.literal("Путь к файлу"));path.setMaxLength(1024);path.setValue(source);path.setHint(Component.literal("Полный путь к файлу"));addRenderableWidget(path);button("Выбрать файл…",x,108,w/2,()->{try{String result=org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("NewDawn: "+suffix(),"",null,null,false);if(result!=null){path.setValue(result);importPath(Path.of(result));}}catch(Exception e){status="Диалог недоступен. Вставь путь или перетащи файл.";}});button("Импорт пути",x+w/2,108,w-w/2,()->{try{importPath(Path.of(path.getValue().strip().replaceAll("^\"|\"$","")));}catch(Exception e){status="Неверный путь";}});button("Назад",x,height-25,w,this::onClose);}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){int w=Math.min(480,width-16),x=(width-w)/2;g.fill(x-4,2,x+w+4,height-1,0xe91c1714);g.fill(x-4,2,x+w+4,24,StoryWindowStyle.WOOD_LIGHT);super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,8,StoryWindowStyle.PARCHMENT);g.drawString(font,"Перетащи файл в это окно или выбери его.",x,57,0xe6e6fa);g.drawString(font,"Формат: "+suffix()+" | максимум 4 МиБ",x,69,0xd7bfa1);g.drawString(font,font.plainSubstrByWidth(status,w),x,140,0xe6e6fa);}
 @Override public void onClose(){Minecraft.getInstance().setScreen(parent);}
 @Override public boolean isPauseScreen(){return false;}
}