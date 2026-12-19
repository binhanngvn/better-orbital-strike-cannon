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
        public boolean clear;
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
            int stride = standalone ? levels : Math.max((levels+slots-1)/slots,1);
            for (int i=0;i<levels;i+=stride) {
                int start=top-i*2, stop=Math.max(world.getMinY()-1,start-stride*2);
                Runnable band=() -> stabBand(world,target,player,top,start,stop,!standalone);
                if (i==0) band.run();
                else StrikeClock.after(world,i/stride,band);
            }
        });
    }

    private static void stabBand(ServerLevel world, BlockPos target, ServerPlayer player, int top, int start, int stop, boolean clear) {
        for (int y = start; y > stop; y -= 2) {
            for (int i = 0; i < 5; i++) {
                double angle = i * Math.PI / 2 + (top - y) * Math.PI / 8;
                double radius = i == 0 ? 0 : 1.85;
                var tnt = new StrikeTnt(world, target.getX() + .5 + radius * Math.cos(angle),
                        y, target.getZ() + .5 + radius * Math.sin(angle), player);
                ((TntPower)tnt).betterorbitalstrike$power(4.95f);
                tnt.setDeltaMovement(0, 0, 0);
                tnt.clear=clear;
                tnt.setFuse(1);
                world.addFreshEntity(tnt);
            }
        }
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
        for(int ring=0;ring<=rings;ring++){
            double phase=random.nextDouble()*Math.TAU;
            int count=Math.max(1,(int)Math.round(Math.TAU*ring));
            double r=radius*ring/(double)rings;
            for(int i=0;i<count;i++){
                double a=Sequence.angle(phase,i,count,random.nextDouble());
                Drop drop=new Drop(cx+r*Math.cos(a),cz+r*Math.sin(a));
                drops.add(drop);
                chunks.add(new ChunkPos((int)Math.floor(drop.x)>>4,(int)Math.floor(drop.z)>>4));
            }
        }
        prepare(world, center, player, radius, drops, chunks, 0, null, null);
    }

    static void clear(ServerLevel world,BlockPos center,ServerPlayer player,Sequence s){
        Set<ChunkPos> chunks=new HashSet<>();
        for(var d:s.drops)chunks.add(new ChunkPos((int)Math.floor(s.center.x+d.x())>>4,(int)Math.floor(s.center.z+d.z())>>4));
        hold(world,chunks);
        StrikeClock.after(world,24,()->hold(world,chunks));
        StrikeClock.after(world,StrikeVfx.CHARGE,()->prepare(world,center,player,96,List.of(),chunks,0,null,s));
    }

    private static void prepare(ServerLevel world, BlockPos center, ServerPlayer player, int radius,
                                List<Drop> drops, Set<ChunkPos> chunks, int waited, Runnable stopPreview, Sequence sequence) {
        boolean clear=sequence!=null;
        // A radius of two enables entity ticking in the ticket's own chunk.
        // Vanilla expires these tickets after 40 ticks, including on an aborted strike.
        if (waited % 20 == 0) hold(world, chunks);
        for (ChunkPos chunk : chunks) {
            if (!world.isPositionEntityTicking(new BlockPos(chunk.getMinBlockX(), center.getY(), chunk.getMinBlockZ()))) {
                if (waited < 400) {
                    if(clear)Temporal.plan(sequence,StrikeVfx.CHARGE+waited+2,Math.clamp((center.getY()-world.getMinY())/6+1,4,32));
                    Runnable stop = stopPreview == null ? StrikeVfx.waiting(world, clear ? center.above(72) : center, radius) : stopPreview;
                    StrikeClock.after(world, 2, () -> prepare(world, center, player, radius, drops, chunks, waited + 2, stop, sequence));
                } else {
                    if (stopPreview != null) stopPreview.run();
                    if(clear)Temporal.stop(world,sequence);
                    if (player == null) return;
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Strike cancelled: terrain is not ready."));
                }
                return;
            }
        }
        if (stopPreview != null) stopPreview.run();
        // Reserve roughly three depth levels per shaft per tick. Fit taller neighbouring
        // terrain into the same window so the following wave never overlaps this one.
        int slots = Math.clamp((center.getY()-world.getMinY())/6+1,4,32);
        if(clear)Temporal.plan(sequence,StrikeVfx.CHARGE+waited,slots);
        int keepAlive = clear ? sequence.field()+20 : StrikeVfx.ROD_BLAST+10;
        for (int tick = 20; tick <= keepAlive; tick += 20) {
            StrikeClock.after(world, tick, () -> hold(world, chunks));
        }
        if (clear) {
            award(world, player, "lawnuke_shot");
            int portal=sequence.portal;
            StrikeVfx.LIVE.portal(world,center.above(72),sequence.fracture-portal-StrikeVfx.PORTAL_CLOSE);
            // Only create the real entity when its star has finished transforming.
            java.util.Map<Integer,List<Sequence.Drop>> batches=new java.util.TreeMap<>();
            for(var point:sequence.drops)batches.computeIfAbsent(point.release()+14,k->new ArrayList<>()).add(point);
            batches.forEach((tick,points)->StrikeClock.after(world,tick,()->{
                for(var d:points){
                    var tnt=new StrikeTnt(world,sequence.center.x+d.x(),center.getY()+30,sequence.center.z+d.z(),player){
                        @Override public boolean ignoreExplosion(Explosion e){return true;}
                    };
                    ((TntPower)tnt).betterorbitalstrike$power(6);
                    tnt.addTag("betterorbitalstrike.falling");
                    tnt.clear=true;
                    tnt.setDeltaMovement(0,-3.1,0);
                    tnt.setFuse(Math.max(1,d.explode()-tick));
                    world.addFreshEntity(tnt);
                }
            }));
            StrikeClock.after(world,sequence.seal-portal,()->OrbitalStrikes.spawnStabRingWave(world,center,player,slots));
            StrikeClock.after(world,sequence.field()-portal,()->ArcaneField.create(world,center,sequence));
        } else {
            Temporal.start(world,center,player,radius==50?Sequence.NUKE:Sequence.LAW,StrikeVfx.ROD_BLAST+66);
            StrikeVfx.LIVE.show(world, center, radius);
            release(world, center, player, drops);
        }
    }

    private static void release(ServerLevel world, BlockPos center, ServerPlayer player, List<Drop> drops) {
        // The ballistic arc follows vanilla TNT drag. Reset to the exact circle on
        // the landing tick, including when a fluid has diverted the visual trajectory.
        int ticks=StrikeVfx.ROD_FLIGHT;
        double drag=.98,travel=(1-Math.pow(drag,ticks))/(1-drag);
        double vy=-(70.5-1.96*(ticks-travel))/travel+.04;
        double cx=center.getX()+.5,cz=center.getZ()+.5;
        for(Drop drop:drops){
            double dx=drop.x-cx,dz=drop.z-cz;
            var tnt=new StrikeTnt(world,cx+dx*.08,center.getY()+71.5,cz+dz*.08,player){
                @Override public boolean ignoreExplosion(Explosion explosion){return true;}
                @Override public void tick(){
                    super.tick();
                    if(getFuse()==StrikeVfx.ROD_HOLD){
                        setPos(drop.x,center.getY()+1,drop.z);
                        setDeltaMovement(0,0,0);
                        setNoGravity(true);
                    }
                }
            };
            tnt.noPhysics=true;
            ((TntPower)tnt).betterorbitalstrike$power(6f);
            tnt.setFuse(StrikeVfx.ROD_BLAST);
            tnt.setDeltaMovement(.92*dx/travel,vy,.92*dz/travel);
            world.addFreshEntity(tnt);
        }
    }

    private static void hold(ServerLevel world, Set<ChunkPos> chunks) {
        for (ChunkPos chunk : chunks) {
            world.getChunkSource().addTicketWithRadius(TicketType.ENDER_PEARL, chunk, 2);
        }
    }
}
