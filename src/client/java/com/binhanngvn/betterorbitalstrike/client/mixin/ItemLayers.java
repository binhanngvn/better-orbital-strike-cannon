package com.binhanngvn.betterorbitalstrike.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemStackRenderState.class)
public interface ItemLayers {
    @Invoker("firstLayer")
    ItemStackRenderState.LayerRenderState betterorbitalstrike$firstLayer();
}
