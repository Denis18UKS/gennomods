package dev.dawnvision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.sounds.SoundSource;
@EventBusSubscriber(modid="dawnvision",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
public final class TvSoundOptions {
 private TvSoundOptions(){}
 static void refresh(Minecraft m){TvVolume.load(m.gameDirectory.toPath());if(m.options!=null)TvVolume.master(m.options.getSoundSourceVolume(SoundSource.MASTER));}
 @SubscribeEvent public static void tick(ClientTickEvent.Post e){refresh(Minecraft.getInstance());}
 @SubscribeEvent public static void init(ScreenEvent.Init.Post e){
  if(!(e.getScreen() instanceof SoundOptionsScreen))return;
  refresh(Minecraft.getInstance());
  for(var child:e.getScreen().children())if(child instanceof OptionsList list){
   OptionInstance<Double> option=new OptionInstance<>("options.dawnvision.television",OptionInstance.noTooltip(),
    (caption,value)->Component.translatable("options.generic_value",caption,Math.round(value*100)+"%"),
    OptionInstance.UnitDouble.INSTANCE,(double)TvVolume.get(),TvVolume::set);
   list.addBig(option);break;
  }
 }
}