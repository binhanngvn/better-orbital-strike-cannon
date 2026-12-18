package com.binhanngvn.betterorbitalstrike;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;

public final class Platform {
    public static org.joml.Vector3fc scale(com.mojang.math.Transformation transform) {
        return transform.getScale();
    }

    static void network(){ net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(ScenePacket.TYPE,ScenePacket.CODEC); }

    public static EntityType<Display.ItemDisplay> itemDisplay() {
        return EntityType.ITEM_DISPLAY;
    }

    static CreativeModeTab.Builder builder() {
        return net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder();
    }
}
