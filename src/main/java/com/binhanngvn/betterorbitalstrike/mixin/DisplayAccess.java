package com.binhanngvn.betterorbitalstrike.mixin;

import com.mojang.math.Transformation;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccess {
    @Invoker("setTransformation") void transformStrike(Transformation transform);
    @Invoker("setTransformationInterpolationDuration") void animateStrike(int ticks);
    @Invoker("setTransformationInterpolationDelay") void startStrike(int delay);
    @Invoker("setBrightnessOverride") void lightStrike(Brightness brightness);
    @Invoker("setViewRange") void rangeStrike(float range);
}
