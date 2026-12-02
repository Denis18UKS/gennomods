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
 public static void register(RegisterPayloadHandlersEvent e){var r=e.registrar("1");r.playToServer(Up.TYPE,Up.CODEC,(m,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)handle(p,m.json);}));r.playToClient(Down.TYPE,Down.CODEC,(m,c)->c.enqueueWork(()->ClientState.receive(m.json)));}
 static Path path(MinecraftServer s){return s.getWorldPath(LevelResource.ROOT).resolve("dawnvision.json");}
 static Model.Library get(MinecraftServer s){if(owner!=s||library==null){owner=s;try{library=JSON.fromJson(Files.readString(path(s)),Model.Library.class);}catch(Exception e){library=new Model.Library();}if(library==null)library=new Model.Library();}return library;}
 static void save(MinecraftServer s)throws Exception{Path p=path(s),tmp=p.resolveSibling("dawnvision.json.tmp");Files.writeString(tmp,JSON.toJson(get(s)));Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}
 static void sync(MinecraftServer s){for(ServerPlayer p:s.getPlayerList().getPlayers())PacketDistributor.sendToPlayer(p,new Down(JSON.toJson(get(s))));}
 static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)PacketDistributor.sendToPlayer(p,new Down(JSON.toJson(get(p.getServer()))));}
 static void stop(ServerStoppedEvent e){owner=null;library=null;}
 static String id(){return UUID.randomUUID().toString().replace("-","");}
 static String name(String n){if(n==null||n.isBlank()||n.length()>80)throw new IllegalArgumentException("Введите название (до 80 символов)");return n.strip();}
 static Model.Surface surface(Model.Library l,String id){return l.surfaces.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Объект не найден"));}
 static Model.Point point(Model.Library l,String id){return l.points.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Точка не найдена"));}
 static void handle(ServerPlayer p,String text){
 if(!p.hasPermissions(2))return;MinecraftServer s=p.getServer();Model.Library l=get(s);
 try{Model.Request r=JSON.fromJson(text,Model.Request.class);switch(r.action){
 case "point"->{if(l.points.size()>=256)throw new IllegalArgumentException("Лимит точек");Model.Point q=new Model.Point();q.id=id();q.name=name(r.name);q.dimension=p.level().dimension().location().toString();q.x=p.getX();q.y=p.getEyeY();q.z=p.getZ();q.yaw=p.getYRot();q.pitch=p.getXRot();l.points.add(q);}
 case "create"->{if(l.surfaces.size()>=256)throw new IllegalArgumentException("Лимит объектов");if(r.a==null||r.b==null||r.a.length!=3||r.b.length!=3)throw new IllegalArgumentException("Выделите два угла");
 Geometry.Rect z=Geometry.Rect.of(r.a[0],r.a[1],r.a[2],r.b[0],r.b[1],r.b[2],r.face);boolean window="window".equals(r.kind);if(!window&&!"tv".equals(r.kind))throw new IllegalArgumentException("Неверный тип");
 ServerLevel lev=p.serverLevel();Block block=window?DawnVision.WINDOW.get():DawnVision.SCREEN.get();if(p.distanceToSqr(z.cx(),z.cy(),z.cz())>256*256)throw new IllegalArgumentException("Слишком далеко");
 for(int x=z.x1();x<=z.x2();x++)for(int y=z.y1();y<=z.y2();y++)for(int zz=z.z1();zz<=z.z2();zz++){BlockPos pos=new BlockPos(x,y,zz);if(!lev.hasChunkAt(pos)||!lev.getBlockState(pos).is(block))throw new IllegalArgumentException("Нет нужного блока: "+pos);}
 String dim=lev.dimension().location().toString();
 for(Model.Surface old:l.surfaces){var b=old.rect;if(old.dimension.equals(dim)&&z.x1()<=b.x2()&&z.x2()>=b.x1()&&z.y1()<=b.y2()&&z.y2()>=b.y1()&&z.z1()<=b.z2()&&z.z2()>=b.z1())throw new IllegalArgumentException("Область уже используется");}
 Model.Surface a=new Model.Surface();a.id=id();a.name=name(r.name);a.kind=r.kind;a.dimension=dim;a.rect=z;
 if(window){Model.Point q=point(l,r.point);a.point=q.id;createPortal(s,lev,a,q);}l.surfaces.add(a);}
 case "play"->{Model.Surface a=surface(l,r.id);if(!"tv".equals(a.kind))throw new IllegalArgumentException("Не телевизор");if(r.media==null||!r.media.matches("[a-zA-Z0-9_-]{1,100}\\.mp4"))throw new IllegalArgumentException("Нужно импортировать MP4");a.media=r.media;a.loop=r.loop;a.volume=Math.max(0,Math.min(1,r.volume));a.radius=Math.max(8,Math.min(256,r.radius));a.playing=true;a.start=System.currentTimeMillis();a.offset=0;}
 case "pause"->{Model.Surface a=surface(l,r.id);if(a.playing){a.offset+=Math.max(0,System.currentTimeMillis()-a.start)/1000d;a.playing=false;}}
 case "resume"->{Model.Surface a=surface(l,r.id);if(!a.media.isBlank()){a.start=System.currentTimeMillis();a.playing=true;}}
 case "stop"->{Model.Surface a=surface(l,r.id);a.playing=false;a.offset=0;}
 case "delete"->{Model.Surface a=surface(l,r.id);if(!a.portalTag.isBlank()){ServerLevel lev=s.getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(a.dimension)));if(lev!=null)s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withLevel(lev).withPermission(4).withSuppressedOutput(),"kill @e[tag="+a.portalTag+"]");}l.surfaces.remove(a);}
 case "deletePoint"->{if(l.surfaces.stream().anyMatch(a->a.point.equals(r.id)))throw new IllegalArgumentException("Точка используется");l.points.remove(point(l,r.id));}
 case "rename"->surface(l,r.id).name=name(r.name);
 case "sync"->{PacketDistributor.sendToPlayer(p,new Down(JSON.toJson(l)));return;}
 default->throw new IllegalArgumentException("Неизвестная операция");
 }save(s);sync(s);p.sendSystemMessage(Component.literal("Dawn Vision: сохранено"));
 }catch(Exception e){p.sendSystemMessage(Component.literal("Dawn Vision: "+e.getMessage()));}
 }
 static void createPortal(MinecraftServer s,ServerLevel lev,Model.Surface a,Model.Point p){
 var key=BuiltInRegistries.ENTITY_TYPE.keySet().stream().filter(k->k.getPath().equals("portal")&&(k.getNamespace().contains("immersive")||k.getNamespace().contains("imm_ptl"))).findFirst().orElseThrow(()->new IllegalArgumentException("Установите Immersive Portals CE"));
 Geometry.Rect r=a.rect;double normalYaw=Math.toDegrees(Math.atan2(r.nx(),-r.nz()));double angle=Math.toRadians(normalYaw-p.yaw)/2;double qy=Math.sin(angle),qw=Math.cos(angle);
 a.portalTag="dv_"+a.id;
 String nbt=String.format(Locale.ROOT,"{Tags:[\"%s\"],axisWX:%dd,axisWY:0d,axisWZ:%dd,axisHX:0d,axisHY:1d,axisHZ:0d,width:%dd,height:%dd,dimensionTo:\"%s\",destinationX:%fd,destinationY:%fd,destinationZ:%fd,rotationA:0d,rotationB:%fd,rotationC:0d,rotationD:%fd,scale:1d,teleportable:0b,interactable:0b,hasCrossPortalCollision:0b}",a.portalTag,-r.ux(),-r.uz(),r.width(),r.height(),p.dimension,p.x,p.y,p.z,qy,qw);
 String cmd=String.format(Locale.ROOT,"summon %s %f %f %f %s",key,r.cx(),r.cy(),r.cz(),nbt);s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withLevel(lev).withPermission(4).withSuppressedOutput(),cmd);if(lev.getEntities((net.minecraft.world.entity.Entity)null,new net.minecraft.world.phys.AABB(r.cx()-2,r.cy()-2,r.cz()-2,r.cx()+2,r.cy()+2,r.cz()+2),ent->ent.getTags().contains(a.portalTag)).isEmpty())throw new IllegalArgumentException("Не удалось создать виртуальное окно");
 }
}