package com.denis.newdawn.entity;
import com.denis.newdawn.NewDawn;
import com.denis.newdawn.npc.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.network.chat.Component;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.*;
public class StoryNpc extends PathfinderMob implements GeoEntity {
 private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
 private static final EntityDataAccessor<String> ANIM=SynchedEntityData.defineId(StoryNpc.class,EntityDataSerializers.STRING);
 private static final EntityDataAccessor<String> MODEL=SynchedEntityData.defineId(StoryNpc.class,EntityDataSerializers.STRING);
 private static final EntityDataAccessor<String> SKIN=SynchedEntityData.defineId(StoryNpc.class,EntityDataSerializers.STRING);
 private static final EntityDataAccessor<String> ANIM_FILE=SynchedEntityData.defineId(StoryNpc.class,EntityDataSerializers.STRING);
 private String characterId="";
 public String model(){return entityData.get(MODEL);}
 public String skin(){return entityData.get(SKIN);}
 public String animationFile(){return entityData.get(ANIM_FILE);}
 public String animationName(){return entityData.get(ANIM);}
 public void assets(String model,String skin,String file,String anim){entityData.set(MODEL,model);entityData.set(SKIN,skin);entityData.set(ANIM_FILE,file);animate(anim);}

 private final List<BlockPos> route=new ArrayList<>();
 private int routeIndex=0,wait=0,animationTicks=0;private UUID animationActor;private String animationEvent="";
 private boolean patrol=false;
 public StoryNpc(EntityType<? extends PathfinderMob> t, Level l){super(t,l);setPersistenceRequired();setInvulnerable(true);}
 public static AttributeSupplier.Builder attributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,0.27);}
 @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(ANIM,"");b.define(MODEL,"");b.define(SKIN,"");b.define(ANIM_FILE,"");}
 public String characterId(){return characterId.isBlank()?getUUID().toString():characterId;}
 public void characterId(String id){characterId=id;}
 public void animate(String name){entityData.set(ANIM,name);}
 public void cancelSceneAnimation(){animationTicks=0;animationActor=null;animate("");}
 public void playSceneAnimation(String name,int ticks,ServerPlayer p){animate(name);animationTicks=ticks;animationActor=p.getUUID();animationEvent=name;}
 public java.util.List<BlockPos> route(){return List.copyOf(route);}
 @Override protected void registerGoals(){goalSelector.addGoal(1,new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this,Player.class,8f));goalSelector.addGoal(2,new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(this));}
 public void addPoint(BlockPos p){if(route.size()<128)route.add(p.immutable());}
 public void clearRoute(){route.clear();routeIndex=0;getNavigation().stop();}
 public void patrol(boolean b){patrol=b;if(!b)getNavigation().stop();}
 public int points(){return route.size();}
 @Override public void tick(){super.tick();if(!level().isClientSide&&animationTicks>0&&--animationTicks==0){animate("");if(level() instanceof net.minecraft.server.level.ServerLevel l&&animationActor!=null){var p=l.getServer().getPlayerList().getPlayer(animationActor);if(p!=null)StoryEvents.emit(p,characterId(),"animation.finished."+animationEvent);}animationActor=null;}if(!level().isClientSide&&patrol&&!route.isEmpty()){if(wait>0){wait--;return;}BlockPos p=route.get(routeIndex%route.size());if(distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5)<2){routeIndex=(routeIndex+1)%route.size();wait=20;}else if(tickCount%20==0)getNavigation().moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,1.0);}}
 @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;if(p instanceof ServerPlayer sp){if(sp.getItemInHand(hand).getItem() instanceof com.denis.newdawn.item.DirectorTool tool && NpcNetwork.isAuthor(sp))tool.open(sp,this);else StoryEvents.interact(sp,characterId());}return InteractionResult.sidedSuccess(level().isClientSide);}
 @Override public void addAdditionalSaveData(CompoundTag t){super.addAdditionalSaveData(t);t.putString("CharacterId",characterId());t.putString("SceneAnimation",entityData.get(ANIM));t.putString("NpcModel",model());t.putString("NpcSkin",skin());t.putString("NpcAnimationFile",animationFile());t.putBoolean("Patrol",patrol);t.putInt("RouteIndex",routeIndex);t.putLongArray("Route",route.stream().mapToLong(BlockPos::asLong).toArray());}
 @Override public void readAdditionalSaveData(CompoundTag t){super.readAdditionalSaveData(t);characterId=t.getString("CharacterId");assets(t.getString("NpcModel"),t.getString("NpcSkin"),t.getString("NpcAnimationFile"),t.getString("SceneAnimation"));patrol=t.getBoolean("Patrol");routeIndex=Math.max(0,t.getInt("RouteIndex"));route.clear();for(long v:t.getLongArray("Route"))if(route.size()<128)route.add(BlockPos.of(v));}
 @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){c.add(new AnimationController<>(this,"main",5,s->{String a=entityData.get(ANIM);if(!animationFile().isBlank()&&a.isBlank())return PlayState.STOP;return s.setAndContinue(RawAnimation.begin().thenLoop(a.isBlank()?(s.isMoving()?"walk":"idle"):a));}));c.add(new AnimationController<>(this,"eyes",0,s->model().isBlank()&&animationFile().isBlank()?s.setAndContinue(RawAnimation.begin().thenLoop("eyes")):PlayState.STOP));}
 @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
