package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Cinema;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.ItemDisplayEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Display;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;

@Mixin(DisplayRenderer.ItemDisplayRenderer.class)
abstract class SceneMixin {
    @Unique private final Map<ItemDisplayEntityRenderState,Cinema.Marker> orbital$frames=new WeakHashMap<>();
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;F)V",at=@At("TAIL"))
    private void orbital$marker(Display.ItemDisplay e,ItemDisplayEntityRenderState state,float sub,CallbackInfo ci){
        if(e instanceof Cinema.Marker m)orbital$frames.put(state,m);
        else orbital$frames.remove(state);
    }
    @Inject(method="submitInner(Lnet/minecraft/client/renderer/entity/state/ItemDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V",at=@At("HEAD"),cancellable=true)
    private void orbital$scene(ItemDisplayEntityRenderState state,PoseStack pose,SubmitNodeCollector nodes,int light,float progress,CallbackInfo ci){
        Cinema.Marker marker=orbital$frames.get(state);if(marker==null)return;
        float age=marker.age(state.ageInTicks%1);
        var offset=marker.scene.center.subtract(marker.position());
        pose.pushPose();
        pose.translate(offset.x,offset.y,offset.z);
        nodes.submitCustomGeometry(pose,RenderTypes.debugQuads(),(matrix,vertices)->marker.layout.draw(matrix,vertices,age));
        pose.popPose();
        ci.cancel();
    }
}
