package com.denis.newdawn.client;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
public final class ReactionEditor extends Screen{
 private record Rule(String event,int attitude,int trust,boolean betrayal){}
 private final int entity;private final NpcNetwork.Form form;private final List<Rule> rules=new ArrayList<>();private int selected=-1,page;private EditBox event,attitude,trust;private boolean betrayal;private String error="";
 public ReactionEditor(int id,NpcNetwork.Form f){super(Component.literal("Характер — реакции на события"));entity=id;form=f;for(String line:f.rules().split("\\R")){try{var a=line.trim().split("\\s+");rules.add(new Rule(a[0],Integer.parseInt(a[1]),Integer.parseInt(a[2]),Boolean.parseBoolean(a[3])));}catch(Exception ignored){}}if(!rules.isEmpty()){selected=0;betrayal=rules.get(0).betrayal;}}
 private Button button(String t,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(t),b->r.run()).bounds(x,y,w,20).build());}
 private EditBox field(String v,int x,int y,int w,int max){var e=new EditBox(font,x,y,w,20,Component.empty());e.setMaxLength(max);e.setValue(v);return addRenderableWidget(e);}
 private boolean capture(){if(selected<0||event==null)return true;try{String k=event.getValue().trim();int a=Integer.parseInt(attitude.getValue()),t=Integer.parseInt(trust.getValue());if(!k.matches("[a-zA-Z0-9_.:-]{1,128}")||Math.abs((long)a)>100||Math.abs((long)t)>100)throw new IllegalArgumentException();for(int i=0;i<rules.size();i++)if(i!=selected&&rules.get(i).event.equals(k))throw new IllegalArgumentException();rules.set(selected,new Rule(k,a,t,betrayal));error="";return true;}catch(Exception ex){error="Уникальный ID события; значения от -100 до 100";return false;}}
 private void rebuild(){clearWidgets();event=null;init();}
 private void add(String k,int a,int t,boolean b){if(!capture()||rules.size()>=128)return;for(int i=0;i<rules.size();i++)if(rules.get(i).event.equals(k)){selected=i;betrayal=rules.get(i).betrayal;rebuild();return;}rules.add(new Rule(k,a,t,b));selected=rules.size()-1;betrayal=b;rebuild();}
 private void save(){if(!capture())return;StringBuilder b=new StringBuilder();for(var r:rules)b.append(r.event).append(" ").append(r.attitude).append(" ").append(r.trust).append(" ").append(r.betrayal).append("\n");var f=new NpcNetwork.Form(form.id(),form.name(),form.description(),form.kindness(),form.trustfulness(),form.resentment(),form.initialAttitude(),form.initialTrust(),form.forgive(),b.toString(),form.points(),form.invulnerable());PacketDistributor.sendToServer(new NpcNetwork.Data("save",entity,NpcNetwork.encode(f)));}
 @Override protected void init(){int w=Math.min(540,width-12),x=(width-w)/2,left=w*2/5,right=x+left+8,rw=w-left-8,rows=Math.max(1,(height-100)/22);
 page=Math.max(0,Math.min(page,Math.max(0,(rules.size()-1)/rows)));for(int i=0;i<rows&&i+page*rows<rules.size();i++){int j=i+page*rows;var r=rules.get(j);button(font.plainSubstrByWidth((selected==j?"✓ ":"")+r.event,left-8),x,30+i*22,left,()->{if(capture()){selected=j;betrayal=rules.get(j).betrayal;rebuild();}});}
 int y=height-65;button("<",x,y,30,()->{if(capture()){page--;rebuild();}});button(">",x+32,y,30,()->{if(capture()){page++;rebuild();}});button("+ Событие",x+64,y,left-64,()->add("custom."+UUID.randomUUID().toString().substring(0,8),0,0,false));button("Удалить",x,height-43,left,()->{if(selected>=0){rules.remove(selected);selected=rules.isEmpty()?-1:Math.min(selected,rules.size()-1);if(selected>=0)betrayal=rules.get(selected).betrayal;rebuild();}});
 if(selected>=0){var r=rules.get(selected);event=field(r.event,right,43,rw,128);attitude=field(""+r.attitude,right,75,rw/2-2,4);trust=field(""+r.trust,right+rw/2,75,rw-rw/2,4);button(betrayal?"Предательство: да":"Предательство: нет",right,99,rw,()->{if(capture()){betrayal=!betrayal;rebuild();}});}
 int half=rw/2;button("Помощь +10",right,height-89,half,()->add("help",10,5,false));button("Ложь -15",right+half,height-89,rw-half,()->add("lie",-15,-20,false));button("Обещание",right,height-67,half,()->add("promise.completed",15,10,false));button("Предательство",right+half,height-67,rw-half,()->add("betrayal",0,0,true));
 button("Сохранить",x,height-21,w/2,this::save);button("Назад",x+w/2,height-21,w-w/2,()->PacketDistributor.sendToServer(new NpcNetwork.Data("edit",entity,"")));
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){int w=Math.min(540,width-12),x=(width-w)/2,right=x+w*2/5+8;g.fill(x-3,2,x+w+3,height-1,0xe91c1714);g.fill(x-3,2,x+w+3,24,StoryWindowStyle.WOOD_LIGHT);super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,8,StoryWindowStyle.PARCHMENT);if(selected>=0){g.drawString(font,"ID события",right,32,0xd7bfa1);g.drawString(font,"Отношение / доверие",right,64,0xd7bfa1);}if(!error.isBlank())g.drawCenteredString(font,font.plainSubstrByWidth(error,w),width/2,height-99,0xff9999);}
 @Override public boolean isPauseScreen(){return false;}
}