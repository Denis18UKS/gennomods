package com.denis.newdawn.client;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
public final class NpcHistoryScreen extends Screen{
 private final int entity;private NpcNetwork.History history;private EditBox player;private int page;
 public NpcHistoryScreen(int id){super(Component.literal("Скрытые отношения и память"));entity=id;}
 public static void open(NpcNetwork.Data d){var s=new NpcHistoryScreen(d.entity());s.history=NpcNetwork.decodeHistory(d.json());Minecraft.getInstance().setScreen(s);}
 @Override protected void init(){int w=Math.min(480,width-16),x=(width-w)/2;player=new EditBox(font,x,24,w-85,20,Component.literal("Игрок"));player.setMaxLength(16);if(history!=null)player.setValue(history.player());addRenderableWidget(player);
 addRenderableWidget(Button.builder(Component.literal("История"),b->PacketDistributor.sendToServer(new NpcNetwork.Data("history",entity,player.getValue()))).bounds(x+w-80,24,80,20).build());
 addRenderableWidget(Button.builder(Component.literal("<"),b->page=Math.max(0,page-1)).bounds(x,height-24,30,20).build());addRenderableWidget(Button.builder(Component.literal(">"),b->{if(history!=null&&((page+1)*rows()<history.events().size()))page++;}).bounds(x+34,height-24,30,20).build());addRenderableWidget(Button.builder(Component.literal("Назад"),b->PacketDistributor.sendToServer(new NpcNetwork.Data("edit",entity,""))).bounds(x+68,height-24,w-68,20).build());}
 private int rows(){return Math.max(1,(height-92)/13);}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);int w=Math.min(480,width-16),x=(width-w)/2;g.drawCenteredString(font,title,width/2,8,0xffffff);if(history==null){g.drawString(font,"Введи ник игрока, который в сети.",x,50,0xdddddd);return;}g.drawString(font,"Отношение "+history.attitude()+"%; доверие "+history.trust()+"%"+(history.betrayed()?" | ПРЕДАТЕЛЬСТВО":""),x,50,0xe6e6fa);for(int i=0;i<rows()&&i+page*rows()<history.events().size();i++){var e=history.events().get(history.events().size()-1-(i+page*rows()));String line=e.action()+": "+e.oldAttitude()+" → "+e.newAttitude()+"; доверие "+e.oldTrust()+" → "+e.newTrust();g.drawString(font,font.plainSubstrByWidth(line,w),x,65+i*13,0xdddddd);}}
 @Override public boolean isPauseScreen(){return false;}
}