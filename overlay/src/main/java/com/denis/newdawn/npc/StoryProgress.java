package com.denis.newdawn.npc;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;
public final class StoryProgress extends SavedData{
 private CompoundTag data=new CompoundTag();
 public StoryProgress(){}
 public StoryProgress(CompoundTag t,HolderLookup.Provider p){data=t.getCompound("Data");}
 public static StoryProgress get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(StoryProgress::new,StoryProgress::new),"newdawn_story_progress");}
 public void restoreProgress(CompoundTag root){var saved=root.getCompound("Data");for(String k:java.util.Set.copyOf(data.getAllKeys()))if(!k.startsWith("scenario/"))data.remove(k);for(String k:saved.getAllKeys())if(!k.startsWith("scenario/"))data.put(k,saved.get(k).copy());setDirty();}
 public String scenario(String npc){return data.getString("scenario/"+npc);}
 public void scenario(String npc,String text){StoryScenario.parse(text);data.putString("scenario/"+npc,text);setDirty();}
 public boolean revealed(UUID id){return data.getBoolean("identity/"+id);}
 public void reveal(UUID id,boolean yes){data.putBoolean("identity/"+id,yes);setDirty();}
 public int reputation(String faction,UUID id){String k="reputation/"+id+"/"+faction;return data.contains(k)?data.getInt(k):50;}
 public int reputation(String faction,UUID id,int delta){int v=(int)Math.max(0,Math.min(100,(long)reputation(faction,id)+delta));data.putInt("reputation/"+id+"/"+faction,v);setDirty();return v;}
 public boolean flag(UUID id,String key){return data.getBoolean("flag/"+id+"/"+key);}
 public void flag(UUID id,String key,boolean v){data.putBoolean("flag/"+id+"/"+key,v);setDirty();}
 @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider p){t.put("Data",data.copy());return t;}
}