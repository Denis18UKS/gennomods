package com.denis.newdawn.chat;
import java.util.*;
/** Client presentation queue: current line never interrupted, story FIFO before ordinary FIFO. */
public final class MessageQueue<T>{
 private record Entry<T>(UUID id,T value){}
 private final ArrayDeque<Entry<T>> story=new ArrayDeque<>(),chat=new ArrayDeque<>();
 private final LinkedHashSet<UUID> seen=new LinkedHashSet<>();
 private static final int MAX_PENDING=256,MAX_SEEN=1024;
 public boolean offer(UUID id,T value,boolean priority){
  if(seen.contains(id)||story.size()+chat.size()>=MAX_PENDING)return false;
  seen.add(id);if(seen.size()>MAX_SEEN)seen.remove(seen.iterator().next());
  (priority?story:chat).addLast(new Entry<>(id,value));return true;
 }
 public T poll(){var e=story.isEmpty()?chat.pollFirst():story.pollFirst();return e==null?null:e.value();}
 public int pending(){return story.size()+chat.size();}
 public void clear(){story.clear();chat.clear();seen.clear();}
}