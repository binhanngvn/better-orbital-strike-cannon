package com.binhanngvn.betterorbitalstrike.mixin;

import com.binhanngvn.betterorbitalstrike.Temporal;
import net.minecraft.world.entity.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ServerPlayer.class)
abstract class TemporalHitMixin {
    @Inject(method="hurtServer",at=@At("HEAD"),cancellable=true)
    private void orbital$owner(ServerLevel w,net.minecraft.world.damagesource.DamageSource src,float amount,CallbackInfoReturnable<Boolean> ci){
        if(src.getDirectEntity() instanceof com.binhanngvn.betterorbitalstrike.OrbitalstrikesLogic.StrikeTnt tnt
                &&tnt.clear&&tnt.getOwner()==(Object)this)ci.setReturnValue(false);
    }
    @Inject(method="hurtServer",at=@At("RETURN"))
    private void orbital$panic(ServerLevel w,net.minecraft.world.damagesource.DamageSource src,float amount,CallbackInfoReturnable<Boolean> ci){
        if(ci.getReturnValueZ()&&amount>0)Temporal.struck((ServerPlayer)(Object)this,src);
    }
}
