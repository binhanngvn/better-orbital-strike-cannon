package com.binhanngvn.betterorbitalstrike;

import com.binhanngvn.betterorbitalstrike.mixin.ItemDisplayAccess;
import com.binhanngvn.betterorbitalstrike.mixin.DisplayAccess;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

public final class StrikeVfx {
    public static final int FLIGHT = 24;
    public static final int ROD_FLIGHT=32,ROD_HOLD=20,ROD_BLAST=ROD_FLIGHT+ROD_HOLD;
    private static class Ring extends Display.ItemDisplay {
        private Vector3f timing;
        @Override public void tick() {
            super.tick();
            // Send a clock sample every four ticks so clients cannot run ahead during a long blast.
            if (timing != null && tickCount % 4 == 0 && tickCount < 4096) {
                var sample = new Vector3f(timing);
                sample.y += tickCount / 8192f;
                ((DisplayAccess)this).transformStrike(new Transformation(null,null,sample,null));
            }
        }
        Ring(ServerLevel world) { super(Platform.itemDisplay(), world); }
        @Override public boolean shouldBeSaved() { return false; }
    }

    static Runnable waiting(ServerLevel world, BlockPos center, int radius) {
        Ring preview = LIVE.layer(world, center, radius > 70 ? "solar_core" : "ion_core", 1.48, 9, 3);
        return preview::discard;
    }

    static final int SEAL_DELAY = 16 + FLIGHT + 12;
    public static final int MELT = 60;
    public static final int AFTERGLOW = 140;
    public static final int VISUAL_END = ArcaneField.DURATION + MELT + AFTERGLOW;
    static final int PREVIEW_SPREAD = 16;
    static final int COLLAPSE = 101;
    static final int CLOSE_TICKS = 13;
    public static final int PORTAL_CLOSE = SEAL_DELAY + COLLAPSE;
    static final int CHARGE = 51;
    static final int STEPS = 10;

    static int stepTime(int step) { return 18 + step * (25 - step) / 2; }
    static int stepTime(int step, int slots) {
        int time = stepTime(0);
        for (int i=0;i<step;i++) time += Math.max(slots,stepTime(i+1)-stepTime(i));
        return time;
    }
    static int collapseAt(int slots) {
        return Math.max(COLLAPSE,stepTime(STEPS-1,slots)+10+slots);
    }
    static int stepOffset(int step) { return 66 - 7 * step; }

    static final StrikeVfx LIVE = new StrikeVfx(null);
    private final java.util.List<Display> tracked;

    StrikeVfx(java.util.List<Display> tracked) { this.tracked = tracked; }

    void show(ServerLevel world, BlockPos center, int radius) {
        String theme = radius > 50 ? "solar" : "ion";
        String[] parts = {"rim", "wave", "dial", "core"};
        for (int i = 0; i < parts.length; i++) {
            timed(world, center, theme + "_" + parts[i], 1.24+i*.08, radius, ROD_FLIGHT, ROD_BLAST, 8);
        }
    }

    void stab(ServerLevel world, BlockPos center, boolean standalone) {
        // A raised, contracting halo is visible even from a shallow viewing angle.
        timed(world, center, "stab_mark", 1.5, 5, 4, 10, 8);
        timed(world, center, "stab_halo", 1.65, 5, 4, 10, 8);
        if (standalone) timed(world, center, "ion_core", 1.72, 14, 5, 10, 8);
    }

    void charge(ServerLevel world, BlockPos center) {
        timed(world, center, "solar_core", 1.48, 42, 46, 46, 5);
    }

    void portal(ServerLevel world, BlockPos center, int spread) {
        int i = 0;
        for (String part : new String[]{"solar_rim","solar_wave","solar_dial","solar_core"}) {
            timed(world, center, part, 1.48 + i++ * .05, 96, 16, PORTAL_CLOSE+spread, CLOSE_TICKS);
        }
        if(tracked!=null&&spread<100)timed(world,center,"arc_gate",1.2,96,14,18,12);
        else timed(world,center,"arc_gate",-.02,96,14,26,9);
    }

