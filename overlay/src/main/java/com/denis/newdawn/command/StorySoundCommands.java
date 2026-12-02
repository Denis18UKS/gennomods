package com.denis.newdawn.command;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.resource.StoryAssets;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class StorySoundCommands{
 @SubscribeEvent public static void register(RegisterCommandsEvent e){
 var sound=Commands.literal("sound");
 sound.then(Commands.literal("library").executes(c->{var p=c.getSource().getPlayerOrException();if(!com.denis.newdawn.npc.NpcNetwork.isAuthor(p))return 0;StoryAssets.openLibrary(p);return 1;}));
 sound.then(Commands.literal("play").then(Commands.argument("players",EntityArgument.players()).then(Commands.argument("file",StringArgumentType.string()).then(Commands.argument("volume",IntegerArgumentType.integer(0,100)).then(Commands.argument("loop",BoolArgumentType.bool()).executes(c->{String name=StringArgumentType.getString(c,"file");if(!StoryAssets.valid(name)||!name.startsWith("sounds/"))return 0;var players=EntityArgument.getPlayers(c,"players");for(var p:players)StoryAssets.sound(p,name,IntegerArgumentType.getInteger(c,"volume"),BoolArgumentType.getBool(c,"loop"));return players.size();}))))));
 sound.then(Commands.literal("stop").then(Commands.argument("players",EntityArgument.players()).then(Commands.argument("file",StringArgumentType.string()).executes(c->{var players=EntityArgument.getPlayers(c,"players");for(var p:players)StoryAssets.stop(p,StringArgumentType.getString(c,"file"));return players.size();}))));
 var sync=Commands.literal("assets").then(Commands.literal("sync").then(Commands.argument("players",EntityArgument.players()).executes(c->{var players=EntityArgument.getPlayers(c,"players");for(var p:players)StoryAssets.sync(p);return players.size();})));
 e.getDispatcher().register(Commands.literal("newdawn").requires(s->s.hasPermission(2)).then(sound).then(sync));
 }
}