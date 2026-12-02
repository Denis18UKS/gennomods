package com.denis.newdawn.npc;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.entity.StoryNpc;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
@EventBusSubscriber(modid=NewDawn.MOD_ID,bus=EventBusSubscriber.Bus.MOD)
public final class NpcAttributes{
 @SubscribeEvent public static void register(EntityAttributeCreationEvent e){e.put(NewDawn.NPC.get(),StoryNpc.attributes().build());}
}