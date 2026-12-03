package com.denis.newdawn.client;
import com.denis.newdawn.npc.*;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import java.util.List;
public final class DirectorClient{
 public static void receive(DirectorNetwork.Packet p){var mc=Minecraft.getInstance();switch(p.op()){
 case "library"->mc.setScreen(new DialogueLibraryScreen(DirectorNetwork.JSON.fromJson(p.json(),DirectorNetwork.BindingLibrary.class)));
 case "checkpoints"->mc.setScreen(new CheckpointScreen(DirectorNetwork.JSON.fromJson(p.json(),new TypeToken<List<CheckpointData.Entry>>(){}.getType())));
 case "line"->mc.setScreen(new DirectedLineScreen(DirectorNetwork.JSON.fromJson(p.json(),DirectorNetwork.LineView.class)));
 case "close"->{if(mc.screen instanceof DirectedLineScreen)mc.setScreen(null);}
 default->{}
 }}
}