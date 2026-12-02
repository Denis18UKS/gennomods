package dev.dawnvision;
public final class ClientState {
 public static Model.Library library=new Model.Library();
 public static void receive(String s){try{Model.Library l=Net.JSON.fromJson(s,Model.Library.class);if(l!=null)library=l;}catch(Exception ignored){}}
 public static void send(Model.Request r){net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Up(Net.JSON.toJson(r)));}
}