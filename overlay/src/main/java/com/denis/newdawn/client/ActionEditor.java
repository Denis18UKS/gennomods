package com.denis.newdawn.client;
import com.denis.newdawn.npc.DialogueActions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Consumer;
public final class ActionEditor extends Screen{
 private static final String[] TYPES={"animation","look","approach","route","stop","sound","command","event","wait"};
 private static final String[] LABELS={"Анимация","Взгляд","Подход","Маршрут","Стоп","Звук","Команда","Событие","Пауза"};
 private final Screen parent;private final Consumer<String> result;private final List<DialogueActions.Action> rows=new ArrayList<>();private int selected=-1,page;private EditBox delay,arg,duration;private String type="animation",error="";
 public ActionEditor(Screen parent,String raw,Consumer<String> result){super(Component.literal("Редактор очереди действий"));this.parent=parent;this.result=result;try{rows.addAll(DialogueActions.parse(raw));}catch(Exception e){error="Исправь исходную очередь: "+e.getMessage();}if(!rows.isEmpty()){selected=0;type=rows.get(0).kind();}}
 private Button button(String t,int x,int y,int w,Runnable r){return addRenderableWidget(Button.builder(Component.literal(t),b->r.run()).bounds(x,y,w,20).build());}
 private EditBox field(String v,int x,int y,int w,int max){var e=new EditBox(font,x,y,w,20,Component.empty());e.setMaxLength(max);e.setValue(v);return addRenderableWidget(e);}
 private boolean capture(){if(selected<0||delay==null)return true;try{var a=new DialogueActions.Action(Integer.parseInt(delay.getValue()),type,arg.getValue(),Integer.parseInt(duration.getValue()));DialogueActions.parse(format(a));rows.set(selected,a);error="";return true;}catch(Exception e){error="Проверь параметры действия";return false;}}
 private static String format(DialogueActions.Action a){return a.delay()+" | "+a.kind()+" | "+a.arg()+" | "+a.duration();}
 private void rebuild(){clearWidgets();delay=null;init();}
 private void move(int n){if(selected<0||selected+n<0||selected+n>=rows.size()||!capture())return;Collections.swap(rows,selected,selected+n);selected+=n;rebuild();}
 private void save(){if(!capture())return;String text=String.join("\n",rows.stream().map(ActionEditor::format).toList());try{DialogueActions.parse(text);result.accept(text);onClose();}catch(Exception e){error=e.getMessage();}}
 @Override protected void init(){int w=Math.min(550,width-12),x=(width-w)/2,left=w*2/5,right=x+left+8,rw=w-left-8,count=Math.max(1,(height-100)/22);
 page=Math.max(0,Math.min(page,Math.max(0,(rows.size()-1)/count)));for(int i=0;i<count&&i+page*count<rows.size();i++){int j=i+page*count;var a=rows.get(j);button(font.plainSubstrByWidth((selected==j?"✓ ":"")+(j+1)+". "+a.kind()+" "+a.arg(),left-8),x,31+i*22,left,()->{if(capture()){selected=j;type=rows.get(j).kind();rebuild();}});}
 int y=height-67,q=left/4;button("<",x,y,q,()->{if(capture()){page--;rebuild();}});button(">",x+q,y,q,()->{if(capture()){page++;rebuild();}});button("↑",x+q*2,y,q,()->move(-1));button("↓",x+q*3,y,left-q*3,()->move(1));button("+ Действие",x,height-43,left/2,()->{if(capture()&&rows.size()<48){rows.add(new DialogueActions.Action(0,"animation","wave",40));selected=rows.size()-1;page=selected/count;type="animation";rebuild();}});button("Удалить",x+left/2,height-43,left-left/2,()->{if(selected>=0){rows.remove(selected);selected=rows.isEmpty()?-1:Math.min(selected,rows.size()-1);if(selected>=0)type=rows.get(selected).kind();rebuild();}});
 if(selected>=0){var a=rows.get(selected);button("Тип: "+LABELS[Math.max(0,Arrays.asList(TYPES).indexOf(type))],right,31,rw,()->{int i=(Arrays.asList(TYPES).indexOf(type)+1)%TYPES.length;type=TYPES[i];String defaultArg=type.equals("animation")?"wave":type.equals("sound")?"sounds/replics/voice.ogg":"";rows.set(selected,new DialogueActions.Action(0,type,defaultArg,type.equals("animation")?40:type.equals("approach")?100:0));rebuild();});
 delay=field(""+a.delay(),right,65,rw/2-2,6);duration=field(""+a.duration(),right+rw/2,65,rw-rw/2,6);arg=field(a.arg(),right,97,rw,2048);
 if(type.equals("animation")){button("Выбрать анимацию",right,121,rw,()->{if(!capture())return;Minecraft.getInstance().setScreen(new AnimationPicker(this,value->{var old=rows.get(selected);rows.set(selected,new DialogueActions.Action(old.delay(),old.kind(),value,old.duration()));}));});}}
 button("Применить",x,height-21,w/2,this::save);button("Отмена",x+w/2,height-21,w-w/2,this::onClose);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float dt){int w=Math.min(550,width-12),x=(width-w)/2,right=x+w*2/5+8;g.fill(x-3,2,x+w+3,height-1,0xe91c1714);g.fill(x-3,2,x+w+3,24,StoryWindowStyle.WOOD_LIGHT);super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,8,StoryWindowStyle.PARCHMENT);if(selected>=0){g.drawString(font,"Задержка / длительность (тики)",right,55,0xd7bfa1);g.drawString(font,"Параметр",right,87,0xd7bfa1);}if(!error.isBlank())g.drawCenteredString(font,font.plainSubstrByWidth(error,w),width/2,height-31,0xff9999);}
 @Override public void onClose(){Minecraft.getInstance().setScreen(parent);}
 @Override public boolean isPauseScreen(){return false;}
}