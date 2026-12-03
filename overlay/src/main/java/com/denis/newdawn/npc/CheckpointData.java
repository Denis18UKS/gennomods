package com.denis.newdawn.npc;
import com.denis.newdawn.entity.StoryNpc;
import com.denis.newdawn.firstjoin.*;
import com.denis.newdawn.portal.PortalCommandRuntime;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;
public final class CheckpointData extends SavedData{
 private CompoundTag data=new CompoundTag();
 public CheckpointData(){}
 public CheckpointData(CompoundTag t,HolderLookup.Provider p){data=t.getCompound("Saves");}
 public static CheckpointData get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(CheckpointData::new,CheckpointData::new),"newdawn_checkpoints");}
 public record Entry(String id,String name,long time){}
 public List<Entry> list(){return data.getAllKeys().stream().map(k->{var v=data.getCompound(k);return new Entry(k,v.getString("Name"),v.getLong("Time"));}).sorted(Comparator.comparingLong(Entry::time).reversed()).toList();}
 public String create(ServerPlayer p,String name){if(name==null||name.isBlank()||name.length()>80||data.getAllKeys().size()>=64)throw new IllegalArgumentException("Имя или лимит 64 сохранения");var l=p.serverLevel();var reg=l.registryAccess();var t=new CompoundTag();t.putString("Name",name);t.putLong("Time",System.currentTimeMillis());t.put("Progress",StoryProgress.get(l).save(new CompoundTag(),reg));t.put("Relations",RelationshipSavedData.get(l).save(new CompoundTag(),reg));t.put("FirstJoin",FirstJoinSavedData.get(l).save(new CompoundTag(),reg));
 ListTag npcs=new ListTag();for(var level:l.getServer().getAllLevels())for(var e:level.getAllEntities())if(e instanceof StoryNpc n&&npcs.size()<256){var v=new CompoundTag();n.saveWithoutId(v);v.putString("Dimension",level.dimension().location().toString());npcs.add(v);}t.put("NPCs",npcs);String id=UUID.randomUUID().toString();data.put(id,t);setDirty();return id;}
 public void delete(String id){data.remove(id);setDirty();}
 public void copy(String id,String name){if(!data.contains(id)||name==null||name.isBlank()||name.length()>80||data.getAllKeys().size()>=64)throw new IllegalArgumentException("Нет сохранения или лимит");var t=data.getCompound(id).copy();t.putString("Name",name);t.putLong("Time",System.currentTimeMillis());data.put(UUID.randomUUID().toString(),t);setDirty();}
 public int restore(ServerPlayer p,String id,int mask){if(!data.contains(id)||mask==0)throw new IllegalArgumentException("Выбери сохранение и компоненты");var t=data.getCompound(id).copy();create(p,"Страховка перед загрузкой");var l=p.serverLevel();var s=l.getServer();DialogueRuntime.cancel(s);PortalCommandRuntime.cancelAll(s);FirstJoinRuntime.cancelAll(s);
 for(var player:s.getPlayerList().getPlayers()){com.denis.newdawn.fade.FadeRuntime.clear(player);DirectorNetwork.lineClose(player);}
 if((mask&1)!=0)StoryProgress.get(l).restoreProgress(t.getCompound("Progress"));
 if((mask&2)!=0)RelationshipSavedData.get(l).restoreStates(t.getCompound("Relations"),l.registryAccess());
 if((mask&4)!=0)FirstJoinSavedData.get(l).restoreCompletion(t.getCompound("FirstJoin"));
 int restored=0;if((mask&8)!=0){var list=t.getList("NPCs",Tag.TAG_COMPOUND);for(int i=0;i<list.size();i++){var tag=list.getCompound(i);if(!tag.hasUUID("UUID"))continue;for(var level:s.getAllLevels())if(level.dimension().location().toString().equals(tag.getString("Dimension"))&&level.getEntity(tag.getUUID("UUID")) instanceof StoryNpc n){n.cancelSceneAnimation();n.getNavigation().stop();n.load(tag);restored++;break;}}}return restored;}
 @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider p){t.put("Saves",data.copy());return t;}
}