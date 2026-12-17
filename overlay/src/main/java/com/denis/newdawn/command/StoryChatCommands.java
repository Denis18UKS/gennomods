package com.denis.newdawn.command;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.chat.*;
import com.denis.newdawn.story.StoryWindowSavedData;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import java.util.Collection;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class StoryChatCommands {
 private static final String[] INTRO={"Где я?","И что это сейчас было?..","Ладно. Попробую разобраться."};
 private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> branch(String name,boolean thought){
  return Commands.literal(name).then(Commands.argument("targets",EntityArgument.players()).then(Commands.argument("speaker",StringArgumentType.string()).then(Commands.argument("rgb",IntegerArgumentType.integer(0,0xffffff)).then(Commands.argument("text",StringArgumentType.greedyString()).executes(c->send(EntityArgument.getPlayers(c,"targets"),StringArgumentType.getString(c,"speaker"),IntegerArgumentType.getInteger(c,"rgb"),StringArgumentType.getString(c,"text"),thought))))));
 }
 @SubscribeEvent public static void register(RegisterCommandsEvent e){
  var intro=Commands.literal("intro").then(Commands.argument("targets",EntityArgument.players()).then(Commands.argument("line",IntegerArgumentType.integer(1,3)).executes(c->send(EntityArgument.getPlayers(c,"targets"),"target",0xB57EDC,INTRO[IntegerArgumentType.getInteger(c,"line")-1],true))));
  var cfg=Commands.literal("chatconfig").then(Commands.argument("duration",IntegerArgumentType.integer(20,7200)).then(Commands.argument("fade",IntegerArgumentType.integer(0,40)).executes(c->{var s=c.getSource();StoryChatSettings.get(s.getLevel()).configure(IntegerArgumentType.getInteger(c,"duration"),IntegerArgumentType.getInteger(c,"fade"));s.getServer().getPlayerList().getPlayers().forEach(StoryChatNetwork::mode);s.sendSuccess(()->Component.literal("Длительность и анимация плашек сохранены"),false);return 1;})));
  var presentation=Commands.literal("presentation").then(Commands.argument("window",StringArgumentType.string()).then(Commands.argument("speaker",StringArgumentType.string()).then(Commands.argument("thought",BoolArgumentType.bool()).then(Commands.argument("rgb",IntegerArgumentType.integer(0,0xffffff)).executes(c->{var s=c.getSource();var w=StoryWindowSavedData.get(s.getLevel()).findByName(StringArgumentType.getString(c,"window"));if(w.isEmpty()){s.sendFailure(Component.literal("Окно не найдено"));return 0;}StoryChatSettings.get(s.getLevel()).presentation(w.get().id(),StringArgumentType.getString(c,"speaker"),BoolArgumentType.getBool(c,"thought"),IntegerArgumentType.getInteger(c,"rgb"));return 1;})))));
  e.getDispatcher().register(Commands.literal("newdawn").requires(s->s.hasPermission(2)).then(branch("storychat",false)).then(branch("storythought",true)).then(intro).then(cfg).then(presentation));
 }
 private static int send(Collection<ServerPlayer> targets,String speaker,int rgb,String text,boolean thought){for(var target:targets)StoryChatNetwork.send(target,speaker,text,thought,rgb,0);return targets.size();}
}