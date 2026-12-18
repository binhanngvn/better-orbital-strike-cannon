package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Cinema;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class CastHandMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void orbital$hold(Avatar actor,AvatarRenderState state,float partial,CallbackInfo ci){
        var m=Cinema.actor(actor.getId());
        if(m==null)return;
        // Remove only the visual held item for this pose. Never edit the inventory.
        (m.scene.left?state.leftHandItemState:state.rightHandItemState).clear();
        if(m.scene.panic<0)state.bodyRot=m.scene.actorYaw(m.age(partial));
    }
}
