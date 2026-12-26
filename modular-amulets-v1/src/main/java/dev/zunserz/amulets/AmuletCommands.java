package dev.zunserz.amulets;
import java.util.*;
import java.nio.file.*;
import com.google.gson.Gson;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class AmuletCommands {
 private static final Gson GSON=new Gson();
 private static Path file(String name){if(!name.matches("[A-Za-z0-9_-]{1,64}"))throw new IllegalArgumentException("Invalid template name");return FMLPaths.CONFIGDIR.get().resolve("modularamulets/templates").resolve(name+".json");}
 private static int edit(CommandSourceStack s,java.util.function.UnaryOperator<CrystalData> f){
  try{
   ItemStack held=s.getPlayerOrException().getMainHandItem();
   if(!(held.getItem() instanceof AmuletItem))throw new IllegalArgumentException("Hold an amulet or crystal");
   CrystalStacks.write(held,f.apply(CrystalStacks.read(held)));s.sendSuccess(()->Component.literal("Amulet updated"),false);return 1;
  }catch(Exception e){s.sendFailure(Component.literal(e.getMessage()==null?"Invalid amulet":e.getMessage()));return 0;}
 }
 private static int rgb(String s){if(!s.matches("#?[0-9a-fA-F]{6}"))throw new IllegalArgumentException("Expected 6 hexadecimal digits");return Integer.parseInt(s.replace("#",""),16);}
 private static String effect(String s){ResourceLocation id=ResourceLocation.tryParse(s);if(id==null||(!BuiltInRegistries.MOB_EFFECT.containsKey(id)&&!SpecialNames.IDS.contains(id.toString())))throw new IllegalArgumentException("Unknown effect: "+s);return id.toString();}
 public static void register(RegisterCommandsEvent e){
  e.getDispatcher().register(Commands.literal("amulet_level").then(Commands.argument("effect",net.minecraft.commands.arguments.ResourceLocationArgument.id())
   .suggests((c,b)->{var p=c.getSource().getEntity();if(p instanceof net.minecraft.server.level.ServerPlayer player)return net.minecraft.commands.SharedSuggestionProvider.suggest(ModularAmulets.worn(player).map(CrystalStacks::read).map(CrystalData::keys).orElse(Set.of()),b);return b.buildFuture();})
   .then(Commands.argument("level",IntegerArgumentType.integer(0,256)).executes(c->level(c.getSource(),net.minecraft.commands.arguments.ResourceLocationArgument.getId(c,"effect").toString(),IntegerArgumentType.getInteger(c,"level"))))));
  e.getDispatcher().register(Commands.literal("amulet_extract").executes(c->AmuletExtraction.extract(c.getSource().getPlayerOrException())?1:0));
  e.getDispatcher().register(Commands.literal("amulet_toggle")
   .then(Commands.literal("all").then(Commands.argument("enabled",BoolArgumentType.bool()).executes(c->toggle(c.getSource(),null,BoolArgumentType.getBool(c,"enabled")))))
   .then(Commands.argument("effect",net.minecraft.commands.arguments.ResourceLocationArgument.id()).then(Commands.argument("enabled",BoolArgumentType.bool()).executes(c->toggle(c.getSource(),net.minecraft.commands.arguments.ResourceLocationArgument.getId(c,"effect").toString(),BoolArgumentType.getBool(c,"enabled"))))));
  e.getDispatcher().register(Commands.literal("amulets").requires(s->s.hasPermission(2))
   .then(Commands.literal("create").then(Commands.argument("color",StringArgumentType.word()).executes(c->{
    try{var p=c.getSource().getPlayerOrException();ItemStack s=CrystalStacks.write(new ItemStack(ModularAmulets.AMULET.get()),CrystalData.of(rgb(StringArgumentType.getString(c,"color")),Map.of(),0));if(!p.addItem(s))p.drop(s,false);return 1;}catch(Exception ex){c.getSource().sendFailure(Component.literal("Invalid color or player"));return 0;}
   })))
   .then(Commands.literal("color").then(Commands.argument("hex",StringArgumentType.word()).executes(c->edit(c.getSource(),d->d.pigment(rgb(StringArgumentType.getString(c,"hex")))))))
   .then(Commands.literal("frame").then(Commands.argument("hex",StringArgumentType.word()).executes(c->edit(c.getSource(),d->d.withFrame(rgb(StringArgumentType.getString(c,"hex")))))))
   .then(Commands.literal("effect").then(Commands.argument("id",net.minecraft.commands.arguments.ResourceLocationArgument.id())
    .suggests((c,b)->net.minecraft.commands.SharedSuggestionProvider.suggestResource(java.util.stream.Stream.concat(BuiltInRegistries.MOB_EFFECT.keySet().stream(),SpecialNames.IDS.stream().map(ResourceLocation::parse)),b))
    .then(Commands.argument("level",IntegerArgumentType.integer(0,256)).executes(c->edit(c.getSource(),d->d.effect(effect(net.minecraft.commands.arguments.ResourceLocationArgument.getId(c,"id").toString()),IntegerArgumentType.getInteger(c,"level")))))))
   .then(Commands.literal("repel").then(Commands.argument("radius",IntegerArgumentType.integer(0,32)).executes(c->edit(c.getSource(),d->d.withRepel(IntegerArgumentType.getInteger(c,"radius"))))))
   .then(Commands.literal("name").then(Commands.argument("name",StringArgumentType.greedyString()).executes(c->{var s=c.getSource().getPlayerOrException().getMainHandItem();if(!(s.getItem() instanceof AmuletItem))return 0;s.set(DataComponents.CUSTOM_NAME,Component.literal(StringArgumentType.getString(c,"name")));return 1;})))
   .then(Commands.literal("template").then(Commands.literal("save").then(Commands.argument("name",StringArgumentType.word()).executes(c->template(c.getSource(),StringArgumentType.getString(c,"name"),true))))
    .then(Commands.literal("load").then(Commands.argument("name",StringArgumentType.word()).executes(c->template(c.getSource(),StringArgumentType.getString(c,"name"),false))))));
 }
 private static int level(CommandSourceStack s,String id,int value){
  try{var p=s.getPlayerOrException();if(p.isSpectator())return 0;var stack=ModularAmulets.worn(p).orElse(ItemStack.EMPTY);if(stack.isEmpty())return 0;var data=CrystalStacks.read(stack);if(data.maxLevel(id)==0||value>data.maxLevel(id)||value<0){s.sendFailure(Component.translatable("message.modularamulets.level_invalid"));return 0;}CrystalStacks.write(stack,data.selectLevel(id,value));return 1;}catch(Exception ex){return 0;}
 }
 private static int toggle(CommandSourceStack s,String id,boolean on){
  try{var p=s.getPlayerOrException();var held=ModularAmulets.worn(p).orElse(ItemStack.EMPTY);if(held.isEmpty())return 0;var d=CrystalStacks.read(held);if(id!=null&&!d.keys().contains(id))return 0;CrystalStacks.write(held,id==null?d.all(on):d.toggle(id,on));return 1;}catch(Exception ex){return 0;}
 }
 private static int template(CommandSourceStack s,String name,boolean save){
  try{var p=s.getPlayerOrException();Path path=file(name);
   if(save){if(!(p.getMainHandItem().getItem() instanceof AmuletItem))return 0;Files.createDirectories(path.getParent());Files.writeString(path,GSON.toJson(CrystalStacks.read(p.getMainHandItem())));}
   else{CrystalData d=GSON.fromJson(Files.readString(path),CrystalData.class);ItemStack item=CrystalStacks.write(new ItemStack(ModularAmulets.AMULET.get()),d);item.set(DataComponents.CUSTOM_NAME,Component.literal(name));if(!p.addItem(item))p.drop(item,false);}
   s.sendSuccess(()->Component.literal("Template "+name+(save?" saved":" loaded")),false);return 1;
  }catch(Exception ex){s.sendFailure(Component.literal("Template error: "+ex.getMessage()));return 0;}
 }
}
