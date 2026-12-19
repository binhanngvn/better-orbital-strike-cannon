package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.Platform;
import com.binhanngvn.betterorbitalstrike.client.FieldShell;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class FieldCullingMixin {
    @Inject(method="shouldRender",at=@At("RETURN"),cancellable=true)
    private void betterorbitalstrike$visible(Entity entity, Frustum view, double x, double y, double z,
                                            CallbackInfoReturnable<Boolean> ci) {
        if (entity instanceof net.minecraft.world.entity.player.Player &&
                com.binhanngvn.betterorbitalstrike.client.Cinema.actor(entity.getId())!=null) {
            ci.setReturnValue(true);return;
        }
        if (!(entity instanceof Display.ItemDisplay item) || !ci.getReturnValueZ()
                || item.itemRenderState()==null || item.renderState()==null) return;
        var model=item.itemRenderState().itemStack().get(DataComponents.ITEM_MODEL);
        if (model==null || !model.getNamespace().equals("betterorbitalstrike")) return;
        switch(model.getPath()){
            case "arc_pent","arc_hex","arc_stars" -> {
                float encoded=Platform.scale(item.renderState().transformation().get(1)).y();
                int index=Math.round(encoded)-1;
                if(!FieldShell.visible(index,FieldShell.age(item,encoded,0),item,view)) ci.setReturnValue(false);
            }
        }
    }
}
