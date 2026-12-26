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
 public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
 public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
 public static final CrystalData BLANK=CrystalData.of(0xffffff,Map.of(),0);
 public static final DeferredItem<AmuletItem> PENDANT=ITEMS.register("pendant",()->new AmuletItem(AmuletItem.Kind.PENDANT,BLANK));
 public static final DeferredItem<AmuletItem> AMULET=ITEMS.register("amulet",()->new AmuletItem(AmuletItem.Kind.AMULET,BLANK));
 public static final DeferredItem<AmuletItem> CRYSTAL=ITEMS.register("crystal",()->new AmuletItem(AmuletItem.Kind.CRYSTAL,BLANK));
 public record GemType(String id,DeferredItem<AmuletItem> item,DeferredItem<AmuletItem> shard,DeferredBlock<net.minecraft.world.level.block.Block> ore,DeferredItem<net.minecraft.world.item.BlockItem> oreItem,int chance) {}
 public static final List<GemType> GEMS=new ArrayList<>();
 public static final DeferredItem<AmuletItem> BLANK_GEM=ITEMS.register("crystal_blank",()->new AmuletItem(AmuletItem.Kind.BLANK,CrystalData.of(0xbde9ef,Map.of(),0).withFrame(0xb78842)));
 public static final DeferredItem<GuideItem> GUIDE=ITEMS.register("guide",GuideItem::new);
 public static final DeferredItem<AmuletItem> RUBY=crystal("ruby",0xff2038,"minecraft:strength",0,15);
 public static final DeferredItem<AmuletItem> SAPPHIRE=crystal("sapphire",0x164eff,"minecraft:water_breathing",0,25);
 public static final DeferredItem<AmuletItem> EMERALD=crystal("emerald",0x21d94f,"minecraft:regeneration",0,15);
 public static final DeferredItem<AmuletItem> AMETHYST=crystal("amethyst",0xa435ed,"minecraft:night_vision",12,15);
 public static final DeferredItem<AmuletItem> AMBER=crystal("amber",0xffa01b,"minecraft:fire_resistance",0,20);
 public static final DeferredItem<AmuletItem> AQUAMARINE=crystal("aquamarine",0x24d9ed,"minecraft:speed",0,25);
 public static final DeferredItem<AmuletItem> DIAMOND=crystal("diamond",0xd8f5ff,"minecraft:resistance",0,10);
 public static final DeferredItem<AmuletItem> ONYX=crystal("onyx",0x483948,"",16,15);
 public static final DeferredItem<AmuletItem> TOPAZ=crystal("topaz",0xffdf2d,"minecraft:haste",0,20);
 public static final DeferredItem<AmuletItem> JADE=crystal("jade",0xa0e743,"minecraft:jump_boost",0,30);
 public static final DeferredItem<AmuletItem> MOONSTONE=crystal("moonstone",0x87b8ff,"minecraft:slow_falling",0,20);
 public static final DeferredItem<AmuletItem> SUNSTONE=crystal("sunstone",0xffc857,"minecraft:luck",0,15);
 public static final DeferredItem<AmuletItem> SILVER=crystal("silver",0xc6c9d6,"minecraft:invisibility",0,10);
 public static final DeferredItem<AmuletItem> GARNET=crystal("garnet",0x9f173a,"modularamulets:kill_heal",0,12);
 public static final DeferredItem<AmuletItem> TOURMALINE=crystal("tourmaline",0x32cccc,"modularamulets:item_magnet",0,20);
 public static final DeferredItem<AmuletItem> OPAL=crystal("opal",0xe8e5e2,"modularamulets:xp_magnet",0,20);
 public static final DeferredItem<AmuletItem> CITRINE=crystal("citrine",0xe88f35,"modularamulets:hunger_guard",0,15);
 public static final DeferredItem<AmuletItem> QUARTZ_CRYSTAL=crystal("quartz_crystal",0xf4fcff,"modularamulets:fall_guard",0,25);
 public static final DeferredItem<AmuletItem> TANZANITE=crystal("tanzanite",0x7548c8,"modularamulets:levitation_guard",0,15);
 public static final DeferredItem<AmuletItem> LAZURITE=crystal("lazurite",0x399bd9,"modularamulets:swim",0,25);
 public static final DeferredItem<AmuletItem> AGATE=crystal("agate",0xcfb88f,"modularamulets:knockback_guard",0,20);
 public static final DeferredItem<AmuletItem> RHODONITE=crystal("rhodonite",0xd4468b,"minecraft:health_boost",0,10);
 public static final DeferredItem<AmuletItem> LARIMAR=crystal("larimar",0x9bdce8,"modularamulets:freeze_guard",0,30);
 public static final DeferredItem<AmuletItem> LABRADORITE=crystal("labradorite",0x686583,"modularamulets:reach",0,8);
 public static final DeferredItem<AmuletItem> MALACHITE=crystal("malachite",0x8fcd4c,"modularamulets:poison_guard",0,15);
 public static final DeferredItem<AmuletItem> HELIODOR=crystal("heliodor",0xf0c63c,"modularamulets:xp_bonus",0,10);
 public static final DeferredItem<AmuletItem> ALEXANDRITE=crystal("alexandrite",0x753ca8,"modularamulets:repel_phantoms",0,8);
 public static final DeferredItem<AmuletItem> MORGANITE=crystal("morganite",0xeaaec4,"modularamulets:periodic_absorption",0,5);
 private static DeferredItem<AmuletItem> crystal(String id,int color,String effect,int repel,int chance){
  var item=ITEMS.register(id,()->new AmuletItem(AmuletItem.Kind.CRYSTAL,CrystalData.of(color,effect.isEmpty()?Map.of():Map.of(effect,1),repel)));
  var shard=ITEMS.register(id+"_shard",()->new AmuletItem(AmuletItem.Kind.SHARD,CrystalData.of(color,Map.of(),0)));
  var ore=BLOCKS.register(id+"_ore",()->new net.minecraft.world.level.block.Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE)));
  var oreItem=ITEMS.register(id+"_ore",()->new BlockItem(ore.get(),new Item.Properties()));
  GEMS.add(new GemType(id,item,shard,ore,oreItem,chance));return item;
 }
 public static ItemStack assembled(ItemStack gem){return CrystalStacks.write(new ItemStack(AMULET.get()),CrystalStacks.read(gem).withFrame(BLANK.frame()));}
 public static ItemStack exampleComposite(){return CrystalStacks.fuse(new ItemStack(RUBY.get()),new ItemStack(SAPPHIRE.get()));}
 public static final DeferredHolder<CreativeModeTab,CreativeModeTab> AMULET_TAB=TABS.register("amulets",()->CreativeModeTab.builder()
  .title(net.minecraft.network.chat.Component.translatable("itemGroup.modularamulets.amulets"))
  .icon(()->new ItemStack(AMETHYST.get()))
  .displayItems((params,out)->{
   out.accept(GUIDE.get());out.accept(PENDANT.get());out.accept(BLANK_GEM.get());
   for(var g:GEMS)out.accept(g.item().get());
   out.accept(exampleComposite());out.accept(assembled(new ItemStack(AMETHYST.get())));
   for(var g:GEMS)out.accept(g.shard().get());
   for(var g:GEMS)out.accept(g.oreItem().get());
  }).build());
 public ModularAmulets(IEventBus bus){
  BLOCKS.register(bus);ITEMS.register(bus);TABS.register(bus);bus.addListener(this::commonSetup);
  NeoForge.EVENT_BUS.addListener(AmuletCommands::register);
  NeoForge.EVENT_BUS.addListener(this::tick);
  NeoForge.EVENT_BUS.addListener(AmuletPowers::death);
  NeoForge.EVENT_BUS.addListener(AmuletPowers::experience);
  NeoForge.EVENT_BUS.addListener(AmuletPowers::fall);
 }
 private void commonSetup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event){
  event.enqueueWork(()->{
   CuriosApi.registerCurioPredicate(ResourceLocation.fromNamespaceAndPath(ID,"assembled_amulet"),s->s.stack().is(AMULET.get()));
   CuriosApi.registerCurio(AMULET.get(),new top.theillusivec4.curios.api.type.capability.ICurioItem(){
    @Override public boolean canEquip(top.theillusivec4.curios.api.SlotContext ctx,ItemStack stack){return slotPriority(ctx.identifier())<3;}
    @Override public boolean canEquipFromUse(top.theillusivec4.curios.api.SlotContext ctx,ItemStack stack){return !ctx.entity().isShiftKeyDown()&&canEquip(ctx,stack);}
   });
  });
 }
 private static int slotPriority(String id){return switch(id){case "amulet"->0;case "charm"->1;case "necklace"->2;default->3;};}
 public static Optional<top.theillusivec4.curios.api.SlotResult> primary(net.minecraft.world.entity.LivingEntity entity){
  return CuriosApi.getCuriosInventory(entity).flatMap(h->h.findCurios(AMULET.get()).stream()
   .filter(s->slotPriority(s.slotContext().identifier())<3&&h.isSlotActive(s.slotContext().identifier(),s.slotContext().index()))
   .min(Comparator.<top.theillusivec4.curios.api.SlotResult>comparingInt(s->slotPriority(s.slotContext().identifier())).thenComparingInt(s->s.slotContext().index())));
 }
 public static boolean isPrimarySlot(net.minecraft.world.entity.LivingEntity entity,String slot,int index){
  return primary(entity).map(s->s.slotContext().identifier().equals(slot)&&s.slotContext().index()==index).orElse(false);
 }
 public static Optional<ItemStack> worn(ServerPlayer p){return primary(p).map(s->s.stack());}
 private void tick(PlayerTickEvent.Post event){
  if(!(event.getEntity() instanceof ServerPlayer p))return;
  AmuletPowers.tick(p,p.isSpectator()?null:worn(p).map(CrystalStacks::read).orElse(null));
 }
}
