package dev.dawnvision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.world.level.ChunkPos;
/** Bounded server collection, one source chunk per server tick. No mixins or portals. */
public final class ServerWindows {
 private static final Map<String,Watch> watches=new LinkedHashMap<>();
 private static final Map<UUID,Integer> requests=new HashMap<>();
 private static int cursor;
 private static final TicketType<String> CAMERA_TICKET=TicketType.create("dawnvision_camera",Comparator.<String>naturalOrder(),200);
 private static final ExecutorService ENCODE=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Dawn Vision snapshot encoder");t.setDaemon(true);return t;});
 static final class Watch {
  final Model.Point point;final Map<UUID,Integer> viewers=new HashMap<>();
  Job job;CompletableFuture<byte[]> encoding;byte[] latest;int lastDone=-10000;int lastError=-10000;int ticketCursor=0,warmUntil=0;boolean remote=false;
  Watch(Model.Point p){point=p;}
 }
 static final class Job {
  final ServerLevel level;final int x0,y0,z0,cx0,cz0,cx1,cz1;
  int cx,cz,section;final int[] cells=new int[VisionData.W*VisionData.H*VisionData.D];
  final Map<Integer,Integer> colors=new HashMap<>();
  Job(ServerLevel l,Model.Point p){level=l;x0=(int)Math.floor(p.x)-VisionData.R;y0=Math.max(l.getMinBuildHeight(),Math.min(l.getMaxBuildHeight()-VisionData.H,(int)Math.floor(p.y)-80));z0=(int)Math.floor(p.z)-VisionData.R;
  cx0=Math.floorDiv(x0,16);cz0=Math.floorDiv(z0,16);cx1=Math.floorDiv(x0+VisionData.W-1,16);cz1=Math.floorDiv(z0+VisionData.D-1,16);cx=cx0;cz=cz0;}
  boolean step(){
  LevelChunk chunk=level.getChunkSource().getChunkNow(cx,cz);
  // Never synchronously generate distant terrain for a decorative window.
  if(chunk==null){section=0;if(++cx>cx1){cx=cx0;cz++;}return cz>cz1;}
  int minX=Math.max(x0,cx*16),maxX=Math.min(x0+VisionData.W,cx*16+16);
  int minZ=Math.max(z0,cz*16),maxZ=Math.min(z0+VisionData.D,cz*16+16);
  int minY=Math.max(y0+section*32,level.getMinBuildHeight()),maxY=Math.min(Math.min(y0+section*32+32,y0+VisionData.H),level.getMaxBuildHeight());
  BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
  for(int y=minY;y<maxY;y++)for(int z=minZ;z<maxZ;z++)for(int x=minX;x<maxX;x++){
   pos.set(x,y,z);var s=chunk.getBlockState(pos);if(s.isAir()||s.is(DawnVision.WINDOW.get()))continue;
   int id=Block.getId(s);if(id<0||id>=0xfffffe)continue;
   if(!colors.containsKey(id)){int c=0x999999;try{c=s.getMapColor(level,pos).col;}catch(Exception ignored){}colors.put(id,c);}
   int light=Math.max(s.getLightEmission(),level.getBrightness(LightLayer.BLOCK,pos));
   cells[((y-y0)*VisionData.D+(z-z0))*VisionData.W+x-x0]=VisionData.pack(id,light);
  }
  if(++section*32>=VisionData.H){section=0;if(++cx>cx1){cx=cx0;cz++;}}return cz>cz1;
  }
  VisionData finish(){return new VisionData(x0,y0,z0,VisionData.W,VisionData.H,VisionData.D,level.getDayTime(),level.isRaining(),level.isThundering(),level.dimensionType().hasSkyLight(),cells,Map.copyOf(colors));}
 }
 static void request(ServerPlayer p,Model.Library l,String id){
  if(id==null||id.length()>64)return;
  Model.Surface a=null;for(var s:l.surfaces)if(id.equals(s.id)&&"window".equals(s.kind)){a=s;break;}
  if(a==null||!p.level().dimension().location().toString().equals(a.dimension)||Geometry.distanceSquared(a.rect,p.getX(),p.getEyeY(),p.getZ())>52*52)return;
  if(!p.serverLevel().getBlockState(new BlockPos(Geometry.closestBlock(p.getX(),a.rect.x1(),a.rect.x2()),Geometry.closestBlock(p.getEyeY(),a.rect.y1(),a.rect.y2()),Geometry.closestBlock(p.getZ(),a.rect.z1(),a.rect.z2()))).is(DawnVision.WINDOW.get()))return;
  Model.Point q=null;for(var v:l.points)if(v.id.equals(a.point)){q=v;break;}if(q==null)return;
  int tick=p.getServer().getTickCount();int last=requests.getOrDefault(p.getUUID(),-1000);if(tick-last<4)return;requests.put(p.getUUID(),tick);
  Watch w=watches.get(q.id);if(w==null){if(watches.size()>=3)return;w=new Watch(q);watches.put(q.id,w);}
  boolean fresh=!w.viewers.containsKey(p.getUUID());w.viewers.put(p.getUUID(),tick);
  if(fresh&&w.latest!=null)PacketDistributor.sendToPlayer(p,new Net.Snapshot(q.id,w.latest));
 }
 public static void tick(ServerTickEvent.Post event){
  MinecraftServer s=event.getServer();int t=s.getTickCount();
  if(t%100==0)requests.entrySet().removeIf(e->t-e.getValue()>200);
  watches.entrySet().removeIf(e->{e.getValue().viewers.entrySet().removeIf(v->t-v.getValue()>240||s.getPlayerList().getPlayer(v.getKey())==null);return e.getValue().viewers.isEmpty();});
  if(watches.isEmpty())return;
  var ws=new ArrayList<>(watches.values());Watch w=ws.get(Math.floorMod(cursor++,ws.size()));
  try{
   ServerLevel lev=s.getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(w.point.dimension)));if(lev==null)return;
   int pcx=Math.floorDiv((int)Math.floor(w.point.x),16),pcz=Math.floorDiv((int)Math.floor(w.point.z),16);
   boolean remote=lev.players().stream().noneMatch(p->p.distanceToSqr(w.point.x,w.point.y,w.point.z)<80*80);
   if(remote){
    if(!w.remote){w.ticketCursor=0;w.warmUntil=t+100;}
    int i=Math.floorMod(w.ticketCursor++,25);
    // At most one asynchronous FULL-chunk ticket per server tick across all cameras.
    lev.getChunkSource().addRegionTicket(CAMERA_TICKET,new ChunkPos(pcx+i%5-2,pcz+i/5-2),0,w.point.id);
   }
   w.remote=remote;
   if(w.encoding!=null){
    if(!w.encoding.isDone())return;
    w.latest=w.encoding.join();w.encoding=null;w.lastDone=t;
    for(UUID uuid:w.viewers.keySet()){ServerPlayer p=s.getPlayerList().getPlayer(uuid);if(p!=null)PacketDistributor.sendToPlayer(p,new Net.Snapshot(w.point.id,w.latest));}
    return;
   }
   if(w.job==null){
    if(t-w.lastDone<100||t-w.lastError<100||(remote&&t<w.warmUntil)||lev.getChunkSource().getChunkNow(pcx,pcz)==null)return;
    w.job=new Job(lev,w.point);
   }
   boolean done=false;long deadline=System.nanoTime()+1_500_000L;for(int i=0;i<8;i++){if(w.job.step()){done=true;break;}if(System.nanoTime()>=deadline)break;}
   if(done){VisionData data=w.job.finish();w.job=null;w.encoding=CompletableFuture.supplyAsync(()->{try{return data.encode();}catch(Exception e){throw new CompletionException(e);}},ENCODE);}
  }catch(Exception e){w.job=null;w.encoding=null;w.lastError=t;System.err.println("[Dawn Vision] Window snapshot: "+e);}
 }
 static void clear(){watches.clear();requests.clear();cursor=0;}
}