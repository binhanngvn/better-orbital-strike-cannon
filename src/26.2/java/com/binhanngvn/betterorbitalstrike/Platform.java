package com.binhanngvn.betterorbitalstrike;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;

final class Platform {
    static EntityType<Display.ItemDisplay> itemDisplay() {
        return net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY;
    }

    static CreativeModeTab.Builder builder() {
        return net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder();
    }
}
