package dev.zunserz.amulets.client;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import dev.zunserz.amulets.*;
public final class GuideScreen extends Screen{
 private static final String[] CHAPTERS={"welcome","blank","press","shards","wear","powers","fusion","creator","ores","catalog"};
 private static final int CATALOG=CHAPTERS.length-1;
 private int chapter,offset,catalogPage;
 private GuideScreen(){super(Component.translatable("item.modularamulets.guide"));}
 public static void open(){Minecraft.getInstance().setScreen(new GuideScreen());}
 private Component tr(String id,Object... a){return Component.translatable("guide.modularamulets."+id,a);}
 private int panelW(){return Math.min(width-12,450);}
 private int panelH(){return Math.min(height-12,286);}
 private int left(){return (width-panelW())/2;}
 private int top(){return (height-panelH())/2;}
 private boolean wide(){return panelW()>=330;}
 private int navW(){return wide()?112:0;}
 private int contentX(){return left()+navW()+16;}
 private int contentW(){return panelW()-navW()-32;}
 private int contentTop(){return top()+48;}
 private int contentBottom(){return top()+panelH()-31;}
 private boolean hit(double x,double y,int l,int t,int w,int h){return x>=l&&x<l+w&&y>=t&&y<t+h;}
 private void select(int n){chapter=Math.clamp(n,0,CHAPTERS.length-1);offset=0;catalogPage=0;}
 private ItemStack icon(){return switch(chapter){
  case 1->new ItemStack(ModularAmulets.BLANK_GEM.get());case 2->new ItemStack(Items.ANVIL);
  case 3->new ItemStack(ModularAmulets.RUBY.get());case 4->new ItemStack(ModularAmulets.PENDANT.get());
  case 5->new ItemStack(ModularAmulets.AMETHYST.get());case 6->ModularAmulets.exampleComposite();
  case 7->new ItemStack(Items.WRITABLE_BOOK);case 8->new ItemStack(ModularAmulets.GEMS.getFirst().oreItem().get());case 9->new ItemStack(ModularAmulets.DIAMOND.get());default->new ItemStack(ModularAmulets.GUIDE.get());};}
 private java.util.List<FormattedCharSequence> textLines(){return font.split(tr(CHAPTERS[chapter]+".body"),Math.max(30,contentW()));}
 private int maxOffset(){return Math.max(0,textLines().size()-Math.max(1,(contentBottom()-contentTop()-31)/11));}
 private int perPage(){return Math.max(1,(contentBottom()-contentTop()-5)/38);}
 private int catalogPages(){return Math.max(1,(ModularAmulets.GEMS.size()+perPage()-1)/perPage());}
 private void move(int dir){if(chapter==CATALOG){int next=catalogPage+dir;if(next>=0&&next<catalogPages()){catalogPage=next;return;}}select(chapter+dir);}
 private void button(GuiGraphics g,int x,int y,int w,int h,String label,int mx,int my,boolean on){
  boolean over=hit(mx,my,x,y,w,h);int color=on?0xffead5a0:0xff9d835d;
  g.fill(x,y,x+w,y+h,over?0xff5d486d:0xff382c48);g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);
  g.drawCenteredString(font,font.plainSubstrByWidth(label,w-5),x+w/2,y+(h-8)/2,0xfff6e8cd);
 }
 @Override public void render(GuiGraphics g,int mx,int my,float pt){
  int l=left(),t=top(),w=panelW(),h=panelH(),cx=contentX(),cw=contentW();
  g.fill(0,0,width,height,0xa813101b);
  g.fill(l-2,t-2,l+w+2,t+h+2,0xff1d1528);g.fill(l,t,l+w,t+h,0xffb69762);
  g.fill(l+2,t+2,l+w-2,t+h-2,0xff34263f);
  g.fill(l+5,t+5,l+w-5,t+h-5,0xffe6d3ad);
  g.fill(l+5,t+5,l+w-5,t+31,0xff43334f);
  g.fill(l+5,t+30,l+w-5,t+32,0xffb99558);
  g.renderItem(new ItemStack(ModularAmulets.GUIDE.get()),l+10,t+9);
  g.drawString(font,font.plainSubstrByWidth(title.getString(),w-55),l+30,t+13,0xfff7e6bf);
  button(g,l+w-24,t+9,15,16,"×",mx,my,false);
  if(wide()){
   g.fill(l+5,t+32,l+navW(),t+h-6,0xff51405d);
   int row=Math.min(19,Math.max(10,(h-45)/CHAPTERS.length));
   for(int i=0;i<CHAPTERS.length;i++){
    int y=t+37+i*row;boolean sel=i==chapter,over=hit(mx,my,l+8,y,navW()-11,row);
    if(sel||over)g.fill(l+8,y,l+navW()-3,y+row-1,sel?0xff785c87:0xff63506e);
    if(sel)g.fill(l+8,y,l+10,y+row-1,0xffefcb83);
    g.drawString(font,font.plainSubstrByWidth(tr(CHAPTERS[i]+".title").getString(),navW()-19),l+13,y+(row-8)/2,sel?0xffffe8b6:0xffe4d7e8);
   }
  }
  g.drawString(font,font.plainSubstrByWidth(tr(CHAPTERS[chapter]+".title").getString(),cw),cx,t+36,0xff49314e,false);
  int y=contentTop();
  g.enableScissor(cx,y,cx+cw,contentBottom());
  if(chapter!=CATALOG){
   g.renderItem(icon(),cx,y+2);
   g.drawString(font,tr("chapter",chapter+1,CHAPTERS.length),cx+22,y+6,0xff846744,false);
   var lines=textLines();int yy=y+28;
   for(int i=offset;i<lines.size()&&yy+9<=contentBottom();i++,yy+=11)g.drawString(font,lines.get(i),cx,yy,0xff493b3f,false);
  }else{
   int n=perPage(),start=catalogPage*n;
   for(int j=0;j<n&&start+j<ModularAmulets.GEMS.size();j++){
    var gem=ModularAmulets.GEMS.get(start+j);ItemStack stack=new ItemStack(gem.item().get());
    int yy=y+j*38;g.fill(cx,yy,cx+cw,yy+35,(j%2==0?0xffdfcba6:0xffead8b8));
    g.renderItem(stack,cx+3,yy+7);
    g.drawString(font,font.plainSubstrByWidth(stack.getHoverName().getString(),cw-26),cx+24,yy+3,0xff49314e,false);
    g.drawString(font,tr("chance",gem.chance()),cx+24,yy+14,0xff7c573c,false);
    StringJoiner effects=new StringJoiner(", ");for(String id:gem.item().get().preset().keys())effects.add(SpecialNames.label(id).getString());
    g.drawString(font,font.plainSubstrByWidth(effects.toString(),cw-26),cx+24,yy+24,0xff56465b,false);
    if(hit(mx,my,cx,yy,cw,35)){g.disableScissor();g.renderTooltip(font,stack,mx,my);g.enableScissor(cx,y,cx+cw,contentBottom());}
   }
  }
  g.disableScissor();
  int by=t+h-24;button(g,cx,by,24,17,"‹",mx,my,false);button(g,cx+cw-24,by,24,17,"›",mx,my,false);
  String page=chapter==CATALOG?(catalogPage+1)+" / "+catalogPages():(chapter+1)+" / "+CHAPTERS.length;
  g.drawCenteredString(font,page,cx+cw/2,by+5,0xff5d435c);
  if(chapter!=CATALOG&&maxOffset()>0)g.fill(cx+cw-2,contentTop()+27+(int)((contentBottom()-contentTop()-35)*offset/(float)maxOffset()),cx+cw,contentTop()+33+(int)((contentBottom()-contentTop()-35)*offset/(float)maxOffset()),0xffad8858);
 }
 @Override public boolean mouseClicked(double x,double y,int b){if(b!=0)return false;int l=left(),t=top(),w=panelW(),h=panelH();
  if(hit(x,y,l+w-24,t+9,15,16)){onClose();return true;}
  if(wide()){int row=Math.min(19,Math.max(10,(h-45)/CHAPTERS.length));for(int i=0;i<CHAPTERS.length;i++)if(hit(x,y,l+8,t+37+i*row,navW()-11,row)){select(i);return true;}}
  if(hit(x,y,contentX(),t+h-24,24,17)){move(-1);return true;}
  if(hit(x,y,contentX()+contentW()-24,t+h-24,24,17)){move(1);return true;}
  return super.mouseClicked(x,y,b);
 }
 @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(chapter==CATALOG)catalogPage=Math.clamp(catalogPage+(vertical>0?-1:1),0,catalogPages()-1);else offset=Math.clamp(offset+(vertical>0?-3:3),0,maxOffset());return true;}
 @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_LEFT){move(-1);return true;}if(key==GLFW.GLFW_KEY_RIGHT){move(1);return true;}return super.keyPressed(key,scan,mods);}
 @Override public boolean isPauseScreen(){return false;}
}
