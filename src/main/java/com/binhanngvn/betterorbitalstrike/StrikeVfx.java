package com.binhanngvn.betterorbitalstrike;

import com.binhanngvn.betterorbitalstrike.mixin.ItemDisplayAccess;
import com.binhanngvn.betterorbitalstrike.mixin.DisplayAccess;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

public final class StrikeVfx {
    public static final int FLIGHT = 24;
    private static class Ring extends Display.ItemDisplay {
        Ring(ServerLevel world) { super(Platform.itemDisplay(), world); }
        @Override public boolean shouldBeSaved() { return false; }
    }

    static Runnable waiting(ServerLevel world, BlockPos center, int radius) {
        Ring preview = layer(world, center, radius > 70 ? "solar_core" : "ion_core", 1.48, 9, 3);
        return preview::discard;
    }

    static void show(ServerLevel world, BlockPos center, int radius, int ticks) {
        String theme = radius > 50 ? "solar" : "ion";
        String[] parts = {"rim", "wave", "dial", "core"};
        for (int i = 0; i < parts.length; i++) {
            timed(world, center, theme + "_" + parts[i], 1.24+i*.08, radius, radius==5 ? 6 : FLIGHT, ticks, 8);
        }
    }

    static void charge(ServerLevel world, BlockPos center) {
        timed(world, center, "solar_core", 1.48, 42, 48, 46, 6);
    }

    static void portal(ServerLevel world, BlockPos center) {
        for (String part : new String[]{"solar_rim","solar_wave","solar_dial","solar_core"}) {
            timed(world, center, part, 1.48, 96, 16, 60, 10);
        }
        timed(world, center, "arc_gate", 1.2, 96, 14, 18, 12);
    }

    static void seal(ServerLevel world, BlockPos center) {
        timed(world, center, "arc_seal", 1.38, 96, 16, 96, 13);
        timed(world, center, "arc_cross", 1.51, 96, 16, 96, 13);
        timed(world, center, "arc_pulse", 1.64, 96, 16, 96, 13);
    }

    static void sphere(ServerLevel world, BlockPos center) {
        // 12 meridians and 13 latitude circles form a true three-dimensional boundary.
        for (int i=0; i<25; i++) {
            Ring ring = layer(world,center,"arc_sphere",1.5,96,i+1);
            StrikeClock.after(world, ArcaneField.DURATION, ring::discard);
        }
    }

    private static void timed(ServerLevel world, BlockPos center, String texture, double height,
                              int radius, int opening, int closeAt, int closing) {
        var ring = layer(world,center,texture,height,radius,opening);
        ((DisplayAccess)ring).transformStrike(new Transformation(null, null,
                new Vector3f(radius * 2.08f, opening, closeAt + closing / 100f), null));
        StrikeClock.after(world, closeAt+closing, ring::discard);
    }

    private static Ring layer(ServerLevel world, BlockPos center, String texture, double height, int radius, int duration) {
        var ring = new Ring(world);
        ring.setPos(center.getX() + .5, center.getY() + height, center.getZ() + .5);
        var item = new ItemStack(Items.PAPER);
        item.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("betterorbitalstrike", texture));
        ((ItemDisplayAccess)ring).strikeItem(item);
        var access = (DisplayAccess)ring;
        access.lightStrike(Brightness.FULL_BRIGHT);
        access.rangeStrike(4f);
        float diameter = radius * 2.08f;
        // The model lies in the XZ plane. Its unused Y scale carries the opening time.
        access.transformStrike(new Transformation(null, null, new Vector3f(diameter, duration, 0), null));
        world.addFreshEntity(ring);
        return ring;
    }
}
