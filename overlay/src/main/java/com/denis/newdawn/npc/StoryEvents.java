package com.denis.newdawn.npc;
import net.minecraft.server.level.ServerPlayer;
import com.denis.newdawn.story.StoryWindowSavedData;
import com.denis.newdawn.network.NewDawnNetwork;
import java.util.*;
import java.util.function.*;
/** Server-thread API. Future integrations explicitly emit namespaced events; no optional mod dependency. */
public final class StoryEvents {
 public record Context(ServerPlayer player,String npc,String event){}
 private static final Map<String,Predicate<Context>> CONDITIONS=new HashMap<>();
 private static final List<Consumer<Context>> LISTENERS=new ArrayList<>();
 public static void registerCondition(String id,Predicate<Context> predicate){if(CONDITIONS.putIfAbsent(id,predicate)!=null)throw new IllegalArgumentException("Duplicate condition: "+id);}
 public static void subscribe(Consumer<Context> listener){LISTENERS.add(Objects.requireNonNull(listener));}
 public static boolean condition(String id,Context context){var p=CONDITIONS.get(id);return p!=null&&p.test(context);}
 public static RelationshipState emit(ServerPlayer p,String npc,String event){
 if(event==null||!event.matches("[a-zA-Z0-9_.:-]{1,128}"))throw new IllegalArgumentException("Invalid event");
 var d=RelationshipSavedData.get(p.serverLevel());var s=d.react(npc,p.getUUID(),event);
 var ctx=new Context(p,npc,event);for(var listener:List.copyOf(LISTENERS))listener.accept(ctx);
 return s;
 }
 public static void interact(ServerPlayer p,String npc){
 var s=emit(p,npc,"npc.interact");
 for(String key:List.of("dialog."+npc+"."+((s.attitude()>=70)?"friendly":(s.attitude()<30?"hostile":"neutral")),"dialog."+npc+".default")){
  var found=StoryWindowSavedData.get(p.serverLevel()).findByName(key);if(found.isPresent()){NewDawnNetwork.showStoryWindow(p,found.get());break;}
 }
 }
 public static boolean openIf(ServerPlayer p,String npc,int minimum,String name){
 if(RelationshipSavedData.get(p.serverLevel()).state(npc,p.getUUID()).attitude()<minimum)return false;
 var w=StoryWindowSavedData.get(p.serverLevel()).findByName(name);w.ifPresent(v->NewDawnNetwork.showStoryWindow(p,v));return w.isPresent();
 }
}