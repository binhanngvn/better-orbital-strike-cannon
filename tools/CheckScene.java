import com.binhanngvn.betterorbitalstrike.Sequence;
import com.binhanngvn.betterorbitalstrike.client.Stage;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.world.phys.Vec3;
import java.lang.reflect.Proxy;
import static com.binhanngvn.betterorbitalstrike.Sequence.*;

/** Run on the named development client classpath with generated resources. No window or world needed. */
public final class CheckScene {
    static int vertices;
    static void check(boolean ok){ if(!ok)throw new AssertionError(); }
    static final VertexConsumer sink=(VertexConsumer)Proxy.newProxyInstance(CheckScene.class.getClassLoader(),
        new Class<?>[]{VertexConsumer.class},(self,method,args)->{
            if(method.getName().equals("addVertex")){
                vertices++;
                for(Object arg:args)if(arg instanceof Float f)check(Float.isFinite(f)&&Math.abs(f)<512);
            }
            return self;
        });
    static int sample(Stage stage, Sequence s,int tick){
        vertices=0;
        s.age=tick;
        stage.draw(new PoseStack().last(),sink,tick+.33f);
        check(vertices%4==0);
        return vertices;
    }
    public static void main(String[] args){
        for(int kind:new int[]{CLEAR,PREVIEW,CLOCK,PREVIEW_CLOCK,NUKE,LAW}){
            Sequence s=new Sequence(kind,951,kind==PREVIEW?-1:123,Vec3.ZERO,new Vec3(112,84,0));
            s.fracture=s.clockFace()?1200:620;
            s.end=s.clockFace()?1220:kind==CLEAR||kind==PREVIEW?2100:125;
            Stage stage=new Stage(s);
            if(kind==CLEAR||kind==PREVIEW){
                check(s.drops.size()==1887);
                for(var d:s.drops){
                    check(d.appear()<d.release()&&d.release()+24<=d.explode());
                    check(Math.abs(Math.hypot(d.x(),d.z())-4*d.ring())<1e-6);
                    if(d.ring()==0)check(d.explode()==s.impact);
                }
                for(int i=24;i>0;i--){
                    int ring=i;
                    var band=s.drops.stream().filter(x->x.ring()==ring).toList();
                    check(band.get(band.size()-1).appear()-band.get(0).appear()>3);
                    for(int j=0;j<band.size();j++){
                        var a=band.get(j);var b=band.get((j+1)%band.size());
                        check(Math.hypot(a.x()-b.x(),a.z()-b.z())>1);
                    }
                    check(s.part(i)<s.part(i-1));
                }
                for(int t:new int[]{2,80,94,118,242,540,590,619,645,675,704,712,715})
                    check(sample(stage,s,t)>0);
                check(sample(stage,s,s.field()-1)>200000);
                // The release starts exactly where the hand stopped.
                for(boolean left:new boolean[]{false,true}){
                    s.left=left;
                    check(stage.orb(s.launch()).distanceTo(stage.orb(s.launch()+.01f))<.01);
                    check(stage.orb(s.launch()+65).distanceTo(new Vec3(0,1.5,0))<1e-4);
                    if(kind==CLEAR){
                        check(s.performing(s.fracture-145));
                        // Before raising the hand only breathing can move the core vertically.
                        double hold=stage.orb(s.fracture-125).y;
                        for(float a=-125;a< -91;a+=.25f)
                            check(Math.abs(stage.orb(s.fracture+a).y-hold)<.02);
                        var closed=new com.binhanngvn.betterorbitalstrike.client.CastPose(-32);
                        check(closed.grip==1&&new com.binhanngvn.betterorbitalstrike.client.CastPose(17).grip==0);
                    }
                    for(float t=s.fracture-148;t<s.launch();t+=.25f){
                        check(stage.orb(t).distanceTo(stage.orb(t+.25f))<.16);
                        if(kind==CLEAR){
                            Vec3 f=s.facing().yRot((float)s.turn(t));
                            double lateral=stage.orb(t).subtract(s.stand).dot(new Vec3(-f.z,0,f.x))/f.lengthSqr();
                            check(Math.abs(lateral-(left?-.3125:.3125))<1e-5);
                        }
                    }
                }
                s.panic=540;s.left=true;
                check(sample(stage,s,547)>0);
                if(kind==CLEAR){
                    check(s.platformRadius()>1.8);
                    check(sample(stage,s,s.field()+1100)==0);
                }
            }else if(s.clockFace()){
                check(minuteAngle(0)==0&&minuteAngle(600)==Math.PI&&minuteAngle(1200)==Math.TAU);
                for(int t:new int[]{5,240,1165,1207})check(sample(stage,s,t)>0);
                check(sample(stage,s,1221)==0);
            }else{
                check(sample(stage,s,30)==0);
                int glass=sample(stage,s,s.end-91);
                check(glass>0&&sample(stage,s,s.end-76)>glass);
                check(sample(stage,s,77)>0);
                check(sample(stage,s,126)==0);
            }
            System.out.println("PASS geometry "+kind);
        }
    }
}
