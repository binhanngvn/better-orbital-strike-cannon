package com.binhanngvn.betterorbitalstrike.mixin;

import com.binhanngvn.betterorbitalstrike.Temporal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Advance thrown stacks every tick on both sides. Scale elapsed physics time,
// not the stored velocity, so leaving the field restores normal momentum.
@Mixin(ItemEntity.class)
abstract class TemporalItemMixin {
    @Unique private double orbital$rate;
    @Unique private Vec3 orbital$before;

    @Inject(method="tick",at=@At("HEAD"))
    private void orbital$sample(CallbackInfo ci){
        var item=(ItemEntity)(Object)this;
        orbital$rate=Temporal.speed(item);
        orbital$before=item.getDeltaMovement();
    }

    @ModifyArg(method="tick",index=1,at=@At(value="INVOKE",
            target="Lnet/minecraft/world/entity/item/ItemEntity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 orbital$step(Vec3 velocity){
        if(orbital$rate>=1)return velocity;
        var item=(ItemEntity)(Object)this;
        orbital$before=orbital$before.lerp(velocity,orbital$rate);
        item.setDeltaMovement(orbital$before);
        return orbital$before.scale(orbital$rate);
    }

    @Inject(method="tick",at=@At("RETURN"))
    private void orbital$drag(CallbackInfo ci){
        if(orbital$rate>=1)return;
        var item=(ItemEntity)(Object)this;
        if(!item.horizontalCollision&&!item.verticalCollision&&!item.isRemoved())
            item.setDeltaMovement(orbital$before.lerp(item.getDeltaMovement(),orbital$rate));
    }
}
