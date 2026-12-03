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
 private TraitSlider kindSlider,trustSlider,resentSlider,initialSlider,initialTrustSlider;
 private final class TraitSlider extends AbstractSliderButton{private final String label;TraitSlider(String l,int v,int x,int y,int w){super(x,y,w,20,Component.empty(),Math.max(0,Math.min(100,v))/100.0);label=l;updateMessage();}int number(){return (int)Math.round(value*100);}@Override protected void updateMessage(){setMessage(Component.literal(label+": "+number()+"%"));}@Override protected void applyValue(){}}
 private TraitSlider slider(String l,int v,int x,int y,int w){return addRenderableWidget(new TraitSlider(l,v,x,y,w));}
 public static void open(NpcNetwork.Data d){Minecraft.getInstance().setScreen(new NpcEditor(d.entity(),NpcNetwork.decode(d.json())));}
 private NpcEditor(int id,NpcNetwork.Form f){super(Component.literal("NewDawn — персонаж"));entity=id;form=f;forgive=f.forgive();invulnerable=f.invulnerable();}
 private Button button(String text,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(text),b->r.run()).bounds(x,y,w,20).build());}
 private EditBox field(String value,int x,int y,int w,int max){EditBox e=new EditBox(font,x,y,w,20,Component.empty());e.setMaxLength(max);e.setValue(value);return addRenderableWidget(e);}
 private void send(String op,String json){PacketDistributor.sendToServer(new NpcNetwork.Data(op,entity,json));}
 private int parse(EditBox e,int old){try{return Integer.parseInt(e.getValue());}catch(Exception ex){return old;}}
 private void capture(){if(tab==0&&name!=null)form=new NpcNetwork.Form(form.id(),name.getValue(),desc.getValue(),kindSlider.number(),trustSlider.number(),resentSlider.number(),initialSlider.number(),initialTrustSlider.number(),forgive,form.rules(),form.points(),invulnerable);if(tab==1&&rules!=null)form=new NpcNetwork.Form(form.id(),form.name(),form.description(),form.kindness(),form.trustfulness(),form.resentment(),form.initialAttitude(),form.initialTrust(),forgive,rules.getValue(),form.points(),invulnerable);}
 private void tab(int t){capture();tab=t;clearWidgets();init();}
 @Override protected void init(){int w=Math.min(440,width-16),x=(width-w)/2,third=w/5;
 button("Характер",x,22,third,()->tab(0));button("Реакции",x+third,22,third,()->{capture();Minecraft.getInstance().setScreen(new ReactionEditor(entity,form));});button("Маршрут",x+third*2,22,third,()->send("route_editor",""));button("Ресурсы",x+third*3,22,third,()->send("assets",""));button("Сценарии",x+third*4,22,w-third*4,()->send("scenario",""));
 if(tab==0){int half=(w-8)/2;name=field(form.name(),x,54,w,80);desc=field(form.description(),x,82,w,2000);kindSlider=slider("Доброта",form.kindness(),x,110,half);trustSlider=slider("Доверчивость",form.trustfulness(),x+half+8,110,half);resentSlider=slider("Злопамятность",form.resentment(),x,138,half);initialSlider=slider("Отношение",form.initialAttitude(),x+half+8,138,half);initialTrustSlider=slider("Доверие",form.initialTrust(),x,166,half);
 button("Прощение: "+(forgive?"да":"нет"),x+half+8,166,half,()->{capture();forgive=!forgive;clearWidgets();init();});
 }else if(tab==1){rules=new MultiLineEditBox(font,x,67,w,Math.max(40,height-112),Component.literal("help 10 5 false"),Component.literal("Правила"));rules.setCharacterLimit(12000);rules.setValue(form.rules());addRenderableWidget(rules);}
 else{int half=(w-4)/2;button("Добавить точку",x,62,half,()->send("point",""));button("Показать точки",x+half+4,62,half,()->{send("preview_route","");onClose();});button("Начать",x,86,half,()->send("patrol",""));button("Остановить",x+half+4,86,half,()->send("stop",""));button("Очистить маршрут",x,110,w,()->send("clear",""));button("Бессмертие: "+(invulnerable?"да":"нет"),x,134,w,()->{invulnerable=!invulnerable;form=new NpcNetwork.Form(form.id(),form.name(),form.description(),form.kindness(),form.trustfulness(),form.resentment(),form.initialAttitude(),form.initialTrust(),form.forgive(),form.rules(),form.points(),invulnerable);clearWidgets();init();});button("Удалить NPC",x,158,half,()->{if(hasShiftDown()){send("delete","");onClose();}});button("История",x+half+4,158,half,()->Minecraft.getInstance().setScreen(new NpcHistoryScreen(entity)));}
 button("Сохранить",x,height-25,w/3,()->{capture();send("save",NpcNetwork.encode(form));});button("Ещё",x+w/3,height-25,w/3,()->tab(2));button("Закрыть",x+w/3*2,height-25,w-w/3*2,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){int w=Math.min(440,width-16),x=(width-w)/2,h=(w-8)/2;g.fill(x-4,2,x+w+4,height-1,0xe91c1714);g.fill(x-4,2,x+w+4,20,StoryWindowStyle.WOOD_LIGHT);super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,8,0xffffff);if(tab==0){String[] labels={"Имя","Описание"};int[] ys={44,72};for(int i=0;i<labels.length;i++)g.drawString(font,labels[i],x+((i==3||i==5)?h+8:0),ys[i],0xe6e6fa);}else if(tab==1){g.drawString(font,"Событие | отношение | доверие | предательство",x,47,0xe6e6fa);g.drawString(font,"Пример: quest.done 10 5 false",x,57,0xffffff);}else{g.drawString(font,"Точек: "+form.points()+" | Shift + удалить",x,48,0xffffff);}}
 @Override public boolean isPauseScreen(){return false;}
}