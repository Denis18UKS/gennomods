package com.denis.newdawn.chat;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.command.DeveloperMode;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.UUID;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class StoryChatNetwork{
 public record Message(UUID id,String speaker,String text,boolean thought,int color,int duration,int fade) implements CustomPacketPayload{
 public static final Type<Message> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("newdawn","story_chat_message"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Message> CODEC=StreamCodec.of((b,p)->{b.writeUUID(p.id);b.writeUtf(p.speaker,240);b.writeUtf(p.text,4096);b.writeBoolean(p.thought);b.writeInt(p.color);b.writeVarInt(p.duration);b.writeVarInt(p.fade);},b->new Message(b.readUUID(),b.readUtf(240),b.readUtf(4096),b.readBoolean(),b.readInt(),b.readVarInt(),b.readVarInt()));
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record Mode(boolean dev,int duration,int fade) implements CustomPacketPayload{
 public static final Type<Mode> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("newdawn","story_chat_mode"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Mode> CODEC=StreamCodec.of((b,p)->{b.writeBoolean(p.dev);b.writeVarInt(p.duration);b.writeVarInt(p.fade);},b->new Mode(b.readBoolean(),b.readVarInt(),b.readVarInt()));
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(PayloadRegistrar r){r.playToClient(Message.TYPE,Message.CODEC,(p,c)->c.enqueueWork(()->com.denis.newdawn.client.ClientStoryChat.receive(p)));r.playToClient(Mode.TYPE,Mode.CODEC,(p,c)->c.enqueueWork(()->com.denis.newdawn.client.ClientStoryChat.mode(p)));}
 public static void send(ServerPlayer p,String source,String text,boolean thought,int color,int ticks){if(text==null||text.isBlank())return;var s=StoryChatSettings.get(p.serverLevel());PacketDistributor.sendToPlayer(p,new Message(UUID.randomUUID(),StorySpeaker.resolve(p,source,null),text.substring(0,Math.min(4096,text.length())),thought,color&0xffffff,ticks>0?Math.min(7200,ticks):s.duration(),s.fade()));}
 public static void mode(ServerPlayer p){var s=StoryChatSettings.get(p.serverLevel());PacketDistributor.sendToPlayer(p,new Mode(DeveloperMode.shouldShowDetailedFeedback(p.getGameProfile().getName())&&p.hasPermissions(2),s.duration(),s.fade()));}
 @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)mode(p);}
}