package com.denis.newdawn;
import com.denis.newdawn.chat.MessageQueue;
import java.util.UUID;
public final class StoryChatQueueTest{
 public static void main(String[] args){var q=new MessageQueue<String>();var a=UUID.randomUUID();assert q.offer(a,"chat1",false);assert !q.offer(a,"duplicate",true);assert q.offer(UUID.randomUUID(),"chat2",false);assert q.offer(UUID.randomUUID(),"story1",true);assert q.offer(UUID.randomUUID(),"story2",true);assert q.poll().equals("story1");assert q.poll().equals("story2");assert q.poll().equals("chat1");assert q.poll().equals("chat2");assert q.poll()==null;assert !q.offer(a,"duplicate",false);q.clear();assert q.offer(a,"new session",false);assert q.poll().equals("new session");for(int i=0;i<256;i++)assert q.offer(UUID.randomUUID(),"queued",false);assert !q.offer(UUID.randomUUID(),"overflow",true);q.clear();assert q.pending()==0;System.out.println("Story chat queue assertions passed");}
}