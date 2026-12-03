package com.denis.newdawn.npc;
import com.denis.newdawn.entity.StoryNpc;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;
/** Relative-delay actions; zero delay shares a start tick. Animation/move blocks the phase until done. */
public final class DialogueActions {
 public record Action(int delay,String kind,String arg,int duration){}
 public static List<Action> parse(String text){if(text==null||text.length()>6000)throw new IllegalArgumentException("Очередь слишком длинная");var out=new ArrayList<Action>();for(String row:text.split("\\R")){if(row.isBlank())continue;String[] a=row.split("\\|",4);if(a.length!=4)throw new IllegalArgumentException("тики | действие | параметр | длительность");int delay=Integer.parseInt(a[0].trim()),duration=Integer.parseInt(a[3].trim());String k=a[1].trim(),arg=a[2].trim();if(delay<0||delay>72000||duration<0||duration>72000||out.size()>=48||!Set.of("animation","command","look","approach","route","stop","wait","sound","event").contains(k))throw new IllegalArgumentException("Некорректное действие");if(k.equals("animation")&&(!arg.matches("[a-zA-Z0-9_.:-]{1,128}")||duration==0))throw new IllegalArgumentException("Анимация: имя и длительность > 0");if(k.equals("approach")&&duration==0)throw new IllegalArgumentException("Подход: укажи максимальное время");out.add(new Action(delay,k,arg,duration));}return List.copyOf(out);}
 public static final class Queue{
 private final List<Action> actions;private int index;private long due,finish;private long approachUntil;private boolean approaching;
 public Queue(String text,long tick){actions=parse(text);due=tick+(actions.isEmpty()?0:actions.get(0).delay);finish=tick;}
 public boolean tick(ServerPlayer p,StoryNpc n,long now){
 if(approaching){if(n.distanceToSqr(p)<=4||now>=approachUntil){n.getNavigation().stop();approaching=false;}else if(now%10==0)n.getNavigation().moveTo(p,1.0);}
 while(index<actions.size()&&due<=now){Action a=actions.get(index++);switch(a.kind){
 case "animation"->n.playSceneAnimation(a.arg,Math.max(1,a.duration),p);
 case "look"->n.getLookControl().setLookAt(p,45,45);
 case "approach"->{n.patrol(false);n.getNavigation().moveTo(p,1);approaching=true;approachUntil=now+a.duration;}
 case "route"->n.patrol(true);
 case "stop"->n.patrol(false);
 case "command"->p.serverLevel().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),a.arg.startsWith("/")?a.arg.substring(1):a.arg);
 case "sound"->com.denis.newdawn.resource.StoryAssets.sound(p,a.arg,100,false);
 case "event"->StoryEvents.emit(p,n.characterId(),a.arg);
 default->{}
 }if(!a.kind.equals("approach"))finish=Math.max(finish,now+a.duration);
 if(index<actions.size()){int delay=actions.get(index).delay;due=delay==0?now:Math.max(now,finish)+delay;if(delay>0&&approaching)due=Math.max(due,approachUntil+delay);}
 }return index==actions.size()&&now>=finish&&!approaching;
 }
 }
}