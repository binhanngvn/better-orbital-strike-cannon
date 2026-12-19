package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.*;
import static java.lang.Math.*;
import static com.binhanngvn.betterorbitalstrike.Sequence.*;

/** All coordinates are local to the trigger. One geometry batch per running scene. */
public final class Stage {
    private static final int GOLD=0xffffca61, VIOLET=0xffb487ff, ICE=0xff9ceaff;
    private static final Vec3 UP=new Vec3(0,1,0);
    private record Dial(Vec3 n,Vec3 u,Vec3 v,double r,double rate){}
    private record Chip(Vec3 a,Vec3 b,Vec3 c,Vec3 middle,double delay,double spin){}
    private final List<Dial> dials=new ArrayList<>();
    private final List<Chip> chips=new ArrayList<>();
    private final Sequence s;
    private final Vec3[] sparks=new Vec3[190];
    private final int[] door=new int[32];
    private record Surface(Vector3f[] points,int tone){}
    private static final int[] palette={0xff4a1b91,0xff7a42ef,0xffb079ff,0xffe1bdff,0xff88ffff,0xfffbffff};
    boolean distant;
    private static final int[] sunlight={0xffac2111,0xffef4812,0xffff8a1d,0xffffc249,0xffffeca3,0xfffffced};
    private static final Map<String,List<Surface>> cache=new java.util.concurrent.ConcurrentHashMap<>();
    private static List<Surface> surface(String id){return cache.computeIfAbsent(id,Stage::loadSurface);}
    private static List<Surface> loadSurface(String id){
        List<Surface> faces=new ArrayList<>();
        CelestialMesh.read("item/"+id,(a,b,c,d,n,k)->{
            var p=new Vector3f[]{a,b,c,d};
            for(var v:p)v.set(.5f-v.x,v.y-.5f,.5f-v.z);
            faces.add(new Surface(p,(id.startsWith("solar_")?sunlight:palette)[k]));
        });
        return faces;
    }
    private static final List<Surface> PENT=surface("arc_pent"), HEX=surface("arc_hex");
    private record Pane(Vec3 a,Vec3 b,Vec3 c,Vec3 d,Vec3 mid,double start,double kick,double spin){}
    private final List<Pane> panes=new ArrayList<>();

