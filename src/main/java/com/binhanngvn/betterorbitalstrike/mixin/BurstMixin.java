package com.binhanngvn.betterorbitalstrike.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import com.binhanngvn.betterorbitalstrike.OrbitalstrikesLogic.StrikeTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class BurstMixin {
    @Unique private final Set<Long> betterorbitalstrike$cells = new HashSet<>();
    @Unique private long betterorbitalstrike$tick = Long.MIN_VALUE;

    // Vanilla has already processed blocks, drops and damage. Never suppress movement.
    // Packets that only repeat sound, dust and sparks share a cell per viewer per tick.
    @WrapWithCondition(method="explode", at=@At(value="INVOKE",
            target="Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private boolean betterorbitalstrike$effects(ServerGamePacketListenerImpl connection, Packet<?> packet,
                                                @Local(argsOnly=true) Entity source) {
        if (!(source instanceof StrikeTnt)
                || !(packet instanceof ClientboundExplodePacket blast) || blast.playerKnockback().isPresent()) return true;
        long now = ((ServerLevel)(Object)this).getGameTime();
        if (now != betterorbitalstrike$tick) {
            betterorbitalstrike$tick = now;
            betterorbitalstrike$cells.clear();
        }
        var p = blast.center();
        // A viewer only receives nearby explosions. Adjacent 12-block cells stay distinct.
        long x = (long)Math.floor(p.x()/12) & 1023L;
        long y = (long)Math.floor(p.y()/12) & 1023L;
        long z = (long)Math.floor(p.z()/12) & 1023L;
        return betterorbitalstrike$cells.add(((long)connection.player.getId()<<32) | x<<20 | y<<10 | z);
    }
}
