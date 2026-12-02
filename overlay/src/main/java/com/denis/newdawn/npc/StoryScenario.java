package com.denis.newdawn.npc;
import com.denis.newdawn.portal.*;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;
/** Server-only event rules. Lines: event | condition | relative delay ticks | command. */
public final class StoryScenario {
 public record Rule(String event,String condition,PortalCommandStep step){}
 public static List<Rule> parse(String text){
  if(text==null||text.length()>20000)throw new IllegalArgumentException("Слишком длинный сценарий");
  var out=new ArrayList<Rule>();
  for(String row:text.split("\\R")){if(row.isBlank()||row.stripLeading().startsWith("#"))continue;String[] a=row.split("\\|",4);
   if(a.length!=4||!a[0].trim().matches("[a-zA-Z0-9_.:-]{1,128}"))throw new IllegalArgumentException("Строка: событие | условие | тики | команда");
   String cond=a[1].trim();validate(cond);int ticks=Integer.parseInt(a[2].trim());
   if(ticks<0||ticks>72000||a[3].isBlank()||a[3].length()>2048||out.size()>=128)throw new IllegalArgumentException("Превышен лимит сценария");
   out.add(new Rule(a[0].trim(),cond,new PortalCommandStep(ticks,a[3])));
  }return List.copyOf(out);
 }
 private static void validate(String s){if(s.isBlank()||s.equals("*"))return;for(String or:s.split(" OR ",-1))for(String and:or.split(" AND ",-1)){String a=and.startsWith("NOT ")?and.substring(4):and;if(!a.matches("(attitude|trust)>=[0-9]{1,3}|(flag|memory|custom):[a-zA-Z0-9_.:-]{1,128}|rep:[a-zA-Z0-9_.:-]{1,128}>=[0-9]{1,3}|betrayed"))throw new IllegalArgumentException("Неизвестное условие: "+a);}}
 public static boolean matches(String s,StoryEvents.Context c){
  if(s.isBlank()||s.equals("*"))return true;
  for(String or:s.split(" OR ")){boolean all=true;for(String and:or.split(" AND ")){boolean not=and.startsWith("NOT ");String a=not?and.substring(4):and;Boolean v=value(a,c);if(v==null||v==not){all=false;break;}}if(all)return true;}return false;
 }
 private static Boolean value(String a,StoryEvents.Context c){
  ServerPlayer p=c.player();var rel=RelationshipSavedData.get(p.serverLevel()).state(c.npc(),p.getUUID());var progress=StoryProgress.get(p.serverLevel());
  if(a.equals("betrayed"))return rel.betrayed();
  if(a.startsWith("attitude>="))return rel.attitude()>=Integer.parseInt(a.substring(10));
  if(a.startsWith("trust>="))return rel.trust()>=Integer.parseInt(a.substring(7));
  if(a.startsWith("flag:"))return progress.flag(p.getUUID(),a.substring(5));
  if(a.startsWith("memory:"))return rel.history().stream().anyMatch(x->x.action().equals(a.substring(7)));
  if(a.startsWith("custom:"))return StoryEvents.conditionValue(a.substring(7),c);
  if(a.startsWith("rep:")){String[] v=a.substring(4).split(">=");return progress.reputation(v[0],p.getUUID())>=Integer.parseInt(v[1]);}
  return null;
 }
 public static void run(StoryEvents.Context c,String source){var steps=parse(source).stream().filter(r->r.event.equals(c.event())&&matches(r.condition,c)).map(Rule::step).toList();if(!steps.isEmpty())PortalCommandRuntime.queue(c.player().serverLevel(),c.player(),new PortalCommandQueue(steps));}
}