package com.denis.newdawn.npc;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.entity.StoryNpc;
import com.denis.newdawn.story.*;
import com.denis.newdawn.portal.PortalCommandRuntime;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.util.*;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class DialogueRuntime{
 private static final Map<MinecraftServer,Map<UUID,Run>> RUNS=new WeakHashMap<>();
 private static final Map<MinecraftServer,Set<String>> NEAR=new WeakHashMap<>();
 private static Map<UUID,Run> runs(MinecraftServer s){return RUNS.computeIfAbsent(s,k->new HashMap<>());}
 private static final class Run{
 final StoryNpc npc;final DialogueData.Dialog dialog;int line=0,phase=0;DialogueActions.Queue queue;long shown;boolean advance,actionDone;String token="";StoryWindow window;
 Run(StoryNpc n,DialogueData.Dialog d,long t){npc=n;dialog=d;queue=new DialogueActions.Queue(d.before(),t);}
 }
 public static boolean active(ServerPlayer p){return runs(p.serverLevel().getServer()).containsKey(p.getUUID());}
 public static boolean trigger(ServerPlayer p,String npc,String event){
 if(active(p))return true;
 StoryNpc n=null;for(var e:p.serverLevel().getAllEntities())if(e instanceof StoryNpc x&&x.characterId().equals(npc)){n=x;break;}
 if(n==null)return false;return trigger(p,n,event);
 }
 private static boolean trigger(ServerPlayer p,StoryNpc n,String event){
 var server=p.serverLevel().getServer();if(active(p))return true;if(runs(server).values().stream().anyMatch(r->r.npc==n))return false;
 var progress=StoryProgress.get(p.serverLevel());
 var found=DialogueData.get(p.serverLevel()).list(n.characterId()).stream().filter(d->d.trigger().equals(event)&&(!event.equals("proximity")||n.distanceToSqr(p)<=d.radius()*d.radius())&&(!d.once()||!progress.flag(p.getUUID(),key(n,d)))&&StoryScenario.matches(d.condition(),new StoryEvents.Context(p,n.characterId(),event))).sorted(Comparator.comparingInt(DialogueData.Dialog::priority).reversed().thenComparing(DialogueData.Dialog::id)).findFirst();
 if(found.isEmpty())return false; n.patrol(false);runs(server).put(p.getUUID(),new Run(n,found.get(),server.getTickCount()));return true;
 }
 private static String key(StoryNpc n,DialogueData.Dialog d){return "dialogue."+n.characterId()+"."+d.id();}
 public static void click(ServerPlayer p,String token,int choice){
 Run r=runs(p.serverLevel().getServer()).get(p.getUUID());if(r==null||r.phase!=2||!r.token.equals(token)||r.advance)return;
 if(r.window.type()==StoryWindowType.CHOICE){if(choice<0||choice>=r.window.choices().size())return;PortalCommandRuntime.queue(p.serverLevel(),p,r.window.choices().get(choice).commands());}
 else if(choice!=-1||!r.dialog.lines().get(r.line).mode().equals("click"))return;
 r.advance=true;
 }
 public static void cancel(MinecraftServer s){for(var id:List.copyOf(runs(s).keySet())){var p=s.getPlayerList().getPlayer(id);if(p!=null)close(p,runs(s).get(id));}runs(s).clear();NEAR.remove(s);}
 private static void close(ServerPlayer p,Run r){r.npc.cancelSceneAnimation();r.npc.getNavigation().stop();DirectorNetwork.lineClose(p);}
 @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p){Run r=runs(p.serverLevel().getServer()).remove(p.getUUID());if(r!=null){r.npc.cancelSceneAnimation();r.npc.getNavigation().stop();}}}
 @SubscribeEvent public static void tick(ServerTickEvent.Post e){
 var s=e.getServer();long now=s.getTickCount();var map=runs(s);
 for(var id:List.copyOf(map.keySet())){var p=s.getPlayerList().getPlayer(id);var r=map.get(id);if(r==null)continue;if(p==null||r.npc.isRemoved()||p.level()!=r.npc.level()){if(p!=null)close(p,r);map.remove(id);continue;}try{step(p,r,now,map);}catch(RuntimeException ex){close(p,r);map.remove(id);org.slf4j.LoggerFactory.getLogger(DialogueRuntime.class).warn("Dialogue stopped",ex);}}
 if(now%10==0){Set<String> current=new HashSet<>();Set<String> old=NEAR.getOrDefault(s,Set.of());for(var p:s.getPlayerList().getPlayers())for(var ent:p.serverLevel().getEntitiesOfClass(StoryNpc.class,p.getBoundingBox().inflate(32))){if(NpcNetwork.isAuthor(p))continue;double max=DialogueData.get(p.serverLevel()).list(ent.characterId()).stream().filter(d->d.trigger().equals("proximity")).mapToDouble(DialogueData.Dialog::radius).max().orElse(0);if(max>0&&ent.distanceToSqr(p)<=max*max){String k=p.getUUID()+"/"+ent.getUUID();current.add(k);if(!old.contains(k)&&!active(p))trigger(p,ent,"proximity");}}NEAR.put(s,current);}
 }
 private static void step(ServerPlayer p,Run r,long now,Map<UUID,Run> map){
 var line=r.dialog.lines().get(r.line);
 switch(r.phase){
 case 0->{if(r.queue.tick(p,r.npc,now)){r.phase=1;r.queue=new DialogueActions.Queue(line.before(),now);}}
 case 1->{if(r.queue.tick(p,r.npc,now)){r.window=StoryWindowSavedData.get(p.serverLevel()).get(UUID.fromString(line.window())).orElseThrow();r.phase=2;r.shown=now;r.advance=false;r.actionDone=false;r.token=UUID.randomUUID().toString();r.queue=new DialogueActions.Queue(line.during(),now);DirectorNetwork.line(p,r.window,r.token,line.mode().equals("auto"));}}
 case 2->{r.actionDone=r.queue.tick(p,r.npc,now);if(r.actionDone&&(r.advance||(r.window.type()!=StoryWindowType.CHOICE&&line.mode().equals("auto")&&now-r.shown>=Math.max(1,line.ticks())))){r.phase=3;r.queue=new DialogueActions.Queue(line.after(),now);DirectorNetwork.lineClose(p);}}
 case 3->{if(r.queue.tick(p,r.npc,now)){if(r.line+1<r.dialog.lines().size()){r.line++;r.phase=1;r.queue=new DialogueActions.Queue(r.dialog.lines().get(r.line).before(),now);}else{r.phase=4;r.queue=new DialogueActions.Queue(r.dialog.after(),now);}}}
 case 4->{if(r.queue.tick(p,r.npc,now)){StoryProgress.get(p.serverLevel()).flag(p.getUUID(),key(r.npc,r.dialog),true);map.remove(p.getUUID());DirectorNetwork.lineClose(p);StoryEvents.emit(p,r.npc.characterId(),"dialogue.finished."+r.dialog.id());}}
 }
 }
}