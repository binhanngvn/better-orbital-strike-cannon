package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.Sequence;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** A single pose sample drives both the skin and the held prop. Angles are in radians. */
public final class CastPose {
    public static float ramp(float t,float begin,float end){
        float u=clamp((t-begin)/(end-begin),0f,1f);
        return u*u*(3-2*u);
    }
    public static float pulse(float t,float start,float peak,float finish){
        return ramp(t,start,peak)-ramp(t,peak,finish);
    }
    public final float lift,catching,toss,reach,draw,release,shoulder,lean,bank,glance,look,rest,breath;
    public CastPose(float a){
        // Each throw has a shorter upward flick, an airborne arc, then a catch with give.
        float air=0,dip=0,flick=0;
        for(int i=0;i<3;i++){
            float t=a+(i==0?121:i==1?102:83);
            float flight=i==1?15:13;
            float u=clamp(t/flight,0f,1f);
            air+=4*u*(1-u)*(i==1?.44f:i==0?.32f:.26f);
            flick+=pulse(t,-3,1.5f,9);
            dip+=pulse(t,flight-2,flight+1.4f,flight+5.6f);
        }
        toss=air;catching=dip;
        lift=ramp(a,-69,-52);
        breath=(float)sin((a+90)*.14)*.014f;
        glance=ramp(a,-30,-11)-ramp(a,-9,12);
        look=pulse(a,-34,-19,9);
        draw=pulse(a,-14,3,14);
        reach=ramp(a,2,16);
        release=pulse(a,10,18,25);
        rest=ramp(a,18,29);
        lean=.105f*dip-.11f*look-.15f*draw+.22f*release;
        bank=.21f*glance+.12f*draw-.14f*release;
        shoulder=1.00f+.17f*flick-.13f*dip+.45f*lift+.035f*look-.34f*draw+.14f*reach+.09f*release-1.34f*rest+breath;
    }
    public Vec3 palm(Sequence s,float tick){
        Vec3 f=s.facing().yRot((float)s.turn(tick));
        Vec3 side=new Vec3(-f.z,0,f.x).scale(s.left?-1:1);
        double forward=.61*sin(shoulder)+.055+.09*reach-.065*draw;
        double across=.32-.068*lift+.15*draw+.071*reach+.031*sin(7*toss);
        return s.stand.subtract(s.center).add(f.scale(forward)).add(side.scale(across))
                .add(0,1.375-.60*cos(shoulder)+.251+toss-.08*reach,0);
    }
}
