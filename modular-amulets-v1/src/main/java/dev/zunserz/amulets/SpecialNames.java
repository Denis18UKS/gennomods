package dev.zunserz.amulets;
import java.util.Set;
import net.minecraft.network.chat.Component;
public final class SpecialNames{
 public static final Set<String> IDS=Set.of("modularamulets:kill_heal","modularamulets:item_magnet","modularamulets:xp_magnet","modularamulets:hunger_guard","modularamulets:fall_guard","modularamulets:levitation_guard","modularamulets:swim","modularamulets:knockback_guard","modularamulets:freeze_guard","modularamulets:reach","modularamulets:poison_guard","modularamulets:xp_bonus","modularamulets:repel_phantoms","modularamulets:periodic_absorption");
 public static net.minecraft.network.chat.MutableComponent label(String id){return Component.translatable("effect."+id.replace(':','.'));}
}
