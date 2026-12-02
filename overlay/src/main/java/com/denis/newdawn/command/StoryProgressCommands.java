package com.denis.newdawn.command;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.npc.StoryProgress;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class StoryProgressCommands{
 @SubscribeEvent public static void register(RegisterCommandsEvent e){
 var identity=Commands.literal("identity");
 identity.then(Commands.literal("reveal").then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("value",BoolArgumentType.bool()).executes(c->{var p=EntityArgument.getPlayer(c,"player");StoryProgress.get(p.serverLevel()).reveal(p.getUUID(),BoolArgumentType.getBool(c,"value"));return 1;}))));
 identity.then(Commands.literal("say").then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("message",StringArgumentType.greedyString()).executes(c->{var p=EntityArgument.getPlayer(c,"player");String n=StoryProgress.get(p.serverLevel()).revealed(p.getUUID())?"Риша":"???";p.sendSystemMessage(Component.literal(n+": ").withStyle(Style.EMPTY.withColor(0xB57EDC)).append(Component.literal(StringArgumentType.getString(c,"message")).withStyle(Style.EMPTY.withColor(0xffffff))));return 1;}))));
 var faction=Commands.literal("reputation");
 faction.then(Commands.literal("add").then(Commands.argument("faction",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("delta",IntegerArgumentType.integer(-100,100)).executes(c->{var p=EntityArgument.getPlayer(c,"player");return StoryProgress.get(p.serverLevel()).reputation(StringArgumentType.getString(c,"faction"),p.getUUID(),IntegerArgumentType.getInteger(c,"delta"));})))));
 faction.then(Commands.literal("test").then(Commands.argument("faction",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("minimum",IntegerArgumentType.integer(0,100)).executes(c->{var p=EntityArgument.getPlayer(c,"player");return StoryProgress.get(p.serverLevel()).reputation(StringArgumentType.getString(c,"faction"),p.getUUID())>=IntegerArgumentType.getInteger(c,"minimum")?1:0;})))));
 var flag=Commands.literal("flag");
 flag.then(Commands.literal("set").then(Commands.argument("id",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).then(Commands.argument("value",BoolArgumentType.bool()).executes(c->{var p=EntityArgument.getPlayer(c,"player");StoryProgress.get(p.serverLevel()).flag(p.getUUID(),StringArgumentType.getString(c,"id"),BoolArgumentType.getBool(c,"value"));return 1;})))));
 flag.then(Commands.literal("test").then(Commands.argument("id",StringArgumentType.word()).then(Commands.argument("player",EntityArgument.player()).executes(c->{var p=EntityArgument.getPlayer(c,"player");return StoryProgress.get(p.serverLevel()).flag(p.getUUID(),StringArgumentType.getString(c,"id"))?1:0;}))));
 e.getDispatcher().register(Commands.literal("newdawn").requires(s->s.hasPermission(2)).then(identity).then(faction).then(flag));
 }
}