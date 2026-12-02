package dev.dawnvision;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.nio.file.*;
import java.util.*;
public final class Net {
 public static final Gson JSON=new Gson();
 private static Model.Library library;private static MinecraftServer owner;
 public record Up(String json) implements CustomPacketPayload{
 public static final Type<Up> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("dawnvision","up"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Up> CODEC=StreamCodec.composite(ByteBufCodecs.stringUtf8(12000),Up::json,Up::new);
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record Down(String json) implements CustomPacketPayload{
 public static final Type<Down> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("dawnvision","down"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Down> CODEC=StreamCodec.composite(ByteBufCodecs.stringUtf8(200000),Down::json,Down::new);
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record Snapshot(String point,byte[] data) implements CustomPacketPayload {
 public static final Type<Snapshot> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("dawnvision","window_snapshot"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Snapshot> CODEC=new StreamCodec<>() {
 public Snapshot decode(RegistryFriendlyByteBuf b){return new Snapshot(b.readUtf(64),b.readByteArray(950000));}
 public void encode(RegistryFriendlyByteBuf b,Snapshot s){b.writeUtf(s.point,64);b.writeByteArray(s.data);}
 };
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(RegisterPayloadHandlersEvent e){var r=e.registrar("3");r.playToServer(Up.TYPE,Up.CODEC,(m,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)handle(p,m.json);}));r.playToClient(Down.TYPE,Down.CODEC,(m,c)->c.enqueueWork(()->ClientState.receive(m.json)));r.playToClient(Snapshot.TYPE,Snapshot.CODEC,(m,c)->c.enqueueWork(()->ClientState.receiveSnapshot(m.point,m.data)));}
 static Path path(MinecraftServer s){return s.getWorldPath(LevelResource.ROOT).resolve("dawnvision.json");}
 static Model.Library get(MinecraftServer s){if(owner!=s||library==null){owner=s;try{library=JSON.fromJson(Files.readString(path(s)),Model.Library.class);}catch(Exception e){library=new Model.Library();}if(library==null)library=new Model.Library();}return library;}
 static void save(MinecraftServer s)throws Exception{Path p=path(s),tmp=p.resolveSibling("dawnvision.json.tmp");Files.writeString(tmp,JSON.toJson(get(s)));Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}
 static void sync(MinecraftServer s){for(ServerPlayer p:s.getPlayerList().getPlayers())PacketDistributor.sendToPlayer(p,new Down(JSON.toJson(get(s))));}
 static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)PacketDistributor.sendToPlayer(p,new Down(JSON.toJson(get(p.getServer()))));}
 static void stop(ServerStoppedEvent e){owner=null;library=null;ServerWindows.clear();}
 static String id(){return UUID.randomUUID().toString().replace("-","");}
 static String name(String n){if(n==null||n.isBlank()||n.length()>80)throw new IllegalArgumentException("Введите название (до 80 символов)");return n.strip();}
 static Model.Surface surface(Model.Library l,String id){return l.surfaces.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Объект не найден"));}
 static Model.Point point(Model.Library l,String id){return l.points.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Точка не найдена"));}
 static void handle(ServerPlayer p,String text){
 MinecraftServer s=p.getServer();Model.Library l=get(s);
 try{Model.Request r=JSON.fromJson(text,Model.Request.class);if(r==null||r.action==null)return;
 if("view".equals(r.action)){ServerWindows.request(p,l,r.id);return;}if(!p.hasPermissions(2))return;
 switch(r.action){
 case "point"->{if(l.points.size()>=256)throw new IllegalArgumentException("Лимит точек");Model.Point q=new Model.Point();q.id=id();q.name=name(r.name);q.dimension=p.level().dimension().location().toString();q.x=p.getX();q.y=p.getEyeY();q.z=p.getZ();q.yaw=p.getYRot();q.pitch=p.getXRot();l.points.add(q);}
 case "create"->{if(l.surfaces.size()>=256)throw new IllegalArgumentException("Лимит объектов");if(r.a==null||r.b==null||r.a.length!=3||r.b.length!=3)throw new IllegalArgumentException("Выделите два угла");
 Geometry.Rect z=Geometry.Rect.of(r.a[0],r.a[1],r.a[2],r.b[0],r.b[1],r.b[2],r.face);boolean window="window".equals(r.kind);if(!window&&!"tv".equals(r.kind))throw new IllegalArgumentException("Неверный тип");
 ServerLevel lev=p.serverLevel();Block block=window?DawnVision.WINDOW.get():DawnVision.SCREEN.get();if(p.distanceToSqr(z.cx(),z.cy(),z.cz())>256*256)throw new IllegalArgumentException("Слишком далеко");
 for(int x=z.x1();x<=z.x2();x++)for(int y=z.y1();y<=z.y2();y++)for(int zz=z.z1();zz<=z.z2();zz++){BlockPos pos=new BlockPos(x,y,zz);if(!lev.hasChunkAt(pos)||!lev.getBlockState(pos).is(block))throw new IllegalArgumentException("Нет нужного блока: "+pos);}
 String dim=lev.dimension().location().toString();
 for(Model.Surface old:l.surfaces){var b=old.rect;if(old.dimension.equals(dim)&&z.x1()<=b.x2()&&z.x2()>=b.x1()&&z.y1()<=b.y2()&&z.y2()>=b.y1()&&z.z1()<=b.z2()&&z.z2()>=b.z1())throw new IllegalArgumentException("Область уже используется");}
 Model.Surface a=new Model.Surface();a.id=id();a.name=name(r.name);a.kind=r.kind;a.dimension=dim;a.rect=z;
 if(window){Model.Point q=point(l,r.point);a.point=q.id;}l.surfaces.add(a);}
 case "play"->{Model.Surface a=surface(l,r.id);if(!"tv".equals(a.kind))throw new IllegalArgumentException("Не телевизор");if(r.media==null||!r.media.matches("[a-zA-Z0-9_-]{1,100}\\.mp4"))throw new IllegalArgumentException("Нужно импортировать MP4");a.media=r.media;a.loop=r.loop;a.volume=Math.max(0,Math.min(1,r.volume));a.radius=Math.max(8,Math.min(256,r.radius));a.playing=true;a.start=System.currentTimeMillis();a.offset=0;}
 case "pause"->{Model.Surface a=surface(l,r.id);if(a.playing){a.offset+=Math.max(0,System.currentTimeMillis()-a.start)/1000d;a.playing=false;}}
 case "resume"->{Model.Surface a=surface(l,r.id);if(!a.media.isBlank()){a.start=System.currentTimeMillis();a.playing=true;}}
 case "stop"->{Model.Surface a=surface(l,r.id);a.playing=false;a.offset=0;}
 case "delete"->{Model.Surface a=surface(l,r.id);l.surfaces.remove(a);for(var g:l.groups)g.members.remove(a.id);}
 case "groupCreate"->{if(l.groups.size()>=128)throw new IllegalArgumentException("Лимит групп");Model.Group g=new Model.Group();g.id=id();g.name=name(r.name);BroadcastGroups.setMembers(l,g,r.members);l.groups.add(g);}
 case "groupEdit"->{Model.Group g=BroadcastGroups.find(l,r.id);String title=name(r.name);BroadcastGroups.setMembers(l,g,r.members);g.name=title;}
 case "groupDelete"->l.groups.remove(BroadcastGroups.find(l,r.id));
 case "groupPlay"->BroadcastGroups.start(BroadcastGroups.members(l,BroadcastGroups.find(l,r.id)),r,System.currentTimeMillis());
 case "groupPause"->BroadcastGroups.pause(BroadcastGroups.members(l,BroadcastGroups.find(l,r.id)),System.currentTimeMillis());
 case "groupResume"->BroadcastGroups.resume(BroadcastGroups.members(l,BroadcastGroups.find(l,r.id)),System.currentTimeMillis());
 case "groupStop"->BroadcastGroups.stop(BroadcastGroups.members(l,BroadcastGroups.find(l,r.id)));
 case "deletePoint"->{if(l.surfaces.stream().anyMatch(a->a.point.equals(r.id)))throw new IllegalArgumentException("Точка используется");l.points.remove(point(l,r.id));}
 case "rename"->surface(l,r.id).name=name(r.name);
 case "sync"->{PacketDistributor.sendToPlayer(p,new Down(JSON.toJson(l)));return;}
 default->throw new IllegalArgumentException("Неизвестная операция");
 }save(s);sync(s);p.sendSystemMessage(Component.literal("Dawn Vision: сохранено"));
 }catch(Exception e){p.sendSystemMessage(Component.literal("Dawn Vision: "+e.getMessage()));}
 }
}
