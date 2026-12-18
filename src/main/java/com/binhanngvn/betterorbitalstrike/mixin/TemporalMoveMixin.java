package com.binhanngvn.betterorbitalstrike.mixin;

import com.binhanngvn.betterorbitalstrike.Temporal;
import net.minecraft.world.entity.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Entity.class)
abstract class TemporalMoveMixin {
    @ModifyVariable(method="move",at=@At("HEAD"),argsOnly=true)
    private Vec3 orbital$step(Vec3 move){
        return (Object)this instanceof Player p?Temporal.motion(p,move):move;
    }
    @Inject(method="collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",at=@At("RETURN"),cancellable=true)
    private void orbital$platform(Vec3 move,CallbackInfoReturnable<Vec3> ci){
        if((Object)this instanceof Player p)ci.setReturnValue(Temporal.floor(p,ci.getReturnValue()));
    }
}
