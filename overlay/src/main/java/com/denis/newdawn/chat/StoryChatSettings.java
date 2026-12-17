package com.denis.newdawn.chat;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;
public final class StoryChatSettings extends SavedData{
 public record Presentation(String source,boolean thought,int rgb){}
 private int duration=100,fade=8;
 private CompoundTag windows=new CompoundTag();
 public StoryChatSettings(){}
 public StoryChatSettings(CompoundTag t,HolderLookup.Provider p){if(t.contains("Duration"))duration=limit(t.getInt("Duration"),20,7200);if(t.contains("Fade"))fade=limit(t.getInt("Fade"),0,40);windows=t.getCompound("Windows").copy();}
 public static StoryChatSettings get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(StoryChatSettings::new,StoryChatSettings::new),"newdawn_story_chat");}
 private static int limit(int n,int min,int max){return Math.max(min,Math.min(max,n));}
 public int duration(){return duration;}public int fade(){return fade;}
 public void configure(int d,int f){duration=limit(d,20,7200);fade=limit(f,0,40);setDirty();}
 public Presentation presentation(UUID id){var t=windows.getCompound(id.toString());return new Presentation(t.getString("Source"),t.getBoolean("Thought"),t.contains("Color")?t.getInt("Color")&0xffffff:0xB57EDC);}
 public void presentation(UUID id,String source,boolean thought,int rgb){var t=new CompoundTag();t.putString("Source",source==null?"":source.substring(0,Math.min(240,source.length())));t.putBoolean("Thought",thought);t.putInt("Color",rgb&0xffffff);windows.put(id.toString(),t);setDirty();}
 @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider p){t.putInt("Duration",duration);t.putInt("Fade",fade);t.put("Windows",windows.copy());return t;}
}