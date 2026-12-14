package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.ArcaneField;
import com.binhanngvn.betterorbitalstrike.Platform;
import com.binhanngvn.betterorbitalstrike.client.StrokeFade;
import com.binhanngvn.betterorbitalstrike.client.FieldShell;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisplayRenderer.ItemDisplayRenderer.class)
abstract class StrokeRendererMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;F)V",at=@At("TAIL"))
    private void betterorbitalstrike$erase(Display.ItemDisplay entity,ItemDisplayEntityRenderState state,
                                            float partialTick,CallbackInfo ci){
        if(entity.itemRenderState()==null || entity.renderState()==null || state.item.isEmpty())return;
        var model=entity.itemRenderState().itemStack().get(DataComponents.ITEM_MODEL);
        if(model==null || !model.getNamespace().equals("betterorbitalstrike"))return;
        switch(model.getPath()){
            case "arc_pent","arc_hex","arc_sphere","arc_stars","arc_sparks","arc_shards" -> {
                float encoded=Platform.scale(entity.renderState().transformation().get(1)).y();
                int index=Math.round(encoded)-1;
                float age=FieldShell.age(entity,encoded,partialTick);
                if(index>=ArcaneField.DURATION){
                    index-=ArcaneField.DURATION;
                    age+=ArcaneField.DURATION;
                }
                var layer=((ItemLayers)(Object)state.item).betterorbitalstrike$firstLayer();
                StrokeFade.apply(model.getPath(),index,age,layer.prepareQuadList());
            }
        }
    }
}
