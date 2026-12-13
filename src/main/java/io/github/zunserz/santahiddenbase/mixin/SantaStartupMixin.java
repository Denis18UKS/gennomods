package io.github.zunserz.santahiddenbase.mixin;

import net.neoforged.neoforge.event.level.LevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="net.liukrast.santa.Santa", remap=false)
public abstract class SantaStartupMixin {
    // Preserve original initialization and existing-base checks; defer native automatic placement only.
    @Inject(method="loadLevel", at=@At(value="INVOKE", target="Lnet/liukrast/santa/world/level/levelgen/SantaBase;generate(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"), cancellable=true, require=1, remap=false)
    private void hiddenBase$defer(LevelEvent.Load event, CallbackInfo ci) { ci.cancel(); }
}
