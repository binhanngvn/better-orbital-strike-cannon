package com.binhanngvn.betterorbitalstrike;

import com.binhanngvn.betterorbitalstrike.mixin.BlockDisplayAccess;
import com.binhanngvn.betterorbitalstrike.mixin.DisplayAccess;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class StrikeVfx {
    // All segments share an origin. Clients interpolate the transform locally.
    private static class Segment extends Display.BlockDisplay {
        Segment(ServerLevel world) { super(Platform.blockDisplay(), world); }
        @Override public boolean shouldBeSaved() { return false; }
    }

    static void show(ServerLevel world, BlockPos center, int radius, int ticks) {
        int sides = radius <= 5 ? 8 : 24;
        Block accent = radius > 70 ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN;
        for (int i = 0; i < sides; i++) {
            float angle = (float)(i * 2 * Math.PI / sides);
            float start = radius <= 5 ? radius : 2;
            float end = radius <= 5 ? 1 : radius;
            segment(world, center, ticks, i % 3 == 0 ? Blocks.PEARLESCENT_FROGLIGHT : accent,
                    arc(start, angle, sides), arc(end, angle + .45f, sides));
        }
        segment(world, center, ticks, accent, beam(.14f), beam(radius <= 5 ? 1.4f : .65f));
    }

    private static Transformation beam(float width) {
        return new Transformation(new Vector3f(-width/2, 0, -width/2), null,
                new Vector3f(width, 72, width), null);
    }

    private static Transformation arc(float radius, float angle, int sides) {
        float length = (float)(1.75 * radius * Math.tan(Math.PI / sides));
        float width = .12f + radius * .006f;
        var rotation = new Quaternionf().rotateY(angle);
        var origin = new Vector3f(-length/2, 1.2f, radius - width/2).rotate(rotation);
        return new Transformation(origin, rotation, new Vector3f(length, width, width), null);
    }

    private static void segment(ServerLevel world, BlockPos center, int ticks, Block block,
                                Transformation start, Transformation end) {
        var display = new Segment(world);
        display.setPos(center.getX() + .5, center.getY() + .1, center.getZ() + .5);
        ((BlockDisplayAccess)display).strikeBlock(block.defaultBlockState());
        var access = (DisplayAccess)display;
        access.lightStrike(Brightness.FULL_BRIGHT);
        access.rangeStrike(3f);
        access.transformStrike(start);
        if (!world.addFreshEntity(display)) return;
        StrikeClock.after(world, 2, () -> {
            access.animateStrike(ticks - 2);
            access.startStrike(0);
            access.transformStrike(end);
        });
        StrikeClock.after(world, ticks, display::discard);
    }
}
