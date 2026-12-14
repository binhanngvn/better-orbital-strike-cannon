package com.binhanngvn.betterorbitalstrike;

/** Run with assertions enabled on the mod's development classpath. */
public final class CheckPacing {
    public static void main(String[] args) {
        for (int count : new int[]{661,1887}) {
            for (int limit : new int[]{32,26,20}) {
                long nanos = limit==32 ? 0 : limit==26 ? 22_000_000 : 40_000_000;
                int ticks=1+OrbitalstrikesLogic.spread(count,nanos);
                assert ticks+2 < 100; // two decimal digits carry the closing duration
                int[] batches=new int[ticks];
                for (int i=0;i<count;i++) batches[i*ticks/count]++;
                for (int n:batches) assert n>0 && n<=limit;
                System.out.println(count+" TNT: "+ticks+" ticks, limit "+limit);
            }
        }
        for (int slots=4;slots<=32;slots++) {
            for (int step=1;step<StrikeVfx.STEPS;step++)
                assert StrikeVfx.stepTime(step,slots)-StrikeVfx.stepTime(step-1,slots)>=slots;
            assert StrikeVfx.collapseAt(slots)>=StrikeVfx.stepTime(StrikeVfx.STEPS-1,slots)+10+slots;
        }
        for (int id=1;id<=347;id++)
            for (int t=0;t<=600;t+=4) {
                float encoded=id+t/8192f;
                assert Math.round(encoded)==id && Math.round((encoded-id)*8192)==t;
            }
        System.out.println("PASS waves and display samples");
    }
}
