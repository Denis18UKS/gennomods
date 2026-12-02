package com.denis.newdawn.resource;
import com.denis.newdawn.NewDawn;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;
import java.security.MessageDigest;
@EventBusSubscriber(modid=NewDawn.MOD_ID)
public final class StoryAssets {
 public static final int CHUNK=65536,MAX_FILE=4*1024*1024,MAX_TOTAL=32*1024*1024,MAX_FILES=512;
 public static final int START=0,FILE=1,CHUNK_DATA=2,END=3,PLAY=4,STOP=5,OPEN=6;
 public record Packet(int op,String name,int index,int size,String hash,byte[] bytes) implements CustomPacketPayload{
  public static final Type<Packet> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("newdawn","story_assets"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Packet> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.op);b.writeUtf(p.name,250);b.writeVarInt(p.index);b.writeVarInt(p.size);b.writeUtf(p.hash,64);b.writeByteArray(p.bytes);},b->new Packet(b.readVarInt(),b.readUtf(250),b.readVarInt(),b.readVarInt(),b.readUtf(64),b.readByteArray(CHUNK)));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(PayloadRegistrar r){r.playToClient(Packet.TYPE,Packet.CODEC,(p,c)->c.enqueueWork(()->com.denis.newdawn.client.ClientStoryAssets.receive(p)));}
 public static Path base(){return FMLPaths.GAMEDIR.get().resolve("newdawn");}
 public static boolean valid(String name){if(name==null||name.length()>240||!name.matches("[a-z0-9_./-]+")||name.contains("..")||name.startsWith("/")||name.endsWith("/"))return false;
  if(name.startsWith("npc/models/"))return name.endsWith(".geo.json");
  if(name.startsWith("npc/skins/"))return name.endsWith(".png");
  if(name.startsWith("npc/animations/"))return name.endsWith(".animation.json");
  for(String c:StoryResourceLibrary.SOUND_CATEGORIES)if(name.startsWith("sounds/"+c+"/"))return name.endsWith(".ogg");
  return false;
 }
 public static String sha(byte[] b){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}catch(Exception e){throw new IllegalStateException(e);}}
 public static Map<String,byte[]> snapshot(){Map<String,byte[]> out=new LinkedHashMap<>();int total=0;Path root=base();for(String dir:List.of("npc","sounds")){
  Path r=root.resolve(dir);if(!Files.isDirectory(r,LinkOption.NOFOLLOW_LINKS))continue;
  try(var stream=Files.walk(r)){for(Path p:stream.filter(x->Files.isRegularFile(x,LinkOption.NOFOLLOW_LINKS)).sorted().toList()){
   String name=root.relativize(p).toString().replace('\\','/');if(!valid(name))continue;long sz=Files.size(p);
   if(sz<=0||sz>MAX_FILE||total+sz>MAX_TOTAL||out.size()>=MAX_FILES)continue;
   byte[] b=Files.readAllBytes(p);if(b.length!=sz)continue;out.put(name,b);total+=b.length;
  }}catch(IOException e){org.slf4j.LoggerFactory.getLogger(StoryAssets.class).warn("Unable to index assets",e);}
 }return out;}
 private static void send(ServerPlayer p,int op,String name,int index,int size,String hash,byte[] bytes){PacketDistributor.sendToPlayer(p,new Packet(op,name,index,size,hash,bytes));}
 public static void sync(ServerPlayer p){Map<String,byte[]> data=snapshot();send(p,START,"",0,data.size(),"",new byte[0]);for(var entry:data.entrySet()){byte[] b=entry.getValue();String path=entry.getKey();send(p,FILE,path,0,b.length,sha(b),new byte[0]);for(int i=0;i<b.length;i+=CHUNK)send(p,CHUNK_DATA,path,i,b.length,"",Arrays.copyOfRange(b,i,Math.min(b.length,i+CHUNK)));}send(p,END,"",0,0,"",new byte[0]);}
 public static void sound(ServerPlayer p,String name,int volume,boolean loop){if(!valid(name)||!name.startsWith("sounds/"))throw new IllegalArgumentException("Expected sounds/category/file.ogg");send(p,PLAY,name,loop?1:0,Math.max(0,Math.min(100,volume)),"",new byte[0]);}
 public static void openLibrary(ServerPlayer p){send(p,OPEN,"",0,0,"",new byte[0]);}
 public static void stop(ServerPlayer p,String name){send(p,STOP,name,0,0,"",new byte[0]);}
 @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof ServerPlayer p)sync(p);}
}