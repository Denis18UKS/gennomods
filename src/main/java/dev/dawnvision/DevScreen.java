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
 static int tab=0,page=0,mode=0;static String chosen="",point="",media="",query="",titleText="";static String group="";static Set<String> groupMembers=new LinkedHashSet<>();static String groupName="";static boolean loop=false;static float volume=.8f;static int radius=96;
 EditBox name,search;String status="";
 public DevScreen(){super(Component.literal("Dawn Vision — Dev-конфигуратор"));}
 Button button(String text,int x,int y,int w,Runnable run){return addRenderableWidget(Button.builder(Component.literal(text),b->run.run()).bounds(x,y,w,20).build());}
 void send(String action){Model.Request r=new Model.Request();r.action=action;r.id=chosen;r.name=name==null?titleText:name.getValue();r.point=point;r.media=media;r.loop=loop;r.volume=volume;r.radius=radius;ClientState.send(r);}
 @Override protected void init(){
 name=null;search=null;int x=Math.max(6,width/2-154),y=18;button("Окна",x,y,98,()->switchTab(0));button("Телевизоры",x+102,y,100,()->switchTab(1));button("Свет",x+206,y,102,()->switchTab(2));
 if(tab==2){button("Обновить",x,y+28,100,()->send("sync"));return;}
 if(tab==1){
 button("Библиотека",x,y+24,70,()->{mode=0;page=0;rebuild();});
 button("Видео",x+72,y+24,48,()->{mode=1;page=0;rebuild();});
 button("Создание",x+122,y+24,63,()->{mode=2;page=0;rebuild();});
 button("Декодер",x+249,y+24,59,()->{mode=3;rebuild();});
 button("Группы",x+187,y+24,60,()->{mode=4;query="";page=0;rebuild();});
 }else{button("Библиотека",x,y+24,98,()->{mode=0;page=0;rebuild();});button("Точки обзора",x+102,y+24,100,()->{mode=1;page=0;rebuild();});button("Создание",x+206,y+24,102,()->{mode=2;page=0;rebuild();});}
 if(tab==1&&(mode==4||mode==5)){initGroups(x,y);return;}
 if(tab==1&&mode==3){button("Выбрать ffmpeg.exe",x,y+55,308,()->{try{String path=TinyFileDialogs.tinyfd_openFileDialog("Выберите ffmpeg.exe","",null,"FFmpeg",false);if(path!=null)Ffmpeg.select(minecraft.gameDirectory.toPath(),path);}catch(Exception e){status=e.getMessage();}});button("Скачать и установить FFmpeg (Windows x64)",x,y+80,308,()->Ffmpeg.install(minecraft.gameDirectory.toPath()));return;}
 if(!(tab==1&&mode==1)){name=new EditBox(font,x,y+50,308,20,Component.literal("Название"));name.setMaxLength(80);name.setValue(titleText);name.setResponder(v->titleText=v);addRenderableWidget(name);}
 if(mode==2){
 button("Создать "+(tab==0?"окно":"телевизор"),x,y+76,308,()->{
 if(ClientEvents.a==null||ClientEvents.b==null||ClientEvents.face==null){status="Выделите 2 угла инструмента";return;}
 if(!ClientEvents.selectionDim.equals(minecraft.level.dimension().location().toString())){status="Выделение в другом измерении";return;}
 Model.Request r=new Model.Request();r.action="create";r.name=name.getValue();r.kind=tab==0?"window":"tv";r.point=point;r.a=pos(ClientEvents.a);r.b=pos(ClientEvents.b);r.face=ClientEvents.face.getName();ClientState.send(r);status="Запрос отправлен";});
 if(tab==0)button("Выбрать точку обзора",x,y+102,308,()->{mode=1;rebuild();});return;}
 boolean video=tab==1&&mode==1;
 int searchY=y+(video?50:76);
 search=new EditBox(font,x,searchY,308,20,Component.literal("Поиск"));search.setMaxLength(100);search.setValue(query);search.setHint(Component.literal("Поиск..."));search.setResponder(v->{query=v;page=0;});addRenderableWidget(search);
 if(mode==1&&tab==0){
  button("Сохранить мою позицию и взгляд",x,y+100,308,()->send("point"));
  list(x,y+148,height-29,points(),true);
  button("Удалить точку",x,height-25,150,()->{Model.Request r=new Model.Request();r.action="deletePoint";r.id=point;ClientState.send(r);});
 }else if(video){
  button("Импорт MP4 с компьютера",x,y+74,308,this::importVideo);
  list(x,y+122,height-29,videos(),false);
  button("Удалить выбранное видео",x,height-23,308,this::confirmDeleteVideo);
 }else{
  list(x,y+124,height-(tab==1?74:29),surfaces(),false);
  if(tab==1){button("Выбрать видео",x,height-68,100,()->{mode=1;page=0;rebuild();});button("Старт",x+104,height-68,64,()->send("play"));button("Пауза",x+172,height-68,64,()->send("pause"));button("Стоп",x+240,height-68,68,()->send("stop"));button("Продолжить",x,height-45,100,()->send("resume"));button("Повтор: "+(loop?"да":"нет"),x+104,height-45,100,()->{loop=!loop;rebuild();});}
  button("Переименовать",x,height-23,150,()->send("rename"));button("Удалить (2 клика)",x+154,height-23,154,()->{if(status.equals("Удалить "+chosen+"?")){send("delete");status="Запрос удаления отправлен";}else status="Удалить "+chosen+"?";});
 }
 }
 void groupSend(String action){
 Model.Request r=new Model.Request();r.action=action;r.id=group;r.name=groupName;r.members=new ArrayList<>(groupMembers);r.media=media;r.loop=loop;r.volume=volume;r.radius=radius;ClientState.send(r);
 }
 void initGroups(int x,int y){
 if(mode==4){
 search=new EditBox(font,x,y+50,308,20,Component.literal("Поиск группы"));search.setValue(query);search.setResponder(v->{query=v;page=0;});addRenderableWidget(search);
 List<Entry> all=ClientState.library.groups.stream().filter(g->(g.name+" "+g.id).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).map(g->new Entry(g.id,g.name+" ("+g.members.size()+")")).toList();
 int rows=DevLayout.rows(y+98,height-88,12);page=DevLayout.clampPage(page,all.size(),rows);
 for(int i=0;i<rows&&page*rows+i<all.size();i++){Entry e=all.get(page*rows+i);button((e.id.equals(group)?"▶ ":"")+e.label,x,y+98+i*22,308,()->{group=e.id;rebuild();});}
 button("Новая группа",x,y+74,150,()->{group="";groupName="";groupMembers.clear();mode=5;query="";page=0;rebuild();});
 button("◀",x+154,y+74,30,()->{page=Math.max(0,page-1);rebuild();});
 button("▶",x+186,y+74,30,()->{if((page+1)*rows<all.size())page++;rebuild();});
 button("Обновить",x+218,y+74,90,this::rebuild);
 button("Редактировать",x,height-69,116,()->{var g=ClientState.library.groups.stream().filter(v->v.id.equals(group)).findFirst().orElse(null);if(g==null){status="Выберите группу";return;}groupName=g.name;groupMembers=new LinkedHashSet<>(g.members);mode=5;query="";page=0;rebuild();});
 button("Видео",x+118,height-69,70,()->{mode=1;query="";page=0;rebuild();});
 button("Удалить",x+190,height-69,118,()->{if(status.equals("Удалить группу "+group+"?")){groupSend("groupDelete");status="Запрос отправлен";}else status="Удалить группу "+group+"?";});
 button("Старт группы",x,height-46,100,()->groupSend("groupPlay"));button("Пауза",x+102,height-46,64,()->groupSend("groupPause"));button("Стоп",x+168,height-46,64,()->groupSend("groupStop"));button("Повтор "+(loop?"да":"нет"),x+234,height-46,74,()->{loop=!loop;rebuild();});
 button("Продолжить группу",x,height-23,308,()->groupSend("groupResume"));
 }else{
 name=new EditBox(font,x,y+50,308,20,Component.literal("Название группы"));name.setMaxLength(80);name.setValue(groupName);name.setResponder(v->groupName=v);addRenderableWidget(name);
 search=new EditBox(font,x,y+74,308,20,Component.literal("Поиск телевизора"));search.setValue(query);search.setResponder(v->{query=v;page=0;});addRenderableWidget(search);
 var all=ClientState.library.surfaces.stream().filter(a->"tv".equals(a.kind)&&(a.name+" "+a.id).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
 int rows=DevLayout.rows(y+122,height-29,12);page=DevLayout.clampPage(page,all.size(),rows);
 for(int i=0;i<rows&&page*rows+i<all.size();i++){var s=all.get(page*rows+i);button((groupMembers.contains(s.id)?"[✓] ":"[ ] ")+s.name,x,y+122+i*22,308,()->{if(!groupMembers.add(s.id))groupMembers.remove(s.id);rebuild();});}
 button("Все найденные",x,y+98,130,()->{for(var s:all)groupMembers.add(s.id);rebuild();});button("Снять все",x+132,y+98,92,()->{groupMembers.clear();rebuild();});
 button("◀",x+226,y+98,40,()->{page=Math.max(0,page-1);rebuild();});button("▶",x+268,y+98,40,()->{if((page+1)*rows<all.size())page++;rebuild();});
 button("Сохранить ("+groupMembers.size()+")",x,height-23,200,()->{if(groupName.isBlank()){status="Введите название";return;}groupSend(group.isBlank()?"groupCreate":"groupEdit");status="Запрос отправлен";mode=4;query="";page=0;rebuild();});button("Назад",x+202,height-23,106,()->{mode=4;query="";page=0;rebuild();});
 }
 }
 record Entry(String id,String label){}
 List<Entry> points(){return ClientState.library.points.stream().map(p->new Entry(p.id,p.name+" ["+p.dimension+"]")).toList();}
 List<Entry> surfaces(){return ClientState.library.surfaces.stream().filter(a->a.kind.equals(tab==0?"window":"tv")).map(a->new Entry(a.id,a.name+" "+a.rect.width()+"×"+a.rect.height()+(a.playing?" • эфир":""))).toList();}
 List<Entry> videos(){try{Files.createDirectories(ClientEvents.mediaDir());try(var s=Files.list(ClientEvents.mediaDir())){return s.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.getFileName().toString().endsWith(".mp4")).sorted().map(p->new Entry(p.getFileName().toString(),p.getFileName().toString())).toList();}}catch(Exception e){return List.of();}}
 void list(int x,int y,int footer,List<Entry> all,boolean isPoint){
 List<Entry> filtered=all.stream().filter(e->(e.label+" "+e.id).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
 int rows=DevLayout.rows(y,footer,12);page=DevLayout.clampPage(page,filtered.size(),rows);
 if(rows==0){status="Уменьшите масштаб интерфейса Minecraft";return;}
 for(int i=0;i<rows&&page*rows+i<filtered.size();i++){Entry e=filtered.get(page*rows+i);String selected=isPoint?point:mode==1?media:chosen;
  String label=(e.id.equals(selected)?"▶ ":"")+e.label;String shown=font.plainSubstrByWidth(label,296);
  Button entry=button(shown,x,y+i*DevLayout.ROW,308,()->{if(isPoint)point=e.id;else if(mode==1)media=e.id;else chosen=e.id;rebuild();});
  entry.setTooltip(Tooltip.create(Component.literal(e.label)));
 }
 int nav=y-24;int count=DevLayout.pageCount(filtered.size(),rows);
 Button prev=button("◀",x,nav,38,()->{page=Math.max(0,page-1);rebuild();});prev.active=page>0;
 Button indicator=button("Стр. "+(page+1)+" / "+count+" • "+filtered.size(),x+40,nav,174,()->{});indicator.active=false;
 Button next=button("▶",x+216,nav,38,()->{page=Math.min(count-1,page+1);rebuild();});next.active=page+1<count;
 button("↻",x+256,nav,52,this::rebuild);
 }
 @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
 if(tab!=2&&(mode==0||mode==1||mode==4||mode==5)&&dy!=0){
  int old=page;page=Math.max(0,page+(dy<0?1:-1));if(page!=old){rebuild();return true;}
 }
 return super.mouseScrolled(mx,my,dx,dy);
 }
 void confirmDeleteVideo(){
 if(media.isBlank()){status="Выберите видео";return;}
 final String selected=media;
 if(MediaLibrary.inUse(ClientState.library,selected)){status="Сначала остановите трансляции этого видео";return;}
 minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(ok->{
  if(ok)try{ClientEvents.releaseMedia(selected);MediaLibrary.remove(ClientEvents.mediaDir(),selected,ClientState.library);if(media.equals(selected))media="";page=0;status="Видео удалено: "+selected;}catch(Exception ex){status=ex.getMessage();}
  minecraft.setScreen(this);
 },Component.literal("Удалить видео из библиотеки?"),Component.literal(selected+" — удаляется только импортированная копия.")));
 }
 void importVideo(){try{String path=TinyFileDialogs.tinyfd_openFileDialog("Выберите MP4","",null,"MP4",false);if(path==null)return;Path src=Path.of(path);if(!src.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp4"))throw new IllegalArgumentException("Только MP4");Files.createDirectories(ClientEvents.mediaDir());String target=src.getFileName().toString().replaceAll("[^a-zA-Z0-9_.-]","_");if(target.length()>100||!target.matches("[a-zA-Z0-9_-]+\\.mp4"))target=UUID.randomUUID()+".mp4";Path dst=ClientEvents.mediaDir().resolve(target);if(Files.exists(dst)) {target=UUID.randomUUID()+".mp4";dst=ClientEvents.mediaDir().resolve(target);}Files.copy(src,dst);media=target;status="Импорт: "+target;rebuild();}catch(Exception e){status=e.getMessage();}}
 static int[] pos(net.minecraft.core.BlockPos p){return new int[]{p.getX(),p.getY(),p.getZ()};}
 void switchTab(int n){tab=n;mode=0;query="";page=0;rebuild();}
 void rebuild(){clearWidgets();init();}
 @Override public void tick(){super.tick();if(tab==1&&(mode==4||mode==5)&&lastLibrary!=ClientState.library){lastLibrary=ClientState.library;rebuild();}if(search!=null&&search.isFocused()&&!Objects.equals(lastQuery,query)){lastQuery=query;int cursor=search.getCursorPosition();rebuild();if(search!=null){setFocused(search);search.setCursorPosition(Math.min(cursor,search.getValue().length()));}}}
 String lastQuery="";Model.Library lastLibrary;
 @Override public void render(GuiGraphics g,int mx,int my,float delta){renderBackground(g,mx,my,delta);super.render(g,mx,my,delta);if(tab==2){g.drawCenteredString(font,"У каждой квартиры своё суточное расписание.",width/2,80,0xffffff);g.drawCenteredString(font,"Обычная или угловая панель 3×3. Без случайного мигания.",width/2,94,0xdddddd);}if(tab==1&&mode==3){String exe=Ffmpeg.resolve(minecraft.gameDirectory.toPath());g.drawCenteredString(font,exe==null?"FFmpeg не найден":"FFmpeg доступен",width/2,126,exe==null?0xff7777:0x77ff77);g.drawCenteredString(font,"Загрузка с GitHub • GyanD FFmpeg "+Ffmpeg.VERSION,width/2,139,0xdddddd);g.drawCenteredString(font,font.plainSubstrByWidth(Ffmpeg.status(),width-20),width/2,152,0xffcf82);}if(tab==2&&minecraft.level!=null){String phase=switch(LifeSchedule.phase(minecraft.level.getDayTime())){case "morning"->"Утро";case "day"->"День";case "evening"->"Вечер";default->"Ночь";};g.drawCenteredString(font,"Текущая фаза: "+phase+" / "+Math.floorMod(minecraft.level.getDayTime(),24000)+" тиков",width/2,108,0xdddddd);}if(mode==2&&tab!=2){g.drawCenteredString(font,"ЛКМ / ПКМ — точки; Shift+ПКМ — меню",width/2,145,0xffffff);g.drawCenteredString(font,"Точка обзора: "+(point.isBlank()?"не выбрана":point.substring(0,8)),width/2,158,0xdddddd);}if(tab==1&&mode==4)g.drawCenteredString(font,font.plainSubstrByWidth("Видео: "+(media.isBlank()?"не выбрано":media),width-12),width/2,height-82,0xdddddd);if(!status.isBlank())g.drawCenteredString(font,font.plainSubstrByWidth(status,width-10),width/2,4,0xffcf82);}
 @Override public boolean isPauseScreen(){return false;}
}