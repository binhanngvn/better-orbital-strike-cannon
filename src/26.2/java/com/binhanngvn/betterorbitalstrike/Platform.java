package com.binhanngvn.betterorbitalstrike;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;

public final class Platform {
    public static org.joml.Vector3fc scale(com.mojang.math.Transformation transform) {
        return transform.scale();
    }

    static void network(){ net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(ScenePacket.TYPE,ScenePacket.CODEC); }

    public static EntityType<Display.ItemDisplay> itemDisplay() {
        return net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY;
    }

    static CreativeModeTab.Builder builder() {
        return net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder();
    }
}
