package io.github.zunserz.santahiddenbase.mixin;

import io.github.zunserz.santahiddenbase.HiddenSantaBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets="net.liukrast.santa.world.level.levelgen.SantaBase", remap=false)
public abstract class SantaPositionLogMixin {
    @ModifyArg(method="generate", at=@At(value="INVOKE", target="Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;)V"), index=1, require=1, remap=false)
    private static Object hiddenBase$redact(Object value) {
        return HiddenSantaBase.secretPlacement() ? "[hidden]" : value;
    }
}
