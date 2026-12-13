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
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class StrikeVfx {
    private static class Ring extends Display.ItemDisplay {
        Ring(ServerLevel world) { super(Platform.itemDisplay(), world); }
        @Override public boolean shouldBeSaved() { return false; }
    }

    static void show(ServerLevel world, BlockPos center, int radius, int ticks) {
        boolean stab = radius <= 5;
        String theme = radius > 70 ? "solar" : "ion";
        layer(world, center, theme + "_rim", 1.24, ticks, radius, stab ? 1 : .86f, stab ? .18f : 1, .62f);
        layer(world, center, theme + "_dial", 1.32, ticks, radius, .7f, 1, -1.32f);
        layer(world, center, theme + "_wave", 1.4, ticks, radius, stab ? .9f : .03f, stab ? .08f : 1, 1.9f);
    }

    private static Transformation frame(float diameter, float angle) {
        return new Transformation(null, new Quaternionf().rotateY(angle), new Vector3f(diameter, 1, diameter), null);
    }

    private static void layer(ServerLevel world, BlockPos center, String texture, double height, int ticks,
                              int radius, float from, float to, float turn) {
        var ring = new Ring(world);
        ring.setPos(center.getX() + .5, center.getY() + height, center.getZ() + .5);
        var item = new ItemStack(Items.PAPER);
        item.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("betterorbitalstrike", texture));
        ((ItemDisplayAccess)ring).strikeItem(item);
        var access = (DisplayAccess)ring;
        access.lightStrike(Brightness.FULL_BRIGHT);
        access.rangeStrike(4f);
        float diameter = radius * 2.08f;
        access.transformStrike(frame(diameter * from, 0));
        if (!world.addFreshEntity(ring)) return;
        StrikeClock.after(world, 2, () -> {
            access.animateStrike(ticks - 2);
            access.startStrike(0);
            access.transformStrike(frame(diameter * to, turn));
        });
        StrikeClock.after(world, ticks, ring::discard);
    }
}
