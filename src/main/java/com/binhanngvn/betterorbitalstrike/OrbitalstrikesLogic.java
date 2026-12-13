package com.binhanngvn.betterorbitalstrike;

import com.binhanngvn.betterorbitalstrike.mixin.TntPower;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.levelgen.Heightmap;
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
        rain(world, center, player, 50, 16);
    }

    public static void spawnLawnuke(ServerLevel world, BlockPos center, ServerPlayer player) {
        award(world, player, "lawnuke_shot");
        rain(world, center, player, 96, 28);
    }

    private record Drop(double x, double z, double height) {}

    private static void rain(ServerLevel world, BlockPos center, ServerPlayer player, int radius, int rings) {
        List<Drop> drops = new ArrayList<>();
        Set<ChunkPos> chunks = new HashSet<>();
        double cx = center.getX() + .5, cz = center.getZ() + .5;
        var random = world.getRandom();
        // One sample per sector. Limit jitter to keep adjacent sectors covered.
        for (int ring = 0; ring <= rings; ring++) {
            double phase = random.nextDouble() * Math.TAU;
            int samples = Math.max(1, (int)Math.round(Math.TAU * ring));
            for (int i = 0; i < samples; i++) {
                double offset = ring == 0 || ring == rings ? 0 : (random.nextDouble() - .5) * .28;
                double r = radius * (ring + offset) / rings;
                double angle = phase + Math.TAU * (i + .32 * (random.nextDouble() - .5)) / samples;
                double x = cx + r * Math.cos(angle), z = cz + r * Math.sin(angle);
                drops.add(new Drop(x, z, 70 + 42 * r / radius + random.nextDouble() * 7));
                chunks.add(new ChunkPos((int)Math.floor(x) >> 4, (int)Math.floor(z) >> 4));
            }
        }
        prepare(world, center, player, radius, drops, chunks, 0);
    }

    private static void prepare(ServerLevel world, BlockPos center, ServerPlayer player, int radius,
                                List<Drop> drops, Set<ChunkPos> chunks, int waited) {
        // A radius of two enables entity ticking in the ticket's own chunk.
        // Vanilla expires these tickets after 40 ticks, including on an aborted strike.
        if (waited % 20 == 0) hold(world, chunks);
        for (ChunkPos chunk : chunks) {
            if (!world.isPositionEntityTicking(new BlockPos(chunk.getMinBlockX(), center.getY(), chunk.getMinBlockZ()))) {
                if (waited < 400) {
                    StrikeClock.after(world, 2, () -> prepare(world, center, player, radius, drops, chunks, waited + 2));
                } else if (player != null) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Strike cancelled: terrain is not ready."));
                }
                return;
            }
        }
        for (int tick = 20; tick <= 100; tick += 20) {
            StrikeClock.after(world, tick, () -> hold(world, chunks));
        }
        StrikeVfx.show(world, center, radius, 62);
        for (Drop drop : drops) {
            int surface = world.getHeight(Heightmap.Types.MOTION_BLOCKING,
                    (int)Math.floor(drop.x), (int)Math.floor(drop.z));
            double y = Math.max(surface, center.getY()) + drop.height;
            var tnt = new PrimedTnt(world, drop.x, y, drop.z, player) {
                // Earlier detonations must not throw the remaining drops out of their sectors.
                @Override public boolean ignoreExplosion(Explosion explosion) { return true; }
            };
            ((TntPower)tnt).betterorbitalstrike$power(6f);
            tnt.addTag("betterorbitalstrike.falling");
            tnt.setFuse(100);
            tnt.setDeltaMovement(0, -3.2, 0);
            world.addFreshEntity(tnt);
        }
    }

    private static void hold(ServerLevel world, Set<ChunkPos> chunks) {
        for (ChunkPos chunk : chunks) {
            world.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunk, 2);
        }
    }
}
