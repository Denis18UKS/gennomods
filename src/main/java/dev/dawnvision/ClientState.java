package dev.dawnvision;
public final class ClientState {
 public static Model.Library library=new Model.Library();
 public static void receive(String s){try{Model.Library l=Net.JSON.fromJson(s,Model.Library.class);if(l!=null)library=l;}catch(Exception ignored){}}
 public static final java.util.Map<String,VisionData> snapshots=new java.util.HashMap<>();
 public static void receiveSnapshot(String id,byte[] data){try{if(id.matches("[a-zA-Z0-9_-]{1,64}"))snapshots.put(id,VisionData.decode(data));}catch(Exception ignored){}}
 public static void send(Model.Request r){net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Up(Net.JSON.toJson(r)));}
}