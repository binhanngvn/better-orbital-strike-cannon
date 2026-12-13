package com.binhanngvn.betterorbitalstrike;

import com.binhanngvn.betterorbitalstrike.mixin.TntPower;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.PrimedTnt;

public class OrbitalstrikesLogic {
    private static void award(ServerLevel world, ServerPlayer player, String shot) {
        if (player == null) return;
        var id = Identifier.fromNamespaceAndPath("betterorbitalstrike", "first_" + shot);
        var advancement = world.getServer().getAdvancements().get(id);
        if (advancement != null) player.getAdvancements().award(advancement, "use_" + shot);
    }

    public static void spawnStabStrike(ServerLevel world, BlockPos target, ServerPlayer player) {
        award(world, player, "stab_shot");
        StrikeVfx.show(world, target, 5, 6);
        StrikeClock.after(world, 6, () -> {
            int top = Math.min(world.getMaxY(), Math.max(170, target.getY()));
            for (int y = world.getMinY(); y <= top; y += 4) {
                var tnt = new PrimedTnt(world, target.getX() + .5, y, target.getZ() + .5, player);
                ((TntPower)tnt).betterorbitalstrike$power(6f);
                tnt.setDeltaMovement(0, 0, 0);
                tnt.setFuse(1);
                world.addFreshEntity(tnt);
            }
        });
    }

    public static void spawnNuke(ServerLevel world, BlockPos center, ServerPlayer player) {
        award(world, player, "nuke_shot");
        rain(world, center, player, 50, 225);
    }

    public static void spawnLawnuke(ServerLevel world, BlockPos center, ServerPlayer player) {
        award(world, player, "lawnuke_shot");
        rain(world, center, player, 96, 625);
    }

    private static void rain(ServerLevel world, BlockPos center, ServerPlayer player, int radius, int count) {
        StrikeVfx.show(world, center, radius, 45);
        // Equal-area spiral. Pre-spread the drops so faster descent cannot narrow the footprint.
        double phase = world.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double r = radius * Math.sqrt((double)i / (count - 1));
            double a = phase + i * 2.399963229728653;
            double x = center.getX() + .5 + r * Math.cos(a);
            double z = center.getZ() + .5 + r * Math.sin(a);
            if (!world.hasChunk((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4)) continue;
            // Stagger the impacts from the centre outwards over twelve ticks.
            double y = center.getY() + 70.5 + 32 * r / radius;
            var tnt = new PrimedTnt(world, x, y, z, player);
            ((TntPower)tnt).betterorbitalstrike$power(6f);
            tnt.addTag("betterorbitalstrike.falling");
            tnt.setFuse(32000);
            tnt.setDeltaMovement(0, -3.2, 0);
            world.addFreshEntity(tnt);
        }
    }
}
