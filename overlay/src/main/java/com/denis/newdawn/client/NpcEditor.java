package com.denis.newdawn.client;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
public final class NpcEditor extends Screen{
 private final int entity;private NpcNetwork.Form form;private int tab=0;
 private EditBox name,desc,kind,trust,resent,initial,initialTrust;private MultiLineEditBox rules;
 private boolean forgive,invulnerable;
 public static void open(NpcNetwork.Data d){Minecraft.getInstance().setScreen(new NpcEditor(d.entity(),NpcNetwork.decode(d.json())));}
 private NpcEditor(int id,NpcNetwork.Form f){super(Component.literal("NewDawn — персонаж"));entity=id;form=f;forgive=f.forgive();invulnerable=f.invulnerable();}
 private Button button(String text,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(text),b->r.run()).bounds(x,y,w,20).build());}
 private EditBox field(String value,int x,int y,int w,int max){EditBox e=new EditBox(font,x,y,w,20,Component.empty());e.setMaxLength(max);e.setValue(value);return addRenderableWidget(e);}
 private void send(String op,String json){PacketDistributor.sendToServer(new NpcNetwork.Data(op,entity,json));}
 private int parse(EditBox e,int old){try{return Integer.parseInt(e.getValue());}catch(Exception ex){return old;}}
 private void capture(){if(tab==0&&name!=null)form=new NpcNetwork.Form(form.id(),name.getValue(),desc.getValue(),parse(kind,form.kindness()),parse(trust,form.trustfulness()),parse(resent,form.resentment()),parse(initial,form.initialAttitude()),parse(initialTrust,form.initialTrust()),forgive,form.rules(),form.points(),invulnerable);if(tab==1&&rules!=null)form=new NpcNetwork.Form(form.id(),form.name(),form.description(),form.kindness(),form.trustfulness(),form.resentment(),form.initialAttitude(),form.initialTrust(),forgive,rules.getValue(),form.points(),invulnerable);}
 private void tab(int t){capture();tab=t;clearWidgets();init();}
 @Override protected void init(){int w=Math.min(440,width-16),x=(width-w)/2,third=w/5;
 button("Характер",x,22,third,()->tab(0));button("Реакции",x+third,22,third,()->tab(1));button("Маршрут",x+third*2,22,third,()->tab(2));button("Ресурсы",x+third*3,22,third,()->send("assets",""));button("Сценарии",x+third*4,22,w-third*4,()->send("scenario",""));
 if(tab==0){int half=(w-8)/2;name=field(form.name(),x,56,w,80);desc=field(form.description(),x,90,w,2000);kind=field(""+form.kindness(),x,124,half,3);trust=field(""+form.trustfulness(),x+half+8,124,half,3);resent=field(""+form.resentment(),x,158,half,3);initial=field(""+form.initialAttitude(),x+half+8,158,half,3);initialTrust=field(""+form.initialTrust(),x,192,half,3);
 button("Прощение: "+(forgive?"да":"нет"),x+half+8,192,half,()->{capture();forgive=!forgive;clearWidgets();init();});
 }else if(tab==1){rules=new MultiLineEditBox(font,x,67,w,Math.max(40,height-112),Component.literal("help 10 5 false"),Component.literal("Правила"));rules.setCharacterLimit(12000);rules.setValue(form.rules());addRenderableWidget(rules);}
 else{button("Добавить точку здесь",x,62,w,()->send("point",""));button("Начать маршрут",x,86,w,()->send("patrol",""));button("Остановить",x,110,w,()->send("stop",""));button("Очистить маршрут",x,134,w,()->send("clear",""));button("Бессмертие: "+(invulnerable?"да":"нет"),x,158,w,()->{invulnerable=!invulnerable;clearWidgets();init();});button("Удалить NPC",x,182,w,()->{if(hasShiftDown()){send("delete","");onClose();}});}
 button("Сохранить",x,height-25,w/2,()->{capture();send("save",NpcNetwork.encode(form));});button("Закрыть",x+w/2,height-25,w-w/2,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);int w=Math.min(440,width-16),x=(width-w)/2,h=(w-8)/2;g.drawCenteredString(font,title,width/2,8,0xffffff);if(tab==0){String[] labels={"Имя","Описание","Доброжелательность","Доверчивость","Злопамятность","Начальное отношение","Начальное доверие"};int[] ys={46,80,114,114,148,148,182};for(int i=0;i<labels.length;i++)g.drawString(font,labels[i],x+((i==3||i==5)?h+8:0),ys[i],0xe6e6fa);}else if(tab==1){g.drawString(font,"Событие | отношение | доверие | предательство",x,47,0xe6e6fa);g.drawString(font,"Пример: quest.done 10 5 false",x,57,0xffffff);}else{g.drawString(font,"Точек: "+form.points()+" | Shift + удалить",x,48,0xffffff);}}
 @Override public boolean isPauseScreen(){return false;}
}