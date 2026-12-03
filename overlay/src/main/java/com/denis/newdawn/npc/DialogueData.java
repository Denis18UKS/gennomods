package com.denis.newdawn.npc;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;
public final class DialogueData extends SavedData{
 public record Line(String window,String mode,int ticks,String before,String during,String after){}
 public record Dialog(String id,String title,String trigger,double radius,boolean once,int priority,String condition,String before,String after,List<Line> lines){}
 private static final Gson GSON=new Gson();
 private final Map<String,List<Dialog>> entries=new HashMap<>();
 public DialogueData(){}
 public DialogueData(CompoundTag t,HolderLookup.Provider p){if(t.contains("Entries")){Map<String,List<Dialog>> m=GSON.fromJson(t.getString("Entries"),new TypeToken<Map<String,List<Dialog>>>(){}.getType());if(m!=null)entries.putAll(m);}}
 public static DialogueData get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(DialogueData::new,DialogueData::new),"newdawn_dialogue_bindings");}
 public List<Dialog> list(String npc){return entries.getOrDefault(npc,List.of());}
 public void put(String npc,Dialog d){validate(d);var a=new ArrayList<>(list(npc));a.removeIf(x->x.id.equals(d.id));if(a.size()>=64)throw new IllegalArgumentException("Лимит 64 диалога");a.add(d);entries.put(npc,List.copyOf(a));setDirty();}
 public void delete(String npc,String id){entries.put(npc,list(npc).stream().filter(x->!x.id.equals(id)).toList());setDirty();}
 public static void validate(Dialog d){if(d==null||d.id==null||!d.id.matches("[a-zA-Z0-9_.:-]{1,48}")||d.title==null||d.title.length()>80||d.trigger==null||!d.trigger.matches("[a-zA-Z0-9_.:-]{1,128}")||!Double.isFinite(d.radius)||d.radius<1||d.radius>32||d.lines==null||d.lines.isEmpty()||d.lines.size()>32||d.condition==null||d.condition.length()>512)throw new IllegalArgumentException("Некорректный диалог");
 StoryScenario.parse("event | "+d.condition+" | 0 | say validation");DialogueActions.parse(d.before);DialogueActions.parse(d.after);
 for(Line l:d.lines){UUID.fromString(l.window);if(!Set.of("click","auto").contains(l.mode)||l.ticks<0||l.ticks>72000)throw new IllegalArgumentException("Некорректная реплика");DialogueActions.parse(l.before);DialogueActions.parse(l.during);DialogueActions.parse(l.after);}
 if(GSON.toJson(d).length()>18000)throw new IllegalArgumentException("Диалог слишком большой");}
 @Override public CompoundTag save(CompoundTag t,HolderLookup.Provider p){t.putString("Entries",GSON.toJson(entries));return t;}
}