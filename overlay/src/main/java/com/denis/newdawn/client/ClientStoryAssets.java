package com.denis.newdawn.client;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.resource.StoryAssets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import java.util.*;
@EventBusSubscriber(modid=NewDawn.MOD_ID,value=Dist.CLIENT)
public final class ClientStoryAssets{
 private record Transfer(byte[] bytes,String hash,int offset){}
 private static final Map<String,Transfer> pending=new LinkedHashMap<>();
 private static Map<String,byte[]> remote=Map.of();
 private static final Map<String,SoundInstance> active=new HashMap<>();
 private static int total,expected;
 private static boolean receiving,busy;
 private static long generation;
 public static boolean busy(){return busy;}
 public static Map<String,byte[]> remote(){return remote;}
 public static void receive(StoryAssets.Packet p){switch(p.op()){
 case StoryAssets.START->{generation++;pending.clear();total=0;expected=p.size();receiving=expected>=0&&expected<=StoryAssets.MAX_FILES;busy=receiving;}
 case StoryAssets.FILE->{if(!receiving||!StoryAssets.valid(p.name())||pending.containsKey(p.name())||p.size()<1||p.size()>StoryAssets.MAX_FILE||total+p.size()>StoryAssets.MAX_TOTAL||pending.size()>=StoryAssets.MAX_FILES)return;pending.put(p.name(),new Transfer(new byte[p.size()],p.hash(),0));total+=p.size();}
 case StoryAssets.CHUNK_DATA->{if(!receiving)return;Transfer t=pending.get(p.name());if(t==null||p.index()!=t.offset||p.bytes().length>t.bytes.length-t.offset)return;System.arraycopy(p.bytes(),0,t.bytes,t.offset,p.bytes().length);pending.put(p.name(),new Transfer(t.bytes,t.hash,t.offset+p.bytes().length));}
 case StoryAssets.END->{if(!receiving)return;receiving=false;Map<String,byte[]> verified=new LinkedHashMap<>();pending.forEach((name,t)->{if(t.offset==t.bytes.length&&StoryAssets.sha(t.bytes).equals(t.hash))verified.put(name,t.bytes);});pending.clear();remote=Map.copyOf(verified);long token=generation;try{NpcAssetPack.refresh();Minecraft.getInstance().reloadResourcePacks().whenComplete((v,e)->Minecraft.getInstance().execute(()->{if(generation==token)busy=false;}));}catch(Exception ex){busy=false;}}
 case StoryAssets.PLAY->play(p.name(),p.size()/100f,p.index()==1);
 case StoryAssets.STOP->stop(p.name());
 case StoryAssets.OPEN->Minecraft.getInstance().setScreen(new StorySoundLibraryScreen());
 default->{}
 }}
 public static void play(String name,float volume,boolean loop){if(!StoryAssets.valid(name)||!name.startsWith("sounds/"))return;stop(name);ResourceLocation id=ResourceLocation.tryParse("newdawn:story/"+name.substring(7,name.length()-4));if(id==null)return;var mc=Minecraft.getInstance();var s=new SimpleSoundInstance(id,SoundSource.MASTER,Math.max(0,Math.min(1,volume)),1f,SoundInstance.createUnseededRandom(),loop,0,SoundInstance.Attenuation.NONE,0,0,0,true);active.put(name,s);mc.getSoundManager().play(s);}
 public static void stop(String name){var mc=Minecraft.getInstance();var sound=active.remove(name);if(sound!=null)mc.getSoundManager().stop(sound);}
 @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){generation++;busy=false;receiving=false;pending.clear();for(String s:List.copyOf(active.keySet()))stop(s);if(!remote.isEmpty()){remote=Map.of();try{NpcAssetPack.refresh();Minecraft.getInstance().reloadResourcePacks();}catch(Exception ignored){}}}
}