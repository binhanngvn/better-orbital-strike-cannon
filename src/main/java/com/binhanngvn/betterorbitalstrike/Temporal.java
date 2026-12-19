package com.binhanngvn.betterorbitalstrike;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import static com.binhanngvn.betterorbitalstrike.Sequence.*;

public final class Temporal {
    private static final Map<ServerLevel,List<Sequence>> live=new IdentityHashMap<>();
    private static final Map<Entity,Double> credit=new WeakHashMap<>();
    private static final Map<LivingEntity,Integer> exposure=new WeakHashMap<>();
    public static final List<Sequence> local=new ArrayList<>();
    private static final Map<Long,Boolean> landed=new HashMap<>();
    private static final Map<Long,Set<UUID>> invited=new HashMap<>();
    private static List<Sequence> list(Level w){
        return w.isClientSide()?local:live.getOrDefault(w,List.of());
    }
    private static void send(ServerPlayer p,Sequence s,int event){
        if(p.connection!=null&&ServerPlayNetworking.canSend(p,ScenePacket.TYPE))
            ServerPlayNetworking.send(p,new ScenePacket(s,event));
    }
    private static void broadcast(ServerLevel w,Sequence s,int event){
        for(ServerPlayer p:w.players())if(p.getId()==s.owner||p.position().distanceToSqr(s.center)<256*256)send(p,s,event);
    }
    static Sequence start(ServerLevel w,BlockPos at,ServerPlayer p,int kind,int duration){
        var rng=ThreadLocalRandom.current();
        Vec3 center=Vec3.atBottomCenterOf(at),spot=center;
        if(kind==CLEAR&&p!=null){
            for(int i=0;i<32;i++){
                double a=rng.nextDouble()*Math.TAU;
                Vec3 test=center.add(112*Math.cos(a),84,112*Math.sin(a));
                if(!w.getWorldBorder().isWithinBounds(BlockPos.containing(test)))continue;
                if(!w.noCollision(p,new AABB(test.x-1,test.y-.1,test.z-1,test.x+1,test.y+2.4,test.z+1)))continue;
                spot=test;break;
            }
            if(spot==center)spot=p.position();
            p.stopRiding();
            p.teleportTo(w,spot.x,spot.y,spot.z,Set.of(),yaw(spot.subtract(center)),0,true);
            p.setDeltaMovement(Vec3.ZERO);p.resetFallDistance();
        }
        Sequence s=new Sequence(kind,rng.nextLong(),p==null?-1:p.getId(),center,spot);
        s.end=duration;s.fracture=s.clockFace()?1200:duration;s.left=p!=null&&p.getMainArm()==HumanoidArm.LEFT;
        if(kind==CLEAR || kind==PREVIEW)plan(s,51,Math.clamp((at.getY()-w.getMinY())/6+1,4,32));
        live.computeIfAbsent(w,k->new ArrayList<>()).add(s);
        broadcast(w,s,kind);
        return s;
    }
    static void plan(Sequence s,int portal,int slots){
        s.portal=portal;s.seal=s.rainEnd()+10;
        s.fracture=s.seal+StrikeVfx.collapseAt(slots);
        s.end=s.field()+StrikeVfx.VISUAL_END+(s.owner>=0&&s.kind==CLEAR?800:0);
    }
    static void stop(ServerLevel w,Sequence s){
        s.end=s.age;broadcast(w,s,STOP);landed.remove(s.key);invited.remove(s.key);
    }
    static void clock(ServerPlayer p){
        var w=(ServerLevel)p.level();
        for(var old:List.copyOf(list(w)))if(old.kind==CLOCK&&old.owner==p.getId()){
            stop(w,old);
            list(w).remove(old);
        }
        start(w,p.blockPosition(),p,CLOCK,1220);
    }
    private static float yaw(Vec3 v){return (float)Math.toDegrees(Math.atan2(-v.x,v.z));}
    static void register(){
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{live.clear();credit.clear();exposure.clear();landed.clear();invited.clear();});
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,env)->dispatcher.register(
            Commands.literal("betterorbitalstrike").then(Commands.literal("watch").executes(ctx->{
                ServerPlayer p=ctx.getSource().getPlayerOrException();
                for(Sequence s:list(p.level()))if(s.kind==CLEAR&&s.active()&&p.position().distanceToSqr(s.center)<=96*96){
                    send(p,s,CLEAR);send(p,s,WATCH);return 1;
                }
                return 0;
            }))));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(ServerLevel w:server.getAllLevels()){
                List<Sequence> runs=live.get(w);if(runs==null||runs.isEmpty())continue;
                for(Sequence s:List.copyOf(runs)){
                    if(++s.age>=s.end){stop(w,s);runs.remove(s);continue;}
                    if(s.kind==CLEAR)tickClear(w,s);
                    if(s.age%5==0)broadcast(w,s,s.kind);
                }
                for(ServerPlayer p:w.players())damage(p);
                if(runs.isEmpty())exposure.keySet().removeIf(e->e.level()==w);
            }
        });
    }
    private static void tickClear(ServerLevel w,Sequence s){
        if(s.age<s.fracture){
            for(ServerPlayer other:w.players())if(s.affects(other)&&invited.computeIfAbsent(s.key,k->new HashSet<>()).add(other.getUUID()))
                other.sendSystemMessage(Component.literal("✦ Nuke Clear   [Xem cảnh]   ·   Nhấn Shift để bỏ qua")
                    .withStyle(st->st.withColor(0xffcc75).withClickEvent(new ClickEvent.RunCommand("/betterorbitalstrike watch"))));
        }
        if(!(w.getEntity(s.owner) instanceof ServerPlayer p)||!p.isAlive())return;
        if(s.age==s.fracture)TimeWorks.award(p,"fracture");
        if(s.age==s.field()&&s.panic<0)TimeWorks.award(p,"constellation");
        if(s.cancelled)return;
        Vec3 delta=p.position().subtract(s.stand);
        // Recover if the teleport arrived one or more ticks before the scene packet.
        if(s.platformRadius()>0&&delta.horizontalDistance()<=s.platformRadius()
                &&delta.y<-.001&&delta.y>=-2&&p.getDeltaMovement().y<=0){
            p.teleportTo(w,p.getX(),s.stand.y,p.getZ(),Set.of(),p.getYRot(),p.getXRot(),true);
            p.setDeltaMovement(Vec3.ZERO);
            p.resetFallDistance();
            p.setOnGround(true);
            return;
        }
        if(delta.y>.4&&(p.getAbilities().flying||p.isFallFlying()||delta.y>2.1)){
            s.cancelled=true;broadcast(w,s,s.kind);return;
        }
        if(delta.y<-.45&&!landed.containsKey(s.key)&&p.getDeltaMovement().y<0){
            if(p.onGround()){landed.put(s.key,true);return;}
            int top=w.getMinY();
            for(int x=0;x<=1;x++)for(int z=0;z<=1;z++)
                top=Math.max(top,w.getHeight(Heightmap.Types.MOTION_BLOCKING,(int)Math.floor(p.getX()-.5)+x,(int)Math.floor(p.getZ()-.5)+z));
            if(top>w.getMinY()&&p.getY()-top<=10){
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,60,0,false,true,true));
                p.resetFallDistance();landed.put(s.key,true);
            }
        }
    }
    public static void struck(ServerPlayer p,net.minecraft.world.damagesource.DamageSource source){
        Entity attacker=source.getEntity();
        if(!(attacker instanceof LivingEntity)||source.getDirectEntity() instanceof OrbitalstrikesLogic.StrikeTnt)return;
        for(Sequence s:list(p.level()))if(s.owner==p.getId()&&s.acting()&&s.panic<0&&s.age<s.launch()
                &&s.affects(attacker)){
            s.panic=s.age;
            p.setHealth(Math.max(0,p.getHealth()-8));TimeWorks.award(p,"panic");
            p.setDeltaMovement(s.facing().scale(.32));
            broadcast((ServerLevel)p.level(),s,s.kind);
        }
    }
    static void damage(LivingEntity e){
        for(Sequence s:list(e.level()))if(s.kind==CLEAR&&s.affects(e)){
            if(exposure.merge(e,1,Integer::sum)%600==0)e.setHealth(Math.max(0,e.getHealth()-1));
            return;
        }
        exposure.remove(e);
    }
    public static float heal(LivingEntity e,float amount){
        if(amount<=0)return amount;
        if(e instanceof ServerPlayer p&&ArcaneField.inside(p))amount*=.1f;
        float rate=1;
        for(Sequence s:list(e.level()))if(s.kind==CLEAR&&s.affects(e))rate=Math.min(rate,s.breaking());
        return amount*rate;
    }
    public static double speed(Entity e){
        double speed=1;
        for(var s:list(e.level()))if(s.affects(e))speed=Math.min(speed,s.speed(e.position().distanceTo(s.center)));
        return speed;
    }
    public static boolean skip(Entity e){
        if(e instanceof Player||e instanceof net.minecraft.world.entity.item.ItemEntity||e instanceof AscendingTntEntity||e instanceof Display||e instanceof OrbitalstrikesLogic.StrikeTnt t&&t.clear)return false;
        if(list(e.level()).isEmpty())return false;
        if(e instanceof LivingEntity l)damage(l);
        double rate=speed(e);if(rate>=1)return false;
        double x=credit.getOrDefault(e,0.)+rate;
        credit.put(e,x>=1?x-1:x);
        if(x<1)e.setOldPosAndRot();
        return x<1;
    }
    public static Vec3 motion(Player p,Vec3 v){
        if(!p.level().isClientSide())return v;
        for(Sequence s:local)if(s.owner==p.getId()&&s.viewing&&s.platformRadius()>0&&s.panic<0){
            Vec3 d=p.position().subtract(s.stand);
            if(d.horizontalDistance()<=s.platformRadius()&&Math.abs(d.y)<.35){
                p.resetFallDistance();
                p.setDeltaMovement(Vec3.ZERO);
                return new Vec3(-d.x,Math.min(-.08,v.y),-d.z);
            }
        }
        return v.scale(speed(p));
    }
    public static Vec3 floor(Player p,Vec3 v){
        if(v.y>=0)return v;
        for(var s:list(p.level()))if(s.owner==p.getId()&&s.platformRadius()>0){
            var d=p.position().subtract(s.stand);
            if(d.y>=-.35&&d.y+v.y<=0&&d.horizontalDistance()<=s.platformRadius()){
                p.resetFallDistance();return new Vec3(v.x,-Math.max(0,d.y),v.z);
            }
        }
        return v;
    }
}
