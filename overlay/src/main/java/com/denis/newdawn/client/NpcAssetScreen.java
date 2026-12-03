package com.denis.newdawn.client;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
public final class NpcAssetScreen extends Screen{
 private final int entity;private String model,skin,file,anim,search="";private int tab,page;private List<String> entries=List.of();private EditBox query;private String status="";
 public static void open(NpcNetwork.Data d){Minecraft.getInstance().setScreen(new NpcAssetScreen(d.entity(),NpcNetwork.decodeAssets(d.json())));}
 private NpcAssetScreen(int id,NpcNetwork.Assets a){super(Component.literal("Библиотека NPC"));entity=id;model=a.model();skin=a.skin();file=a.animationFile();anim=a.animationName();}
 private Button button(String text,int x,int y,int w,Runnable action){return addRenderableWidget(Button.builder(Component.literal(text),b->action.run()).bounds(x,y,w,20).build());}
 private void rebuild(){clearWidgets();init();}
 private int rows(){return Math.max(1,(height-112)/22);}
 private List<String> list(){try{return switch(tab){case 0->NpcAssetPack.files("skins",".png",search);case 1->NpcAssetPack.files("models",".geo.json",search);case 2->NpcAssetPack.files("animations",".animation.json",search);default->NpcAssetPack.animations(file).stream().filter(s->s.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();};}catch(Exception e){status=e.getMessage();return List.of();}}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2,step=w/4;
 String[] tabs={"Скины","Модели","Файлы анимаций","Анимации"};
 for(int i=0;i<4;i++){final int t=i;button(tabs[i],x+i*step,20,i==3?w-step*3:step,()->{tab=t;page=0;search="";rebuild();});}
 query=new EditBox(font,x,44,w-74,20,Component.literal("Поиск"));query.setValue(search);query.setMaxLength(100);addRenderableWidget(query);button("Поиск",x+w-70,44,70,()->{search=query.getValue();page=0;rebuild();});
 entries=list();int total=entries.size()+1;int max=(total-1)/rows();page=Math.max(0,Math.min(page,max));
 for(int i=0;i<rows()&&i+page*rows()<total;i++){int index=i+page*rows();String s=index==0?"":entries.get(index-1);String selected=switch(tab){case 0->skin;case 1->model;case 2->file;default->anim;};String label=(s.equals(selected)?"✓ ":"")+(s.isEmpty()?"По умолчанию":s);button(font.plainSubstrByWidth(label,w-12),x,68+i*22,w,()->{switch(tab){case 0->skin=s;case 1->model=s;case 2->{file=s;anim="";}case 3->anim=s;}rebuild();});}
 int y=height-42;button("<",x,y,30,()->{page--;rebuild();});button(">",x+34,y,30,()->{page++;rebuild();});button("Импорт…",x+68,y,(w-68)/2,()->Minecraft.getInstance().setScreen(new ImportScreen(this,tab==0?"npc/skins":tab==1?"npc/models":"npc/animations",false)));button("Обновить",x+68+(w-68)/2,y,w-68-(w-68)/2,()->{try{NpcAssetPack.refresh();Minecraft.getInstance().reloadResourcePacks();status="Перезагрузка ресурсов";}catch(Exception e){status=e.getMessage();}rebuild();});
 button("Сохранить",x,height-21,w/3,()->{PacketDistributor.sendToServer(new NpcNetwork.Data("save_assets",entity,NpcNetwork.encodeAssets(new NpcNetwork.Assets(model,skin,file,anim))));});button("3D",x+w/3,height-21,w/3,()->Minecraft.getInstance().setScreen(new NpcPreviewScreen(this,new NpcNetwork.Assets(model,skin,file,anim))));button("Закрыть",x+w/3*2,height-21,w-w/3*2,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,6,0xffffff);if(!status.isBlank())g.drawCenteredString(font,font.plainSubstrByWidth(status,width-8),width/2,height-54,0xe6e6fa);}
 @Override public boolean isPauseScreen(){return false;}
}