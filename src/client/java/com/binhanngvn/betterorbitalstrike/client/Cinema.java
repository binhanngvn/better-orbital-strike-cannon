package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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
    private static Marker watching;
    public static final class Marker {
        public final Sequence scene;
        public final Stage layout;
        long sync;
        float from,to;
        // A queued frame may render a tick after camera extraction. Associate
        // the sample with its exact eye so a fast prop stays in focus.
        private final Vec3[] eyes=new Vec3[8];
        private final float[] samples=new float[8];
        private int cursor;
        void remember(Vec3 eye,float tick){
            cursor=(cursor+1)%eyes.length;
            eyes[cursor]=eye;samples[cursor]=tick;
        }
        float sampled(Vec3 eye,float partial){
            if(watching==this)for(int i=0;i<eyes.length;i++){
                int slot=(cursor-i+eyes.length)%eyes.length;
                if(eyes[slot]!=null&&eye.distanceToSqr(eyes[slot])<1e-10&&abs(from-samples[slot])<3)
                    return samples[slot];
            }
            return age(partial);
        }
        Marker(ScenePacket msg){
            scene=new Sequence(msg.kind(),msg.key(),msg.owner(),msg.center(),msg.stand());
            msg.apply(scene);
            layout=new Stage(scene);
            sync=level.getGameTime();
            from=msg.age();to=from+1;
        }
        public float age(float partial){return from+(to-from)*clamp(partial,0,1);}
        void step(){
            float target=scene.age+clamp(level.getGameTime()-sync,0,5);
            from=to;
            if(abs(target-from)>9)from=target;
            to=min(scene.age+6,from+clamp(1+.20f*(target-from),.60f,1.4f));
            to=max(from,to);
        }
    }
    static void submit(PoseStack pose,SubmitNodeCollector nodes,Vec3 eye){
        if(markers.isEmpty())return;
        float partial=Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for(Marker m:List.copyOf(markers.values())){
            float t=m.sampled(eye,partial);
            var offset=m.scene.center.subtract(eye);
            pose.pushPose();
            pose.translate(offset.x,offset.y,offset.z);
            nodes.submitCustomGeometry(pose,RenderTypes.debugQuads(),(matrix,out)->m.layout.draw(matrix,out,t));
            pose.popPose();
        }
    }
    public static boolean playing(){return watching!=null;}
    public static void init(){
        SceneRender.register();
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
            if(mc.options.keyShift.isDown()||mc.player==null||!mc.player.isAlive())watching=null;
            CameraHud.update(mc,watching!=null);
            if(level==null)return;
            for(Marker m:List.copyOf(markers.values())){
                m.step();
                m.scene.viewing=m==watching;
                var s=m.scene;
                // The platform is seven chunks from the center. On short view distances
                // vanilla stops tracking the displays there. Draw their mesh locally.
                if(s.kind==CLEAR&&s.age<s.field()+StrikeVfx.VISUAL_END){
                    boolean sky=s.age<s.field()-5;
                    Vec3 anchor=s.center.add(0,sky?73.5:1.5,0);
                    var box=new AABB(anchor,anchor).inflate(1);
                    m.layout.distant=level.getEntitiesOfClass(Display.ItemDisplay.class,box,e->{
                        if(e.itemRenderState()==null)return false;
                        var id=e.itemRenderState().itemStack().get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
                        return id!=null&&id.getNamespace().equals("betterorbitalstrike")&&
                                (sky?id.getPath().startsWith("solar_"):id.getPath().startsWith("arc_"));
                    }).isEmpty();
                }
                if(m==watching&&mc.player!=null&&s.owner==mc.player.getId()&&s.performing(m.age(0))){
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
                if(level.getGameTime()-m.sync>45||m.age(0)>=m.scene.end)remove(m);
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

    }
    private static void receive(Minecraft mc,ScenePacket msg){
        reset(mc.level);if(level==null||mc.player==null)return;
        Marker m=markers.get(msg.key());
        if(msg.kind()==STOP){if(m!=null)remove(m);return;}
        if(msg.kind()==WATCH){watching=m;return;}
        if(m==null){
            m=new Marker(msg);
            markers.put(msg.key(),m);Temporal.local.add(m.scene);
            if(msg.kind()==CLEAR&&msg.owner()==mc.player.getId()&&msg.age()<15)watching=m;
            m.scene.viewing=m==watching;
        }
        msg.apply(m.scene);m.sync=level.getGameTime();
    }
    public static boolean offstage(int id){
        var m=watching;
        return m!=null&&m.scene.owner==id&&m.age(0)<m.scene.fracture-126&&m.scene.panic<0;
    }
    public static Marker actor(int id){
        for(Marker m:markers.values())if(m.scene.owner==id&&m.scene.performing(m.age(0))&&(m==watching||Minecraft.getInstance().player==null||Minecraft.getInstance().player.getId()!=id))return m;
        return null;
    }
    public static boolean assembled(Vec3 pos){
        for(var s:Temporal.local)if((s.kind==CLEAR||s.kind==PREVIEW)&&s.center.distanceToSqr(pos)<10&&s.age>=s.field()-6)return true;
        return false;
    }
    private static double ease(double x){
        x=clamp(x,0,1);
        return x*x*(3-2*x);
    }
    public record View(Vec3 eye,float yaw,float pitch,boolean outside){}
    public static View camera(float partial){
        var mc=Minecraft.getInstance();var m=watching;
        if(m==null||mc.level==null||mc.player==null)return null;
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
        }else if(t>=s.portal+FIRST-4 && t<s.portal+s.part(24)+14){
            // Meet the first star at its actual random birthplace. Drift along the
            // tangent as the neighbouring stars light up, then descend with it.
            var drop=s.drops.get(0);
            double age=t-s.portal,flight=clamp((age-drop.release())/14,0,1);
            double u=ease((age-FIRST+4)/42);
            Vec3 radial=new Vec3(drop.x(),0,drop.z()).normalize();
            Vec3 tangent=new Vec3(-radial.z,0,radial.x);
            Vec3 star=s.center.add(drop.x(),70.8-40*flight,drop.z());
            aim=star.add(tangent.scale(1.65*u*(1-flight)));
            eye=star.add(radial.scale(4.6-2.9*u+flight*3.4)).add(tangent.scale(-3.4+u*2.65))
                    .add(0,-6.4+2.25*u+2.8*flight,0);
        }else if(t>=s.portal+s.core-17 && t<s.portal+s.impact-2){
            double progress=ease((t-s.portal-s.core+17)/39);
            aim=s.center.add(0,70.8-clamp((t-s.portal-s.core)/24.,0,1)*69,0);
            eye=aim.add(f.scale(15+progress*8)).add(side.scale(6-12*progress)).add(0,2+progress*12,0);
        }else if(a< -125||s.owner<0&&t<s.launch()+6){
            double angle=.37*sin(t*.008-.45);
            double r=79+54*ease(t/51);
            double h=49+54*ease(t/51);
            double focus=7+42*ease(t/51);
            if(t>=s.portal){
                double run=ease((t-s.portal-80)/(s.core-100.));
                angle=.12+run*.47;
                h=103-65*run;
                focus=49-9*run;
                r=133-59*run;
                if(t>=s.portal+s.impact-2){
                    double sweep=ease((t-s.portal-s.impact+2)/125.);
                    angle=.51-.35*sweep;
                    h=66+41*sweep;
                    r=143-16*sweep;
                    focus=6;
                }
            }
            aim=aim.add(0,focus,0);
            eye=s.center.add(f.scale(cos(angle)*r)).add(side.scale(sin(angle)*r)).add(0,h,0);
        }else if(t>=s.launch()+6){
            float pass=t-s.launch();
            Vec3 orb=s.center.add(m.layout.orb(t));
            if(pass<60){
                // Follow beside the orb at arm's length through the gap. The camera
                // stays above its path and eases back only after crossing the shell.
                double u=ease((pass-6)/54);
                double pull=ease((pass-51)/9);
                eye=orb.add(f.scale(1.13+.37*u+4*pull)).add(side.scale(-.87+.37*u-1.6*pull))
                        .add(0,.47+.48*u+2.6*pull,0);
                aim=orb.add(side.scale(.11*(1-u))).add(0,-.025-.046*u,0);
            }else{
                double wide=ease((pass-60)/34);
                eye=s.center.add(f.scale(149+29*wide)).add(side.scale(48-19*wide)).add(0,69+19*wide,0);
                aim=s.center.add(0,19+6*wide,0);
            }
        }else if(a< -56){
            // Move from the back shoulder to the raised palm before cutting to eye level.
            double u=ease((a+125)/49),push=ease((a+97)/44);
            double angle=PI*(1-u)+.21;
            double radius=3.24-.87*u-.82*push;
            eye=p.add(f.scale(cos(angle)*radius)).add(side.scale(-sin(angle)*radius))
                    .add(0,.10+.24*sin(PI*u)-.05*push,0);
            aim=p.add(side.scale(.14)).add(0,-.32+.24*push,0).lerp(s.center.add(m.layout.orb(t)),.38*push);
        }else if(a< -31){
            // Just beyond the face shell, facing the real skin arm and its prop.
            // Keep the model attached to the scene, not the vanilla inventory hand.
            double u=ease((a+56)/25);
            eye=p.add(f.scale(.363+.055*u)).add(side.scale(-.298+.182*u)).add(0,.17-.065*u,0);
            aim=s.center.add(m.layout.orb(t)).add(0,-.036+.01*u,0);
        }else{
            double reveal=ease((a+31)/25),cast=ease((a+6)/26);
            eye=p.add(f.scale(1.48+reveal*1.17-.88*cast))
                    .add(side.scale(-.76-1.54*reveal-.84*cast)).add(0,.08+.40*reveal+.35*cast,0);
            // A three-quarter profile keeps the chin, hand and cracking dome separate.
            aim=p.add(0,-.015-.21*reveal,0).lerp(s.center.add(m.layout.orb(t)),.12+.40*cast);
            aim=aim.add(f.scale(-.35*reveal-.5*cast));
        }
        if(level.hasChunkAt(BlockPos.containing(eye))){
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,(int)floor(eye.x),(int)floor(eye.z));
            if(eye.y<y+1)eye=new Vec3(eye.x,y+1.5,eye.z);
        }
        if(eye.distanceToSqr(aim)<80){
            var hit=level.clip(new ClipContext(aim,eye,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,mc.player));
            if(hit.getType()!=HitResult.Type.MISS)eye=hit.getLocation().lerp(aim,.15);
        }
        m.remember(eye,t);
        Vec3 v=aim.subtract(eye);
        return new View(eye,(float)toDegrees(atan2(-v.x,v.z)),(float)-toDegrees(atan2(v.y,v.horizontalDistance())),outside);
    }
}
