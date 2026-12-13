package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.Platform;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisplayRenderer.class)
abstract class StrikeRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display;Lnet/minecraft/client/renderer/entity/state/DisplayEntityRenderState;F)V", at = @At("TAIL"))
    private void betterorbitalstrike$spin(Display entity, DisplayEntityRenderState state, float partialTick, CallbackInfo ci) {
        if (!(entity instanceof Display.ItemDisplay item) || item.itemRenderState() == null || state.renderState == null) return;
        var model = item.itemRenderState().itemStack().get(DataComponents.ITEM_MODEL);
        if (model == null || !model.getNamespace().equals("betterorbitalstrike")) return;
        float rate = switch (model.getPath()) {
            case "ion_rim", "solar_rim" -> .052f;
            case "ion_wave", "solar_wave" -> -.092f;
            case "ion_dial", "solar_dial" -> .077f;
            case "ion_core", "solar_core" -> -.135f;
            default -> 0;
        };
        if (rate == 0) return;

        var base = state.renderState;
        var scale = Platform.scale(base.transformation().get(1));
        float diameter = scale.x();
        float age = entity.tickCount + partialTick;
        float duration = Math.max(1, scale.y());
        float remaining = Math.max(0, 1 - age / duration);
        float size = diameter * (1 - .92f * remaining * remaining);
        var transform = new Transformation(null, new Quaternionf().rotateY(age * rate), new Vector3f(size, 1, size), null);
        state.renderState = new Display.RenderState(t -> transform, base.billboardConstraints(),
                base.brightnessOverride(), base.shadowRadius(), base.shadowStrength(), base.glowColorOverride());
    }
}
