package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.*;
import com.binhanngvn.betterorbitalstrike.mixin.ItemDisplayAccess;
import com.binhanngvn.betterorbitalstrike.mixin.DisplayAccess;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.*;
import static com.binhanngvn.betterorbitalstrike.Sequence.*;
import static java.lang.Math.*;

public final class Cinema {
    private static ClientLevel level;
    private static final Map<Long,Marker> markers=new HashMap<>();
    private static int next=-143570000;
    private static Marker watching;
    public static class Marker extends Display.ItemDisplay {
        public final Sequence scene;
        public final Stage layout;
        long sync;
        public Marker(ClientLevel world,ScenePacket msg){
            super(Platform.itemDisplay(),world);
            scene=new Sequence(msg.kind(),msg.key(),msg.owner(),msg.center(),msg.stand());
            msg.apply(scene);
            layout=new Stage(scene);
            setId(next--);
            snapTo(Minecraft.getInstance().player.position());
            setOldPosAndRot();
            ((ItemDisplayAccess)this).strikeItem(new ItemStack(Items.PAPER));
            ((DisplayAccess)this).rangeStrike(8f);
        }
        public float age(float partial){return scene.age+clamp(level().getGameTime()-sync+partial,0f,5f);}
    }
    public static void init(){
        // Paint under vanilla HUD elements. A preview never tints a player's screen.
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addFirst(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("betterorbitalstrike","time_light"),(g,delta)->{
            var p=Minecraft.getInstance().player;
            if(p==null)return;
            double tint=0;
            for(var s:Temporal.local)if(s.kind==CLEAR&&s.affects(p))
                tint=max(tint,(1-s.breaking())*(.42+.58*(1-s.speed(p.position().distanceTo(s.center)))));
            if(tint>0)g.fill(0,0,g.guiWidth(),g.guiHeight(),((int)(tint*43)<<24)|0xffbf45);
        });
        ClientPlayNetworking.registerGlobalReceiver(ScenePacket.TYPE,(msg,ctx)->receive(ctx.client(),msg));
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            reset(mc.level);
            if(level==null)return;
            if(mc.options.keyShift.isDown()||mc.player==null||!mc.player.isAlive())watching=null;
            for(Marker m:List.copyOf(markers.values())){
                var s=m.scene;
                if(mc.player!=null&&s.owner==mc.player.getId()&&s.acting()){
                    if(s.panic<0){
                        float yaw=s.actorYaw(m.age(0));
                        mc.player.setYRot(yaw);
                        mc.player.setYBodyRot(yaw);
                        mc.player.setYHeadRot(yaw);
                    }else if(m.age(0)<s.panic+7){
                        var step=s.facing().scale(.27);
                        mc.player.setDeltaMovement(step.x,mc.player.getDeltaMovement().y,step.z);
                    }
                }
                if(mc.player!=null&&m.position().distanceToSqr(mc.player.position())>1024){m.snapTo(mc.player.position());m.setOldPosAndRot();}
                if(m.isRemoved()||level.getGameTime()-m.sync>45||m.age(0)>=m.scene.end)remove(m);
            }
        });
    }
    private static void reset(ClientLevel current){
        if(level==current)return;
        level=current;markers.clear();Temporal.local.clear();watching=null;
    }
    private static void remove(Marker m){
        markers.remove(m.scene.key);Temporal.local.remove(m.scene);
        if(watching==m)watching=null;
        m.discard();
    }
    private static void receive(Minecraft mc,ScenePacket msg){
        reset(mc.level);if(level==null||mc.player==null)return;
        Marker m=markers.get(msg.key());
        if(msg.kind()==STOP){if(m!=null)remove(m);return;}
        if(msg.kind()==WATCH){watching=m;return;}
        if(m==null){
            m=new Marker(level,msg);
            level.addEntity(m);markers.put(msg.key(),m);Temporal.local.add(m.scene);
            if(msg.kind()==CLEAR&&msg.owner()==mc.player.getId()&&msg.age()<15)watching=m;
        }
        msg.apply(m.scene);m.sync=level.getGameTime();
    }
    public static Marker actor(int id){
        for(Marker m:markers.values())if(m.scene.owner==id&&m.scene.acting())return m;
        return null;
    }
    public static boolean assembled(Vec3 pos){
        for(var s:Temporal.local)if((s.kind==CLEAR||s.kind==PREVIEW)&&s.center.distanceToSqr(pos)<10&&s.age>=s.field()-6)return true;
        return false;
    }
    public record View(Vec3 eye,float yaw,float pitch,boolean outside){}
    public static View camera(float partial){
        var mc=Minecraft.getInstance();var m=watching;
        if(m==null||mc.level==null||mc.player==null||m.isRemoved())return null;
        Sequence s=m.scene;float t=m.age(partial);
        if(t>s.field()+36||t>s.launch()+18&&s.panic>=0){watching=null;return null;}
        Vec3 aim=s.center,eye;boolean outside=true;
        double sign=s.left?-1:1;
        Vec3 f=s.facing(),side=new Vec3(-f.z,0,f.x).scale(sign),p=s.stand.add(0,1.55,0);
        float a=t-s.fracture;
        if(s.panic>=0 && t>=s.panic && t<s.panic+18){
            // Follow the unplanned release instead of staying in the eye close-up.
            eye=p.add(side.scale(4)).add(f.scale(2)).add(0,1.1,0);
            aim=p.lerp(s.center.add(m.layout.orb(t)),.72);
        }else if(a< -125||s.owner<0){
            double angle=t*.0045,r= t<s.portal?34+min(88,t*1.75):133;
            double h=t<s.portal?24+min(t,50)*1.6:t<s.seal?103:86;
            aim=aim.add(0,t<s.portal?min(56,t):t<s.seal?43:9,0);
            eye=s.center.add(cos(angle)*r,h,sin(angle)*r);
            if(t>=s.fracture&&s.owner<0){eye=s.center.add(46+min(100,a),52,32);aim=s.center.add(0,15,0);}
        }else if(t>=s.launch()+14){
            double u=clamp((t-s.launch())/BUILD,0.,1.);
            eye=s.center.add(f.scale(96+65*u)).add(side.scale(56)).add(0,82,0);
            aim=s.center.add(0,22,0);
        }else if(a< -87){
            double ang=clamp((a+125)/38.,0,1)*PI;
            eye=p.add(f.scale(-cos(ang)*3.5)).add(side.scale(sin(ang)*3.5)).add(0,.35,0);aim=p.add(0,-.32,0);
        }else if(a< -53){
            eye=p.add(f.scale(2.8-(a+87)*.036)).add(side.scale(.44));aim=p.add(0,-.17,0);
        }else if(a< -31){
            eye=p.add(0,.07,0);aim=s.center.add(m.layout.orb(t));outside=false;
        }else{
            double u=clamp((a+31)/50.,0,1);
            eye=p.add(f.scale(3+u*2)).add(side.scale(.65+u*2.3)).add(0,1.2*u,0);
            aim=p.lerp(s.center.add(0,26,0),u*u*.42);
        }
        if(level.hasChunkAt(BlockPos.containing(eye))){
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,(int)floor(eye.x),(int)floor(eye.z));
            if(eye.y<y+1)eye=new Vec3(eye.x,y+1.5,eye.z);
        }
        if(eye.distanceToSqr(aim)<80){
            var hit=level.clip(new ClipContext(aim,eye,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,mc.player));
            if(hit.getType()!=HitResult.Type.MISS)eye=hit.getLocation().lerp(aim,.15);
        }
        Vec3 v=aim.subtract(eye);
        return new View(eye,(float)toDegrees(atan2(-v.x,v.z)),(float)-toDegrees(atan2(v.y,v.horizontalDistance())),outside);
    }
}
