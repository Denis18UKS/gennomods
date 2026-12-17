package com.denis.newdawn.mixin;
import com.denis.newdawn.client.ClientStoryChat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Hide the transcript, not the ChatScreen, its input, history, completion or packets. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin{
 @Inject(method="render",at=@At("HEAD"),cancellable=true)
 private void newdawn$hide(GuiGraphics g,int tick,int mouseX,int mouseY,boolean focused,CallbackInfo ci){if(ClientStoryChat.hideVanilla(focused))ci.cancel();}
}