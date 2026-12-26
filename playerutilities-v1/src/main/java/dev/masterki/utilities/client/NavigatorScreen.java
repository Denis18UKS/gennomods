package dev.masterki.utilities.client;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import dev.masterki.utilities.*;
import static dev.masterki.utilities.NavigatorNetwork.*;
public final class NavigatorScreen extends Screen{
 private boolean warp,favoritesOnly;private String dimension="",sort="name",notice="";
 private int dimScroll,scroll;private long opened=System.nanoTime(),noticeTime;
 private EditBox search;
 private final List<Hit> hits=new ArrayList<>();
 private record Hit(int x,int y,int w,int h,Runnable fn){boolean has(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
 NavigatorScreen(boolean warp){super(tr("title"));this.warp=warp;}
 static Component tr(String id,Object... a){return Component.translatable("nav.playerutilities."+id,a);}
 private String text(String id,Object... a){return tr(id,a).getString();}
 private State state(){return NavigatorClient.state;}
 void notice(String key){notice=key;noticeTime=System.currentTimeMillis();}
 void refresh(State s){if(!s.message().isEmpty())notice(s.message());if(s.message().equals("created")&&minecraft.level!=null){dimension=minecraft.level.dimension().location().toString();NavigatorClient.lastDimension=dimension;search.setValue("");favoritesOnly=false;scroll=0;}scroll=Math.min(scroll,maxScroll());}
 @Override protected void init(){
  if(dimension.isEmpty()){dimension=minecraft.level==null?"minecraft:overworld":minecraft.level.dimension().location().toString();if(!NavigatorClient.lastDimension.isEmpty()&&dimensions().contains(NavigatorClient.lastDimension))dimension=NavigatorClient.lastDimension;}
  String old=search==null?"":search.getValue();search=new EditBox(font,l()+12,t()+75,Math.max(45,w()-186),20,tr("search"));search.setMaxLength(48);search.setValue(old);search.setHint(tr("search"));search.setResponder(v->scroll=0);addRenderableWidget(search);
  NavigatorClient.lastWarp=warp;NavigatorClient.lastDimension=dimension;
 }
 private int w(){return Math.min(width-12,650);}private int h(){return Math.min(height-10,440);}private int l(){return (width-w())/2;}private int t(){return (height-h())/2;}
 private int areaTop(){return t()+100;}private int areaBottom(){return t()+h()-26;}
 private int viewport(){return Math.max(1,areaBottom()-areaTop());}
 private boolean compact(){return viewport()<132;}
 private int cols(){return Math.max(1,Math.min(4,(w()-24)/(compact()?112:145)));}
 private int cw(){return (w()-24-(cols()-1)*8)/cols();}private int detailsH(){return compact()?48:64;}private int imageH(){return Math.max(24,Math.min(Math.min(92,cw()*9/16),viewport()-detailsH()));}private int cardH(){return imageH()+detailsH();}
 private boolean canEdit(){return !warp||state()!=null&&state().admin();}
 private List<String> dimensions(){LinkedHashSet<String> set=new LinkedHashSet<>(List.of("minecraft:overworld","minecraft:the_nether","minecraft:the_end"));if(state()!=null){set.addAll(state().dimensions());state().points().forEach(p->set.add(p.dimension()));}return new ArrayList<>(set);}
 private int accent(){return switch(dimension){case "minecraft:overworld"->0xff80c8ab;case "minecraft:the_nether"->0xffed947a;case "minecraft:the_end"->0xffc7a6fa;default->0xff8dc4ec;};}
 private String dimName(String d){return switch(d){case "minecraft:overworld"->text("overworld");case "minecraft:the_nether"->text("nether");case "minecraft:the_end"->text("end");default->d.substring(d.indexOf(':')+1).replace('_',' ');};}
 private List<Point> filtered(){if(state()==null)return List.of();String q=search==null?"":search.getValue().toLowerCase(Locale.ROOT);
  var list=new ArrayList<>(state().points().stream().filter(p->p.warp()==warp&&p.dimension().equals(dimension)&&(!favoritesOnly||p.favorite())&&(p.name().toLowerCase(Locale.ROOT).contains(q)||p.description().toLowerCase(Locale.ROOT).contains(q))).toList());
  Comparator<Point> comp=Comparator.comparing(Point::name,String.CASE_INSENSITIVE_ORDER);
  if(sort.equals("distance"))comp=Comparator.comparingDouble(p->minecraft.player==null?0:minecraft.player.distanceToSqr(p.x(),p.y(),p.z()));
  if(sort.equals("favorite"))comp=Comparator.comparing(Point::favorite).reversed().thenComparing(comp);
  list.sort(comp);return list;
 }
 private int maxScroll(){int total=filtered().size()+(canEdit()&&!favoritesOnly&&(search==null||search.getValue().isBlank())?1:0);int rows=(total+cols()-1)/cols();return Math.max(0,rows*cardH()+Math.max(0,rows-1)*8-viewport());}
 private void switchTab(boolean next){warp=next;NavigatorClient.lastWarp=warp;scroll=0;}
 private void dim(String d){dimension=d;NavigatorClient.lastDimension=d;scroll=0;}
 private void box(GuiGraphics g,int x,int y,int w,int h,int fill,int border){g.fill(x+1,y,x+w-1,y+h,fill);g.fill(x,y+1,x+w,y+h-1,fill);g.fill(x+2,y,x+w-2,y+1,border);g.fill(x+2,y+h-1,x+w-2,y+h,border);g.fill(x,y+2,x+1,y+h-2,border);g.fill(x+w-1,y+2,x+w,y+h-2,border);}
 private boolean inside(int mx,int my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
 private void button(GuiGraphics g,int mx,int my,int x,int y,int w,int h,String label,boolean active,Runnable fn){if(w<=0)return;boolean hover=inside(mx,my,x,y,w,h);box(g,x,y,w,h,hover?0xff3d4b5e:active?0xff30434d:0xff26303f,active?accent():0xff455365);g.drawCenteredString(font,font.plainSubstrByWidth(label,w-5),x+w/2,y+(h-8)/2,active?accent():0xffe6edf7);hits.add(new Hit(x,y,w,h,fn));}
 private void clippedHit(int x,int y,int w,int h,Runnable action){int top=Math.max(y,areaTop()),bottom=Math.min(y+h,areaBottom());if(bottom>top)hits.add(new Hit(x,top,w,bottom-top,action));}
 private ItemStack icon(String i){return new ItemStack(switch(i){case "mine"->Items.DIAMOND_PICKAXE;case "factory"->Items.PISTON;case "farm"->Items.WHEAT;case "portal"->Items.ENDER_PEARL;case "star"->Items.NETHER_STAR;case "castle"->Items.BRICKS;case "compass"->Items.COMPASS;default->Items.OAK_DOOR;});}
 private void placeholder(GuiGraphics g,int x,int y,int w,int h,String d){
  int sky=d.equals("minecraft:the_nether")?0xff713b3c:d.equals("minecraft:the_end")?0xff302943:0xff35576b;
  int ground=d.equals("minecraft:the_nether")?0xff442a2d:d.equals("minecraft:the_end")?0xff8b826a:0xff38604f;
  g.fillGradient(x,y,x+w,y+h,sky,0xff242d3e);int step=Math.max(4,w/14);
  for(int a=0;a<w;a+=step){int ridge=(int)(h*.48+Math.sin(a*.12)*h*.13+Math.cos(a*.047)*h*.11);g.fill(x+a,y+ridge,x+Math.min(w,a+step),y+h,ground);}
  g.drawCenteredString(font,tr("no_photo"),x+w/2,y+h/2-3,0xffe4e6ed);
 }
 private void card(GuiGraphics g,Point p,int x,int y,int mx,int my){
  int w=cw(),ih=imageH(),h=cardH();boolean hover=inside(mx,my,x,y,w,h);
  box(g,x,y,w,h,hover?0xff2e3949:0xff222b39,hover?accent():0xff3b485b);
  ResourceLocation tex=NavigatorClient.texture(p);if(tex!=null){
   float s=Math.max((w-4)/320f,(ih-2)/180f);int drawW=Math.round(320*s),drawH=Math.round(180*s);int px=x+2+(w-4-drawW)/2,py=y+2+(ih-2-drawH)/2;
   g.enableScissor(x+2,y+2,x+w-2,y+ih);g.pose().pushPose();g.pose().translate(px,py,0);g.pose().scale(s,s,1);g.blit(tex,0,0,0,0,320,180,320,180);g.pose().popPose();g.disableScissor();
  }else placeholder(g,x+2,y+2,w-4,ih-2,p.dimension());
  g.fill(x+2,y+ih-16,x+w-2,y+ih,0xb51b2330);g.renderItem(icon(p.icon()),x+4,y+ih-18);
  g.drawString(font,font.plainSubstrByWidth(dimName(p.dimension()),w-47),x+23,y+ih-11,0xffe1e9f4);
  g.fill(x+w-23,y+5,x+w-5,y+22,0xdd19222d);g.drawCenteredString(font,p.favorite()?"★":"☆",x+w-14,y+9,p.favorite()?0xfff0cc75:0xffd0dbe8);
  clippedHit(x+w-25,y+3,23,21,()->NavigatorClient.action("favorite",warp,p.id()));
  int ty=y+ih+6;g.drawString(font,font.plainSubstrByWidth(p.name(),w-14),x+7,ty,0xfff2f5fb);
  g.drawString(font,font.plainSubstrByWidth(String.format(Locale.ROOT,"%.0f / %.0f / %.0f",p.x(),p.y(),p.z()),w-14),x+7,ty+12,0xffa4b3c8);
  if(!compact()&&!p.description().isBlank())g.drawString(font,font.plainSubstrByWidth(p.description(),w-14),x+7,ty+23,0xffbbc9d9);
  int by=y+h-19;box(g,x+5,by,w-32,17,0xff304751,accent());g.drawCenteredString(font,tr("teleport"),x+5+(w-32)/2,by+5,0xffd7f0e9);
  clippedHit(x+5,by,w-32,17,()->NavigatorClient.action("teleport",warp,p.id()));
  box(g,x+w-23,by,18,17,0xff303c4d,0xff536073);g.drawCenteredString(font,"…",x+w-14,by+4,0xffd6e0ef);
  clippedHit(x+w-23,by,18,17,()->minecraft.setScreen(new PointEditor(this,p,warp,false)));
 }
 @Override public void render(GuiGraphics g,int mx,int my,float pt){
  hits.clear();int x=l(),y=t(),w=w(),h=h();scroll=Math.clamp(scroll,0,maxScroll());
  float fade=Math.clamp((System.nanoTime()-opened)/180000000f,0f,1f);
  g.fill(0,0,width,height,((int)(135*fade)<<24)|0x101723);
  box(g,x,y,w,h,0xf518202d,0xff53627a);g.fillGradient(x+2,y+2,x+w-2,y+34,0xff303e52,0xff202a3a);
  g.renderItem(new ItemStack(Items.COMPASS),x+11,y+9);g.drawString(font,title,x+32,y+9,0xffeff5ff);g.drawString(font,"PLAYER UTILITIES  /  1.0.3",x+32,y+20,0xff9aacc2);
  button(g,mx,my,x+w-25,y+8,17,17,"×",false,this::onClose);
  int half=(w-32)/2;button(g,mx,my,x+12,y+36,half,18,text("homes"),!warp,()->switchTab(false));button(g,mx,my,x+16+half,y+36,half,18,text("warps"),warp,()->switchTab(true));
  List<String> dims=dimensions();int dw=Math.max(62,(w-54)/Math.min(5,dims.size())),slots=Math.max(1,(w-54)/dw);dimScroll=Math.clamp(dimScroll,0,Math.max(0,dims.size()-slots));
  button(g,mx,my,x+12,y+57,13,16,"‹",false,()->dimScroll--);for(int i=0;i<slots&&i+dimScroll<dims.size();i++){String d=dims.get(i+dimScroll);button(g,mx,my,x+28+i*dw,y+57,dw-3,16,dimName(d),dimension.equals(d),()->dim(d));}
  button(g,mx,my,x+w-25,y+57,13,16,"›",false,()->dimScroll++);
  button(g,mx,my,x+w-166,y+75,66,20,text("sort_"+sort),false,()->{sort=switch(sort){case "name"->"favorite";case "favorite"->"distance";default->"name";};scroll=0;});
  button(g,mx,my,x+w-96,y+75,36,20,"★",favoritesOnly,()->{favoritesOnly=!favoritesOnly;scroll=0;});
  button(g,mx,my,x+w-56,y+75,44,20,"↻",false,()->NavigatorClient.action("refresh",warp,Navigator.NONE));
  super.render(g,mx,my,pt);
  List<Point> rows=filtered();int cols=cols(),cw=cw(),ch=cardH();g.enableScissor(x+10,areaTop(),x+w-10,areaBottom());
  for(int i=0;i<rows.size();i++){int cx=x+12+(i%cols)*(cw+8),cy=areaTop()+(i/cols)*(ch+8)-scroll;if(cy+ch>areaTop()&&cy<areaBottom())card(g,rows.get(i),cx,cy,mx,my);}
  if(canEdit()&&!favoritesOnly&&search.getValue().isBlank()){
   int i=rows.size(),cx=x+12+(i%cols)*(cw+8),cy=areaTop()+(i/cols)*(ch+8)-scroll;
   if(cy+ch>areaTop()&&cy<areaBottom()){box(g,cx,cy,cw,ch,0xff283a43,accent());g.drawCenteredString(font,"+",cx+cw/2,cy+ch/2-19,accent());g.drawCenteredString(font,tr(warp?"new_warp":"new_home"),cx+cw/2,cy+ch/2-5,0xffe0f0eb);g.drawCenteredString(font,font.plainSubstrByWidth(text("take_photo"),cw-8),cx+cw/2,cy+ch/2+9,0xffa4b9bd);clippedHit(cx,cy,cw,ch,()->minecraft.setScreen(new PointEditor(this,null,warp,true)));}
  }else if(rows.isEmpty())g.drawCenteredString(font,tr("empty"),x+w/2,areaTop()+22,0xffa9b7cb);
  g.disableScissor();
  if(maxScroll()>0){int bar=areaBottom()-areaTop(),thumb=Math.max(12,bar*bar/(bar+maxScroll()));int yy=areaTop()+(int)((bar-thumb)*scroll/(double)maxScroll());g.fill(x+w-8,areaTop(),x+w-5,areaBottom(),0xff263241);g.fill(x+w-8,yy,x+w-5,yy+thumb,accent());}
  g.fill(x+12,areaBottom()+3,x+w-12,areaBottom()+4,0xff3f4c60);
  long total=state()==null?0:state().points().stream().filter(p->p.warp()==warp).count();String footer=warp?text("total",total):text("limit_count",total,state()==null?128:state().limit());
  if(!notice.isEmpty()&&System.currentTimeMillis()-noticeTime<5000)footer=text(notice);
  g.drawString(font,font.plainSubstrByWidth(footer,w-55),x+12,areaBottom()+12,0xffb7c8db);g.drawString(font,"ESC",x+w-31,areaBottom()+12,0xff77899f);
 }
 @Override public boolean mouseClicked(double mx,double my,int b){if(b==0){for(Hit hit:List.copyOf(hits))if(hit.has(mx,my)){hit.fn.run();return true;}}return super.mouseClicked(mx,my,b);}
 @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(y>=t()+57&&y<t()+74)dimScroll+=dy>0?-1:1;else scroll=Math.clamp(scroll+(dy>0?-34:34),0,maxScroll());return true;}
 @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}return super.keyPressed(key,scan,mods);}
 // Custom screen draws its own backdrop. Do not blur the foreground widgets.
 @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){}
 @Override public boolean isPauseScreen(){return false;}
}
