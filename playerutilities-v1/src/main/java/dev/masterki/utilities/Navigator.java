package dev.masterki.utilities;
import java.util.*;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import static dev.masterki.utilities.NavigatorNetwork.*;
public final class Navigator{
 public static final UUID NONE=new UUID(0,0);
 public static final int HOME_LIMIT=128,WARP_LIMIT=256;
 private static final Set<String> ICONS=Set.of("home","compass","mine","factory","farm","portal","star","castle");
 private static final Map<ServerPlayer,Long> ACTION_TIME=new WeakHashMap<>(),PHOTO_TIME=new WeakHashMap<>();
 private static final class Entry{
  UUID id,owner;boolean warp;String name,description="",icon,dimension;double x,y,z;float yaw,pitch;long revision;byte[] photo=new byte[0];
  void locate(ServerPlayer p){dimension=p.level().dimension().location().toString();x=p.getX();y=p.getY();z=p.getZ();yaw=p.getYRot();pitch=p.getXRot();}
  Point point(boolean favorite){return new Point(id,warp,name,description,icon,dimension,x,y,z,favorite,revision);}
 }
 private static final class Store extends SavedData{
  final Map<UUID,Entry> entries=new LinkedHashMap<>();
  final Map<UUID,Set<UUID>> favorites=new HashMap<>();
  static Store of(ServerPlayer p){return p.server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new,Store::load),"playerutilities_navigator");}
  static Store load(CompoundTag root,HolderLookup.Provider lookup){
   Store s=new Store();ListTag rows=root.getList("Points",Tag.TAG_COMPOUND);
   for(int i=0;i<rows.size();i++){CompoundTag n=rows.getCompound(i);try{
    Entry e=new Entry();e.id=n.getUUID("Id");e.owner=n.getUUID("Owner");e.warp=n.getBoolean("Warp");e.name=n.getString("Name");e.description=n.getString("Description");e.icon=n.getString("Icon");e.dimension=n.getString("Dimension");e.x=n.getDouble("X");e.y=n.getDouble("Y");e.z=n.getDouble("Z");e.yaw=n.getFloat("Yaw");e.pitch=n.getFloat("Pitch");e.revision=n.getLong("Revision");e.photo=n.getByteArray("Photo");
    if(e.photo.length>MAX_PHOTO){e.photo=new byte[0];e.revision=0;}if(validName(e.name)&&e.description.length()<=160&&e.dimension.length()<=128&&ResourceLocation.tryParse(e.dimension)!=null&&Double.isFinite(e.x)&&Double.isFinite(e.y)&&Double.isFinite(e.z))s.entries.put(e.id,e);
   }catch(RuntimeException ignored){}}
   ListTag fav=root.getList("Favorites",Tag.TAG_COMPOUND);for(int i=0;i<fav.size();i++){var n=fav.getCompound(i);try{UUID owner=n.getUUID("Owner");Set<UUID> ids=new HashSet<>();ListTag list=n.getList("Ids",Tag.TAG_STRING);for(int j=0;j<list.size();j++)try{UUID id=UUID.fromString(list.getString(j));if(s.entries.containsKey(id))ids.add(id);}catch(RuntimeException ignored){}s.favorites.put(owner,ids);}catch(RuntimeException ignored){}}
   return s;
  }
  @Override public CompoundTag save(CompoundTag root,HolderLookup.Provider lookup){
   ListTag list=new ListTag();for(Entry e:entries.values()){CompoundTag n=new CompoundTag();n.putUUID("Id",e.id);n.putUUID("Owner",e.owner);n.putBoolean("Warp",e.warp);n.putString("Name",e.name);n.putString("Description",e.description);n.putString("Icon",e.icon);n.putString("Dimension",e.dimension);n.putDouble("X",e.x);n.putDouble("Y",e.y);n.putDouble("Z",e.z);n.putFloat("Yaw",e.yaw);n.putFloat("Pitch",e.pitch);n.putLong("Revision",e.revision);n.putByteArray("Photo",e.photo);list.add(n);}root.put("Points",list);
   ListTag fs=new ListTag();favorites.forEach((owner,ids)->{if(ids.isEmpty())return;CompoundTag n=new CompoundTag();n.putUUID("Owner",owner);ListTag l=new ListTag();ids.forEach(id->l.add(StringTag.valueOf(id.toString())));n.put("Ids",l);fs.add(n);});root.put("Favorites",fs);return root;
  }
 }
 private static boolean admin(ServerPlayer p){return p.hasPermissions(2);}
 private static boolean visible(ServerPlayer p,Entry e){return e!=null&&(e.warp||e.owner.equals(p.getUUID()));}
 private static boolean edit(ServerPlayer p,Entry e){return visible(p,e)&&(!e.warp||admin(p));}
 private static boolean validName(String s){return !s.isBlank()&&s.length()<=48&&s.codePoints().noneMatch(c->Character.isISOControl(c)||c==167);}
 private static String clean(String s){return s.strip().replaceAll("[\\p{Cntrl}§]","");}
 private static long count(Store s,ServerPlayer p,boolean warp){return s.entries.values().stream().filter(e->e.warp==warp&&visible(p,e)).count();}
 private static Entry byName(Store s,ServerPlayer p,boolean warp,String name){return s.entries.values().stream().filter(e->e.warp==warp&&visible(p,e)&&e.name.equalsIgnoreCase(name.strip())).findFirst().orElse(null);}
 public static void snapshot(ServerPlayer p,boolean open,boolean warp,String message){
  Store s=Store.of(p);Set<UUID> favorites=s.favorites.getOrDefault(p.getUUID(),Set.of());List<Point> rows=new ArrayList<>();for(Entry e:s.entries.values())if(visible(p,e)&&rows.size()<MAX_POINTS)rows.add(e.point(favorites.contains(e.id)));
  List<String> dims=new ArrayList<>();for(var level:p.server.getAllLevels()){String d=level.dimension().location().toString();if(d.length()<=128&&dims.size()<1024)dims.add(d);}dims.sort(String::compareTo);
  PacketDistributor.sendToPlayer(p,new State(open,warp,admin(p),HOME_LIMIT,dims,rows,message));
 }
 private static void reply(ServerPlayer p,boolean warp,String msg){snapshot(p,false,warp,msg);}
 private static boolean throttle(Map<ServerPlayer,Long> map,ServerPlayer p,long ms){long now=System.currentTimeMillis();if(now-map.getOrDefault(p,0L)<ms)return false;map.put(p,now);return true;}
 public static void action(ServerPlayer p,Action a){
  Store s=Store.of(p);Entry e=s.entries.get(a.id());
  if(a.op().equals("photo_get")){
   if(visible(p,e)&&e.photo.length>0&&throttle(PHOTO_TIME,p,90))PacketDistributor.sendToPlayer(p,new Photo(e.id,e.revision,e.photo));return;
  }
  if(a.op().equals("open")||a.op().equals("refresh")){if(throttle(ACTION_TIME,p,160))snapshot(p,a.op().equals("open"),a.warp(),"");return;}
  if(!throttle(ACTION_TIME,p,180)){reply(p,a.warp(),"slow");return;}
  String result="denied";
  try{
   switch(a.op()){
    case "create" -> result=create(p,a.warp(),a.name(),a.description(),a.icon(),a.photo());
    case "teleport" -> {if(visible(p,e))result=teleport(p,e);}
    case "favorite" -> {if(visible(p,e)){Set<UUID> ids=s.favorites.computeIfAbsent(p.getUUID(),k->new HashSet<>());if(!ids.remove(e.id))ids.add(e.id);s.setDirty();result="saved";}}
    case "delete" -> {if(edit(p,e)){s.entries.remove(e.id);s.favorites.values().forEach(x->x.remove(e.id));s.setDirty();result="deleted";}}
    case "edit" -> {if(edit(p,e)){String name=clean(a.name());Entry duplicate=byName(s,p,e.warp,name);if(!validName(name))result="bad_name";else if(duplicate!=null&&duplicate!=e)result="duplicate";else{e.name=name;e.description=clean(a.description());e.icon=ICONS.contains(a.icon())?a.icon():e.icon;s.setDirty();result="saved";}}}
    case "relocate" -> {if(edit(p,e)){byte[] photo=PhotoCodec.sanitize(a.photo());e.locate(p);e.photo=photo;e.revision=photo.length==0?0:Math.max(System.currentTimeMillis(),e.revision+1);s.setDirty();result="saved";}}
    case "photo" -> {if(edit(p,e)){if(!e.dimension.equals(p.level().dimension().location().toString())||p.distanceToSqr(e.x,e.y,e.z)>64)result="near";else{byte[] photo=PhotoCodec.sanitize(a.photo());if(photo.length==0)result="photo_error";else{e.photo=photo;e.revision=Math.max(System.currentTimeMillis(),e.revision+1);s.setDirty();result="saved";}}}}
   }
  }catch(Exception ex){result="photo_error";}
  reply(p,a.warp(),result);
 }
 private static String create(ServerPlayer p,boolean warp,String name,String description,String icon,byte[] raw)throws java.io.IOException{
  if(warp&&!admin(p))return "denied";name=clean(name);if(!validName(name))return "bad_name";
  Store s=Store.of(p);if(byName(s,p,warp,name)!=null)return "duplicate";if(count(s,p,warp)>=(warp?WARP_LIMIT:HOME_LIMIT))return "limit";
  byte[] photo=PhotoCodec.sanitize(raw);Entry e=new Entry();e.id=UUID.randomUUID();e.owner=p.getUUID();e.warp=warp;e.name=name;e.description=clean(description);e.icon=ICONS.contains(icon)?icon:warp?"compass":"home";e.locate(p);e.photo=photo;e.revision=photo.length==0?0:System.currentTimeMillis();s.entries.put(e.id,e);s.setDirty();return "created";
 }
 private static String teleport(ServerPlayer p,Entry e){
  ServerLevel level=p.server.getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(e.dimension)));
  if(level==null)return "dimension_missing";return p.teleportTo(level,e.x,e.y,e.z,Set.of(),e.yaw,e.pitch)?"teleported":"teleport_error";
 }
 private static int open(ServerPlayer p,boolean warp){snapshot(p,true,warp,"");return 1;}
 private static int commandCreate(ServerPlayer p,boolean warp,String name){try{String r=create(p,warp,name,"",warp?"compass":"home",new byte[0]);p.sendSystemMessage(Component.translatable("nav.playerutilities."+r));return r.equals("created")?1:0;}catch(Exception e){return 0;}}
 private static int commandDelete(ServerPlayer p,boolean warp,String name){Store s=Store.of(p);Entry e=byName(s,p,warp,name);if(!edit(p,e)){p.sendSystemMessage(Component.translatable("nav.playerutilities.denied"));return 0;}s.entries.remove(e.id);s.favorites.values().forEach(x->x.remove(e.id));s.setDirty();p.sendSystemMessage(Component.translatable("nav.playerutilities.deleted"));return 1;}
 private static int commandTp(ServerPlayer p,boolean warp,String name){Entry e=byName(Store.of(p),p,warp,name);String r=e==null?"not_found":teleport(p,e);p.sendSystemMessage(Component.translatable("nav.playerutilities."+r));return r.equals("teleported")?1:0;}
 public static void registerCommands(CommandDispatcher<CommandSourceStack> root){
  for(boolean warp:new boolean[]{false,true}){
   String singular=warp?"warp":"home";
   root.register(Commands.literal(singular+"s").executes(c->open(c.getSource().getPlayerOrException(),warp)));
   root.register(Commands.literal(singular).executes(c->open(c.getSource().getPlayerOrException(),warp)).then(Commands.argument("name",StringArgumentType.greedyString()).executes(c->commandTp(c.getSource().getPlayerOrException(),warp,StringArgumentType.getString(c,"name")))));
   root.register(Commands.literal("set"+singular).requires(s->!warp||s.hasPermission(2)).then(Commands.argument("name",StringArgumentType.greedyString()).executes(c->commandCreate(c.getSource().getPlayerOrException(),warp,StringArgumentType.getString(c,"name")))));
   root.register(Commands.literal("del"+singular).requires(s->!warp||s.hasPermission(2)).then(Commands.argument("name",StringArgumentType.greedyString()).executes(c->commandDelete(c.getSource().getPlayerOrException(),warp,StringArgumentType.getString(c,"name")))));
  }
 }
}
