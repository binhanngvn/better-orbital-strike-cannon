package com.binhanngvn.betterorbitalstrike;

import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.*;

public final class ArcaneField {
    public static final int DURATION = 600;
    private static final Map<ServerLevel, List<Zone>> zones = new IdentityHashMap<>();
    private static final Map<ServerPlayer, Integer> exposure = new IdentityHashMap<>();
    private static final Holder<MobEffect> MARK = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            Identifier.fromNamespaceAndPath("betterorbitalstrike", "unknown"),
            new MobEffect(MobEffectCategory.HARMFUL, 0xA774FF) {});

    private record Zone(BlockPos origin, long start) {}

    public static float size(float age) {
        float remaining = Math.max(0, 1 - age / 28f);
        return (1 - remaining * remaining * remaining) * Math.min(1, Math.max(0, (DURATION-age)/10f));
    }

    public static boolean inside(ServerPlayer player) {
        var level = player.level();
        var active = zones.get(level);
        if (active == null || player.isSpectator() || !player.isAlive()) return false;
        for (var zone : active) {
            double r = 96 * size(level.getGameTime() - zone.start);
            var p = zone.origin;
            if (r > 0 && player.distanceToSqr(p.getX()+.5,p.getY()+1.5,p.getZ()+.5) <= r*r) return true;
        }
        return false;
    }

    public static void create(ServerLevel level, BlockPos center) {
        zones.computeIfAbsent(level, k -> new ArrayList<>()).add(new Zone(center, level.getGameTime()));
        level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 8f, .55f);
        StrikeVfx.LIVE.sphere(level, center);
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            zones.clear();
            exposure.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var level : server.getAllLevels()) {
                var active = zones.get(level);
                if (active != null) active.removeIf(zone -> level.getGameTime()-zone.start >= DURATION);
                for (var player : level.players()) {
                    if (!inside(player)) {
                        exposure.remove(player);
                        if (player.hasEffect(MARK)) player.removeEffect(MARK);
                        continue;
                    }
                    int ticks = exposure.merge(player, 1, Integer::sum);
                    if (!player.hasEffect(MARK) || ticks % 20 == 0)
                        player.addEffect(new MobEffectInstance(MARK, 42, 0, false, false, true));
                    if (ticks % 20 == 0) player.hurtServer(level, level.damageSources().magic(), 2f);
                }
            }
            exposure.keySet().removeIf(p -> p.isRemoved() || !inside(p));
        });
    }
}
