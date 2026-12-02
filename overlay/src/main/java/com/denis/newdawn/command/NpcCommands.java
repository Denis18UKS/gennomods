package com.denis.newdawn.command;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.entity.StoryNpc;
import com.denis.newdawn.npc.*;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class NpcCommands{
 @SubscribeEvent public static void register(RegisterCommandsEvent e){
 var npc=Commands.literal("npc").requires(s->s.hasPermission(2));
 npc.then(Commands.literal("create").then(Commands.argument("id",StringArgumentType.word()).executes(c->{ServerPlayer p=c.getSource().getPlayerOrException();if(!NpcNetwork.isAuthor(p))return 0;StoryNpc n=NewDawn.NPC.get().create(p.serverLevel());if(n==null)return 0;n.characterId(StringArgumentType.getString(c,"id"));n.setCustomName(Component.literal(n.characterId()));n.setCustomNameVisible(true);n.moveTo(p.getX(),p.getY(),p.getZ(),p.getYRot(),0);p.serverLevel().addFreshEntity(n);NpcNetwork.open(p,n);return 1;})));
 npc.then(Commands.literal("event").then(Commands.argument("id",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("event",StringArgumentType.word()).executes(c->{StoryEvents.emit(EntityArgument.getPlayer(c,"player"),StringArgumentType.getString(c,"id"),StringArgumentType.getString(c,"event"));return 1;})))));
 npc.then(Commands.literal("dialogif").then(Commands.argument("id",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("minimum",IntegerArgumentType.integer(0,100)).then(Commands.argument("window",StringArgumentType.string()).executes(c->StoryEvents.openIf(EntityArgument.getPlayer(c,"player"),StringArgumentType.getString(c,"id"),IntegerArgumentType.getInteger(c,"minimum"),StringArgumentType.getString(c,"window"))?1:0))))));
 npc.then(Commands.literal("animate").then(Commands.argument("id",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("animation",StringArgumentType.word()).then(Commands.argument("ticks",IntegerArgumentType.integer(1,72000)).executes(c->{String id=StringArgumentType.getString(c,"id");var p=EntityArgument.getPlayer(c,"player");String name=StringArgumentType.getString(c,"animation");if(!name.matches("[a-zA-Z0-9_.:-]{1,128}"))return 0;for(var ent:p.serverLevel().getAllEntities())if(ent instanceof StoryNpc n&&n.characterId().equals(id)){n.playSceneAnimation(name,IntegerArgumentType.getInteger(c,"ticks"),p);return 1;}return 0;}))))));
 e.getDispatcher().register(Commands.literal("newdawn").requires(s->s.hasPermission(2)).then(npc));
 }
}