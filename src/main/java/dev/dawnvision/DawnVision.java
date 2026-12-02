package dev.dawnvision;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.common.NeoForge;
@Mod("dawnvision")
public final class DawnVision {
 public static final String ID="dawnvision";
 public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
 public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
 public static final net.neoforged.neoforge.registries.DeferredBlock<Block> SCREEN=BLOCKS.register("broadcast_screen",()->new Block(BlockBehaviour.Properties.of().strength(2)));
 public static final net.neoforged.neoforge.registries.DeferredBlock<Block> WINDOW=BLOCKS.register("virtual_window",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(2).noOcclusion()));
 public static final net.neoforged.neoforge.registries.DeferredBlock<LifeLight> LIGHT=BLOCKS.register("life_light",()->new LifeLight(BlockBehaviour.Properties.of().strength(1)));
 public static final net.neoforged.neoforge.registries.DeferredBlock<CornerLight> CORNER=BLOCKS.register("corner_life_light",()->new CornerLight(BlockBehaviour.Properties.of().strength(1).noOcclusion()));
 public static final net.neoforged.neoforge.registries.DeferredItem<BlockItem> CORNER_ITEM=ITEMS.registerSimpleBlockItem("corner_life_light",CORNER);
 public static final net.neoforged.neoforge.registries.DeferredItem<BlockItem> SCREEN_ITEM=ITEMS.registerSimpleBlockItem("broadcast_screen",SCREEN);
 public static final net.neoforged.neoforge.registries.DeferredItem<BlockItem> WINDOW_ITEM=ITEMS.registerSimpleBlockItem("virtual_window",WINDOW);
 public static final net.neoforged.neoforge.registries.DeferredItem<BlockItem> LIGHT_ITEM=ITEMS.registerSimpleBlockItem("life_light",LIGHT);
 public static final net.neoforged.neoforge.registries.DeferredItem<Item> TOOL=ITEMS.register("configurator",()->new Item(new Item.Properties().stacksTo(1)));
 public DawnVision(IEventBus bus){BLOCKS.register(bus);ITEMS.register(bus);VisionTabs.register(bus);bus.addListener(Net::register);NeoForge.EVENT_BUS.addListener(Net::login);NeoForge.EVENT_BUS.addListener(Net::stop);NeoForge.EVENT_BUS.addListener(ServerWindows::tick);}
}