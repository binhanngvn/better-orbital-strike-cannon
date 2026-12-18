package com.binhanngvn.betterorbitalstrike.mixin;

import com.binhanngvn.betterorbitalstrike.Temporal;
import net.minecraft.world.entity.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ServerLevel.class)
abstract class TemporalLevelMixin {
    @Inject(method="tickNonPassenger",at=@At("HEAD"),cancellable=true)
    private void orbital$slow(Entity entity,CallbackInfo ci){
        if(Temporal.skip(entity))ci.cancel();
    }
}