    // Adjacent shards share a jagged edge all the way from the impact to the rim.
    private void glass(Random random){
        boolean law=s.kind==LAW;
        int cuts=law?19:13,steps=10;
        double radius=law?96:50;
        Vec3[] prev=new Vec3[cuts];
        Arrays.fill(prev,new Vec3(0,1.68,0));
        double[] offset=new double[cuts],delay=new double[cuts];
        for(int i=0;i<cuts;i++){
            offset[i]=random.nextDouble()*.36;
            delay[i]=random.nextDouble()*6;
        }
        for(int j=1;j<=steps;j++){
            Vec3[] row=new Vec3[cuts];
            for(int i=0;i<cuts;i++){
                double a=TAU*(i+offset[i]+random.nextDouble()*.48)/cuts;
                double r=radius*(j==steps?1:(j+random.nextDouble()*.64-.32)/steps);
                row[i]=polar(a,r,1.68);
            }
            for(int i=0;i<cuts;i++){
                int n=(i+1)%cuts;
                Vec3 mid=prev[i].add(row[i]).add(row[n]).add(prev[n]).scale(.25);
                panes.add(new Pane(prev[i],row[i],row[n],prev[n],mid,
                        -24+delay[i]+(j-1)*1.31,.5+random.nextDouble(),random.nextDouble()*6-3));
            }
            prev=row;
        }
    }
    public Stage(Sequence s){
        this.s=s;
        Random random=new Random(s.key);
        for(int i=0;i<sparks.length;i++)sparks[i]=unit(random);
        if(s.kind==NUKE||s.kind==LAW){glass(random);return;}
        // Uniformly oriented twelve o'clock and non-overlapping spherical caps.
        for(int tries=0;tries<1024&&dials.size()<(s.clockFace()?10:28);tries++){
            Vec3 n=unit(random);
            double radius=.064+.055*random.nextDouble();
            if(abs(n.y)>.975||dials.stream().anyMatch(d->d.n.distanceTo(n)<d.r+radius+.055))continue;
            Vec3 u=UP.cross(n).normalize();
            dials.add(new Dial(n,u,n.cross(u),radius,.52+random.nextDouble()));
        }
        // Deform a sphere before splitting the surface, sharing each torn edge.
        int N=23;
        Vec3[] last=null;
        for(int i=0;i<=12;i++){
            Vec3[] row=new Vec3[N];
            for(int j=0;j<N;j++){
                double y=cos(PI*(i+(i==0||i==12?0:random.nextDouble()*.86-.43))/12);
                double phi=TAU*(j+random.nextDouble()*.88)/N;
                row[j]=polar(phi,sqrt(1-y*y),y);
            }
            if(last!=null)for(int j=0;j<N;j++){
                int k=(j+1)%N;
                if(random.nextBoolean()){
                    chip(last[j],row[j],row[k],random);chip(last[j],row[k],last[k],random);
                }else{
                    chip(last[j],row[j],last[k],random);chip(last[k],row[j],row[k],random);
                }
            }
            last=row;
        }
        Vec3 toward=s.stand.subtract(s.center).normalize();
        double best=-2;int hole=0;
        for(int i=0;i<32;i++){
            Vector3f n=FieldLayout.orientation(0).transform(new Vector3f(FieldLayout.face(i).center()));
            double score=toward.dot(vec(n));door[i]=random.nextInt(43);
            if(score>best){best=score;hole=i;}
        }
        door[hole]=61;
    }
    private void chip(Vec3 a,Vec3 b,Vec3 c,Random r){
        Vec3 mid=a.add(b).add(c).scale(1./3);
        chips.add(new Chip(a,b,c,mid,r.nextDouble()*.65+(1-mid.y)*.16,r.nextDouble()*5-2.5));
    }
    private static Vec3 unit(Random r){return new Vec3(r.nextGaussian(),r.nextGaussian(),r.nextGaussian()).normalize();}
    private static Vec3 polar(double a,double r,double y){return new Vec3(cos(a)*r,y,sin(a)*r);}
    private static Vec3 vec(Vector3f p){return new Vec3(p.x,p.y,p.z);}
    private static double ease(double v){v=clamp(v,0,1);return v*v*(3-2*v);}
    private static int alpha(int color,double a){return (color&0xffffff)|((int)(255*clamp(a,0,1))<<24);}
    private static Vec3 spin(Vec3 d,double a){return d.yRot((float)a).xRot((float)(a*.7));}

    public Vec3 orb(float t){
        float hold=min(t,s.launch());
        Vec3 pos=new CastPose(hold-s.fracture).palm(s,hold);
        if(s.owner<0)pos=new Vec3(0,1+ease((hold-s.fracture+120)/120)*34,0);
        if(t<=s.launch())return pos;
        double x=clamp((t-s.launch())/(s.panic<0?65.:21.),0,1);
        Vec3 f=s.facing();
        // Leave the hand at a shallow angle before bending through the open panel.
        Vec3 side=new Vec3(-f.z,0,f.x).scale(s.left?-1:1);
        double progress=x*x*(1.22-.22*x);
        return pos.lerp(new Vec3(0,1.5,0),progress)
                .add(side.scale(2.8*sin(PI*x)*sin(PI*x))).add(0,sin(x*PI)*4,0);
    }
    public void draw(PoseStack.Pose pose,VertexConsumer out,float t){
        draw(pose,out,t,Vec3.ZERO);
    }
    public void draw(PoseStack.Pose pose,VertexConsumer out,float t,Vec3 eye){
        new Frame(pose,out,t,eye).draw();
    }

