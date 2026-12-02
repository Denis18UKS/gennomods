package com.denis.newdawn.client;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.entity.StoryNpc;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
public final class NpcPreviewScreen extends Screen{
 private final Screen previous;private final NpcNetwork.Assets assets;private StoryNpc entity;
 public NpcPreviewScreen(Screen p,NpcNetwork.Assets a){super(Component.literal("3D-предпросмотр"));previous=p;assets=a;}
 @Override protected void init(){if(entity==null&&Minecraft.getInstance().level!=null){entity=NewDawn.NPC.get().create(Minecraft.getInstance().level);if(entity!=null)entity.assets(assets.model(),assets.skin(),assets.animationFile(),assets.animationName());}addRenderableWidget(Button.builder(Component.literal("Назад"),b->onClose()).bounds(width/2-60,height-25,120,20).build());}
 @Override public void tick(){if(entity!=null)entity.tickCount++;}
 @Override public void render(GuiGraphics g,int mx,int my,float dt){super.render(g,mx,my,dt);g.drawCenteredString(font,title,width/2,8,0xffffff);if(entity!=null){int scale=Math.max(12,Math.min(64,(height-60)/3));InventoryScreen.renderEntityInInventoryFollowsMouse(g,width/2-80,25,width/2+80,height-35,scale,0f,mx,my,entity);}}
 @Override public void onClose(){Minecraft.getInstance().setScreen(previous);}
 @Override public boolean isPauseScreen(){return false;}
}