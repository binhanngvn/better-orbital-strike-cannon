package com.binhanngvn.betterorbitalstrike;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;

public class OrbitalStrikes {
    public static void launch(ServerLevel world, BlockPos pos, ServerPlayer player) {
        var chunk = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
        world.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunk, 2);
        StrikeClock.after(world, 25, () -> world.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunk, 2));
        StrikeVfx.LIVE.charge(world, pos);
        var ascending = AscendingTntEntity.create(world, pos.getX()+.5, pos.getY(), pos.getZ()+.5);
        world.addFreshEntity(ascending);
        StrikeClock.after(world, StrikeVfx.CHARGE, () -> {
            ascending.discard();
            world.playSound(null, pos.above(72), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8f, 1.25f);
            world.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.getX()+.5, pos.getY()+72.5, pos.getZ()+.5, 1, 0,0,0,0);
        });
        OrbitalstrikesLogic.rain(world, pos, player, 96, 24, true);
    }

    public static void spawnStabRingWave(ServerLevel world, BlockPos center, ServerPlayer player, int slots) {
        int collapse = StrikeVfx.collapseAt(slots);
        StrikeVfx.LIVE.seal(world, center, collapse);
        // Four discrete tracks, each travelling from the perimeter toward the origin.
        for (int step = 0; step < StrikeVfx.STEPS; step++) {
            int offset = StrikeVfx.stepOffset(step);
            int delay = StrikeVfx.stepTime(step,slots);
            StrikeClock.after(world, delay, () -> {
                for (int x : new int[]{-offset, offset}) {
                    for (int z : new int[]{-offset, offset}) {
                        OrbitalstrikesLogic.stab(world, center.offset(x, 0, z), player, false, slots);
                    }
                }
            });
        }
        StrikeClock.after(world, collapse + StrikeVfx.CLOSE_TICKS, () -> ArcaneField.create(world, center));
    }
}
