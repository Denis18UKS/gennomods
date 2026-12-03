package dev.dawnvision;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Tab metadata does not resolve any mod item during registry initialization. */
public final class VisionTabs {
 private static final ResourceKey<CreativeModeTab> KEY=ResourceKey.create(Registries.CREATIVE_MODE_TAB,ResourceLocation.fromNamespaceAndPath("dawnvision","main"));
 private static final ResourceKey<CreativeModeTab> SIG_KEY=ResourceKey.create(Registries.CREATIVE_MODE_TAB,ResourceLocation.fromNamespaceAndPath("dawnvision","sig"));
 private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"dawnvision");
 static {
  TABS.register("sig",()->CreativeModeTab.builder()
   .title(Component.translatable("itemGroup.dawnvision.sig"))
   .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
   .icon(()->new ItemStack(DawnVision.SIG_BADGE.get()))
   .build());
  TABS.register("main",()->CreativeModeTab.builder()
   .title(Component.translatable("itemGroup.dawnvision.main"))
   .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
   .icon(()->new ItemStack(Items.SPYGLASS))
   .build());
 }
 private VisionTabs(){}
 static void register(IEventBus bus){TABS.register(bus);bus.addListener(VisionTabs::populate);}
 private static void populate(BuildCreativeModeTabContentsEvent e){
  if(SIG_KEY.equals(e.getTabKey())){
   e.accept(DawnVision.SIG_SIGN_ITEM.get());
   e.accept(DawnVision.SIG_BADGE.get());
   e.accept(DawnVision.SIG_FLAG_ITEM.get());
   e.accept(DawnVision.SIG_BANNER_ITEM.get());
   return;
  }
  if(!KEY.equals(e.getTabKey()))return;
  e.accept(DawnVision.WINDOW_ITEM.get());
  e.accept(DawnVision.SCREEN_ITEM.get());
  e.accept(DawnVision.LIGHT_ITEM.get());
  e.accept(DawnVision.CORNER_ITEM.get());
  e.accept(DawnVision.TOOL.get());
 }
}