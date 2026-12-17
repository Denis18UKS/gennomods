package com.denis.newdawn.chat;
import com.denis.newdawn.entity.StoryNpc;
import net.minecraft.server.level.ServerPlayer;
import java.util.UUID;
public final class StorySpeaker{
 private StorySpeaker(){}
 public static String player(UUID id){return "player:"+id;}
 public static String npc(StoryNpc n){return n.skin().isBlank()?"default":"skin:"+n.skin();}
 public static String resolve(ServerPlayer target,String requested,StoryNpc bound){
  String s=requested==null?"":requested.trim();
  if(s.isEmpty()||s.equalsIgnoreCase("auto"))return bound==null?player(target.getUUID()):npc(bound);
  if(s.equals("???")||s.equalsIgnoreCase("Риша")||s.equalsIgnoreCase("risha")||s.equalsIgnoreCase("target")||s.equals("@s"))return player(target.getUUID());
  if(s.equalsIgnoreCase("npc")&&bound!=null)return npc(bound);
  if(s.startsWith("portrait:")||s.startsWith("skin:")){String path=s.substring(s.indexOf(':')+1);return validPath(path)?s:"default";}
  if(s.startsWith("player:")){String id=s.substring(7);try{return player(UUID.fromString(id));}catch(IllegalArgumentException ex){s=id;}}
  if(s.startsWith("npc:"))s=s.substring(4);
  var server=target.serverLevel().getServer();
  var p=server.getPlayerList().getPlayerByName(s);if(p!=null)return player(p.getUUID());
  if(bound!=null&&(s.equalsIgnoreCase(bound.characterId())||s.equalsIgnoreCase(bound.getName().getString())))return npc(bound);
  for(var level:server.getAllLevels())for(var e:level.getAllEntities())if(e instanceof StoryNpc n&&(s.equalsIgnoreCase(n.characterId())||s.equalsIgnoreCase(n.getName().getString())))return npc(n);
  return "default";
 }
 public static boolean validPath(String p){return p!=null&&p.length()<=200&&p.endsWith(".png")&&p.matches("[a-z0-9_./-]+")&&!p.startsWith("/")&&!p.contains("..");}
}