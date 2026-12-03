package com.denis.newdawn.client;
import com.denis.newdawn.npc.DirectorNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
public final class DirectedLineScreen extends Screen{
 private final DirectorNetwork.LineView line;private boolean sent=false;
 public DirectedLineScreen(DirectorNetwork.LineView l){super(Component.literal(l.title()));line=l;}
 private void advance(int choice){if(!sent){sent=true;PacketDistributor.sendToServer(new DirectorNetwork.Packet("advance",line.token(),""+choice));}}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2;int n=line.choices().size();for(int i=0;i<n;i++){final int index=i;addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(line.choices().get(i),w-14)),b->advance(index)).bounds(x,height-8-(n-i)*22,w,20).build());}}
 @Override public boolean mouseClicked(double x,double y,int b){if(b==1&&line.choices().isEmpty()&&!line.auto()){advance(-1);return true;}return super.mouseClicked(x,y,b);}
 @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){int w=Math.min(480,width-16),x=(width-w)/2,n=line.choices().size(),h=Math.min(110,Math.max(52,height-n*22-20)),y=height-10-n*22-h;StoryWindowStyle.drawStoryPanel(g,x,y,w,h);g.drawString(font,font.plainSubstrByWidth(line.title(),w-28),x+14,y+10,StoryWindowStyle.PARCHMENT,false);int ty=y+32;for(var s:font.split(Component.literal(line.body()),w-28)){if(ty+font.lineHeight>y+h-17)break;g.drawString(font,s,x+14,ty,StoryWindowStyle.PARCHMENT_DIM,false);ty+=font.lineHeight+2;}if(n==0)g.drawString(font,sent?"Выполняются действия…":line.auto()?"Автоматическое продолжение":"ПКМ — продолжить",x+14,y+h-12,0xd7bfa1,false);super.render(g,mx,my,dt);}
 @Override public boolean shouldCloseOnEsc(){return false;}
 @Override public boolean isPauseScreen(){return false;}
}