    void seal(ServerLevel world, BlockPos center) {
        seal(world, center, COLLAPSE);
    }

    void seal(ServerLevel world, BlockPos center, int collapse) {
        timed(world, center, "arc_seal", 1.38, 96, 16, collapse, CLOSE_TICKS);
        timed(world, center, "arc_cross", 1.51, 96, 16, collapse, CLOSE_TICKS);
    }

    void sphere(ServerLevel world, BlockPos center) {
        sphere(world,center,0);
    }

    void sphere(ServerLevel world,BlockPos center,int offset) {
        stars(world,center,offset);
        panels(world,center,offset,false);
    }
    void assembled(ServerLevel w,BlockPos center,boolean weak){
        if(!weak)stars(w,center,0);
        panels(w,center,0,weak);
    }
    private void panels(ServerLevel world,BlockPos center,int offset,boolean weak) {
        // The client derives the 32 faces from an icosahedron. No shared polar axis.
        for (int i=0; i<35; i++) {
            String model = i<12 ? "arc_pent" : i<32 ? "arc_hex" : "arc_sphere";
            Ring ring = layer(world,center,model,1.5,96,i+1+offset);
            if(weak) {
                ring.timing=new Vector3f(96*2.08f,i+1,0);
                StrikeClock.after(world,FieldLayout.split(i),ring::discard);
            }else dissolve(world,center,ring,i,offset);
        }
    }

    void stars(ServerLevel world, BlockPos center,int offset) {
        for (int i=0;i<12;i++) {
            Ring cloud = layer(world,center,"arc_stars",1.5,96,36+i+offset);
            dissolve(world,center,cloud,35+i,offset);
        }
    }

    private void dissolve(ServerLevel world,BlockPos center,Ring source,int index,int offset) {
        source.timing = new Vector3f(96*2.08f,index+1+offset,0);
        int split = FieldLayout.split(index);
        StrikeClock.after(world,split-offset,() -> {
            if (source.isRemoved()) return; // preview stopped
            source.discard();
            fragments(world,center,index,VISUAL_END-split);
        });
    }

    void fragments(ServerLevel world,BlockPos center,int index,int life) {
        for(int copy=0;copy<(index>=35?2:1);copy++){
            Ring group=layer(world,center,index>=35?"arc_sparks":"arc_shards",1.5,96,index+1+copy*12);
            group.timing = new Vector3f(96*2.08f,index+1+copy*12,0);
            StrikeClock.after(world,life,group::discard);
        }
    }

    void timed(ServerLevel world, BlockPos center, String texture, double height,
                              int radius, int opening, int closeAt, int closing) {
        var ring = layer(world,center,texture,height,radius,opening);
        ring.timing = new Vector3f(radius * 2.08f, opening, closeAt + closing / 100f);
        ((DisplayAccess)ring).transformStrike(new Transformation(null, null, ring.timing, null));
        StrikeClock.after(world, closeAt+closing, ring::discard);
    }

    private Ring layer(ServerLevel world, BlockPos center, String texture, double height, int radius, int duration) {
        var ring = new Ring(world);
        ring.setPos(center.getX() + .5, center.getY() + height, center.getZ() + .5);
        var item = new ItemStack(Items.PAPER);
        item.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("betterorbitalstrike", texture));
        ((ItemDisplayAccess)ring).strikeItem(item);
        var access = (DisplayAccess)ring;
        access.lightStrike(Brightness.FULL_BRIGHT);
        access.rangeStrike(4f);
        float diameter = radius * 2.08f;
        // The model lies in the XZ plane. Its unused Y scale carries the opening time.
        access.transformStrike(new Transformation(null, null, new Vector3f(diameter, duration, 0), null));
        world.addFreshEntity(ring);
        if (tracked != null) tracked.add(ring);
        return ring;
    }
}
