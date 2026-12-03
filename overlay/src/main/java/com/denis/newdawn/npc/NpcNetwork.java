package com.denis.newdawn.npc;
import com.denis.newdawn.command.DeveloperMode;
import com.denis.newdawn.entity.StoryNpc;
import com.google.gson.Gson;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.*;
public final class NpcNetwork{
 private static final Gson GSON=new Gson();
 public record Data(String operation,int entity,String json) implements CustomPacketPayload{
 public static final Type<Data> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("newdawn","npc_editor"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Data> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.operation,32);b.writeVarInt(p.entity);b.writeUtf(p.json,48000);},b->new Data(b.readUtf(32),b.readVarInt(),b.readUtf(48000)));
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record Entry(int entity,String id,String name){}
 public record RouteForm(List<RoutePoint> points,boolean loop,boolean running,int x,int y,int z){}
 public static RouteForm decodeRoute(String s){return GSON.fromJson(s,RouteForm.class);}
 public static String encodeRoute(RouteForm f){return GSON.toJson(f);}
 private static void route(ServerPlayer p,StoryNpc n){var b=p.blockPosition();PacketDistributor.sendToPlayer(p,new Data("route_editor",n.getId(),encodeRoute(new RouteForm(n.waypoints(),n.routeLoop(),n.routeRunning(),b.getX(),b.getY(),b.getZ()))));}
 public record Library(List<Entry> entries){}
 public record History(String player,int attitude,int trust,boolean betrayed,List<RelationshipState.Event> events){}
 public record Assets(String model,String skin,String animationFile,String animationName){}
 public record Form(String id,String name,String description,int kindness,int trustfulness,int resentment,int initialAttitude,int initialTrust,boolean forgive,String rules,int points,boolean invulnerable){}
 public static boolean isAuthor(ServerPlayer p){return p.hasPermissions(2)&&DeveloperMode.shouldShowDetailedFeedback(p.getGameProfile().getName());}
 public static void register(PayloadRegistrar r){r.playBidirectional(Data.TYPE,Data.CODEC,(v,c)->{c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)handle(p,v);else if(v.operation.equals("show"))com.denis.newdawn.client.NpcEditor.open(v);else if(v.operation.equals("assets"))com.denis.newdawn.client.NpcAssetScreen.open(v);else if(v.operation.equals("scenario"))com.denis.newdawn.client.NpcScenarioScreen.open(v);else if(v.operation.equals("library"))com.denis.newdawn.client.NpcLibraryScreen.open(v);else if(v.operation.equals("history"))com.denis.newdawn.client.NpcHistoryScreen.open(v);else if(v.operation.equals("route_editor"))com.denis.newdawn.client.RouteEditor.open(v);});});}
 public static void open(ServerPlayer p,StoryNpc n){if(!isAuthor(p))return;var x=RelationshipSavedData.get(p.serverLevel()).profile(n.characterId());var t=x.traits();StringBuilder b=new StringBuilder();x.reactions().forEach((k,v)->b.append(k).append(" ").append(v.attitudeDelta()).append(" ").append(v.trustDelta()).append(" ").append(v.seriousBetrayal()).append("\n"));var f=new Form(n.characterId(),n.getName().getString(),x.description(),t.getOrDefault("kindness",50),t.getOrDefault("trustfulness",50),t.getOrDefault("resentment",50),t.getOrDefault("initial_attitude",50),t.getOrDefault("initial_trust",50),x.canForgiveBetrayal(),b.toString(),n.points(),n.isInvulnerable());String json=GSON.toJson(f);if(json.length()<=24000)PacketDistributor.sendToPlayer(p,new Data("show",n.getId(),json));}
 public static Form decode(String s){return GSON.fromJson(s,Form.class);}
 public static String encode(Form f){return GSON.toJson(f);}
 public static Assets decodeAssets(String s){return GSON.fromJson(s,Assets.class);}
 public static String encodeAssets(Assets a){return GSON.toJson(a);}
 private static boolean valid(String name,String suffix){return name!=null&&(name.isEmpty()||(name.length()<=200&&name.endsWith(suffix)&&name.matches("[a-z0-9_./-]+")&&!name.startsWith("/")&&!name.contains("..")));}
 private static int limit(int n){return Math.max(0,Math.min(100,n));}
 public static Library decodeLibrary(String json){return GSON.fromJson(json,Library.class);}
 public static History decodeHistory(String json){return GSON.fromJson(json,History.class);}
 public static void library(ServerPlayer p){if(!isAuthor(p))return;List<Entry> entries=new ArrayList<>();for(var e:p.serverLevel().getAllEntities())if(e instanceof StoryNpc n&&entries.size()<256)entries.add(new Entry(n.getId(),n.characterId(),n.getName().getString()));entries.sort(java.util.Comparator.comparing(Entry::id));PacketDistributor.sendToPlayer(p,new Data("library",0,GSON.toJson(new Library(entries))));}
 private static boolean unique(ServerPlayer p,String id){if(!id.matches("[a-zA-Z0-9_.:-]{1,48}")||RelationshipSavedData.get(p.serverLevel()).profileIds().contains(id))return false;for(var l:p.serverLevel().getServer().getAllLevels())for(var e:l.getAllEntities())if(e instanceof StoryNpc n&&n.characterId().equals(id))return false;return true;}
 public static boolean create(ServerPlayer p,String id,StoryNpc original){if(!isAuthor(p)||!unique(p,id)){p.sendSystemMessage(Component.literal("NPC: идентификатор уже существует или недопустим"));return false;}StoryNpc n=com.denis.newdawn.NewDawn.NPC.get().create(p.serverLevel());if(n==null)return false;n.characterId(id);n.setCustomName(Component.literal(original==null?id:original.getName().getString()+" (копия)"));n.setCustomNameVisible(true);n.moveTo(p.getX(),p.getY(),p.getZ(),p.getYRot(),0);var d=RelationshipSavedData.get(p.serverLevel());d.putProfile(id,original==null?d.profile(id):d.profile(original.characterId()));if(original!=null){n.assets(original.model(),original.skin(),original.animationFile(),original.animationName());n.setInvulnerable(original.isInvulnerable());n.setRoute(original.waypoints(),original.routeLoop());var progress=StoryProgress.get(p.serverLevel());progress.scenario(id,progress.scenario(original.characterId()));}if(!p.serverLevel().addFreshEntity(n))return false;open(p,n);return true;}
 private static void handle(ServerPlayer p,Data v){
 if(!isAuthor(p))return;
 if(v.operation.equals("library")){library(p);return;}
 if(v.operation.equals("create")){create(p,v.json,null);return;}
 if(!(p.serverLevel().getEntity(v.entity) instanceof StoryNpc n)||p.distanceToSqr(n)>65536)return;
 try{switch(v.operation){
 case "edit"->{open(p,n);return;}
 case "copy"->{create(p,v.json,n);return;}
 case "history"->{var other=p.serverLevel().getServer().getPlayerList().getPlayerByName(v.json);if(other==null){p.sendSystemMessage(Component.literal("Игрок должен быть в сети"));return;}var s=RelationshipSavedData.get(p.serverLevel()).state(n.characterId(),other.getUUID());String encoded=GSON.toJson(new History(other.getGameProfile().getName(),s.attitude(),s.trust(),s.betrayed(),s.history().stream().skip(Math.max(0,s.history().size()-64)).toList()));if(encoded.length()<=24000)PacketDistributor.sendToPlayer(p,new Data("history",n.getId(),encoded));return;}
 case "save"->{Form f=decode(v.json);if(f.name==null||f.name.isBlank()||f.name.length()>80||f.description==null||f.description.length()>2000||f.rules==null||f.rules.length()>12000)throw new IllegalArgumentException("Неверные данные");Map<String,CharacterProfile.Reaction> reactions=new HashMap<>();for(String line:f.rules.split("\\R")){if(line.isBlank())continue;String[] a=line.trim().split("\\s+");if(a.length!=4||!a[0].matches("[a-zA-Z0-9_.:-]{1,128}")||!Set.of("true","false").contains(a[3]))throw new IllegalArgumentException("Правило: событие отношение доверие true/false");int x=Integer.parseInt(a[1]),y=Integer.parseInt(a[2]);if(Math.abs((long)x)>100||Math.abs((long)y)>100||reactions.size()>=128)throw new IllegalArgumentException("Предел правил или значений");reactions.put(a[0],new CharacterProfile.Reaction(x,y,Boolean.parseBoolean(a[3])));}
 var traits=new HashMap<>(RelationshipSavedData.get(p.serverLevel()).profile(n.characterId()).traits());traits.put("kindness",limit(f.kindness));traits.put("trustfulness",limit(f.trustfulness));traits.put("resentment",limit(f.resentment));traits.put("initial_attitude",Math.max(1,limit(f.initialAttitude)));traits.put("initial_trust",Math.max(1,limit(f.initialTrust)));RelationshipSavedData.get(p.serverLevel()).putProfile(n.characterId(),new CharacterProfile(f.description,traits,reactions,f.forgive));n.setCustomName(Component.literal(f.name));n.setCustomNameVisible(true);n.setInvulnerable(f.invulnerable);}
 case "scenario"->{PacketDistributor.sendToPlayer(p,new Data("scenario",n.getId(),StoryProgress.get(p.serverLevel()).scenario(n.characterId())));return;}
 case "save_scenario"->StoryProgress.get(p.serverLevel()).scenario(n.characterId(),v.json);
 case "assets"->{PacketDistributor.sendToPlayer(p,new Data("assets",n.getId(),GSON.toJson(new Assets(n.model(),n.skin(),n.animationFile(),n.animationName()))));return;}
 case "save_assets"->{Assets a=GSON.fromJson(v.json,Assets.class);if(!valid(a.model,".geo.json")||!valid(a.skin,".png")||!valid(a.animationFile,".animation.json")||a.animationName==null||a.animationName.length()>128||(!a.animationName.isEmpty()&&!a.animationName.matches("[a-zA-Z0-9_.:-]+")))throw new IllegalArgumentException("Invalid asset");n.assets(a.model,a.skin,a.animationFile,a.animationName);}
 case "route_editor"->{route(p,n);return;}
 case "save_route"->{var r=decodeRoute(v.json);n.setRoute(r.points(),r.loop());n.patrol(r.running());route(p,n);return;}
 case "route_record"->{com.denis.newdawn.item.RouteRecorder.select(p,n);return;}
 case "preview_route"->{var pts=n.route();for(int i=1;i<pts.size();i++){var a=pts.get(i-1);var b=pts.get(i);int steps=Math.min(32,Math.max(1,(int)Math.sqrt(a.distSqr(b))));for(int j=1;j<steps;j++){double q=(double)j/steps;p.serverLevel().sendParticles(p,net.minecraft.core.particles.ParticleTypes.END_ROD,false,a.getX()+.5+(b.getX()-a.getX())*q,a.getY()+.5+(b.getY()-a.getY())*q,a.getZ()+.5+(b.getZ()-a.getZ())*q,1,0,0,0,0);}}for(var point:pts)p.serverLevel().sendParticles(p,net.minecraft.core.particles.ParticleTypes.END_ROD,false,point.getX()+.5,point.getY()+.8,point.getZ()+.5,12,.2,.3,.2,0.01);return;}
 case "point"->n.addPoint(p.blockPosition());
 case "clear"->n.clearRoute();
 case "patrol"->n.patrol(true);
 case "stop"->n.patrol(false);
 case "delete"->{n.discard();return;}
 default->{return;}
 }open(p,n);}catch(RuntimeException e){p.sendSystemMessage(Component.literal("NPC: "+e.getMessage()));}
 }
}