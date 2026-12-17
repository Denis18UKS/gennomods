package com.denis.newdawn.network;
import com.denis.newdawn.NewDawn;import com.denis.newdawn.story.StoryWindow;import net.minecraft.network.RegistryFriendlyByteBuf;import net.minecraft.network.codec.StreamCodec;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;import net.minecraft.resources.ResourceLocation;
public record ShowStoryWindowPayload(StoryWindow window,String speaker,boolean thought,int color) implements CustomPacketPayload{
 public ShowStoryWindowPayload(StoryWindow w){this(w,"default",false,0xB57EDC);}
 public static final Type<ShowStoryWindowPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(NewDawn.MOD_ID,"show_story_window"));
 public static final StreamCodec<RegistryFriendlyByteBuf,ShowStoryWindowPayload> STREAM_CODEC=StreamCodec.of((b,p)->{StoryWindowNetworkCodec.writeWindow(b,p.window());b.writeUtf(p.speaker(),240);b.writeBoolean(p.thought());b.writeInt(p.color());},b->new ShowStoryWindowPayload(StoryWindowNetworkCodec.readWindow(b),b.readUtf(240),b.readBoolean(),b.readInt()));
 @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}