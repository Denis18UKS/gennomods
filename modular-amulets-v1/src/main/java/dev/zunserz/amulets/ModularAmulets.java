package dev.zunserz.amulets;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import top.theillusivec4.curios.api.CuriosApi;

@Mod(ModularAmulets.ID)
public final class ModularAmulets {
 public static final String ID="modularamulets";
 public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
 public static final CrystalData BLANK=CrystalData.of(0xffffff,Map.of(),0);
 public static final DeferredItem<AmuletItem> PENDANT=ITEMS.register("pendant",()->new AmuletItem(AmuletItem.Kind.PENDANT,BLANK));
 public static final DeferredItem<AmuletItem> AMULET=ITEMS.register("amulet",()->new AmuletItem(AmuletItem.Kind.AMULET,BLANK));
 public static final DeferredItem<AmuletItem> CRYSTAL=ITEMS.register("crystal",()->new AmuletItem(AmuletItem.Kind.CRYSTAL,BLANK));
 private static final List<DeferredItem<AmuletItem>> BASES=new ArrayList<>();
 public static final DeferredItem<AmuletItem> RUBY=crystal("ruby",0xff2038,"strength",0);
 public static final DeferredItem<AmuletItem> SAPPHIRE=crystal("sapphire",0x164eff,"water_breathing",0);
 public static final DeferredItem<AmuletItem> EMERALD=crystal("emerald",0x21d94f,"regeneration",0);
 public static final DeferredItem<AmuletItem> AMETHYST=crystal("amethyst",0xa435ed,"night_vision",12);
 public static final DeferredItem<AmuletItem> AMBER=crystal("amber",0xffa01b,"fire_resistance",0);
 public static final DeferredItem<AmuletItem> AQUAMARINE=crystal("aquamarine",0x24d9ed,"speed",0);
 public static final DeferredItem<AmuletItem> DIAMOND=crystal("diamond",0xd8f5ff,"resistance",0);
 public static final DeferredItem<AmuletItem> ONYX=crystal("onyx",0x483948,"",16);
 public static final DeferredItem<AmuletItem> TOPAZ=crystal("topaz",0xffdf2d,"haste",0);
 public static final DeferredItem<AmuletItem> JADE=crystal("jade",0xa0e743,"jump_boost",0);
 public static final DeferredItem<AmuletItem> MOONSTONE=crystal("moonstone",0x87b8ff,"slow_falling",0);
 public static final DeferredItem<AmuletItem> SUNSTONE=crystal("sunstone",0xffc857,"luck",0);
 public static final DeferredItem<AmuletItem> SILVER=crystal("silver",0xc6c9d6,"invisibility",0);
 private static DeferredItem<AmuletItem> crystal(String id,int color,String effect,int repel){
  var item=ITEMS.register(id,()->new AmuletItem(AmuletItem.Kind.CRYSTAL,CrystalData.of(color,effect.isEmpty()?Map.of():Map.of("minecraft:"+effect,1),repel)));
  BASES.add(item);return item;
 }
 public ModularAmulets(IEventBus bus){
  ITEMS.register(bus);bus.addListener(this::tab);bus.addListener(this::commonSetup);
  NeoForge.EVENT_BUS.addListener(AmuletCommands::register);
  NeoForge.EVENT_BUS.addListener(this::tick);
 }
 private void tab(BuildCreativeModeTabContentsEvent event){
  if(event.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES){
   event.accept(PENDANT.get());for(var x:BASES)event.accept(x.get());
   event.accept(CrystalStacks.write(new ItemStack(AMULET.get()),AMETHYST.get().preset()));
  }
 }
 private void commonSetup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event){
  event.enqueueWork(()->{
   CuriosApi.registerCurioPredicate(ResourceLocation.fromNamespaceAndPath(ID,"assembled_amulet"),s->s.stack().is(AMULET.get()));
   CuriosApi.registerCurio(AMULET.get(),new top.theillusivec4.curios.api.type.capability.ICurioItem(){
    @Override public boolean canEquip(top.theillusivec4.curios.api.SlotContext ctx,ItemStack stack){return slotPriority(ctx.identifier())<3;}
    @Override public boolean canEquipFromUse(top.theillusivec4.curios.api.SlotContext ctx,ItemStack stack){return canEquip(ctx,stack);}
   });
  });
 }
 private static int slotPriority(String id){return switch(id){case "amulet"->0;case "charm"->1;case "necklace"->2;default->3;};}
 private static Optional<top.theillusivec4.curios.api.SlotResult> primary(net.minecraft.world.entity.LivingEntity entity){
  return CuriosApi.getCuriosInventory(entity).flatMap(h->h.findCurios(AMULET.get()).stream()
   .filter(s->slotPriority(s.slotContext().identifier())<3&&h.isSlotActive(s.slotContext().identifier(),s.slotContext().index()))
   .min(Comparator.<top.theillusivec4.curios.api.SlotResult>comparingInt(s->slotPriority(s.slotContext().identifier())).thenComparingInt(s->s.slotContext().index())));
 }
 public static boolean isPrimarySlot(net.minecraft.world.entity.LivingEntity entity,String slot,int index){
  return primary(entity).map(s->s.slotContext().identifier().equals(slot)&&s.slotContext().index()==index).orElse(false);
 }
 public static Optional<ItemStack> worn(ServerPlayer p){return primary(p).map(s->s.stack());}
 private void tick(PlayerTickEvent.Post event){
  if(!(event.getEntity() instanceof ServerPlayer p)||p.isSpectator()||p.tickCount%10!=0)return;
  worn(p).ifPresent(stack->{
   CrystalData d=CrystalStacks.read(stack);
   if(p.tickCount%20==0)d.effects().forEach((id,level)->{
    ResourceLocation loc=ResourceLocation.tryParse(id);if(loc==null)return;
    BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT,loc)).ifPresent(effect->{
      var current=p.getEffect(effect);
      if(current==null||current.getAmplifier()<level-1||current.getAmplifier()==level-1&&current.getDuration()<230)
        p.addEffect(new MobEffectInstance(effect,260,level-1,true,false,true));
    });
   });
   if(d.repel()>0){
    for(Creeper c:p.serverLevel().getEntitiesOfClass(Creeper.class,p.getBoundingBox().inflate(d.repel()),x->x.distanceToSqr(p)<(double)d.repel()*d.repel()&&!x.isIgnited())){
     if(c.getTarget()==p)c.setTarget(null);
     if(c.getTarget()!=null)continue;
     c.setSwellDir(-1);
     Vec3 direction=c.position().subtract(p.position());if(direction.horizontalDistanceSqr()<0.01)direction=new Vec3(1,0,0);
     Vec3 dest=c.position().add(direction.multiply(1,0,1).normalize().scale(6));
     c.getNavigation().moveTo(dest.x,dest.y,dest.z,1.3);
    }
   }
  });
 }
}
