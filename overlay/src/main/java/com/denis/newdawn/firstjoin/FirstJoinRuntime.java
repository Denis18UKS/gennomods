package com.denis.newdawn.firstjoin;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.network.FirstJoinReadyPayload;
import com.denis.newdawn.portal.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class FirstJoinRuntime{
 private record Run(List<PortalCommandTimeline.Scheduled> steps,int index){}
 private static final Map<MinecraftServer,Map<UUID,UUID>> WAITING=new WeakHashMap<>();
 private static final Map<MinecraftServer,Map<UUID,Run>> RUNNING=new WeakHashMap<>();
 public static void cancelAll(MinecraftServer s){WAITING.remove(s);RUNNING.remove(s);}
 @SubscribeEvent public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent e){if(!(e.getEntity() instanceof ServerPlayer p))return;var config=FirstJoinSavedData.get(p.serverLevel()).config();String name=p.getGameProfile().getName();if(!config.matchesPlayer(name)||config.completed(name))return;UUID token=UUID.randomUUID();WAITING.computeIfAbsent(p.serverLevel().getServer(),k->new HashMap<>()).put(p.getUUID(),token);PacketDistributor.sendToPlayer(p,new FirstJoinReadyPayload(token));}
 @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(!(e.getEntity() instanceof ServerPlayer p))return;var s=p.serverLevel().getServer();var w=WAITING.get(s);if(w!=null)w.remove(p.getUUID());var r=RUNNING.get(s);if(r!=null)r.remove(p.getUUID());}
 public static void ready(ServerPlayer p,UUID token){var server=p.serverLevel().getServer();var w=WAITING.get(server);if(w==null||!token.equals(w.get(p.getUUID())))return;w.remove(p.getUUID());var config=FirstJoinSavedData.get(p.serverLevel()).config();String name=p.getGameProfile().getName();if(!config.matchesPlayer(name)||config.completed(name))return;RUNNING.computeIfAbsent(server,k->new HashMap<>()).put(p.getUUID(),new Run(PortalCommandTimeline.schedule(config.commands(),server.getTickCount()),0));}
 @SubscribeEvent public static void tick(ServerTickEvent.Post e){var server=e.getServer();var runs=RUNNING.get(server);if(runs==null)return;for(UUID id:List.copyOf(runs.keySet())){var p=server.getPlayerList().getPlayer(id);Run r=runs.get(id);if(p==null||r==null){runs.remove(id);continue;}int i=r.index;while(i<r.steps.size()&&r.steps.get(i).dueTick()<=server.getTickCount()){var step=r.steps.get(i++);server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),step.command());if(!runs.containsKey(id))break;}if(!runs.containsKey(id))continue;if(i>=r.steps.size()){FirstJoinSavedData.get(p.serverLevel()).completeIfEligible(p.getGameProfile().getName());runs.remove(id);}else runs.put(id,new Run(r.steps,i));}if(runs.isEmpty())RUNNING.remove(server);}
}