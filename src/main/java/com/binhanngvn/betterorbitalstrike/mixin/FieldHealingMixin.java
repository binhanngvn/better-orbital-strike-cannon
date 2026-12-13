package com.binhanngvn.betterorbitalstrike.mixin;

import com.binhanngvn.betterorbitalstrike.ArcaneField;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class FieldHealingMixin {
    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float betterorbitalstrike$healing(float amount) {
        return amount > 0 && (Object)this instanceof ServerPlayer player && ArcaneField.inside(player)
                ? amount * .1f : amount;
    }
}