    private final class Frame {
        final PoseStack.Pose pose;
        final VertexConsumer out;
        final float t;
        final Vec3 eye;
        Frame(PoseStack.Pose pose,VertexConsumer out,float t,Vec3 eye){this.eye=eye;this.pose=pose;this.out=out;this.t=t;}
        void point(Vec3 p,int color){out.addVertex(pose,(float)p.x,(float)p.y,(float)p.z).setColor(color);}
        void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color){
            point(a,color);point(b,color);point(c,color);point(d,color);
        }
        void line(Vec3 a,Vec3 b,double w,int col){
            Vec3 d=b.subtract(a).normalize();
            Vec3 n=d.cross(abs(d.y)>.93?new Vec3(1,0,0):UP).normalize().scale(w);
            Vec3 v=d.cross(n);
            Vec3 p=a.add(n),q=b.add(n);
            for(int i=0;i<4;i++){
                Vec3 delta=switch(i){case 0->v;case 1->n.scale(-1);case 2->v.scale(-1);default->n;};
                Vec3 u=a.add(delta),r=b.add(delta);quad(p,q,r,u,col);p=u;q=r;
            }
        }
        void loop(Vec3 p,Vec3 x,Vec3 y,double r,double width,int n,int c){
            Vec3 a=p.add(x.scale(r));
            for(int i=1;i<=n;i++){
                double f=i*TAU/n;
                Vec3 b=p.add(x.scale(cos(f)*r)).add(y.scale(sin(f)*r));
                line(a,b,width,c);a=b;
            }
        }
        void circle(Vec3 p,double r,double width,int c){loop(p,new Vec3(1,0,0),new Vec3(0,0,1),r,width,96,c);}
        void star(Vec3 pos,double size,double theta,int col,double tilt){
            if(size<.012)return;
            Vec3 u=new Vec3(1,0,0),v=new Vec3(0,sin(tilt),cos(tilt));
            Vec3 h=u.cross(v).scale(.36*size),a=pos.add(h),b=pos.subtract(h);
            Vec3 prev=null;
            for(int k=0;k<=10;k++){
                double angle=theta+k*PI/5,r=(k%2==0?1:.43)*size;
                Vec3 p=pos.add(u.scale(r*cos(angle))).add(v.scale(r*sin(angle)));
                if(prev!=null){
                    int tone=k%2==0?col:0xfff9f4ff;
                    quad(prev,p,a,a,tone);quad(p,prev,b,b,tone);
                }
                prev=p;
            }
        }
        void draw(){
            if(s.kind==NUKE||s.kind==LAW){after();return;}
            if(t<s.fracture+THROW+30)domain();
            if(s.clockFace())return;
            if(s.platformRadius()>0)platform();
            if(distant&&s.kind==CLEAR)remote();
            if(t>=s.portal&&t<s.portal+s.impact)rain();
            if(t>=s.fracture-148&&t<s.field()){
                Vec3 pos=orb(t);
                if(s.panic<0||t<s.launch()+22)ball(pos);
                if(s.panic<0)stream(pos);
                if(t>=s.fracture+THROW)assemble();
            }
            if(t>=s.field()&&t<s.field()+21&&s.panic<0){
                double k=(t-s.field())/21;
                for(int i=0;i<110;i++)star(sparks[i].scale(74*sqrt(k)),.53*(1-k),i+t*.08,VIOLET,i);
            }
        }
        void mesh(List<Surface> faces,org.joml.Matrix4f matrix,float open,float fade){
            Vector3f v=new Vector3f();
            int count=0;
            for(Surface face:faces){
                if(++count>open*faces.size())break;
                if(fade>0 && (count/16*137)%997<fade*997)continue;
                for(Vector3f vertex:face.points){
                    v.set(vertex).mulPosition(matrix);
                    out.addVertex(pose,v.x,v.y,v.z).setColor(face.tone);
                }
            }
        }
        void ring(String id,float y,float angle,float age,float open,float width){
            if(age<0)return;
            float fade=clamp((t-s.fracture)/13,0,1);
            var matrix=new org.joml.Matrix4f().translation(0,y,0).rotateY(angle).scale(width,min(width,120),width);
            mesh(surface(id),matrix,min(1,age/open),fade);
        }
        List<Surface> fieldPart(int i){
            return i<12?PENT:i<32?HEX:surface(i<35?"arc_sphere":"arc_stars");
        }
        void fragment(String model,int group,float age,boolean broken){
            List<Surface> part=surface(model);
            if(broken||age>=ArcaneField.DURATION){
                part=new ArrayList<>(part);
                StrokeFade.apply(model,group,age,part);
            }
            if(part.isEmpty())return;
            var tr=broken?FieldShell.fragments(group,age):FieldShell.frame(group,age,true);
            mesh(part,new org.joml.Matrix4f().translation(0,1.5f,0).mul(tr.getMatrix()),1,0);
        }
        void remote(){
            float sky=t-s.portal,ground=t-s.seal;
            // Short view distances also omit falling entities beyond loaded chunks.
            // Trace only the flight there. No client-created TNT or terrain changes.
            if(t<51){
                double u=clamp(t/50.,0,1);
                outline(new Vec3(0,.5+72.5*(u<.5?2*u*u:1-2*(1-u)*(1-u)),0),.61);
                var frame=new org.joml.Matrix4f().translation(0,1.48f,0).rotateY(-t*.135f).scale(87.36f);
                mesh(surface("solar_core"),frame,min(1,t/46),max(0,(t-46)/5));
            }
            if(sky>=0&&t<s.fracture+13){
                ring("solar_rim",73.48f,sky*.052f,sky,16,199.68f);
                ring("solar_wave",73.53f,-sky*.092f,sky,16,199.68f);
                ring("solar_dial",73.58f,sky*.077f,sky,16,199.68f);
                ring("solar_core",73.63f,-sky*.135f,sky,16,199.68f);
                float spin=clamp(t-s.fracture+29,0,29);
                ring("arc_seal",1.38f,ground*.035f+.004f*spin*spin,ground,16,199.68f);
                ring("arc_cross",1.51f,-.004f*spin*spin,ground,16,199.68f);
            }
            float age=t-s.field();
            if(age<0||age>=StrikeVfx.VISUAL_END)return;
            for(int i=0;i<(s.panic<0?47:35);i++){
                float since=age-FieldLayout.split(i);
                if(since<0){
                    fragment(i<12?"arc_pent":i<32?"arc_hex":i<35?"arc_sphere":"arc_stars",i,age,false);
                }else if(s.panic<0){
                    fragment(i<35?"arc_shards":"arc_sparks",i,since,true);
                    if(i>=35)fragment("arc_sparks",i+12,since,true);
                }
            }
        }
        void outline(Vec3 center,double r){
            for(int i=0;i<4;i++){
                Vec3 a=polar(PI/4+i*PI/2,r*sqrt(2),-r);
                Vec3 b=polar(PI/4+(i+1)*PI/2,r*sqrt(2),-r);
                var low=center.add(a);var next=center.add(b);
                Vec3 up=UP.scale(r*2);
                line(low,next,.062,0xfff6ecff);
                line(low,low.add(up),.062,0xfff6ecff);
                line(low.add(up),next.add(up),.062,0xfff6ecff);
            }
        }
        void rain(){
            double age=t-s.portal;
            if(age<FIRST-14)return;
            double radius=96*ease((age-FIRST+14)/14);
            for(int i=24;i>=1;i--)if(age>=s.part(i))radius=4*(i-ease((age-s.part(i))/3));
            radius*=1-ease((age-s.core+15)/13);
            if(radius>.05){
                Vec3 center=new Vec3(0,71.98,0);
                circle(center,radius,.17,VIOLET);
                if(radius>6)for(int i=0;i<12;i++){
                    double a=i*TAU/12+age*.021;
                    Vec3 point=polar(a,radius-1.4,71.9);
                    line(point,polar(a+.038,radius-.2,71.98),.073,VIOLET);
                    line(point,polar(a-.038,radius-.2,71.98),.073,0xffe1bdff);
                }
            }
            for(var d:s.drops){
                if(age<d.appear())continue;
                if(age>d.release()+14){
                    if(distant&&age<d.release()+24){
                        double y=30.5-3*(age-d.release()-14);
                        Vec3 drop=new Vec3(d.x(),y,d.z());
                        if(drop.subtract(s.stand.subtract(s.center)).horizontalDistanceSqr()>96*96)
                            outline(drop,.47);
                    }
                    continue;
                }
                double u=clamp((age-d.release())/14,0,1);
                double size=(d.ring()==0?3.36-2.53*ease(u):.84)*ease((age-d.appear())/(d.ring()==0?10:1.5))*(1-ease((u-.76)/.24));
                star(new Vec3(d.x(),70.8-u*40,d.z()),size,d.x()+age*.041+u,VIOLET,.15+u);
            }
        }
        void breakGlass(double age,boolean law){
            double show=ease((age+28)/6);
            double expand=1-.92*pow(1-clamp(t/StrikeVfx.ROD_FLIGHT,0,1),2);
            if(show<=0)return;
            for(Pane pane:panes){
                double k=clamp((age+pane.spin)/(law?15:21),0,1);
                double lit=show*(1-ease((k-.34)/.66));
                if(lit<=0)continue;
                double blast=(1-pow(1-k,2))*pane.kick;
                Vec3 offset=pane.mid.multiply(1,0,1).normalize().scale(blast*(law?26:6))
                        .add(0,blast*(law?13:5)+sin(k*PI)*4,0);
                Vec3 mid=pane.mid.multiply(expand,1,expand).add(offset);
                double angle=k*pane.spin;
                Vec3 a=mid.add(spin(pane.a.subtract(pane.mid),angle).scale(expand));
                Vec3 b=mid.add(spin(pane.b.subtract(pane.mid),angle).scale(expand));
                Vec3 c=mid.add(spin(pane.c.subtract(pane.mid),angle).scale(expand));
                Vec3 d=mid.add(spin(pane.d.subtract(pane.mid),angle).scale(expand));
                quad(a,b,c,d,alpha(law?0x581632:0x15235d,lit*(.38+.08*pane.spin+.22*k)));
                double split=clamp((age-pane.start)/1.45,0,1);
                if(split<=0)continue;
                Vec3 tip=a.lerp(b,split);
                double w=law?.36:.24;
                int edge=law?0xffff7025:0xff328aff;
                line(a,tip,w*1.85,alpha(0x150d32,.88*lit));
                line(a.add(0,.32,0),tip.add(0,.32,0),w*1.35,alpha(edge,lit));
                line(a.add(0,.63,0),tip.add(0,.63,0),w*.68,alpha(0xfffbffff,lit));
                double fork=ease((age-pane.start-1.4)/5);
                if(fork>0&&(pane.spin>.45||k>0)){
                    Vec3 branch=b.lerp(c,fork);
                    line(b,branch,w*.85,alpha(law?GOLD:ICE,lit));
                    line(branch,branch.lerp(mid,.62*fork),w*.49,alpha(0xfff4ffff,lit));
                }
            }
        }
        void after(){
            boolean law=s.kind==LAW;
            double a=t-(s.end-66);
            breakGlass(a,law);
            if(a< -7)return;
            for(int i=0;i<sparks.length;i++){
                Vec3 u=sparks[i];double f=atan2(u.z,u.x),r=(law?96:50)*(.65+.33*u.y);
                double k=clamp((a+u.x*7)/(law?17:28),0,1);
                double travel=1-pow(1-k,3);
                Vec3 p=polar(f,r,1.45).add(u.scale((law?31:7)*travel)).add(0,k*(law?13:6)+sin(t*.08+i),0);
                if(law && a>=0&&k<1){
                    // Radial splinters travel with the shock front.
                    line(p,p.subtract(u.scale(9*(1-k))),.12*(1-k),GOLD);
                }
                if(k>0)star(p,(law?.64:.42)*(.82+.17*sin(t*.23+i))*(1-ease((a-56)/10)),f+t*.06,law?GOLD:ICE,i);
            }
        }
        void platform(){
            Vec3 pos=s.stand.subtract(s.center);double r=s.platformRadius();
            // Two counter-rotating rosettes, inset gems and a suspended lower rim.
            for(int layer=0;layer<2;layer++){
                double y=layer==0?.014:-.058;
                double phase=(layer==0?.006:-.009)*t+layer*PI/8;
                for(int i=0;i<8;i++){
                    double a=phase+i*PI/4;
                    Vec3 last=pos.add(polar(a,r*.20,y));
                    for(int j=1;j<=20;j++){
                        double u=j*TAU/20;
                        double dist=r*(.2+(layer==0?.56:.43)*(.5-.5*cos(u)));
                        Vec3 next=pos.add(polar(a+.26*sin(u),dist,y));
                        line(last,next,.009,layer==0?0xffceb4ff:0xff649cee);
                        last=next;
                    }
                    if(layer==0){
                        Vec3 tip=pos.add(polar(a,r*.70,y+.012));
                        Vec3 base=pos.add(polar(a,r*.47,y+.012));
                        Vec3 left=pos.add(polar(a-.075,r*.58,y+.012));
                        Vec3 right=pos.add(polar(a+.075,r*.58,y+.012));
                        quad(tip,left,base,base,0xc3ffe2a3);
                        quad(tip,base,right,right,0xc3896aff);
                        star(pos.add(polar(a,r*.88,.046)),r*.046,t*.029+i,ICE,0);
                    }
                }
            }
            circle(pos.add(0,-.13,0),r*.78,.013,0xff8768e3);
            circle(pos,r*.23,.012,GOLD);
            circle(pos,r*.36,.007,ICE);
            circle(pos,r*.95,.008,0xffffefd2);
            circle(pos.add(0,-.072,0),r*.986,.012,0xffaa83ff);
            for(int i=0;i<64;i++){
                double angle=i*TAU/64-t*.009;
                line(pos.add(polar(angle,r*.93,0)),pos.add(polar(angle,r*(i%4==0?.85:.90),0)),.009,i%4==0?ICE:GOLD);
            }
            circle(pos,r,.024,GOLD);circle(pos,r*.83,.018,VIOLET);
            for(int j=0;j<32;j++){
                double a=j*TAU/32+t*.013;
                Vec3 p=pos.add(polar(a,r,0)),q=pos.add(polar(a+TAU/32,r,0));
                quad(pos,p,q,pos,0x75443189);
                line(p,pos.add(polar(a+.07,r*.81,0)),.012,0xfffccd83);
            }
        }
        void dial(Dial dial,double r,double crack,double broken){
            Vec3 n=dial.n,x=dial.u,y=dial.v;
            double size=dial.r*r;
            Vec3 p=n.scale(r+.08);
            // Keep the far hemisphere from projecting through the glass.
            if(eye.lengthSqr()>r*r){
                if(n.dot(eye)<r)return;
            }else{
                n=n.scale(-1);
                x=x.scale(-1);
            }
            for(int i=0;i<12;i++){
                // Each wedge takes its own section of the glass, bezel and minute ticks.
                double a=i*TAU/12;
                double seed=sin((i+1)*dial.rate*197);
                double q=clamp(broken*(1.24+.22*seed),0,1);
                double opacity=1-ease(q);
                if(opacity<=0)continue;
                Vec3 radial=spoke(x,y,a+PI/12,1);
                Vec3 center=p.add(radial.scale(size*.57));
                Vec3 offset=radial.scale(q*size*(.9+.45*seed))
                        .add(n.scale(q*size*(1.4+seed))).add(0,-size*q*q*1.8,0);
                Vec3 u=spin(x,q*seed*3),v=spin(y,q*seed*3);
                Vec3 origin=center.add(offset).subtract(spoke(u,v,a+PI/12,size*.57));
                Vec3 inner=origin.add(spoke(u,v,a,size*.105));
                Vec3 rim=origin.add(spoke(u,v,a,size));
                if(crack>.22+.16*seed){
                    line(inner,inner.lerp(rim,ease((crack-.22-.16*seed)*3)),size*.012,alpha(ICE,opacity));
                }
                for(int j=0;j<5;j++){
                    double b=a+j*TAU/60;
                    Vec3 dir=spoke(u,v,b,size),next=spoke(u,v,b+TAU/60,size);
                    Vec3 outer=origin.add(dir),other=origin.add(next);
                    quad(origin,outer,other,origin,alpha(0x221639,(.58+.13*seed)*opacity));
                    quad(origin.add(dir.scale(.84)),outer,other,origin.add(next.scale(.84)),
                            alpha(0xba6723,.56*opacity));
                    line(outer,other,.019*size,alpha(GOLD,opacity));
                    line(origin.add(dir.scale(.84)),origin.add(next.scale(.84)),.008*size,alpha(0xffffdf97,opacity));
                    line(origin.add(dir.scale(j==0?.68:.89)),origin.add(dir.scale(.96)),
                            size*(j==0?.021:.009),alpha(j==0&&i%3==0?ICE:0xffffefbb,opacity));
                }
                if(q>0&&i%2==0)star(center.add(offset),size*.097*opacity,a+q*4,GOLD,a);
            }
            double hand=minuteAngle(min(t,s.clockFace()?1200:s.fracture+THROW));
            for(int i=0;i<2;i++){
                double a=PI/2-(i==0?hand:hand/60+PI/3);
                Vec3 hub=p.add(n.scale(size*(.045+i*.04))).add(y.scale((i==0?1:-1)*broken*size));
                Vec3 arm=spoke(x,y,a+broken*(i==0?3:-4),size*(i==0?.82:.51));
                Vec3 wing=spoke(x,y,a+PI/2,size*(i==0?.031:.055));
                Vec3 tip=hub.add(arm),base=hub.subtract(arm.scale(.18));
                int tone=alpha(i==0?0xffd7ffff:GOLD,1-broken);
                quad(base,hub.add(wing),tip,hub.subtract(wing),tone);
                line(base,tip,size*.017,tone);
            }
            loop(p.add(n.scale(size*.1)),x,y,size*.088,size*.024,16,alpha(GOLD,1-broken));
        }
        void domain(){
            boolean clock=s.clockFace();
            double u=clamp(t/(clock?16:50),0,1);
            double r=(clock?24:96)*(u<.5?2*u*u:1-2*(1-u)*(1-u));
            if(r<.1)return;
            double k=clamp((t-s.fracture+50)/(clock?50:67),0,1);
            double broken=clamp((t-s.fracture-(clock?0:THROW))/20,0,1);
            if(broken>=1)return;
            for(Chip h:chips){
                Vec3 mid=h.middle.scale(r);
                double fly=broken*(clock?.38:.76)*(.52+abs(h.spin)*.36);
                Vec3 c=mid.scale(1+fly*.64).add(0,-fly*fly*r*.23,0);
                Vec3 a=c.add(spin(h.a.scale(r).subtract(mid),h.spin*fly));
                Vec3 b=c.add(spin(h.b.scale(r).subtract(mid),h.spin*fly));
                Vec3 d=c.add(spin(h.c.scale(r).subtract(mid),h.spin*fly));
                quad(a,b,d,d,alpha(GOLD,(.048+k*.083+broken*.68)*(1-broken)));
                if(k*k>h.delay){
                    Vec3 edge=a.lerp(b,clamp((k*k-h.delay)*15,0,1));
                    line(a,edge,r*.0014,alpha(GOLD,1-broken));
                    line(a,d,r*.0013,alpha(0xfffff6db,1-broken));
                    if(broken>0){
                        line(b,d,r*.0015,alpha(0xffffbd6b,1-broken));
                        if(h.spin>1.25)star(c,r*.012*(1-broken),h.spin+broken*3,GOLD,h.spin);
                    }
                }
            }
            for(Dial dial:dials)dial(dial,r,k,broken);
            if(!clock&&t>=50){
                double front=24*sqrt(max(0,1-(t-50)/96));
                for(int i=24;i>=max(1,front);i--){
                    // New bands glow briefly, then remain as fine boundaries until the dome breaks.
                    double light=(.13+.30*max(0,1-(i-front)/3))*(1-k);
                    if(light>.01)circle(new Vec3(0,.52,0),4*i,.054,alpha(GOLD,light));
                }
            }
        }
        Vec3 spoke(Vec3 x,Vec3 y,double a,double r){
            return x.scale(cos(a)*r).add(y.scale(sin(a)*r));
        }
        // The block skin has no finger joints. Four luminous articulated ribs
        // and an opposing thumb curl from the palm without replacing the skin.
        void grasp(Vec3 p){
            float age=t-s.fracture;
            if(s.owner<0||age< -71||t>=s.launch())return;
            double light=ease((age+71)/16)*(1-ease((age-7)/10));
            Vec3 f=s.facing().yRot((float)s.turn(t));
            Vec3 side=new Vec3(-f.z,0,f.x).scale(s.left?-1:1);
            for(int i=0;i<5;i++){
                boolean thumb=i==4;
                double bend=ease((age+55-i*1.1)/15)*(1-ease((age-5)/11));
                Vec3 axis=thumb?side.scale(-1):f;
                double shift=thumb?.035:(i-1.5)*.052;
                Vec3 base=p.add((thumb?f:side).scale(shift));
                double radius=sqrt(.211*.211-shift*shift);
                Vec3 last=base.add(0,-radius,0);
                // Anchor each knuckle to the top of the block hand.
                Vec3 wrist=last.subtract(f.scale(.104)).add(0,-.028,0);
                line(wrist,last,.013,alpha(0xffbda6ff,light));
                for(int j=1;j<=5;j++){
                    double u=j/5.;
                    double theta=u*(.76+bend*(thumb?.94:1.23-.12*abs(i-1)));
                    Vec3 next=base.add(axis.scale(radius*sin(theta)+u*.065*(1-bend)))
                            .add(0,-radius*cos(theta),0);
                    line(last,next,(thumb?.019:.016)*(1-.34*u),alpha(j==5?ICE:j%2==1?VIOLET:0xffe6dbff,light));
                    last=next;
                }
            }
        }
        void ball(Vec3 p){
            // Scale the complete field in local space, including the three inclined
            // orbits and animated constellations. No separate miniature artwork.
            grasp(p);
            float age=t-s.fracture+148;
            var model=new org.joml.Matrix4f().translation((float)p.x,(float)p.y,(float)p.z).scale(.19f/96);
            // Free rotation slows as the fingers close and resumes on release.
            float a=t-s.fracture;
            float roll=(float)(.022*(min(a,-54)+148)+.20*ease((a+54)/18)+.52*ease((a-6)/21));
            model.rotateY(roll);
            var tr=new org.joml.Matrix4f();
            for(int i=0;i<(s.panic<0?47:35);i++){
                tr.set(model).mul(FieldShell.frame(i,age,true).getMatrix());
                mesh(fieldPart(i),tr,1,0);
            }
        }
        void stream(Vec3 p){
            for(int i=0;i<sparks.length;i++){
                double k=(t-s.fracture+91-i%103)/36;
                if(k>0&&k<1){
                    Vec3 start=i%3==0?sparks[i].scale(96):polar(i*2.39996,94,i%3==1?73:1);
                    Vec3 v=start.lerp(p,1-pow(1-k,3)).add(0,(6+2*sparks[i].y)*sin(k*PI)*(1-k),0);
                    // Bend the final approach over the hand, clear of the close-up lens.
                    if(s.owner>=0&&k>.61&&t<s.launch()){
                        Vec3 f=s.facing().yRot((float)s.turn(t));
                        Vec3 side=new Vec3(-f.z,0,f.x).scale(s.left?-1:1);
                        double u=(1-k)/.39,theta=i*2.39996+3*u;
                        Vec3 curl=p.add(f.scale(.92*u)).add(side.scale(1.44*u*cos(theta)))
                                .add(0,u*(2.25+1.15*sin(theta)),0);
                        v=v.lerp(curl,ease((k-.61)/.16));
                    }
                    star(v,.014+.26*(1-k)*(1-k),t*.13+i,i%3==2?VIOLET:GOLD,i);
                }
                double u=(t-s.launch()-i%35)/27;
                if(u>0&&u<1){
                    var v=p.lerp(sparks[i].scale(88),ease(u));
                    double span=.014+.285*ease((v.distanceTo(p)-1.9)/8);
                    star(v,span,t*.15+i,VIOLET,i);
                }
            }
        }
        void assemble(){
            double age=t-s.fracture-THROW;
            for(int i=0;i<32;i++){
                double f=ease((age-door[i])/14);
                if(f<=0)continue;
                var tr=FieldShell.frame(i,0,true).getMatrix();
                mesh(fieldPart(i),new org.joml.Matrix4f().translation(0,1.5f,0).mul(tr),(float)f,0);
            }
        }
    }
}
