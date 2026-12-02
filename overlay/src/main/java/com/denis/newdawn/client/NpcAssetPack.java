package com.denis.newdawn.client;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.resource.StoryResourceLibrary;
import com.google.gson.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;
@EventBusSubscriber(modid=NewDawn.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class NpcAssetPack {
 public static Path base(){return FMLPaths.GAMEDIR.get().resolve("newdawn");}
 private static Path pack(){return base().resolve("generated_npc_pack");}
 public static List<String> files(String category,String suffix,String search)throws IOException{
  return StoryResourceLibrary.list(base().resolve("npc").resolve(category),suffix,search).stream().map(s->s.replace('\\','/')).filter(s->s.matches("[a-z0-9_./-]+")&&!s.contains("..")&&s.length()<=200).toList();
 }
 public static List<String> animations(String file){if(file.isBlank())return List.of("idle","walk");try{var p=base().resolve("npc/animations").resolve(file);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)||Files.size(p)>4*1024*1024)return List.of();var a=JsonParser.parseString(Files.readString(p)).getAsJsonObject().getAsJsonObject("animations");return a.keySet().stream().filter(s->s.matches("[a-zA-Z0-9_.:-]{1,128}")).sorted().toList();}catch(Exception e){return List.of();}}
 public static void refresh()throws IOException {
  Path root=pack();Files.createDirectories(root);
  Files.writeString(root.resolve("pack.mcmeta"),"{\"pack\":{\"pack_format\":34,\"description\":\"NewDawn local assets\"}}");
  String[][] categories={{"skins",".png","textures/custom"},{"models",".geo.json","geo/custom"},{"animations",".animation.json","animations/custom"}};
  for(String[] c:categories){Path dest=root.resolve("assets/newdawn").resolve(c[2]);Files.createDirectories(dest);try(var stream=Files.walk(dest)){for(Path p:stream.sorted(Comparator.reverseOrder()).toList())if(!p.equals(dest))Files.deleteIfExists(p);}
   for(String file:files(c[0],c[1],"")){Path source=base().resolve("npc").resolve(c[0]).resolve(file);if(Files.size(source)>4*1024*1024)continue;Path target=dest.resolve(file);Files.createDirectories(target.getParent());Files.copy(source,target,StandardCopyOption.REPLACE_EXISTING);}
  }
 }
 @SubscribeEvent public static void add(AddPackFindersEvent e){if(e.getPackType()!=PackType.CLIENT_RESOURCES)return;try{refresh();Pack p=Pack.readMetaAndCreate(new PackLocationInfo("newdawn_dynamic_npc",Component.literal("NewDawn: пользовательские ресурсы"),PackSource.BUILT_IN,Optional.empty()),new PathPackResources.PathResourcesSupplier(pack()),PackType.CLIENT_RESOURCES,new PackSelectionConfig(true,Pack.Position.TOP,false));if(p!=null)e.addRepositorySource(c->c.accept(p));}catch(IOException ex){org.slf4j.LoggerFactory.getLogger(NpcAssetPack.class).warn("NPC assets unavailable",ex);}}
}