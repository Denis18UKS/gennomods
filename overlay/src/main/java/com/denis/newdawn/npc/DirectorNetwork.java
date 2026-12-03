package com.denis.newdawn.npc;
import com.denis.newdawn.entity.StoryNpc;
import com.denis.newdawn.story.*;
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
public final class DirectorNetwork{
 public static final Gson JSON=new Gson();
 public record Packet(String op,String key,String json) implements CustomPacketPayload{
 public static final Type<Packet> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("newdawn","director"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Packet> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.op,32);b.writeUtf(p.key,128);b.writeUtf(p.json,60000);},b->new Packet(b.readUtf(32),b.readUtf(128),b.readUtf(60000)));
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public record Entry(String id,String name){}
 public record BindingLibrary(List<Entry> npcs,List<Entry> windows,String npc,List<DialogueData.Dialog> dialogs){}
 public record LineView(String token,String title,String body,List<String> choices,boolean auto){}
 public record SaveRequest(String id,String name,int mask){}
 public static void register(PayloadRegistrar r){r.playBidirectional(Packet.TYPE,Packet.CODEC,(v,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)handle(p,v);else com.denis.newdawn.client.DirectorClient.receive(v);}));}
 private static void send(ServerPlayer p,String op,String key,Object value){String json=JSON.toJson(value);if(json.length()>60000){p.sendSystemMessage(Component.literal("Слишком много данных для одного окна"));return;}PacketDistributor.sendToPlayer(p,new Packet(op,key,json));}
 public static void library(ServerPlayer p,String npc){if(!NpcNetwork.isAuthor(p))return;Map<String,String> all=new TreeMap<>();for(String id:RelationshipSavedData.get(p.serverLevel()).profileIds())all.put(id,id);for(var e:p.serverLevel().getAllEntities())if(e instanceof StoryNpc n)all.put(n.characterId(),n.getName().getString());if(!npc.isBlank()&&!all.containsKey(npc))npc="";var npcs=all.entrySet().stream().limit(512).map(e->new Entry(e.getKey(),e.getValue())).toList();var windows=StoryWindowSavedData.get(p.serverLevel()).all().stream().limit(512).map(w->new Entry(w.id().toString(),w.name())).toList();send(p,"library",npc,new BindingLibrary(npcs,windows,npc,npc.isBlank()?List.of():DialogueData.get(p.serverLevel()).list(npc)));}
 public static void checkpoints(ServerPlayer p){if(NpcNetwork.isAuthor(p))send(p,"checkpoints","",CheckpointData.get(p.serverLevel()).list());}
 public static void line(ServerPlayer p,StoryWindow w,String token,boolean auto){send(p,"line","",new LineView(token,w.title().isBlank()?w.name():w.title(),w.body(),w.choices().stream().map(StoryChoice::label).toList(),auto));}
 public static void lineClose(ServerPlayer p){send(p,"close","",null);}
 private static void handle(ServerPlayer p,Packet v){
 try{
 if(v.op.equals("advance")){DialogueRuntime.click(p,v.key,Integer.parseInt(v.json));return;}
 if(!NpcNetwork.isAuthor(p))return;
 var l=p.serverLevel();var d=DialogueData.get(l);
 switch(v.op){
 case "library"->library(p,v.key);
 case "save_dialog"->{if(!RelationshipSavedData.get(l).profileIds().contains(v.key))return;var dialog=JSON.fromJson(v.json,DialogueData.Dialog.class);DialogueData.validate(dialog);for(var line:dialog.lines())if(StoryWindowSavedData.get(l).get(UUID.fromString(line.window())).isEmpty())throw new IllegalArgumentException("Окно удалено");d.put(v.key,dialog);library(p,v.key);}
 case "delete_dialog"->{d.delete(v.key,v.json);library(p,v.key);}
 case "checkpoints"->checkpoints(p);
 case "checkpoint_create"->{CheckpointData.get(l).create(p,JSON.fromJson(v.json,SaveRequest.class).name());checkpoints(p);}
 case "checkpoint_copy"->{var req=JSON.fromJson(v.json,SaveRequest.class);CheckpointData.get(l).copy(req.id(),req.name());checkpoints(p);}
 case "checkpoint_delete"->{CheckpointData.get(l).delete(v.key);checkpoints(p);}
 case "checkpoint_load"->{var req=JSON.fromJson(v.json,SaveRequest.class);int n=CheckpointData.get(l).restore(p,req.id(),req.mask()&15);p.sendSystemMessage(Component.literal("Сохранение загружено. NPC восстановлено: "+n));checkpoints(p);}
 default->{}
 }
 }catch(RuntimeException e){p.sendSystemMessage(Component.literal("NewDawn: "+e.getMessage()));}
 }
}