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
    public final float lift,grip,reach,draw,release,shoulder,lean,bank,glance,look,rest,breath;
    public CastPose(float a){
        // The palm stays under the core. Shoulder, gaze and torso settle at different times.
        lift=ramp(a,-91,-56);
        grip=ramp(a,-54,-36)-ramp(a,7,17);
        breath=(float)sin((a+90)*.105)*.012f;
        glance=pulse(a,-29,-9,12);
        look=pulse(a,-36,-22,-6);
        draw=pulse(a,-13,2,14);
        reach=ramp(a,1,16);
        release=pulse(a,10,18,27);
        rest=ramp(a,19,32);
        lean=.042f*grip-.065f*draw+.115f*release+breath;
        bank=.115f*glance+.05f*draw-.075f*release;
        shoulder=ramp(a,-155,-128)*(1.06f+.40f*lift-.045f*grip-.21f*draw+.11f*reach
                +.032f*release-1.57f*rest+breath);
    }
    public Vec3 palm(Sequence s,float tick){
        Vec3 f=s.facing().yRot((float)s.turn(tick));
        Vec3 side=new Vec3(-f.z,0,f.x).scale(s.left?-1:1);
        double forward=.615*sin(shoulder)+.024;
        double across=.3125;
        return s.stand.subtract(s.center).add(f.scale(forward)).add(side.scale(across))
                .add(0,1.375-.60*cos(shoulder)+.288-.051*grip+.034*reach,0);
    }
}
