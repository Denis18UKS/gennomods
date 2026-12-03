package com.denis.newdawn.item;
import com.denis.newdawn.entity.StoryNpc;
import com.denis.newdawn.npc.NpcNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import java.util.*;
public final class RouteRecorder{
 private record Target(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,UUID npc){}
 private static final Map<ServerPlayer,Target> targets=new WeakHashMap<>();
 public static void select(ServerPlayer p,StoryNpc n){targets.put(p,new Target(p.level().dimension(),n.getUUID()));p.sendSystemMessage(Component.literal("Маршрут: возьми DEV управления NPC, Shift+ПКМ по поверхности — добавить точку. Обычный ПКМ — меню."));}
 public static boolean record(ServerPlayer p,BlockPos pos){if(!NpcNetwork.isAuthor(p))return false;var t=targets.get(p);if(t==null||!t.dimension.equals(p.level().dimension())||!(p.serverLevel().getEntity(t.npc) instanceof StoryNpc n)){p.sendSystemMessage(Component.literal("Сначала выбери NPC и включи запись маршрута."));return false;}if(n.points()>=128){p.sendSystemMessage(Component.literal("Лимит точек"));return false;}n.patrol(false);n.addPoint(pos);p.serverLevel().sendParticles(p,net.minecraft.core.particles.ParticleTypes.END_ROD,false,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,15,.2,.3,.2,.02);p.sendSystemMessage(Component.literal("Точка №"+n.points()+": "+pos.toShortString()));return true;}
}