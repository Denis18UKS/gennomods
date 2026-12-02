package dev.dawnvision;
import java.util.*;
/** Server-side group operations. IDs are stable; group members are television IDs only. */
public final class BroadcastGroups {
 private BroadcastGroups(){}
 public static Model.Group find(Model.Library l,String id){return l.groups.stream().filter(g->g.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Группа не найдена"));}
 public static List<Model.Surface> members(Model.Library l,Model.Group g){Set<String> ids=new HashSet<>(g.members);return l.surfaces.stream().filter(s->"tv".equals(s.kind)&&ids.contains(s.id)).toList();}
 public static void setMembers(Model.Library l,Model.Group g,List<String> ids){
 if(ids==null||ids.size()>256)throw new IllegalArgumentException("Неверный список экранов");
 Set<String> valid=new HashSet<>();for(var s:l.surfaces)if("tv".equals(s.kind))valid.add(s.id);
 if(!valid.containsAll(ids))throw new IllegalArgumentException("Телевизор не найден");
 g.members=new ArrayList<>(new LinkedHashSet<>(ids));
 }
 public static void start(List<Model.Surface> targets,Model.Request r,long now){
 if(targets.isEmpty())throw new IllegalArgumentException("Нет телевизоров в группе");
 if(r.media==null||!r.media.matches("[a-zA-Z0-9_-]{1,100}\\.mp4"))throw new IllegalArgumentException("Выберите MP4");
 if(!Float.isFinite(r.volume))throw new IllegalArgumentException("Неверная громкость");
 for(var s:targets){s.media=r.media;s.loop=r.loop;s.volume=Math.max(0,Math.min(1,r.volume));s.radius=Math.max(8,Math.min(256,r.radius));s.playing=true;s.start=now;s.offset=0;}
 }
 public static void pause(List<Model.Surface> targets,long now){for(var s:targets)if(s.playing){s.offset+=Math.max(0,now-s.start)/1000d;s.playing=false;}}
 public static void resume(List<Model.Surface> targets,long now){for(var s:targets)if(!s.playing&&!s.media.isBlank()){s.start=now;s.playing=true;}}
 public static void stop(List<Model.Surface> targets){for(var s:targets){s.playing=false;s.offset=0;}}
 public static String stream(Model.Surface s){return s.media+"|"+s.start+"|"+s.offset+"|"+s.loop;}
 public static Map<String,Float> audioGains(Map<String,Float> candidates,Map<String,String> media){
 Map<String,String> best=new HashMap<>();
 for(var e:candidates.entrySet()){String m=media.get(e.getKey());if(m==null)continue;String old=best.get(m);if(old==null||e.getValue()>candidates.get(old)||e.getValue().equals(candidates.get(old))&&e.getKey().compareTo(old)<0)best.put(m,e.getKey());}
 Map<String,Float> out=new HashMap<>();for(var e:candidates.entrySet())out.put(e.getKey(),e.getKey().equals(best.get(media.get(e.getKey())))?e.getValue():0f);return out;
 }
}