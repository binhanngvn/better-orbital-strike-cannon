package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.Platform;
import com.binhanngvn.betterorbitalstrike.ArcaneField;
import com.binhanngvn.betterorbitalstrike.StrikeVfx;
import com.binhanngvn.betterorbitalstrike.client.FieldShell;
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
    @org.spongepowered.asm.mixin.Unique
    private final java.util.Map<Display,float[]> betterorbitalstrike$clocks = new java.util.WeakHashMap<>();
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
            case "arc_gate", "arc_seal", "arc_stars", "arc_sparks", "arc_shards", "arc_sphere", "arc_pent", "arc_hex", "arc_cross", "stab_mark", "stab_halo" -> .04f;
            default -> 0;
        };
        if (rate == 0) return;

        var base = state.renderState;
        var scale = Platform.scale(base.transformation().get(1));
        float diameter = scale.x();
        // Keep the angular phase on the render clock. Server samples still control
        // opening, collapse and the start of the extra spin, never the angle itself.
        float renderAge = entity.tickCount + partialTick;
        float age = renderAge;
        float extraTurn = 0;
        int duration = Math.round(scale.y());
        if (scale.z() > 0) {
            int sample = Math.round((scale.y()-duration)*8192);
            float[] clock = betterorbitalstrike$clocks.computeIfAbsent(entity, key -> new float[5]);
            if (sample != clock[0]) {
                clock[0] = sample;
                clock[1] = age;
            }
            // Interpolate between authoritative samples, never reverse or outrun a stalled server.
            age = clock[2] = Math.max(clock[2],sample+Math.clamp(age-clock[1],0f,5f));
            float dt = Math.clamp(renderAge-clock[3],0f,2f);
            clock[3] = renderAge;
            clock[4] += dt*.008f*Math.clamp(age-((int)scale.z()-29)-dt*.5f,0f,29f);
            extraTurn = clock[4];
        }
        switch (model.getPath()) {
            case "arc_shards","arc_sparks","arc_stars","arc_pent","arc_hex","arc_sphere" -> {
                age=FieldShell.age(entity,scale.y(),partialTick);
                boolean split=model.getPath().equals("arc_shards") || model.getPath().equals("arc_sparks");
                // The shards preview starts with the fully expanded shell.
                if(duration>ArcaneField.DURATION){
                    duration-=ArcaneField.DURATION;
                    age+=ArcaneField.DURATION;
                }
                Transformation frame=split?FieldShell.fragments(duration-1,age):FieldShell.frame(duration-1,age,com.binhanngvn.betterorbitalstrike.client.Cinema.assembled(entity.position()));
                state.renderState=new Display.RenderState(t -> frame,base.billboardConstraints(),
                        base.brightnessOverride(),base.shadowRadius(),base.shadowStrength(),base.glowColorOverride());
                return;
            }
        }
        float remaining = Math.max(0, 1 - age / Math.max(1,duration));
        float size = diameter * (1 - .92f * remaining * remaining);
        int closeAt = (int)scale.z();
        float closing = Math.max(1, Math.round((scale.z()-closeAt)*100));
        float end = Math.clamp((age-closeAt)/closing,0f,1f);
        float collapse = end*end*(3-2*end);
        if((closeAt>=40 && closeAt!=StrikeVfx.ROD_BLAST) || model.getPath().equals("arc_cross") || model.getPath().equals("arc_seal"))
            size=diameter;
        else if (closeAt>0) size *= 1-collapse;
        float angle = switch (model.getPath()) {
            case "arc_seal" -> renderAge*.035f + extraTurn;
            case "arc_cross" -> -extraTurn;
            case "arc_gate" -> -renderAge*.16f;
            case "stab_mark" -> renderAge*.14f;
            case "stab_halo" -> -renderAge*.21f;
            default -> renderAge*rate;
        };
        var turn = new Quaternionf().rotateY(angle);
        var offset = new Vector3f();
        if (closeAt >= StrikeVfx.PORTAL_CLOSE && model.getPath().startsWith("solar_"))
            offset.y = -3*collapse;
        if (model.getPath().equals("stab_halo")) {
            float approach = Math.max(0,1-age/10);
            offset.y = 6*approach + 2*collapse;
            turn.rotateX(.48f).rotateY(renderAge*.32f);
        }
        if (model.getPath().equals("stab_mark")) size *= 1+.36f*(float)Math.sin(Math.PI*end);
        Transformation transform = new Transformation(offset, turn, new Vector3f(size, Math.min(size, 120),size), null);
        state.renderState = new Display.RenderState(t -> transform, base.billboardConstraints(),
                base.brightnessOverride(), base.shadowRadius(), base.shadowStrength(), base.glowColorOverride());
    }
}
