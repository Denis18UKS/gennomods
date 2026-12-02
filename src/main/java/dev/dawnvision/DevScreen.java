package dev.dawnvision;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import java.nio.file.*;
import java.util.*;
public final class DevScreen extends Screen{
 static int tab=0,page=0,mode=0;static String chosen="",point="",media="",query="",titleText="";static boolean loop=false;static float volume=.8f;static int radius=96;
 EditBox name,search;String status="";
 public DevScreen(){super(Component.literal("Dawn Vision — Dev-конфигуратор"));}
 Button button(String text,int x,int y,int w,Runnable run){return addRenderableWidget(Button.builder(Component.literal(text),b->run.run()).bounds(x,y,w,20).build());}
 void send(String action){Model.Request r=new Model.Request();r.action=action;r.id=chosen;r.name=name==null?titleText:name.getValue();r.point=point;r.media=media;r.loop=loop;r.volume=volume;r.radius=radius;ClientState.send(r);}
 @Override protected void init(){
 int x=Math.max(6,width/2-154),y=18;button("Окна",x,y,98,()->switchTab(0));button("Телевизоры",x+102,y,100,()->switchTab(1));button("Свет",x+206,y,102,()->switchTab(2));
 if(tab==2){button("Обновить",x,y+28,100,()->send("sync"));return;}
 if(tab==1){
 button("Библиотека",x,y+24,75,()->{mode=0;page=0;rebuild();});
 button("Видео",x+77,y+24,75,()->{mode=1;page=0;rebuild();});
 button("Создание",x+154,y+24,75,()->{mode=2;page=0;rebuild();});
 button("Декодер",x+231,y+24,77,()->{mode=3;rebuild();});
 }else{button("Библиотека",x,y+24,98,()->{mode=0;page=0;rebuild();});button("Точки обзора",x+102,y+24,100,()->{mode=1;page=0;rebuild();});button("Создание",x+206,y+24,102,()->{mode=2;page=0;rebuild();});}
 if(tab==1&&mode==3){button("Выбрать ffmpeg.exe",x,y+55,308,()->{try{String path=TinyFileDialogs.tinyfd_openFileDialog("Выберите ffmpeg.exe","",null,"FFmpeg",false);if(path!=null)Ffmpeg.select(minecraft.gameDirectory.toPath(),path);}catch(Exception e){status=e.getMessage();}});button("Скачать и установить FFmpeg (Windows x64)",x,y+80,308,()->Ffmpeg.install(minecraft.gameDirectory.toPath()));return;}
 name=new EditBox(font,x,y+50,308,20,Component.literal("Название"));name.setMaxLength(80);name.setValue(titleText);name.setResponder(v->titleText=v);addRenderableWidget(name);
 if(mode==2){
 button("Создать "+(tab==0?"окно":"телевизор"),x,y+76,308,()->{
 if(ClientEvents.a==null||ClientEvents.b==null||ClientEvents.face==null){status="Выделите 2 угла инструмента";return;}
 if(!ClientEvents.selectionDim.equals(minecraft.level.dimension().location().toString())){status="Выделение в другом измерении";return;}
 Model.Request r=new Model.Request();r.action="create";r.name=name.getValue();r.kind=tab==0?"window":"tv";r.point=point;r.a=pos(ClientEvents.a);r.b=pos(ClientEvents.b);r.face=ClientEvents.face.getName();ClientState.send(r);status="Запрос отправлен";});
 if(tab==0)button("Выбрать точку обзора",x,y+102,308,()->{mode=1;rebuild();});return;}
 search=new EditBox(font,x,y+76,308,20,Component.literal("Поиск"));search.setMaxLength(100);search.setValue(query);search.setResponder(v->{query=v;page=0;});addRenderableWidget(search);
 int rows=Math.max(1,Math.min(5,(height-y-168)/22));
 if(mode==1&&tab==0){button("Сохранить мою позицию и взгляд",x,y+100,308,()->send("point"));list(x,y+124,rows,points(),true);button("Удалить точку",x,height-25,150,()->{Model.Request r=new Model.Request();r.action="deletePoint";r.id=point;ClientState.send(r);});}
 else if(mode==1){button("Импорт MP4 с компьютера",x,y+100,308,this::importVideo);list(x,y+124,rows,videos(),false);}
 else{list(x,y+100,rows,surfaces(),false);if(tab==1){button("Выбрать видео",x,height-68,100,()->{mode=1;rebuild();});button("Старт",x+104,height-68,64,()->send("play"));button("Пауза",x+172,height-68,64,()->send("pause"));button("Стоп",x+240,height-68,68,()->send("stop"));button("Продолжить",x,height-45,100,()->send("resume"));button("Повтор: "+(loop?"да":"нет"),x+104,height-45,100,()->{loop=!loop;rebuild();});}
 button("Переименовать",x,height-23,150,()->send("rename"));button("Удалить (2 клика)",x+154,height-23,154,()->{if(status.equals("Удалить "+chosen+"?")){send("delete");status="Запрос удаления отправлен";}else status="Удалить "+chosen+"?";});}
 }
 record Entry(String id,String label){}
 List<Entry> points(){return ClientState.library.points.stream().map(p->new Entry(p.id,p.name+" ["+p.dimension+"]")).toList();}
 List<Entry> surfaces(){return ClientState.library.surfaces.stream().filter(a->a.kind.equals(tab==0?"window":"tv")).map(a->new Entry(a.id,a.name+" "+a.rect.width()+"×"+a.rect.height()+(a.playing?" • эфир":""))).toList();}
 List<Entry> videos(){try{Files.createDirectories(ClientEvents.mediaDir());try(var s=Files.list(ClientEvents.mediaDir())){return s.filter(p->p.getFileName().toString().endsWith(".mp4")).sorted().map(p->new Entry(p.getFileName().toString(),p.getFileName().toString())).toList();}}catch(Exception e){return List.of();}}
 void list(int x,int y,int rows,List<Entry> all,boolean isPoint){
 List<Entry> filtered=all.stream().filter(e->(e.label+" "+e.id).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
 for(int i=0;i<rows&&page*rows+i<filtered.size();i++){Entry e=filtered.get(page*rows+i);String selected=isPoint?point:mode==1?media:chosen;button((e.id.equals(selected)?"▶ ":"")+e.label,x,y+i*22,308,()->{if(isPoint)point=e.id;else if(mode==1)media=e.id;else chosen=e.id;rebuild();});}
 button("◀",x+210,y-24,28,()->{page=Math.max(0,page-1);rebuild();});button("▶",x+240,y-24,28,()->{if((page+1)*rows<filtered.size())page++;rebuild();});button("↻",x+270,y-24,38,this::rebuild);
 }
 void importVideo(){try{String path=TinyFileDialogs.tinyfd_openFileDialog("Выберите MP4","",null,"MP4",false);if(path==null)return;Path src=Path.of(path);if(!src.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp4"))throw new IllegalArgumentException("Только MP4");Files.createDirectories(ClientEvents.mediaDir());String target=src.getFileName().toString().replaceAll("[^a-zA-Z0-9_.-]","_");if(target.length()>100||!target.matches("[a-zA-Z0-9_-]+\\.mp4"))target=UUID.randomUUID()+".mp4";Path dst=ClientEvents.mediaDir().resolve(target);if(Files.exists(dst)) {target=UUID.randomUUID()+".mp4";dst=ClientEvents.mediaDir().resolve(target);}Files.copy(src,dst);media=target;status="Импорт: "+target;rebuild();}catch(Exception e){status=e.getMessage();}}
 static int[] pos(net.minecraft.core.BlockPos p){return new int[]{p.getX(),p.getY(),p.getZ()};}
 void switchTab(int n){tab=n;mode=0;query="";page=0;rebuild();}
 void rebuild(){clearWidgets();init();}
 @Override public void tick(){super.tick();if(search!=null&&search.isFocused()&&!Objects.equals(lastQuery,query)){lastQuery=query;rebuild();if(search!=null)setFocused(search);}}
 String lastQuery="";
 @Override public void render(GuiGraphics g,int mx,int my,float delta){renderBackground(g,mx,my,delta);super.render(g,mx,my,delta);if(tab==2){g.drawCenteredString(font,"У каждой квартиры своё суточное расписание.",width/2,80,0xffffff);g.drawCenteredString(font,"Обычная или угловая панель 3×3. Без случайного мигания.",width/2,94,0xdddddd);}if(tab==1&&mode==3){String exe=Ffmpeg.resolve(minecraft.gameDirectory.toPath());g.drawCenteredString(font,exe==null?"FFmpeg не найден":"FFmpeg доступен",width/2,126,exe==null?0xff7777:0x77ff77);g.drawCenteredString(font,"Загрузка с GitHub • GyanD FFmpeg "+Ffmpeg.VERSION,width/2,139,0xdddddd);g.drawCenteredString(font,font.plainSubstrByWidth(Ffmpeg.status(),width-20),width/2,152,0xffcf82);}if(tab==2&&minecraft.level!=null){String phase=switch(LifeSchedule.phase(minecraft.level.getDayTime())){case "morning"->"Утро";case "day"->"День";case "evening"->"Вечер";default->"Ночь";};g.drawCenteredString(font,"Текущая фаза: "+phase+" / "+Math.floorMod(minecraft.level.getDayTime(),24000)+" тиков",width/2,108,0xdddddd);}if(tab==0&&mode==1)g.drawCenteredString(font,"Рендер Dawn Vision • без порталов",width/2,Math.max(160,height-48),0xdddddd);if(mode==2&&tab!=2){g.drawCenteredString(font,"ЛКМ / ПКМ — точки; Shift+ПКМ — меню",width/2,145,0xffffff);g.drawCenteredString(font,"Точка обзора: "+(point.isBlank()?"не выбрана":point.substring(0,8)),width/2,158,0xdddddd);}g.drawCenteredString(font,status,width/2,Math.max(170,height-90),0xffcf82);}
 @Override public boolean isPauseScreen(){return false;}
}