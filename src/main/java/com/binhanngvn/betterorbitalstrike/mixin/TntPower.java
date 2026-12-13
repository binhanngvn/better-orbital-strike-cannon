package com.binhanngvn.betterorbitalstrike.mixin;

import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PrimedTnt.class)
public interface TntPower {
    @Accessor("explosionPower") void betterorbitalstrike$power(float power);
}
