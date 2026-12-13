package com.binhanngvn.betterorbitalstrike.mixin;

import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PrimedTnt.class)
abstract class OrbitalTntMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void betterorbitalstrike$land(CallbackInfo ci) {
        PrimedTnt tnt = (PrimedTnt)(Object)this;
        if (!tnt.level().isClientSide() && tnt.onGround() && tnt.removeTag("betterorbitalstrike.falling")) {
            tnt.setDeltaMovement(0, 0, 0);
            tnt.setNoGravity(true);
            if (tnt.getFuse() > 44) tnt.setFuse(20); // Legacy saves with long fuses.
        }
    }
}
