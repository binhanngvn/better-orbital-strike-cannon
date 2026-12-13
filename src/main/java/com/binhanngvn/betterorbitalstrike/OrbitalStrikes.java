package com.binhanngvn.betterorbitalstrike;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class OrbitalStrikes {
    public static void spawnStabRingWave(ServerLevel level, BlockPos center, ServerPlayer player) {
        for (int step = 1; step <= 8; step++) {
            int offset = step * 6;
            StrikeClock.after(level, step * 6, () -> {
                for (int x : new int[]{-offset, offset}) {
                    for (int z : new int[]{-offset, offset}) {
                        OrbitalstrikesLogic.spawnStabStrike(level, center.offset(x, 0, z), player);
                    }
                }
            });
        }
    }

    public static void spawnAscendingTnt(ServerLevel level, BlockPos pos) {
        double x = (double)pos.getX() + 0.5;
        double y = pos.getY();
        double z = (double)pos.getZ() + 0.5;
        AscendingTntEntity tnt = AscendingTntEntity.create((Level)level, x, y, z);
        level.addFreshEntity((Entity)tnt);
    }

    public static void clearAscendingTnt(ServerLevel level, BlockPos center) {
        level.getServer().execute(() -> {
            for (AscendingTntEntity entity : level.getEntitiesOfClass(AscendingTntEntity.class, new AABB(center).inflate(100.0), e -> true)) {
                entity.discard();
            }
        });
    }
}

