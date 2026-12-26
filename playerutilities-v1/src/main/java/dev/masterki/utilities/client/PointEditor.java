package dev.masterki.utilities.client;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import dev.masterki.utilities.*;
import static dev.masterki.utilities.NavigatorNetwork.*;
final class PointEditor extends Screen{
 private final NavigatorScreen back;private final Point point;private final boolean warp,creating;private boolean confirm;private EditBox name,description;private int icon;
 private static final String[] ICONS={"home","compass","mine","factory","farm","portal","star","castle"};
 PointEditor(NavigatorScreen back,Point point,boolean warp,boolean creating){super(NavigatorScreen.tr(creating?"new_point":"edit_point"));this.back=back;this.point=point;this.warp=warp;this.creating=creating;icon=warp?1:0;if(point!=null)for(int i=0;i<ICONS.length;i++)if(ICONS[i].equals(point.icon()))icon=i;}
 private Component tr(String s,Object...a){return NavigatorScreen.tr(s,a);}
 private int w(){return Math.min(290,width-16);}private int x(){return (width-w())/2;}private int y(){return Math.max(3,(height-panelH())/2);}
 private int panelH(){return Math.min(214,height-6);}
 private int py(int normal){return y()+Math.round(normal*panelH()/214f);}
 private int bh(){return Math.min(19,Math.max(12,panelH()/11));}
 private boolean allowed(){return !warp||NavigatorClient.state!=null&&NavigatorClient.state.admin();}
 private void btn(String key,int x,int y,int w,Runnable fn){addRenderableWidget(Button.builder(tr(key),b->fn.run()).bounds(x,y,w,bh()).build());}
 @Override protected void init(){
  int x=x(),y=y(),w=w();if(!allowed()){btn("back",x+8,py(172),w-16,this::onClose);return;}
  String n=name==null?(point==null?"":point.name()):name.getValue(),d=description==null?(point==null?"":point.description()):description.getValue();
  name=new EditBox(font,x+12,py(42),w-24,bh(),tr("name"));name.setMaxLength(48);name.setValue(n);addRenderableWidget(name);
  description=new EditBox(font,x+12,py(77),w-24,bh(),tr("description"));description.setMaxLength(160);description.setValue(d);addRenderableWidget(description);
  addRenderableWidget(Button.builder(tr("icon_"+ICONS[icon]),b->{icon=(icon+1)%ICONS.length;b.setMessage(tr("icon_"+ICONS[icon]));}).bounds(x+12,py(105),w-24,bh()).build());
  if(creating){btn("create_photo",x+12,py(132),w-24,()->photo("create"));btn("back",x+12,py(156),w-24,this::onClose);}
  else{int half=(w-28)/2;btn("save",x+12,py(132),half,()->send("edit"));btn("refresh_photo",x+16+half,py(132),half,()->photo("photo"));
   btn("relocate",x+12,py(155),half,()->photo("relocate"));btn(confirm?"confirm_delete":"delete",x+16+half,py(155),half,()->{if(confirm)send("delete");else{confirm=true;rebuildWidgets();}});btn("back",x+12,py(179),w-24,this::onClose);}
 }
 private Action payload(String op){return new Action(op,warp,point==null?Navigator.NONE:point.id(),name.getValue(),description.getValue(),ICONS[icon],new byte[0]);}
 private void send(String op){if(!allowed())return;NavigatorClient.send(payload(op));minecraft.setScreen(back);}
 private void photo(String op){if(!allowed()||op.equals("create")&&name.getValue().isBlank())return;NavigatorClient.photograph(back,payload(op));}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){
  g.fill(0,0,width,height,0xb0101723);int x=x(),y=y(),w=w();g.fill(x-1,y-1,x+w+1,y+panelH()+1,0xff65788d);g.fill(x,y,x+w,y+panelH(),0xff232e3d);g.fill(x,y,x+w,y+24,0xff34465c);
  g.drawCenteredString(font,title,x+w/2,y+8,0xffedf5ff);
  if(allowed()){g.drawString(font,tr("name"),x+12,py(30),0xffb9c9dd);g.drawString(font,tr("description"),x+12,py(65),0xffb9c9dd);}
  else if(point!=null){g.drawCenteredString(font,font.plainSubstrByWidth(point.name(),w-18),x+w/2,py(43),0xffedf5ff);int yy=py(62);for(var line:font.split(Component.literal(point.description()),w-24)){g.drawString(font,line,x+12,yy,0xffb9c9dd,false);yy+=11;if(yy>py(152))break;}}
  super.render(g,mx,my,partial);
 }
 @Override public void onClose(){minecraft.setScreen(back);}
 // Custom screen draws its own backdrop. Do not blur the foreground widgets.
 @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){}
 @Override public boolean isPauseScreen(){return false;}
}
