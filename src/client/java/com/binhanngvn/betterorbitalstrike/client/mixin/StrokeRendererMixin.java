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
        String path=model.getPath();
        var encodedScale=Platform.scale(entity.renderState().transformation().get(1));
        int close=(int)encodedScale.z();
        if(close>=40&&(path.startsWith("ion_")||path.startsWith("solar_")||path.equals("arc_cross")||path.equals("arc_seal"))){
            float age=FieldShell.age(entity,encodedScale.y(),partialTick);
            var quads=((ItemLayers)(Object)state.item).betterorbitalstrike$firstLayer().prepareQuadList();
            int n=quads.size();
            float progress=Math.clamp(age/Math.max(1,Math.round(encodedScale.y())),0f,1f);
            float fade=Math.clamp((age-close)/Math.max(1,Math.round((encodedScale.z()-close)*100)),0f,1f);
            if(progress<1||fade>0){
                int[] idx={0};
                quads.removeIf(q->{
                    int j=idx[0]++;
                    return j>=progress*n || (Math.floorMod((j/16)*137+path.hashCode(),997)<fade*997);
                });
            }
            return;
        }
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
