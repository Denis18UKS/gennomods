package dev.masterki.utilities;
import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
public final class NavigatorNetwork{
 public static final int MAX_PHOTO=48000, MAX_POINTS=384;
 private static ResourceLocation id(String s){return ResourceLocation.fromNamespaceAndPath("playerutilities",s);}
 public record Point(UUID id,boolean warp,String name,String description,String icon,String dimension,double x,double y,double z,boolean favorite,long revision){}
 public record Action(String op,boolean warp,UUID id,String name,String description,String icon,byte[] photo) implements CustomPacketPayload{
  public static final Type<Action> TYPE=new Type<>(NavigatorNetwork.id("nav_action"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.op,24);b.writeBoolean(p.warp);b.writeUUID(p.id);b.writeUtf(p.name,48);b.writeUtf(p.description,160);b.writeUtf(p.icon,24);b.writeByteArray(p.photo);},b->new Action(b.readUtf(24),b.readBoolean(),b.readUUID(),b.readUtf(48),b.readUtf(160),b.readUtf(24),b.readByteArray(MAX_PHOTO)));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record State(boolean open,boolean warp,boolean admin,int limit,List<String> dimensions,List<Point> points,String message) implements CustomPacketPayload{
  public static final Type<State> TYPE=new Type<>(id("nav_state"));
  public static final StreamCodec<RegistryFriendlyByteBuf,State> CODEC=StreamCodec.of((b,p)->{
   b.writeBoolean(p.open);b.writeBoolean(p.warp);b.writeBoolean(p.admin);b.writeVarInt(p.limit);b.writeUtf(p.message,100);
   b.writeVarInt(p.dimensions.size());for(String s:p.dimensions)b.writeUtf(s,128);
   b.writeVarInt(p.points.size());for(Point q:p.points){b.writeUUID(q.id);b.writeBoolean(q.warp);b.writeUtf(q.name,48);b.writeUtf(q.description,160);b.writeUtf(q.icon,24);b.writeUtf(q.dimension,128);b.writeDouble(q.x);b.writeDouble(q.y);b.writeDouble(q.z);b.writeBoolean(q.favorite);b.writeLong(q.revision);}
  },b->{
   boolean open=b.readBoolean(),warp=b.readBoolean(),admin=b.readBoolean();int limit=b.readVarInt();String message=b.readUtf(100);
   int n=b.readVarInt();if(n<0||n>1024)throw new IllegalArgumentException("dimensions");List<String> dims=new ArrayList<>();for(int i=0;i<n;i++)dims.add(b.readUtf(128));
   n=b.readVarInt();if(n<0||n>MAX_POINTS)throw new IllegalArgumentException("points");List<Point> points=new ArrayList<>();
   for(int i=0;i<n;i++)points.add(new Point(b.readUUID(),b.readBoolean(),b.readUtf(48),b.readUtf(160),b.readUtf(24),b.readUtf(128),b.readDouble(),b.readDouble(),b.readDouble(),b.readBoolean(),b.readLong()));
   return new State(open,warp,admin,limit,List.copyOf(dims),List.copyOf(points),message);
  });
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record Photo(UUID id,long revision,byte[] bytes) implements CustomPacketPayload{
  public static final Type<Photo> TYPE=new Type<>(NavigatorNetwork.id("nav_photo"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Photo> CODEC=StreamCodec.of((b,p)->{b.writeUUID(p.id);b.writeLong(p.revision);b.writeByteArray(p.bytes);},b->new Photo(b.readUUID(),b.readLong(),b.readByteArray(MAX_PHOTO)));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(RegisterPayloadHandlersEvent e){
  var r=e.registrar("1");
  r.playToServer(Action.TYPE,Action.CODEC,(p,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer s)Navigator.action(s,p);}));
  r.playToClient(State.TYPE,State.CODEC,(p,c)->c.enqueueWork(()->dev.masterki.utilities.client.NavigatorClient.receive(p)));
  r.playToClient(Photo.TYPE,Photo.CODEC,(p,c)->c.enqueueWork(()->dev.masterki.utilities.client.NavigatorClient.receivePhoto(p)));
 }
}
