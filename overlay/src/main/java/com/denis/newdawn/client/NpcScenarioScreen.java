package com.denis.newdawn.client;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
public final class NpcScenarioScreen extends Screen{
 private final int entity;private String text;private MultiLineEditBox editor;
 public static void open(NpcNetwork.Data d){Minecraft.getInstance().setScreen(new NpcScenarioScreen(d.entity(),d.json()));}
 private NpcScenarioScreen(int id,String s){super(Component.literal("Сценарии персонажа"));entity=id;text=s;}
 @Override protected void init(){int w=Math.min(520,width-12),x=(width-w)/2;editor=new MultiLineEditBox(font,x,48,w,Math.max(30,height-82),Component.literal("npc.interact | attitude>=70 | 0 | newdawn dialog open welcome @s"),Component.literal("Сценарии"));editor.setCharacterLimit(20000);editor.setValue(text);addRenderableWidget(editor);
 addRenderableWidget(Button.builder(Component.literal("Сохранить"),b->PacketDistributor.sendToServer(new NpcNetwork.Data("save_scenario",entity,editor.getValue()))).bounds(x,height-24,w/2,20).build());
 addRenderableWidget(Button.builder(Component.literal("Закрыть"),b->onClose()).bounds(x+w/2,height-24,w-w/2,20).build());}
 @Override public void resize(Minecraft mc,int w,int h){if(editor!=null)text=editor.getValue();super.resize(mc,w,h);}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,8,0xffffff);g.drawCenteredString(font,"событие | условие | тики | команда",width/2,23,0xe6e6fa);g.drawCenteredString(font,"* / AND / OR / NOT; attitude, trust, flag, rep, memory",width/2,35,0xdddddd);}
 @Override public boolean isPauseScreen(){return false;}
}