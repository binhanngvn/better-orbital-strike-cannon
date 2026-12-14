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
    public static class StrikeTnt extends PrimedTnt {
        StrikeTnt(ServerLevel world, double x, double y, double z, ServerPlayer owner) {
            super(world,x,y,z,owner);
        }
    }

    private static void award(ServerLevel world, ServerPlayer player, String shot) {
        if (player == null) return;
        var id = Identifier.fromNamespaceAndPath("betterorbitalstrike", "first_" + shot);
        var advancement = world.getServer().getAdvancements().get(id);
        if (advancement != null) player.getAdvancements().award(advancement, "use_" + shot);
    }

    public static void spawnStabStrike(ServerLevel world, BlockPos target, ServerPlayer player) {
        stab(world, target, player, true, 24);
    }

    static void stab(ServerLevel world, BlockPos target, ServerPlayer player, boolean standalone, int slots) {
        award(world, player, "stab_shot");
        // The shaft may straddle a chunk boundary outside player simulation range.
        world.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL,
                new ChunkPos(target.getX() >> 4, target.getZ() >> 4), 3);
        StrikeVfx.LIVE.stab(world, target, standalone);
        // One tick belongs to the primed entity itself.
        StrikeClock.after(world, 9, () -> {
            int top = Math.min(world.getMaxY(), Math.max(target.getY(), world.getHeight(
                    Heightmap.Types.MOTION_BLOCKING, target.getX(), target.getZ())));
            // Delay spawning the lower bands so earlier blasts cannot displace waiting TNT.
            int levels = (top-world.getMinY())/2+1;
            int stride = Math.max((levels+slots-1)/slots, standalone ? 5 : 1);
            for (int i=0;i<levels;i+=stride) {
                int start=top-i*2, stop=Math.max(world.getMinY()-1,start-stride*2);
                Runnable band=() -> stabBand(world,target,player,top,start,stop);
                if (i==0) band.run();
                else StrikeClock.after(world,i/stride,band);
            }
        });
    }

    private static void stabBand(ServerLevel world, BlockPos target, ServerPlayer player, int top, int start, int stop) {
        for (int y = start; y > stop; y -= 2) {
            for (int i = 0; i < 5; i++) {
                double angle = i * Math.PI / 2 + (top - y) * Math.PI / 8;
                double radius = i == 0 ? 0 : 1.85;
                var tnt = new StrikeTnt(world, target.getX() + .5 + radius * Math.cos(angle),
                        y, target.getZ() + .5 + radius * Math.sin(angle), player);
                ((TntPower)tnt).betterorbitalstrike$power(4.95f);
                tnt.setDeltaMovement(0, 0, 0);
                tnt.setFuse(1);
                world.addFreshEntity(tnt);
            }
        }
    }

    static int spread(int count,long averageNanos) {
        // Bound the final delay and choose the size once so the portal stays in sync.
        int perTick = averageNanos >= 40_000_000 ? 20 : averageNanos >= 22_000_000 ? 26 : 32;
        return (count-1)/perTick;
    }

    public static void spawnNuke(ServerLevel world, BlockPos center, ServerPlayer player) {
        award(world, player, "nuke_shot");
        rain(world, center, player, 50, 14, false);
    }

    public static void spawnLawnuke(ServerLevel world, BlockPos center, ServerPlayer player) {
        award(world, player, "lawnuke_shot");
        rain(world, center, player, 96, 24, false);
    }

    private record Drop(double x, double z) {}

    static void rain(ServerLevel world, BlockPos center, ServerPlayer player, int radius, int rings, boolean clear) {
        List<Drop> drops = new ArrayList<>();
        Set<ChunkPos> chunks = new HashSet<>();
        double cx = center.getX() + .5, cz = center.getZ() + .5;
        var random = world.getRandom();
        // A randomized point in every sector keeps the disk filled. Only two
        // neighbouring bands can overlap. Reject a third close neighbour.
        int previous = 0;
        Set<Drop> paired = new HashSet<>();
        for (int ring = 0; ring <= rings; ring++) {
            int start = drops.size();
            double phase = random.nextDouble() * Math.TAU;
            int samples = Math.max(1, (int)Math.round(Math.TAU * ring));
            for (int i = 0; i < samples; i++) {
                Drop drop;
                for (int attempt = 0; ; attempt++) {
                    double jitter = attempt < 8 ? 1 : 0;
                    double offset = ring == 0 ? 0 : (random.nextDouble() - .5) * .86 * jitter;
                    double r = radius * (ring + (ring == rings ? -Math.abs(offset) : offset)) / rings;
                    double a = phase + Math.TAU * (i + jitter * (random.nextDouble() - .5)) / samples;
                    drop = new Drop(cx + r * Math.cos(a), cz + r * Math.sin(a));
                    Drop near = null;
                    boolean crowded = false;
                    for (int k = previous; k < drops.size(); k++) {
                        Drop other = drops.get(k);
                        double dx = drop.x - other.x, dz = drop.z - other.z;
                        if (dx * dx + dz * dz >= 1.44) continue;
                        if (near != null || paired.contains(other)) {
                            crowded = true;
                            break;
                        }
                        near = other;
                    }
                    if (crowded && attempt < 8) continue;
                    if (near != null) {
                        paired.add(drop);
                        paired.add(near);
                    }
                    break;
                }
                drops.add(drop);
                chunks.add(new ChunkPos((int)Math.floor(drop.x) >> 4, (int)Math.floor(drop.z) >> 4));
            }
            previous = start;
        }
        if (clear) {
            hold(world, chunks);
            StrikeClock.after(world, 24, () -> hold(world, chunks));
            StrikeClock.after(world, StrikeVfx.CHARGE, () -> prepare(world, center, player, radius, drops, chunks, 0, null, true));
        } else {
            prepare(world, center, player, radius, drops, chunks, 0, null, false);
        }
    }

    private static void prepare(ServerLevel world, BlockPos center, ServerPlayer player, int radius,
                                List<Drop> drops, Set<ChunkPos> chunks, int waited, Runnable stopPreview, boolean clear) {
        // A radius of two enables entity ticking in the ticket's own chunk.
        // Vanilla expires these tickets after 40 ticks, including on an aborted strike.
        if (waited % 20 == 0) hold(world, chunks);
        for (ChunkPos chunk : chunks) {
            if (!world.isPositionEntityTicking(new BlockPos(chunk.getMinBlockX(), center.getY(), chunk.getMinBlockZ()))) {
                if (waited < 400) {
                    Runnable stop = stopPreview == null ? StrikeVfx.waiting(world, clear ? center.above(72) : center, radius) : stopPreview;
                    StrikeClock.after(world, 2, () -> prepare(world, center, player, radius, drops, chunks, waited + 2, stop, clear));
                } else {
                    if (stopPreview != null) stopPreview.run();
                    if (player == null) return;
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Strike cancelled: terrain is not ready."));
                }
                return;
            }
        }
        if (stopPreview != null) stopPreview.run();
        int spread = spread(drops.size(),world.getServer().getAverageTickTimeNanos());
        // Reserve roughly three depth levels per shaft per tick. Fit taller neighbouring
        // terrain into the same window so the following wave never overlaps this one.
        int slots = Math.clamp((center.getY()-world.getMinY())/6+1,4,32);
        int extra = clear ? StrikeVfx.collapseAt(slots)-StrikeVfx.COLLAPSE : 0;
        int keepAlive = spread + (clear ? StrikeVfx.PORTAL_CLOSE+extra+StrikeVfx.CLOSE_TICKS : StrikeVfx.FLIGHT+20);
        for (int tick = 20; tick <= keepAlive; tick += 20) {
            StrikeClock.after(world, tick, () -> hold(world, chunks));
        }
        if (clear) {
            award(world, player, "lawnuke_shot");
            StrikeVfx.LIVE.portal(world, center.above(72),spread+extra);
            StrikeClock.after(world, 16, () -> release(world, center, player, drops,spread));
            StrikeClock.after(world, StrikeVfx.SEAL_DELAY+spread,
                    () -> OrbitalStrikes.spawnStabRingWave(world, center, player, slots));
        } else {
            StrikeVfx.LIVE.show(world, center, radius, spread);
            release(world, center, player, drops,spread);
        }
    }

    private static void release(ServerLevel world, BlockPos center, ServerPlayer player, List<Drop> drops,int spread) {
        // The clicked block defines a single horizontal release plane and a common first detonation.
        // At -3.2 blocks/tick TNT crosses its top face on tick 24.
        double y = center.getY() + 71.5;
        int i=0;
        for (Drop drop : drops) {
            var tnt = new StrikeTnt(world, drop.x, y, drop.z, player) {
                // Earlier detonations must not throw the remaining drops out of their sectors.
                @Override public boolean ignoreExplosion(Explosion explosion) { return true; }
            };
            ((TntPower)tnt).betterorbitalstrike$power(6f);
            tnt.addTag("betterorbitalstrike.falling");
            tnt.setFuse(StrikeVfx.FLIGHT + 20 + i++ * (spread+1) / drops.size());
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
