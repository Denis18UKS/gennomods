package com.denis.newdawn.resource;
import com.denis.newdawn.npc.NpcNetwork;
import com.google.gson.JsonParser;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Server-authorized upload: single bounded transfer per player, validated path, no silent overwrite. */
public final class ResourceImport{
 public record Packet(int op,String name,int offset,int size,String hash,byte[] bytes) implements CustomPacketPayload{
 public static final Type<Packet> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("newdawn","resource_import"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Packet> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.op);b.writeUtf(p.name,240);b.writeVarInt(p.offset);b.writeVarInt(p.size);b.writeUtf(p.hash,64);b.writeByteArray(p.bytes);},b->new Packet(b.readVarInt(),b.readUtf(240),b.readVarInt(),b.readVarInt(),b.readUtf(64),b.readByteArray(StoryAssets.CHUNK)));
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 private record Transfer(String name,String hash,byte[] data,int offset,long started){}
 private static final Map<ServerPlayer,Transfer> pending=new WeakHashMap<>();
 public static void register(PayloadRegistrar r){r.playToServer(Packet.TYPE,Packet.CODEC,(p,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer player)accept(player,p);}));}
 public static void validate(String name,byte[] b)throws IOException{
  if(!StoryAssets.valid(name)||b.length<1||b.length>StoryAssets.MAX_FILE)throw new IOException("Недопустимый путь или размер (до 4 МиБ)");
  if(name.endsWith(".png")){if(b.length<33||b[0]!=(byte)137||b[1]!=80||b[2]!=78||b[3]!=71||b[4]!=13||b[5]!=10||b[6]!=26||b[7]!=10)throw new IOException("Не PNG");var buf=java.nio.ByteBuffer.wrap(b);int w=buf.getInt(16),h=buf.getInt(20);if(w<1||h<1||w>2048||h>2048)throw new IOException("PNG: размер до 2048x2048");}
  else if(name.endsWith(".ogg")){if(b.length<4||b[0]!=79||b[1]!=103||b[2]!=103||b[3]!=83)throw new IOException("Не OGG");}
  else {try{var o=JsonParser.parseString(new String(b,StandardCharsets.UTF_8)).getAsJsonObject();if(name.endsWith(".geo.json")&&(!o.has("minecraft:geometry")||!o.get("minecraft:geometry").isJsonArray()))throw new IOException("Ожидается GeckoLib geometry");if(name.endsWith(".animation.json")&&(!o.has("animations")||!o.get("animations").isJsonObject()))throw new IOException("Ожидается GeckoLib animations");}catch(RuntimeException e){throw new IOException("Некорректный JSON",e);}}
 }
 private static void accept(ServerPlayer p,Packet q){
  if(!NpcNetwork.isAuthor(p)){pending.remove(p);return;}
  try{
   if(q.op==0){if(!StoryAssets.valid(q.name)||q.size<1||q.size>StoryAssets.MAX_FILE||!q.hash.matches("[a-f0-9]{64}"))throw new IOException("Недопустимый импорт");pending.put(p,new Transfer(q.name,q.hash,new byte[q.size],0,System.currentTimeMillis()));return;}
   var t=pending.get(p);if(t==null||!t.name.equals(q.name)||System.currentTimeMillis()-t.started>120000)throw new IOException("Нет активного импорта");
   if(q.op==1){if(q.offset!=t.offset||q.bytes.length<1||q.bytes.length>t.data.length-t.offset)throw new IOException("Ошибка передачи");System.arraycopy(q.bytes,0,t.data,t.offset,q.bytes.length);pending.put(p,new Transfer(t.name,t.hash,t.data,t.offset+q.bytes.length,t.started));return;}
   if(q.op!=2)throw new IOException("Неизвестный пакет");pending.remove(p);if(t.offset!=t.data.length||!StoryAssets.sha(t.data).equals(t.hash))throw new IOException("Ошибка контрольной суммы");validate(t.name,t.data);
   Path root=StoryAssets.base().toAbsolutePath().normalize();Files.createDirectories(root);if(Files.isSymbolicLink(root))throw new IOException("Недопустимый каталог");Path dest=root.resolve(t.name).normalize();if(!dest.startsWith(root))throw new IOException("Недопустимый путь");Path cur=root;for(Path part:root.relativize(dest.getParent())){cur=cur.resolve(part);if(Files.isSymbolicLink(cur))throw new IOException("Недопустимый каталог");Files.createDirectories(cur);}
   if(Files.exists(dest,LinkOption.NOFOLLOW_LINKS)){if(!Files.isRegularFile(dest,LinkOption.NOFOLLOW_LINKS)||Files.size(dest)!=t.data.length||!Arrays.equals(Files.readAllBytes(dest),t.data))throw new IOException("Файл уже существует. Переименуй его.");}
   else{var assets=StoryAssets.snapshot();long total=assets.values().stream().mapToLong(a->a.length).sum();if(assets.size()>=StoryAssets.MAX_FILES||total+t.data.length>StoryAssets.MAX_TOTAL)throw new IOException("Лимит ресурсов сервера");Files.write(dest,t.data,StandardOpenOption.CREATE_NEW);}
   p.sendSystemMessage(Component.literal("Импортировано: "+t.name));for(var player:p.serverLevel().getServer().getPlayerList().getPlayers())StoryAssets.sync(player);
  }catch(Exception e){pending.remove(p);p.sendSystemMessage(Component.literal("Импорт: "+e.getMessage()));}
 }
}