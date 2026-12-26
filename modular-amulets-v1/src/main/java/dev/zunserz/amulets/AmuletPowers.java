package dev.zunserz.amulets;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.*;

public final class AmuletPowers {
 private static final String PREFIX="modularamulets:";
 private record Applied(int amplifier,int until){}
 private static final Map<ServerPlayer,Map<Holder<MobEffect>,Applied>> APPLIED=new WeakHashMap<>();
 public static int power(CrystalData d,String id){return d!=null&&d.active(PREFIX+id)?Math.min(16,d.effectiveLevel(PREFIX+id)):0;}
 private static CrystalData data(ServerPlayer p){return p.isSpectator()?null:ModularAmulets.worn(p).map(CrystalStacks::read).orElse(null);}
 public static void tick(ServerPlayer p,CrystalData d){
  Map<Holder<MobEffect>,Applied> owned=APPLIED.computeIfAbsent(p,k->new HashMap<>());
  // Clear only effects installed by this amulet, rather than other potion effects.
  for(var it=owned.entrySet().iterator();it.hasNext();){var e=it.next();var current=p.getEffect(e.getKey());String id=e.getKey().unwrapKey().map(k->k.location().toString()).orElse("");
   boolean periodic=id.equals("minecraft:absorption")&&power(d,"periodic_absorption")>0&&Math.min(3,power(d,"periodic_absorption")-1)==e.getValue().amplifier();
   if(!periodic&&(d==null||!d.active(id)||d.effectiveLevel(id)-1!=e.getValue().amplifier())){
    if(current!=null&&current.getAmplifier()==e.getValue().amplifier()&&Math.abs(current.getDuration()-(e.getValue().until()-p.tickCount))<=2&&current.isAmbient()&&!current.isVisible())p.removeEffect(e.getKey());
    it.remove();
   }else if(current==null)it.remove();
  }
  if(p.tickCount%10==0&&d!=null)d.effects().forEach((id,max)->{
   int l=d.effectiveLevel(id);if(l<=0||id.startsWith(PREFIX))return;ResourceLocation loc=ResourceLocation.tryParse(id);if(loc==null)return;
   BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT,loc)).ifPresent(effect->{
    var current=p.getEffect(effect);int duration=id.equals("minecraft:night_vision")?260:40;
    if(current==null||current.getAmplifier()<l-1||current.getAmplifier()==l-1&&current.getDuration()<duration-12){
     p.addEffect(new MobEffectInstance(effect,duration,l-1,true,false,true));owned.put(effect,new Applied(l-1,p.tickCount+duration));
    }
   });
  });
  if(p.tickCount%5==0){
   attribute(p,Attributes.KNOCKBACK_RESISTANCE,"knockback",Math.min(1,power(d,"knockback_guard")*.25));
   attribute(p,Attributes.BLOCK_INTERACTION_RANGE,"block_reach",power(d,"reach")*.5);
   attribute(p,Attributes.ENTITY_INTERACTION_RANGE,"entity_reach",power(d,"reach")*.35);
   attribute(p,Attributes.WATER_MOVEMENT_EFFICIENCY,"swim",Math.min(1,power(d,"swim")*.25));
  }
  if(d==null)return;
  if(power(d,"freeze_guard")>0)p.setTicksFrozen(0);
  if(power(d,"poison_guard")>0)p.removeEffect(MobEffects.POISON);
  if(power(d,"levitation_guard")>0)p.removeEffect(MobEffects.LEVITATION);
  if(p.tickCount%20==0&&power(d,"hunger_guard")>0){
   // Refund a portion of natural food exhaustion, without adding food points.
   var food=p.getFoodData();food.setExhaustion(Math.max(0,food.getExhaustionLevel()-.15f*power(d,"hunger_guard")));
  }
  if(p.tickCount%200==0&&power(d,"periodic_absorption")>0){int amp=Math.min(3,power(d,"periodic_absorption")-1);var current=p.getEffect(MobEffects.ABSORPTION);if(current==null||current.getAmplifier()<amp||current.getDuration()<30){p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,amp,true,false,true));owned.put(MobEffects.ABSORPTION,new Applied(amp,p.tickCount+200));}}
  if(p.tickCount%5!=0)return;
  int item=power(d,"item_magnet"),xp=power(d,"xp_magnet");
  if(item>0)for(ItemEntity e:p.serverLevel().getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(3+item),x->x.isAlive()&&!x.hasPickUpDelay()))pull(e,p);
  if(xp>0)for(ExperienceOrb e:p.serverLevel().getEntitiesOfClass(ExperienceOrb.class,p.getBoundingBox().inflate(4+xp),Entity::isAlive))pull(e,p);
  int radius=d.effectiveLevel(CrystalData.CREEPER);
  if(radius>0)for(Creeper c:p.serverLevel().getEntitiesOfClass(Creeper.class,p.getBoundingBox().inflate(radius),x->x.distanceToSqr(p)<(double)radius*radius&&!x.isIgnited())){
   if(c.getTarget()==p)c.setTarget(null);if(c.getTarget()!=null)continue;c.setSwellDir(-1);
   Vec3 v=c.position().subtract(p.position()).multiply(1,0,1).normalize();if(v.lengthSqr()<.01)v=new Vec3(1,0,0);
   Vec3 dest=c.position().add(v.scale(6));c.getNavigation().moveTo(dest.x,dest.y,dest.z,1.3);
  }
  int ph=power(d,"repel_phantoms");if(ph>0)for(Phantom e:p.serverLevel().getEntitiesOfClass(Phantom.class,p.getBoundingBox().inflate(12+ph),x->x.distanceToSqr(p)<(12+ph)*(12+ph))){
   if(e.getTarget()==p)e.setTarget(null);if(e.getTarget()==null){Vec3 v=e.position().subtract(p.position()).normalize();e.setDeltaMovement(e.getDeltaMovement().scale(.6).add(v.scale(.45)).add(0,.1,0));}
  }
 }
 private static void attribute(ServerPlayer p,Holder<Attribute> a,String key,double amount){var instance=p.getAttribute(a);if(instance==null)return;var id=ResourceLocation.fromNamespaceAndPath(ModularAmulets.ID,key);var old=instance.getModifier(id);if(old!=null&&old.amount()==amount)return;if(old!=null)instance.removeModifier(id);if(amount>0)instance.addTransientModifier(new AttributeModifier(id,amount,AttributeModifier.Operation.ADD_VALUE));}
 private static void pull(Entity e,ServerPlayer p){Vec3 v=p.position().add(0,.5,0).subtract(e.position());if(v.lengthSqr()>.04)e.setDeltaMovement(e.getDeltaMovement().scale(.65).add(v.normalize().scale(.28)));}
 public static void death(LivingDeathEvent e){if(e.getSource().getEntity() instanceof ServerPlayer p&&e.getEntity() instanceof net.minecraft.world.entity.Mob){int l=power(data(p),"kill_heal");if(l>0)p.heal(Math.min(8,l*2));}}
 public static void experience(LivingExperienceDropEvent e){if(e.getAttackingPlayer() instanceof ServerPlayer p){int l=power(data(p),"xp_bonus");if(l>0)e.setDroppedExperience((int)Math.min(Integer.MAX_VALUE,e.getDroppedExperience()*(1+.15*l)));}}
 public static void fall(LivingFallEvent e){if(e.getEntity() instanceof ServerPlayer p){int l=power(data(p),"fall_guard");if(l>0)e.setDamageMultiplier(e.getDamageMultiplier()*Math.max(.15f,1-.25f*l));}}
}
