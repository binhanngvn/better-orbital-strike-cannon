package com.binhanngvn.betterorbitalstrike;

import java.util.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;

/** Tick coordinates shared by server simulation and the client camera/geometry. */
public final class Sequence {
    public static final int CLEAR=1, CLOCK=2, NUKE=3, LAW=4, PREVIEW=5, WATCH=6, STOP=7, PREVIEW_CLOCK=8;
    // Restore normal cooldowns when promoting the demo to a stable release.
    static final boolean DEMO_COOLDOWNS=false;
    public static final int RELEASE=51, FIRST=34, FALL=24, THROW=17, BUILD=76;
    public final int kind, owner;
    public final long key;
    public final Vec3 center, stand;
    public int age, portal=RELEASE, seal, fracture, end, panic=-1;
    public boolean left, cancelled;
    public boolean viewing; // Client only, cleared on camera exit.
    public record Drop(double x,double z,int ring,float appear,int release,int explode) {}
    public final List<Drop> drops=new ArrayList<>();
    public int core, impact;
    public Sequence(int kind,long key,int owner,Vec3 center,Vec3 stand) {
        this.kind=kind;this.key=key;this.owner=owner;this.center=center;this.stand=stand;
        if(kind==CLEAR || kind==PREVIEW) layout();
    }
    public boolean clockFace(){return kind==CLOCK||kind==PREVIEW_CLOCK;}
    public int launch(){return panic>=0?panic:fracture+THROW;}
    public int field(){return fracture+THROW+BUILD;}
    private final int[] at=new int[25];
    public int part(int i){return i==0?core:at[i];}
    // One random phase per circle. Bounded angular jitter leaves a gap even at the seam.
    public static double angle(double phase,int j,int count,double draw){
        return phase+Math.TAU*(j+(j==0?0:(draw-.5)*.72))/count;
    }
    public static double minuteAngle(float ticks){return Math.TAU*ticks/1200.;}
    private void layout(){
        Random rand=new Random(key);
        int[] start=new int[25];int t=FIRST;
        for(int i=24;i>0;i--){
            start[i]=t;
            t+=10+Math.round(19*i*i/576f)+(i==24?11:0);
            at[i]=t;
        }
        core=t+15;impact=core+FALL;
        for(int i=24;i>=0;i--){
            int count=Math.max(1,(int)Math.round(Math.TAU*i));
            double phase=rand.nextDouble()*Math.TAU;
            int delay=(int)Math.round(86*Math.pow(i/24.,.80));
            for(int j=0;j<count;j++){
                double r=4*i;
                double a=angle(phase,j,count,rand.nextDouble());
                int begin=start[i]+(i==24?0:3);
                float birth=i==0?t:begin+(at[i]-begin-2)*j/(float)count;
                drops.add(new Drop(r*Math.cos(a),r*Math.sin(a),i,birth,i==0?core:at[i],impact+delay+(int)(j/26)));
            }
        }
    }
    public int rainEnd(){return portal+impact+91;}
    public boolean active(){return (kind==CLEAR&&age<fracture+THROW)||(kind==CLOCK&&age<1200);}
    public float breaking(){
        int start=kind==CLOCK?1140:fracture-50;
        return Math.clamp((age-start)/(kind==CLOCK?60f:67f),0f,1f);
    }
    public double radius(){
        double u=Math.clamp(age/(kind==CLOCK?16.:50.),0,1);
        return (kind==CLOCK?24:96)*(u<.5?2*u*u:1-2*(1-u)*(1-u));
    }
    public boolean affects(Entity e){
        return active() && e.getId()!=owner && e.position().distanceToSqr(center)<=radius()*radius();
    }
    public double speed(double distance){
        double x=Math.clamp((age-50)/96.,0,1);
        double band=Math.max(Math.ceil(distance/4),24-Math.floor(24*(1-Math.sqrt(1-x))));
        double speed=kind==CLOCK?.32:.02+.88*Math.pow(Math.min(24,band)/24,1.5);
        return speed+(1-speed)*breaking()*breaking();
    }
    public double platformRadius(){
        return cancelled||owner<0||kind!=CLEAR?0:1.85*Math.clamp((field()+500+600-age)/600.,0,1);
    }
    public boolean acting(){return kind==CLEAR&&performing(age);}
    public boolean performing(float tick){return kind==CLEAR&&tick>=fracture-155&&tick<launch()+16;}
    public double turn(float tick){
        double x=Math.clamp((tick-fracture+10)/23.,0,1);
        return Math.PI*(left?-1:1)*x*x*(3-2*x);
    }
    public float actorYaw(float tick){
        var f=facing().yRot((float)turn(tick));
        return (float)Math.toDegrees(Math.atan2(-f.x,f.z));
    }
    public Vec3 facing(){
        var v=stand.subtract(center).multiply(1,0,1);
        return v.lengthSqr()<.01?new Vec3(0,0,1):v.normalize();
    }
}
