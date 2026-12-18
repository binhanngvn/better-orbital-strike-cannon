package com.binhanngvn.betterorbitalstrike;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/** Preview sessions own displays only. No calls to gameplay, TNT or field creation. */
final class VfxPreview {
    private static final String[] PARTS = {"temporal_domain","starfall","time_clock","assembly","all","stab_shot","nuke_shot","lawnuke_shot","nuke_clear",
            "charge","portal","gate","seal","outer","arrows","stab_wave","collapse","sphere","stars","shards",
            "ion_rim","ion_wave","ion_dial","ion_core","solar_rim","solar_wave","solar_dial","solar_core",
            "stab_mark","stab_halo"};
    private static final Map<UUID,VfxPreview> sessions = new HashMap<>();
    private final List<Display> displays = new ArrayList<>();
    private final StrikeVfx fx = new StrikeVfx(displays);
    private final ServerLevel world;
    private final BlockPos center;
    private final List<Sequence> scenes=new ArrayList<>();
    private boolean stopped;

    private VfxPreview(ServerLevel world, BlockPos center) {
        this.world = world;
        this.center = center;
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> sessions.clear());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> {
            var root = Commands.literal("vfx").executes(ctx -> help(ctx.getSource()));
            root.then(Commands.literal("list").executes(ctx -> help(ctx.getSource())));
            root.then(Commands.literal("stop").executes(ctx -> play(ctx.getSource(),"stop",null)));
            for (String part : PARTS) {
                root.then(Commands.literal(part)
                    .executes(ctx -> play(ctx.getSource(), part, ctx.getSource().getPosition().add(0,-1,0)))
                    .then(Commands.argument("pos",Vec3Argument.vec3())
                        .executes(ctx -> play(ctx.getSource(),part,Vec3Argument.getVec3(ctx,"pos")))));
            }
            dispatcher.register(Commands.literal("betterorbitalstrike").requires(s -> s.getEntity()!=null).then(root));
        });
    }

    private static int help(CommandSourceStack src) {
        src.sendSuccess(() -> Component.literal("/betterorbitalstrike vfx <"+String.join(" | ",PARTS)+" | stop> [x y z]"),false);
        return 1;
    }

    private static int play(CommandSourceStack src, String part, Vec3 pos) {
        var id = src.getEntity().getUUID();
        var prior = sessions.remove(id);
        if (prior != null) prior.stop();
        if (part.equals("stop")) return 1;
        var run = new VfxPreview(src.getLevel(),BlockPos.containing(pos));
        sessions.put(id,run);
        int duration = run.start(part);
        src.sendSuccess(() -> Component.literal("VFX • "+part+" • "+duration+" ticks"),false);
        run.after(duration, () -> {
            sessions.remove(id,run);
            run.stop();
        });
        return 1;
    }

    private void stop() {
        stopped = true;
        for(var s:scenes)Temporal.stop(world,s);
        displays.forEach(Display::discard);
        displays.clear();
    }

    private void after(int tick, Runnable action) {
        if (tick==0) action.run();
        else StrikeClock.after(world,tick,() -> { if (!stopped) action.run(); });
    }

    private void wave() {
        for (int i=0; i<StrikeVfx.STEPS; i++) {
            int r = StrikeVfx.stepOffset(i);
            after(StrikeVfx.stepTime(i), () -> {
                for (int x : new int[]{-r,r}) for (int z : new int[]{-r,r})
                    fx.stab(world,center.offset(x,0,z),false);
            });
        }
    }

    private int sequence(boolean charge, boolean wave, boolean sphere) {
        int sky = charge ? StrikeVfx.CHARGE : 0;
        if (charge) fx.charge(world,center);
        after(sky, () -> fx.portal(world,center.above(72),StrikeVfx.PREVIEW_SPREAD));
        after(sky+StrikeVfx.SEAL_DELAY+StrikeVfx.PREVIEW_SPREAD, () -> {
            fx.seal(world,center);
            if (wave) wave();
        });
        int burst = sky+StrikeVfx.PORTAL_CLOSE+StrikeVfx.PREVIEW_SPREAD+StrikeVfx.CLOSE_TICKS;
        if (sphere) after(burst, () -> fx.sphere(world,center));
        return burst + (sphere ? StrikeVfx.VISUAL_END : 0);
    }

    private int demo(String part){
        var s=Temporal.start(world,center,null,part.equals("time_clock")?Sequence.PREVIEW_CLOCK:Sequence.PREVIEW,1220);
        scenes.add(s);
        if(part.equals("time_clock"))return 1220;
        if(part.equals("assembly")){
            s.age=s.fracture-55;
            return s.field()-s.age;
        }
        if(part.equals("temporal_domain"))return s.fracture+37;
        if(part.equals("starfall"))return s.rainEnd();
        fx.charge(world,center);
        after(s.portal,()->fx.portal(world,center.above(72),s.fracture-s.portal-StrikeVfx.PORTAL_CLOSE));
        after(s.seal,()->{
            fx.seal(world,center,s.fracture-s.seal);
            for(int i=0;i<StrikeVfx.STEPS;i++){
                int r=StrikeVfx.stepOffset(i);
                after(StrikeVfx.stepTime(i,Math.clamp((center.getY()-world.getMinY())/6+1,4,32)),()->{
                    for(int x:new int[]{-r,r})for(int z:new int[]{-r,r})fx.stab(world,center.offset(x,0,z),false);
                });
            }
        });
        after(s.field(),()->fx.assembled(world,center,false));
        return s.end;
    }
    private int start(String part) {
        switch (part) {
            case "all" -> {
                fx.stab(world,center,true);
                after(26, () -> start("nuke_shot"));
                after(147, () -> start("lawnuke_shot"));
                after(280, () -> demo("nuke_clear"));
                Sequence plan=new Sequence(Sequence.PREVIEW,0,-1,Vec3.ZERO,Vec3.ZERO);
                Temporal.plan(plan,51,Math.clamp((center.getY()-world.getMinY())/6+1,4,32));
                return 280+plan.end;
            }
            case "stab_shot" -> { fx.stab(world,center,true); return 18; }
            case "nuke_shot","lawnuke_shot" -> { boolean small=part.equals("nuke_shot");
                fx.show(world,center,small ? 50 : 96,small ? 5 : StrikeVfx.PREVIEW_SPREAD);
                var shot=Temporal.start(world,center,null,small?Sequence.NUKE:Sequence.LAW,small?115:126);
                scenes.add(shot);
                return shot.end; }
            case "nuke_clear","temporal_domain","starfall","time_clock","assembly" -> { return demo(part); }
            case "charge" -> { fx.charge(world,center); return StrikeVfx.CHARGE; }
            case "portal" -> { fx.portal(world,center.above(72),StrikeVfx.PREVIEW_SPREAD); return StrikeVfx.PORTAL_CLOSE+StrikeVfx.PREVIEW_SPREAD+StrikeVfx.CLOSE_TICKS; }
            case "gate" -> { fx.timed(world,center,"arc_gate",1.2,96,14,18,12); return 30; }
            case "seal" -> fx.seal(world,center);
            case "outer","arrows" -> fx.timed(world,center,part.equals("outer")?"arc_seal":"arc_cross",1.5,96,16,StrikeVfx.COLLAPSE,StrikeVfx.CLOSE_TICKS);
            case "stab_wave" -> wave();
            case "collapse" -> { return sequence(false,false,false); }
            case "shards" -> {
                fx.sphere(world,center,ArcaneField.DURATION);
                return StrikeVfx.MELT+StrikeVfx.AFTERGLOW;
            }
            case "stars" -> { fx.stars(world,center,0); return StrikeVfx.VISUAL_END; }
            case "sphere" -> { fx.sphere(world,center); return StrikeVfx.VISUAL_END; }
            case "stab_mark","stab_halo" -> { fx.timed(world,center,part,1.5,5,4,10,8); return 18; }
            default -> {
                fx.timed(world,center,part,1.5,part.startsWith("ion_") ? 50 : 96,StrikeVfx.FLIGHT,44,8);
                return 52;
            }
        }
        return StrikeVfx.COLLAPSE + StrikeVfx.CLOSE_TICKS;
    }
}
