package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.Platform;
import com.binhanngvn.betterorbitalstrike.ArcaneField;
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
            case "arc_gate", "arc_seal", "arc_pulse", "arc_sphere", "arc_cross" -> .04f;
            default -> 0;
        };
        if (rate == 0) return;

        var base = state.renderState;
        var scale = Platform.scale(base.transformation().get(1));
        float diameter = scale.x();
        float age = entity.tickCount + partialTick;
        float remaining = Math.max(0, 1 - age / Math.max(1,scale.y()));
        float size = diameter * (1 - .92f * remaining * remaining);
        int closeAt = (int)scale.z();
        float closing = Math.max(1, Math.round((scale.z()-closeAt)*100));
        float end = Math.clamp((age-closeAt)/closing,0f,1f);
        if (closeAt>0) size *= 1 - end*end;
        float spinUp = Math.max(0,age-72);
        float angle = switch (model.getPath()) {
            case "arc_seal" -> age*.035f + spinUp*spinUp*.004f;
            case "arc_cross" -> -spinUp*spinUp*.004f;
            case "arc_pulse" -> -age*.048f;
            case "arc_gate" -> -age*.16f;
            default -> age*rate;
        };
        if (model.getPath().equals("arc_pulse"))
            size *= Math.max(.04f, 1-Math.max(0,age-24)/72f);
        if (model.getPath().equals("arc_cross"))
            size *= 1-.62f*Math.min(1,spinUp/26);
        var turn = new Quaternionf().rotateY(angle);
        var offset = new Vector3f();
        if (model.getPath().equals("arc_sphere")) {
            int index = Math.round(scale.y()) - 1;
            float radius = 96 * ArcaneField.size(age);
            size = radius * 2.08f;
            if (index < 12) {
                turn = new Quaternionf().rotateY(index*(float)Math.PI/12 + age*.006f)
                        .rotateX((float)Math.PI/2).rotateY(age*.018f);
            } else {
                float latitude = (index-18) * (float)Math.PI/14;
                offset.y = radius*(float)Math.sin(latitude);
                size *= (float)Math.cos(latitude);
                turn = new Quaternionf().rotateY(age*(index%2==0?.014f:-.014f));
            }
        }
        var transform = new Transformation(offset, turn, new Vector3f(size, 1, size), null);
        state.renderState = new Display.RenderState(t -> transform, base.billboardConstraints(),
                base.brightnessOverride(), base.shadowRadius(), base.shadowStrength(), base.glowColorOverride());
    }
}
