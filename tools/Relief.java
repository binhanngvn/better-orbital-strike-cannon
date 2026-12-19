import java.io.*;
import java.awt.*;
import java.util.List;
import java.awt.geom.*;
import java.nio.file.*;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** Closed, welded sweeps and faceted stars. Model units are sixteenths of a block. */
class Relief {
    record P(double x,double y,double z) {
        P add(P p){return new P(x+p.x,y+p.y,z+p.z);}
        P times(double s){return new P(x*s,y*s,z*s);}
        P sub(P p){return add(p.times(-1));}
        P unit(){return times(1/sqrt(x*x+y*y+z*z));}
        void write(DataOutputStream out)throws IOException{
            for(double v:new double[]{x,y,z})out.writeFloat((float)(.5+v/16));
        }
    }
    record Quad(int tone,P a,P b,P c,P d){}
    interface Path3 { P at(double t); }
    static boolean panel;
    static final double TAU=2*PI;
    static final List<Quad> mesh=new ArrayList<>();
    record Stroke(int first,int sections,int sides,boolean closed) {}
    static final List<Stroke> strokes=new ArrayList<>();
    // Adjacent quads around one cross-section must disappear together.
    static void writeStrokes(Path path)throws IOException{
        try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(path)))){
            out.writeInt(mesh.size());
            int index=0;
            for(Stroke stroke:strokes){
                if(index!=stroke.first)throw new IOException("Untracked stroke in "+path);
                out.writeShort(stroke.sections);
                out.writeByte(stroke.sides);
                out.writeBoolean(stroke.closed);
                for(int i=0;i<stroke.sections;i++){
                    P mid=new P(0,0,0);
                    for(int j=0;j<stroke.sides;j++){
                        Quad q=mesh.get(index++);
                        mid=mid.add(q.a).add(q.b).add(q.c).add(q.d);
                    }
                    mid.times(1.0/(4*stroke.sides)).write(out);
                }
            }
            if(index!=mesh.size())throw new IOException("Incomplete stroke map in "+path);
        }
    }
    static final P UP=new P(0,1,0);
    static P polar(double a,double r,double h){return new P(r*cos(a),h,r*sin(a));}
    static void tri(int tone,P a,P b,P c){mesh.add(new Quad(tone,a,b,c,c));}

    // Smooth lambert-like gradient around a tube: the lit side faces up in the local frame, so
    // spinning rings keep a steady highlight. Spans four palette steps (tone-1 to tone+2) instead of three.
    static int tubeShade(int tone,double mid){
        double lit=pow(.5+.5*cos(mid-1.15),1.5);
        int level=tone-1+(int)Math.round(lit*3);
        return max(0,min(5,level));
    }

    // Parallel section rings share their vertices. Open curves taper to a single point.
    static void sweep(Path3 path,int steps,double width,int tone,boolean loop){
        int sides=panel?4:width<.074?6:8;
        strokes.add(new Stroke(mesh.size(),steps,sides,loop));
        P[][] section=new P[steps+1][sides];
        for(int i=0;i<=(loop?steps-1:steps);i++){
            double t=(double)i/steps;
            P p=path.at(t),f=path.at(t+.00001).sub(path.at(t-.00001)).unit();
            P u=new P(f.z,0,-f.x).unit();
            P v=new P(f.y*u.z,f.z*u.x-f.x*u.z,-f.y*u.x);
            double w=width*.5*(loop?1:pow(max(0,sin(PI*t)),.52));
            if(!loop && (i==0||i==steps))w=0;
            for(int j=0;j<sides;j++){
                double a=TAU*(j+.5)/sides;
                section[i][j]=p.add(u.times(w*cos(a))).add(v.times(w*sin(a)));
            }
        }
        if(loop)section[steps]=section[0];
        for(int i=0;i<steps;i++)for(int j=0;j<sides;j++){
            int k=(j+1)%sides;
            int shade=panel?tone+1:tubeShade(tone,TAU*(j+1)/sides);
            P a=section[i][j],b=section[i][k],c=section[i+1][k],d=section[i+1][j];
            if(!loop && i==0)tri(shade,a,c,d);
            else if(!loop && i==steps-1)tri(shade,a,b,c);
            else mesh.add(new Quad(shade,a,b,c,d));
        }
    }
    static void ring(double r,double h,double w,int tone){
        sweep(t->polar(TAU*t,r,h),panel?32:max(48,(int)(r*19)),w,tone,true);
    }
    static void arc(double a,double length,double r,double h,double w,int tone){
        sweep(t->polar(a+length*t,r,h),max(9,(int)(abs(length)*r*3.4)),w,tone,false);
    }
    static void petal(double a,double start,double end,double bend,double h,double w,int tone){
        sweep(t->polar(a+bend*sin(PI*t),start+(end-start)*t,h+.08*sin(PI*t)),panel?7:12,w,tone,false);
    }
    // Sparkle star: two long horizontal needles, one shorter vertical needle and two short diagonal
    // needles. Each needle is a closed 8-facet solid, so a star is crisp from above and from the side.
    static final P LIGHT=new P(-.35,.85,.4).unit();
    static double dot(P a,P b){return a.x*b.x+a.y*b.y+a.z*b.z;}
    static P cross(P a,P b){return new P(a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x);}
    static void needle3(P c,P d,P p1,P p2,double len,double w,int tone){
        P[] tips={c.add(d.times(len)),c.sub(d.times(len))};
        P[] ring={c.add(p1.times(w)),c.add(p2.times(w)),c.sub(p1.times(w)),c.sub(p2.times(w))};
        for(P tip:tips)for(int i=0;i<4;i++){
            P a=ring[i],b=ring[(i+1)%4];
            P n=cross(a.sub(tip),b.sub(tip));
            if(dot(n,tip.add(a).add(b).times(1.0/3).sub(c))<0){P t=a;a=b;b=t;n=n.times(-1);}
            double lit=dot(n.unit(),LIGHT);
            tri(max(0,min(5,tone-1+(int)Math.round((lit+1)/2*3))),tip,a,b);
        }
    }
    static void star(P c,double radius,double angle,int tone,boolean large){
        strokes.add(new Stroke(mesh.size(),5,8,false));
        P e0=polar(angle,1,0),e1=polar(angle+PI/2,1,0);
        double w=radius*.085;
        needle3(c,e0,UP,e1,radius,w,tone);
        needle3(c,e1,UP,e0,radius,w,tone);
        needle3(c,UP,e0,e1,radius*.62,w*.95,tone);
        double dl=radius*(large?.46:.34),dw=w*.7;
        P d0=e0.add(e1).unit(),d1=e0.sub(e1).unit();
        needle3(c,d0,UP,d1,dl,dw,tone);
        needle3(c,d1,UP,d0,dl,dw,tone);
    }
    static void cloud(boolean shards,boolean small){
        Random rng=new Random(517);
        // Keep both fragment meshes intact. Only the twelve live clouds get fewer stars.
        int count=small?(shards?6:12):9;
        for(int i=0;i<count;i++){
            double x,y,z;
            do{x=rng.nextDouble(-7,7);y=rng.nextDouble(-7,7);z=rng.nextDouble(-7,7);}
            while(x*x+y*y+z*z>49);
            double r=rng.nextDouble(.34,.64);
            star(new P(x,y,z),small?r*.48:r,i*2.4,i%3==0?3:2,true);
        }
    }
    static void facet(int n){
        double keep=TH;
        TH=.06;
        lite=true;
        double seg=TAU/n,ai=6.95*cos(PI/n);          // inner-border apothem
        List<P> outer=new ArrayList<>(),inner=new ArrayList<>();
        for(int i=0;i<n;i++){outer.add(polar(seg*i,7.44,0));inner.add(polar(seg*i,6.95,-.29));}
        band(rounded(outer,true,.22,.7),true,.105,TH,1,0);
        band(rounded(inner,true,.3,.7),true,.07,TH,3,0);
        for(int i=0;i<n;i++){
            double a=seg*i,m=a+seg/2;
            P v0=inner.get(i),v1=inner.get((i+1)%n),in=polar(m,-1,0);
            for(int k=1;k<=3;k++){                     // three small ticks on every inner edge
                P pt=lerp(v0,v1,k*.25).add(new P(0,-.11,0));
                bar3(pt,pt.add(in.times(k==2?.5:.32)),.05,k==2?5:3);
            }
            star(polar(a,6.79,-.34),.55,a,2,false);
            polygon(a,6.79,-.42,.55,4,.06,4);          // diamond frame around each corner star
            bar(a,4.75,6.05,-.5,.06,3,.08,3);          // spoke from leaf tip to the corner
            dot(a,5.4,-.5,.2,5);
            leaf2(a,1.95,4.45,.62,-.6,.09,1,3,10);
            sparkle(a,3.2,-.6,.55,.18,.1,5);
            dart(m,ai-1.55,-.5,.75,.3,.07,5);          // notched arrow at every edge midpoint
        }
        ringBand(1.43,-.68,.1,3);
        ringBand(1.05,-.68,.05,5);
        for(int i=0;i<12;i++)bar(rad(i*30),1.6,1.85,-.68,.05,5,.08,2);
        star(new P(0,-.75,0),1.12,PI/4,2,true);
        TH=keep;
        lite=false;
    }
    static void bar3(P a,P b,double w,int tone){
        List<P> l=new ArrayList<>();
        for(int i=0;i<=3;i++)l.add(lerp(a,b,i/3.0));
        band(l,false,w,TH,tone,dist(a,b)*.3);
    }

    // ===================== HUD relief (matches the flat 512px reference art) =====================
    // Every line is a flat, chamfered ribbon: it reads as a crisp 2D line from above and keeps a
    // visible thickness from the side, so it never vanishes edge-on and never looks like a pipe.
    static final double K=7.7/250;   // reference art pixels (radius 250 px) -> model units
    static double TH=.075;     // ribbon thickness
    static boolean needle;           // taper ribbon ends to a needle instead of a rounded cap
    static boolean lite;             // 4-sided ribbon profile (panels): half the quads of the chamfered one
    static double px(double v){return v*K;}
    static double rad(double deg){return toRadians(deg);}
    static double len(P p){return sqrt(p.x*p.x+p.y*p.y+p.z*p.z);}
    static double dist(P a,P b){return len(a.sub(b));}
    static P lerp(P a,P b,double t){return a.times(1-t).add(b.times(t));}
    static void addPt(List<P> l,P p){
        if(!l.isEmpty()&&dist(l.get(l.size()-1),p)<1e-9)return;
        l.add(p);
    }
    static void lineTo(List<P> out,P q,double sp){
        P p=out.get(out.size()-1);
        int n=max(1,(int)ceil(dist(p,q)/sp));
        for(int k=1;k<=n;k++)addPt(out,lerp(p,q,(double)k/n));
    }
    static void bez(List<P> out,P c,P b){
        P a=out.get(out.size()-1);
        int steps=lite?3:5;
        for(int k=1;k<=steps;k++){
            double t=(double)k/steps;
            addPt(out,a.times((1-t)*(1-t)).add(c.times(2*t*(1-t))).add(b.times(t*t)));
        }
    }
    static List<P> arcPts(double a0,double a1,double r,double h){
        int n=max(2,max((int)ceil(abs(a1-a0)*r/.32),(int)ceil(abs(a1-a0)/(TAU/(lite?36:64)))));
        List<P> l=new ArrayList<>();
        for(int i=0;i<=n;i++)addPt(l,polar(a0+(a1-a0)*i/n,r,h));
        return l;
    }
    // Polyline with rounded corners (open: end points stay sharp).
    static List<P> rounded(List<P> c,boolean loop,double rc,double sp){
        int n=c.size();
        // Do not subdivide straight runs as densely as the rounded corners.
        if(lite)sp=max(sp,rc>.18?1.45:.65);
        P[] A=new P[n],B=new P[n];
        for(int i=0;i<n;i++){
            P p=c.get(i);
            if(loop||(i>0&&i<n-1)){
                P a=c.get((i+n-1)%n),b=c.get((i+1)%n);
                double d=min(rc,.5*min(dist(p,a),dist(p,b)));
                A[i]=p.add(a.sub(p).unit().times(d));
                B[i]=p.add(b.sub(p).unit().times(d));
            }else{A[i]=p;B[i]=p;}
        }
        List<P> out=new ArrayList<>();
        out.add(A[0]);
        for(int i=0;i<n;i++){
            if(i>0)lineTo(out,A[i],sp);
            if(loop||(i>0&&i<n-1))bez(out,c.get(i),B[i]);
        }
        if(loop)lineTo(out,A[0],sp);
        return out;
    }
    // Flat ribbon with chamfered edges. tone = colour of the top face; bevel and sides step darker.
    static void band(List<P> pts,boolean loop,double w,double thick,int tone,double cap){
        int n=pts.size();
        if(loop&&n>2&&dist(pts.get(0),pts.get(n-1))<1e-9){pts=pts.subList(0,n-1);n--;}
        double[] at=new double[n];
        double total=0;
        for(int i=1;i<n;i++){total+=dist(pts.get(i-1),pts.get(i));at[i]=total;}
        int S=lite?4:8;
        strokes.add(new Stroke(mesh.size(),loop?n:n-1,S,loop));
        P[][] sec=new P[n][S];
        for(int i=0;i<n;i++){
            P prev=pts.get(loop?(i+n-1)%n:max(i-1,0)),next=pts.get(loop?(i+1)%n:min(i+1,n-1));
            P f=next.sub(prev).unit();
            P u=new P(f.z,0,-f.x).unit();
            P v=new P(f.y*u.z,f.z*u.x-f.x*u.z,-f.y*u.x);
            double s=1;
            if(!loop){
                double d=min(at[i],total-at[i]);
                s=cap<=0||d>=cap?1:needle?d/cap:sqrt(max(0,1-pow(1-d/cap,2)));
                if(i==0||i==n-1)s=0;
            }
            double hw=w*.5*s,ht=thick*.5*s,c=min(thick*.4,w*.3)*s;
            double[][] k=lite?new double[][]{{hw,-ht},{hw,ht},{-hw,ht},{-hw,-ht}}
                :new double[][]{{hw,-ht+c},{hw,ht-c},{hw-c,ht},{-hw+c,ht},{-hw,ht-c},{-hw,-ht+c},{-hw+c,-ht},{hw-c,-ht}};
            for(int j=0;j<S;j++)sec[i][j]=pts.get(i).add(u.times(k[j][0])).add(v.times(k[j][1]));
        }
        int[] shade=lite?new int[]{tone-2,tone,tone-2,tone}:new int[]{tone-2,tone-1,tone,tone-1,tone-2,tone-1,tone,tone-1};
        int last=loop?n:n-1;
        for(int i=0;i<last;i++){
            P[] s0=sec[i],s1=sec[(i+1)%n];
            for(int j=0;j<S;j++){
                int k=(j+1)%S,t=max(0,min(5,shade[j]));
                P a=s0[j],b=s0[k],c=s1[k],d=s1[j];
                if(!loop&&i==0)tri(t,a,c,d);
                else if(!loop&&i==n-2)tri(t,a,b,c);
                else mesh.add(new Quad(t,a,b,c,d));
            }
        }
    }
    static void arcBand(double a0,double a1,double r,double h,double w,int tone){
        band(arcPts(a0,a1,r,h),false,w,TH,tone,w*.6);
    }
    static void ringBand(double r,double h,double w,int tone){
        band(arcPts(0,TAU,r,h),true,w,TH,tone,0);
    }
    static void radialBand(double a,double r0,double r1,double h,double w,int tone,double cap){
        List<P> l=new ArrayList<>();
        for(int i=0;i<=8;i++)addPt(l,polar(a,r0+(r1-r0)*i/8,h));
        band(l,false,w,TH,tone,cap);
    }
    static void dot(double a,double r,double h,double d,int tone){
        band(arcPts(a-d/(2*r),a+d/(2*r),r,h),false,d,TH,tone,d*.5);
    }
    static void chevron(double a,double r,double h,double length,double half,double w,int tone){
        P er=new P(cos(a),0,sin(a)),et=new P(-sin(a),0,cos(a));
        P tip=er.times(r).add(new P(0,h,0));
        P back=tip.sub(er.times(length));
        List<P> c=List.of(back.add(et.times(half)),tip,back.sub(et.times(half)));
        band(rounded(c,false,w*1.4,.2),false,w,TH,tone,w*.6);
    }
    static void polygon(double a,double r,double h,double pr,int n,double w,int tone){
        List<P> c=new ArrayList<>();
        for(int i=0;i<n;i++)c.add(polar(a+TAU*i/n+PI,pr,0).add(polar(a,r,h)));
        band(rounded(c,true,w*1.5,.15),true,w,TH,tone,0);
    }
    static List<P> leaf(double a,double rs,double re,double hw,double h){
        P er=new P(cos(a),0,sin(a)),et=new P(-sin(a),0,cos(a));
        List<P> l=new ArrayList<>();
        int n=30;
        for(int i=0;i<=n;i++){
            double t=(double)i/n;
            l.add(er.times(rs+(re-rs)*t).add(et.times(hw*sin(PI*t))).add(new P(0,h,0)));
        }
        for(int i=n-1;i>=1;i--){
            double t=(double)i/n;
            l.add(er.times(rs+(re-rs)*t).sub(et.times(hw*sin(PI*t))).add(new P(0,h,0)));
        }
        return l;
    }
    // Solid annular-sector plate (closed, bevel-free) used under the outlined blue blocks.
    static void plate(double r1,double r2,double a0,double a1,double y,double th,int top,int side){
        int na=max(10,(int)ceil((a1-a0)*r2/.25)),nr=4;
        P[][] T=new P[na+1][nr+1],B=new P[na+1][nr+1];
        for(int i=0;i<=na;i++)for(int j=0;j<=nr;j++){
            double a=a0+(a1-a0)*i/na,r=r1+(r2-r1)*j/nr;
            T[i][j]=polar(a,r,y+th/2);
            B[i][j]=polar(a,r,y-th/2);
        }
        for(int i=0;i<na;i++)for(int j=0;j<nr;j++){
            mesh.add(new Quad(top,T[i][j],T[i+1][j],T[i+1][j+1],T[i][j+1]));
            mesh.add(new Quad(top,B[i][j],B[i][j+1],B[i+1][j+1],B[i+1][j]));
        }
        for(int i=0;i<na;i++){
            mesh.add(new Quad(side,T[i][nr],T[i+1][nr],B[i+1][nr],B[i][nr]));
            mesh.add(new Quad(side,T[i+1][0],T[i][0],B[i][0],B[i+1][0]));
        }
        for(int j=0;j<nr;j++){
            mesh.add(new Quad(side,T[0][j],T[0][j+1],B[0][j+1],B[0][j]));
            mesh.add(new Quad(side,T[na][j+1],T[na][j],B[na][j],B[na][j+1]));
        }
    }
    // Radial bar with few sections (cheap): ticks, crosshair arms.
    static void bar(double a,double r0,double r1,double h,double w,int tone,double cap,int steps){
        List<P> l=new ArrayList<>();
        for(int i=0;i<=steps;i++)addPt(l,polar(a,r0+(r1-r0)*i/steps,h));
        band(l,false,w,TH,tone,cap);
    }
    // Four-point sparkle: long radial spike crossed by a short tangential one.
    static void sparkle(double a,double r,double h,double rad,double tan,double w,int tone){
        needle=true;
        bar(a,r-rad,r+rad,h,w,tone,rad,2);
        P c=polar(a,r,h),et=new P(-sin(a),0,cos(a));
        List<P> l=new ArrayList<>();
        for(int i=0;i<=2;i++)addPt(l,c.add(et.times(-tan+tan*i)));
        band(l,false,w*.8,TH,tone,tan);
        needle=false;
    }
    // Outlined notched arrowhead pointing at the centre.
    static void dart(double a,double r,double h,double length,double half,double w,int tone){
        P er=new P(cos(a),0,sin(a)),et=new P(-sin(a),0,cos(a)),up=new P(0,h,0);
        List<P> c=List.of(er.times(r).add(up),
                er.times(r+length).add(et.times(half)).add(up),
                er.times(r+length*.58).add(up),
                er.times(r+length).sub(et.times(half)).add(up));
        band(rounded(c,true,w*1.3,.12),true,w,TH,tone,0);
    }
    // Leaf with a differently coloured side each; sharp tips.
    static void leaf2(double a,double rs,double re,double hw,double h,double w,int toneA,int toneB){
        leaf2(a,rs,re,hw,h,w,toneA,toneB,28);
    }
    static void leaf2(double a,double rs,double re,double hw,double h,double w,int toneA,int toneB,int n){
        P er=new P(cos(a),0,sin(a)),et=new P(-sin(a),0,cos(a)),up=new P(0,h,0);
        List<P> A=new ArrayList<>(),B=new ArrayList<>();
        for(int i=0;i<=n;i++){
            double t=(double)i/n,v=hw*sin(PI*pow(t,.8));
            P pos=er.times(rs+(re-rs)*t).add(up);
            A.add(pos.add(et.times(v)));
            B.add(pos.sub(et.times(v)));
        }
        needle=true;
        band(A,false,w,TH,toneA,(re-rs)*.12);
        band(B,false,w,TH,toneB,(re-rs)*.12);
        needle=false;
    }
    // Blue block: thin outline on three sides, heavy bar on the outer arc, corner nodes and a
    // hatched fill band that stays clear of the outline.
    static void block(double ac,double half,double r1,double r2,double h,int line,int heavy,int fill,int dark,int hatch){
        double a0=ac-half,a1=ac+half,lw=px(3),rc=px(4);
        List<P> o=new ArrayList<>();
        for(P q:arcPts(a1-rc/r2,a1,r2,h))addPt(o,q);
        bez(o,polar(a1,r2,h),polar(a1,r2-rc,h));
        lineTo(o,polar(a1,r1+rc,h),.25);
        bez(o,polar(a1,r1,h),polar(a1-rc/r1,r1,h));
        for(P q:arcPts(a1-rc/r1,a0+rc/r1,r1,h))addPt(o,q);
        bez(o,polar(a0,r1,h),polar(a0,r1+rc,h));
        lineTo(o,polar(a0,r2-rc,h),.25);
        bez(o,polar(a0,r2,h),polar(a0+rc/r2,r2,h));
        band(o,false,lw,TH,line,lw*.6);
        arcBand(a0+px(3)/r2,a1-px(3)/r2,r2+px(1),h,px(5.5),heavy);
        for(double a:new double[]{a0,a1}){dot(a,r1,h,px(6),line);dot(a,r2,h,px(6),line);}
        double fa=px(6)/r2;
        plate(px(128),px(156),a0+fa,a1-fa,h-.004,.04,fill,dark);
        for(int i=0;i<4;i++)arcBand(a0+fa*1.4,a1-fa*1.4,px(134+i*7),h+.012,px(1.1),hatch);
        arcBand(ac-rad(23),ac+rad(23),px(117),h,px(2.4),line);
    }
    // Four-arc reticle with hollow centre and crosshair arms (shared by both colours).
    static void reticle(double h,int ring,int light,int arm){
        ringBand(px(51),h,px(4),ring);
        ringBand(px(45),h,px(2),light);
        for(int i=0;i<4;i++)arcBand(rad(i*90+45-31),rad(i*90+45+31),px(33),h,px(3.6),light);
        ringBand(px(9),h,px(2.8),light);
        for(int i=0;i<4;i++)bar(i*PI/2,px(20),px(63),h+.09,px(3.6),arm,px(1.5),6);
    }
    static void hud(String id){
        boolean solar=id.startsWith("solar");
        String part=id.split("_")[1];
        if(!solar){
            switch(part){
                case "rim" -> {
                    double h=0;
                    ringBand(px(249),h,px(2.6),5);
                    ringBand(px(240.5),h,px(1.6),5);
                    for(int c=0;c<360;c+=120){
                        arcBand(rad(c+16),rad(c+104),px(244.5),h,px(4.6),3);
                        dart(rad(c),px(217),h,px(20),px(14),px(2.6),5);
                    }
                }
                case "wave" -> {
                    double h=.10;
                    for(int c=0;c<360;c+=120){
                        arcBand(rad(c-81),rad(c-10),px(204),h,px(3.6),3);
                        arcBand(rad(c-36),rad(c-12),px(194),h,px(2),5);
                        for(int k=0;k<8;k++){
                            double q=rad(c+6+k*3.8);
                            arcBand(q-.017,q+.017,px(204),h,px(4.6),5);
                        }
                    }

                }
                case "dial" -> {
                    for(int c=90;c<360;c+=120)block(rad(c),rad(31),px(79),px(169),.20,3,5,1,0,2);
                }
                default -> reticle(.30,3,5,3);
            }
            return;
        }
        switch(part){
            case "rim" -> {
                double h=0;
                ringBand(px(252.5),h,px(2),3);
                ringBand(px(246.5),h,px(4.2),5);
                ringBand(px(229),h,px(1.8),1);
                for(int i=0;i<144;i++){
                    if(i%12==0)continue;
                    boolean major=i%4==0;
                    bar(rad(i*2.5),px(major?231:235),px(242),h,px(major?2.4:1.9),major?5:3,px(1.6),4);
                }
                for(int i=0;i<12;i++){
                    double a=rad(i*30);
                    sparkle(a,px(238),h,px(22),px(7),px(3),5);
                    dart(a,px(207),h,px(21),px(11),px(2.2),4);
                }
            }
            case "wave" -> {
                double h=.10;
                ringBand(px(214),h,px(4.8),4);
                for(int i=0;i<5;i++)arcBand(rad(i*72+2),rad(i*72+69),px(205),h,px(3.6),3);
                for(int i=0;i<6;i++)arcBand(rad(i*60+3),rad(i*60+55),px(221),h,px(1.8),5);
                ringBand(px(197),h,px(2.8),1);
                for(int i=0;i<24;i++)dot(rad(i*15+7),px(201),h,px(2.6),3);
                for(int i=0;i<9;i++)arcBand(rad(i*40+5),rad(i*40+22),px(186),h,px(3.4),3);
                for(int i=0;i<6;i++)arcBand(rad(i*60+12),rad(i*60+48),px(172),h,px(4),1);
            }
            case "dial" -> {
                double h=.20;
                for(int i=0;i<6;i++){
                    double a=rad(i*60);
                    leaf2(a,px(64),px(178),px(32),h,px(3.4),1,3);
                    sparkle(a,px(120),h,px(12),px(4.6),px(2.2),5);
                    polygon(a,px(188),h,px(13),5,px(3),3);
                    sparkle(a,px(188),h,px(5),px(2.6),px(1.8),5);
                }
            }
            default -> reticle(.30,3,5,3);
        }
    }

    static void shape(String id){
        switch(id){
            case "arc_stars","arc_shards","arc_sparks" -> cloud(id.endsWith("shards"),!id.endsWith("stars"));
            case "arc_hex","arc_pent" -> facet(id.endsWith("hex")?6:5);
            case "arc_cross" -> {
                for(int i=0;i<4;i++){
                    double a=PI/4+i*PI/2;
                    for(int s:new int[]{-1,1}){
                        sweep(t->polar(a+s*.13*t,5.26+1.81*t,.48+.18*sin(t*PI)),16,.31,1,false);
                        sweep(t->polar(a+s*.076*t,5.94+1.06*t,.48),12,.14,3,false);
                    }
                    star(polar(a,6.76,.48),.275,a,2,true);
                }
            }
            case "arc_seal","arc_gate","arc_sphere" -> {
                boolean orbit=id.equals("arc_sphere");
                ring(7.61,0,orbit?.076:.11,1);
                int n=orbit?6:12;
                for(int i=0;i<n;i++){
                    double a=i*TAU/n;
                    arc(a+.065,TAU/n-.13,7.14,.16,.076,2);
                    star(polar(a,7.14,.16),.318,a,2,true);
                    if(id.equals("arc_gate")) {
                        petal(a,4.14,6.64,.18,-.21,.12,1);
                        petal(a,4.14,6.64,-.18,-.21,.12,2);
                    }
                }
            }
            case "stab_halo","stab_mark" -> {
                boolean halo=id.endsWith("halo");
                for(int i=0;i<4;i++){
                    double a=i*PI/2;
                    arc(a+.13,PI/2-.26,halo?6.8:5.54,0,.32,1);
                    if(halo)star(polar(a,6.8,0),.72,a,2,true);
                    else {
                        petal(a,2.12,7.65,0,.26,.39,3);
                        for(int s:new int[]{-1,1})
                            sweep(t->polar(a+s*(.07+.29*t),3.07+1.58*t,.28),12,.24,1,false);
                    }
                }
                if(!halo)ring(1.46,.11,.17,2);
            }
            default -> hud(id);
        }
    }
    static void temporalItems(Path root)throws IOException{
        int[] gold={0x503059,0x904923,0xe79136,0xffda73,0xfff6c4};
        for(String id:List.of("time_shard","time_gear","time_clock")){
            final int n=128,hi=n*2,frames=id.equals("time_clock")?30:32;
            BufferedImage art=new BufferedImage(n,n*frames,BufferedImage.TYPE_INT_ARGB);
            BufferedImage sample=new BufferedImage(hi,hi*frames,BufferedImage.TYPE_INT_ARGB);
            for(int f=0;f<frames;f++)for(int y=0;y<hi;y++)for(int x=0;x<hi;x++){
                double a=f*TAU/frames,u=(x+.5)*32/hi-16,v=(y+.5)*32/hi-16,r=hypot(u,v),th=atan2(v,u),s=cos(a);
                int c=0;
                if(id.endsWith("shard")){
                    double h=.89*u+.41*v,w=.89*v-.41*u;
                    double e=abs(h)/(5+s)+abs(w)/14;
                    if(e<1)c=e>.82?0xc68dff:h>0?0x7640ca:w<0?0xb282ff:0x60ddf8;
                    if(e<.83&&abs(h+w*.08)<.8)c=0xf5fbff;
                    if(e<1&&e>.94)c=0xffd382;
                    if(e<.86&&abs(h-.18*w-1.4)<.16)c=0xafffff;
                    if(pow(abs(u-8),.55)+pow(abs(v+8),.55)<1.4+.25*s)c=0xfff8d9;
                }else if(id.endsWith("gear")){
                    double q=cos(8*th-a);
                    if((r<11.8||r<15&&q>.27)&&r>4.2&&(r>8.7||r<6||cos(4*th-a*.5)>.43))
                        c=gold[r>14||r<5?0:q>.8||u+v<0?3:2];
                    if(c!=0&&(abs(r-10.7)<.24||abs(r-5.6)<.23))c=0xfff6c4;
                    if(abs(r-9.75)<.54&&q>.97)c=0x533469;
                    if(r<3.8)c=r>3.25?0xffde85:r<1.4?0xe5ffff:cos(6*th-a)>.1?0xb298ff:0x664ac4;
                }else{
                    if(r<=15)c=r>14?gold[0]:r>11?gold[u+v<0?4:2]:0x252145;
                    if(abs(r-14.2)<.28||abs(r-11.45)<.22)c=0xfff8d6;
                    if(abs(r-12.25)<.3||abs(r-8.5)<.14)c=0x935434;
                    if(r<11&&r>9.8&&cos(60*th)>.73)c=0xd8a571;
                    if(r<11&&r>8.9&&cos(12*th)>.92)c=0xffe29a;
                    if(abs(r-6.8)<.12)c=0x8d76c7;
                    if(r>12.5&&r<13.85&&cos(12*th)>.97)c=0x75429e;
                    if(r<9&&abs(sin(th-a+PI*.5))*r<.8&&cos(th-a+PI*.5)>0)c=0x98ffff;
                    if(r<6&&abs(th+.66)*r<1)c=0xfbd56f;
                    if(r<1.6)c=0xffffff;
                }
                if(c!=0)sample.setRGB(x,y+hi*f,0xff000000|c);
            }
            var paint=art.createGraphics();
            paint.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            paint.drawImage(sample,0,0,n,n*frames,null);
            paint.dispose();
            Path file=root.resolve("textures/item/"+id+".png");
            ImageIO.write(art,"png",file.toFile());
            Files.writeString(Path.of(file+".mcmeta"),"{\"animation\":{\"frametime\":"+(frames==30?40:3)+"}}");
        }
        var clockFile=root.resolve("textures/item/time_clock.png");
        Files.copy(clockFile,root.resolve("textures/item/time_clock_slow.png"),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(root.resolve("textures/item/time_clock_slow.png.mcmeta"),"{\"animation\":{\"frametime\":40}}");
        Path back=root.resolve("textures/gui/advancements/backgrounds/eclipse.png");
        Files.createDirectories(back.getParent());
        new Atlas().build(back,root.resolve("textures/gui/sprites/atlas"));
    }
    static void palette(Path root,String name,int... rgb)throws IOException{
        for(int i=0;i<6;i++){
            var image=new BufferedImage(16,16,BufferedImage.TYPE_INT_RGB);
            for(int x=0;x<16;x++)for(int y=0;y<16;y++)image.setRGB(x,y,rgb[i]);
            ImageIO.write(image,"png",root.resolve("textures/item/"+name+i+".png").toFile());
        }
    }
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[0],"assets/betterorbitalstrike");
        Files.createDirectories(root.resolve("mesh/item"));
        temporalItems(root);
        new Atlas().symbols(root);
        new Atlas().lettering(root);
        palette(root,"sun",0xac2111,0xef4812,0xff8a1d,0xffc249,0xffeca3,0xfffced);
        palette(root,"ice",0x173bb7,0x2269ed,0x229dff,0x50ddff,0xb2f9ff,0xf7ffff);
        palette(root,"astral",0x4a1b91,0x7a42ef,0xb079ff,0xe1bdff,0x88ffff,0xfbffff);
        for(String id:List.of("arc_stars","arc_shards","arc_sparks","arc_hex","arc_pent","arc_seal","arc_cross","arc_gate","arc_sphere",
                "stab_halo","stab_mark","solar_rim","solar_core","solar_dial","solar_wave","ion_rim","ion_core","ion_dial","ion_wave")){
            mesh.clear();
            strokes.clear();
            panel=id.equals("arc_hex")||id.equals("arc_pent");
            shape(id);
            if(panel || id.equals("arc_sphere") || id.equals("arc_stars") || id.equals("arc_shards") || id.equals("arc_sparks"))
                writeStrokes(root.resolve("mesh/item/"+id+".strokes"));
            String theme=id.startsWith("solar")||id.equals("arc_cross")?"sun":id.startsWith("arc")?"astral":"ice";
            try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(root.resolve("mesh/item/"+id+".bin"))))){
                out.writeInt(mesh.size());
                for(Quad q:mesh){
                    out.writeByte(q.tone);
                    for(P p:List.of(q.a,q.b,q.c,q.d))p.write(out);
                }
            }
            // A six-face palette lets the renderer resolve the correct atlas on every version.
            var textures=new StringJoiner(",");
            var faces=new StringJoiner(",");
            int i=0;
            for(String side:List.of("down","up","north","south","west","east")){
                textures.add("\"c"+i+"\":\"betterorbitalstrike:item/"+theme+i+"\"");
                faces.add("\""+side+"\":{\"texture\":\"#c"+i+"\",\"uv\":[0,0,16,16]}");
                i++;
            }
            Files.writeString(root.resolve("models/item/"+id+".json"),
                    "{\"ambientocclusion\":false,\"gui_light\":\"front\",\"textures\":{\"particle\":\"#c3\","+textures+"},\"elements\":[{\"from\":[7,7,7],\"to\":[9,9,9],\"shade\":false,\"faces\":{"+faces+"}}]}");
        }
    }
}


// Artwork is baked once by Gradle. Positions are GUI units at 4x resolution.
class Atlas {
    static final int[] accents={0x65eaff,0xffad55,0xffdf8c,0xc694ff,0xff809e};
    BufferedImage image;
    Graphics2D g;
    void begin(int w,int h){
        image=new BufferedImage(w*4,h*4,BufferedImage.TYPE_INT_ARGB);
        g=image.createGraphics();
        g.scale(4,4);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
    }
    void save(Path file)throws IOException{
        g.dispose();
        ImageIO.write(image,"png",file.toFile());
    }
    void ink(int rgb,int alpha,double width){
        g.setColor(new Color((alpha<<24)|rgb,true));
        g.setStroke(new BasicStroke((float)width));
    }
    void line(double x,double y,double a,double b){g.draw(new Line2D.Double(x,y,a,b));}
    void ring(double x,double y,double r){g.draw(new Ellipse2D.Double(x-r,y-r,r*2,r*2));}
    void flare(double x,double y,double r){
        Path2D p=new Path2D.Double();
        for(int i=0;i<8;i++){
            double a=i*PI/4,d=r*(i%2==0?1:.23);
            if(i==0)p.moveTo(x+d,y);else p.lineTo(x+d*cos(a),y+d*sin(a));
        }
        g.fill(p);
    }
    void sky(int w,int h,int seed){
        var rng=new Random(seed);
        g.setPaint(new GradientPaint(0,0,new Color(0x070e24),w,h,new Color(0x291646)));
        g.fillRect(0,0,w,h);
        for(int i=0;i<w*h/18;i++){
            double x=rng.nextDouble()*w,y=rng.nextDouble()*h;
            ink(i%3==0?0xffdfb3:0xc9edff,60+rng.nextInt(180),.25);
            if(i%19==0)flare(x,y,1+rng.nextDouble());
            else line(x,y,x+.18,y);
        }
    }
    void symbols(Path root)throws IOException{
        for(String id:List.of("root","first_stab_shot","first_nuke_shot","first_lawnuke_shot","time_stop",
                "panic","fracture","constellation","tnt_x9","tnt_x18","kill_ender_dragon")){
            begin(16,16);
            g.translate(8,8);
            ink(0xb9faff,255,.8);
            switch(id){
                case "root" -> {
                    ink(0x9269ff,255,1);ring(0,0,5.6);
                    g.rotate(-.46);ink(0xffd778,255,.8);
                    g.draw(new Ellipse2D.Double(-8,-2,16,4));flare(4,-4,3);
                }
                case "first_stab_shot" -> {
                    g.draw(new Ellipse2D.Double(-7,2,14,4));
                    g.fillPolygon(new int[]{-2,0,2,0},new int[]{-5,-7,-5,5},4);
                    ink(0x599bff,255,.8);line(-4,-4,-3,0);line(4,-4,3,0);
                }
                case "first_nuke_shot" -> {
                    ring(0,0,5);ring(0,0,2.1);
                    for(int i=0;i<4;i++){line(0,-7,0,-4);g.rotate(PI/2);}
                }
                case "first_lawnuke_shot" -> {
                    ink(0xffab49,255,.8);
                    for(int i=0;i<12;i++){line(0,-7,0,-5);g.rotate(PI/6);}
                    ring(0,0,4);ink(0xfff5ae,255,1);flare(0,0,4);
                }
                case "time_stop" -> {
                    ink(0xffcc6a,255,1);line(-5,-6,5,-6);line(-5,6,5,6);
                    line(-4,-5,4,5);line(4,-5,-4,5);
                    ink(0xfff5c0,255,.7);line(-2,-3,2,-3);line(-2,4,2,4);
                    line(0,0,0,3);
                }
                case "panic","fracture" -> {
                    boolean panic=id.equals("panic");
                    ink(panic?0xff7188:0xbe8fff,255,1);
                    if(panic){
                        g.drawPolygon(new int[]{0,7,-7},new int[]{-7,5,5},3);
                        line(0,-2,0,1);flare(0,3,1);
                    }else{
                        g.drawArc(-7,-6,12,12,105,145);g.drawArc(-5,-6,12,12,-76,140);
                        line(2,-7,-2,0);line(-2,0,2,0);line(2,0,-2,7);
                    }
                }
                case "constellation" -> {
                    ink(0xcba0ff,255,.8);ring(0,0,6);
                    for(int i=0;i<5;i++){line(0,-6,3.53,4.85);flare(0,-6,2);g.rotate(TAU/5);}
                    ink(0xffffff,255,1);flare(0,0,2);
                }
                case "kill_ender_dragon" -> {
                    ink(0xff739c,255,.75);
                    for(int i=0;i<2;i++){
                        g.fillPolygon(new int[]{0,7,6,4,2,0},new int[]{0,-6,1,0,3,5},6);
                        g.scale(-1,1);
                    }
                    ink(0x301339,255,1);line(-3,0,0,2);line(3,0,0,2);
                }
                default -> {
                    ink(0xff8b4e,255,.8);
                    for(int i=0;i<(id.endsWith("9")?3:6);i++){
                        double a=i*TAU/(id.endsWith("9")?3:6);
                        g.fill(new Ellipse2D.Double(4*cos(a)-2,4*sin(a)-2,4,4));
                    }
                    ink(0xfff2ac,255,1);flare(0,0,3);
                }
            }
            String name="medal_"+id;
            save(root.resolve("textures/item/"+name+".png"));
            String ref="betterorbitalstrike:item/"+name;
            Files.writeString(root.resolve("models/item/"+name+".json"),
                    "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\""+ref+"\"}}");
            Files.writeString(root.resolve("items/"+name+".json"),
                    "{\"model\":{\"type\":\"minecraft:model\",\"model\":\""+ref+"\"}}");
        }
    }
    void lettering(Path root)throws IOException{
        Path dir=root.resolve("textures/gui/sprites/atlas");
        for(String title:Files.readAllLines(root.resolve("atlas-titles.txt"))){
            begin(120,13);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,10));
            double w=g.getFontMetrics().getStringBounds(title,g).getWidth();
            g.scale(min(1,117/w),1);
            ink(0xf9f7ff,255,1);g.drawString(title,0,10);
            save(dir.resolve("title_"+Integer.toHexString(title.hashCode())+".png"));
        }
    }
    void map(){
        begin(234,113);
        sky(234,113,18);
        var rand=new Random(37);
        for(int i=0;i<3600;i++){
            double x=rand.nextDouble()*234,y=94-.38*x+8*sin(x*.066)+rand.nextGaussian()*9;
            ink(i%2==0?0x8245ef:0x197bc9,9,.3);
            g.fill(new Ellipse2D.Double(x,y,rand.nextDouble()*6,rand.nextDouble()*3));
        }
        // Asymmetric brass astrolabe around a backlit moon.
        g.translate(196,19);
        for(int i=0;i<3;i++){
            ink(0xffda94,126-i*26,.45);
            ring(0,0,26+5*i);
        }
        for(int i=0;i<96;i++){
            g.rotate(PI/48);
            ink(0xffefae,i%4==0?198:124,.42);
            line(27,0,i%4==0?31:28,0);
        }
        for(int i=24;i>=14;i--){
            ink(0xff9b53,16+(24-i)*5,1.4);
            ring(0,0,i);
        }
        g.setPaint(new GradientPaint(-8,-10,new Color(0x0b0e25),9,14,new Color(0x69345d)));
        g.fillOval(-14,-14,28,28);
        ink(0xffefa9,255,.85);ring(0,0,14);flare(-10,10,4);
        g.rotate(-.4);
        ink(0xffd08b,200,.45);
        g.draw(new Ellipse2D.Double(-44,-5,88,10));
        g.rotate(.4);g.translate(-196,-19);
        for(int i=0;i<3;i++){
            ink(i==0?0x423573:i==1?0x252351:0x0b1029,255,.4);
            var ridge=new Path2D.Double();
            ridge.moveTo(-1,114);
            for(double x=-1;x<=235;x+=.25){
                double h=4+(1+sin(x*.09+i*1.4))*3+(2-i)*3+sin(x*.23+i)+.6*sin(x*.54);
                ridge.lineTo(x,113-h);
            }
            ridge.lineTo(235,114);ridge.closePath();g.fill(ridge);
        }
        ink(0x99eaff,170,.35);
        int[] x={4,11,26,30,46,61,68},y={40,18,21,11,17,6,12};
        for(int i=0;i<x.length;i++){
            if(i>0)line(x[i-1],y[i-1],x[i],y[i]);
            flare(x[i],y[i],i==3?3:1.6);
        }
    }
    void medal(int k,boolean done){
        int gold=done?accents[k]:0x737b98;
        Shape shape=switch(k){
            case 0 -> new RoundRectangle2D.Double(1,1,24,24,9,9);
            case 1 -> new Polygon(new int[]{5,21,25,25,21,5,1,1},new int[]{1,1,5,21,25,25,21,5},8);
            case 2 -> new Ellipse2D.Double(1,1,24,24);
            case 3 -> new Polygon(new int[]{13,24,24,13,2,2},new int[]{0,6,20,26,20,6},6);
            default -> new Polygon(new int[]{1,7,13,19,25,23,13,3},new int[]{2,4,1,4,2,19,25,19},8);
        };
        ink(0x070b23,255,2);g.fill(shape);g.draw(shape);
        ink(gold,255,1);g.draw(shape);
        ink(gold,85,.48);ring(13,13,9.7);
        if(done){
            ink(0xfff7d3,255,.6);
            flare(13,2,2);flare(13,24,1.6);
        }
    }
    void build(Path back,Path dir)throws IOException{
        Files.createDirectories(dir);
        map();save(back);
        begin(256,256);
        Shape frame=new RoundRectangle2D.Double(.5,.5,251,139,13,13);
        g.setPaint(new GradientPaint(0,0,new Color(0x16132f),252,140,new Color(0x111933)));
        g.fill(frame);
        ink(0xc9acff,240,.8);g.draw(frame);
        ink(0xffda84,210,.48);
        g.draw(new RoundRectangle2D.Double(2.5,2.5,247,135,10,10));
        g.draw(new Rectangle2D.Double(8.35,17.35,235.3,114.3));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,9));
        ink(0xffedbe,255,1);
        g.drawString("Better Orbital Strike Cannon",21,13);
        flare(13,10,4);
        for(int i=0;i<3;i++)flare(237-i*8,10,i==1?3:1.7);
        ink(0xaf98e7,205,.45);
        line(170,10,215,10);line(85,135,167,135);
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(9,18,234,113);
        save(dir.resolve("../../atlas_frame.png"));
        for(int k=0;k<5;k++){
            for(int flag=0;flag<2;flag++){
                begin(26,26);medal(k,flag==1);
                save(dir.resolve("badge"+k+"_"+flag+".png"));
            }
            begin(160,32);
            var panel=new RoundRectangle2D.Double(.7,.7,158.6,30.6,28,28);
            g.clip(panel);sky(160,32,k+17);
            int accent=accents[k];
            g.setPaint(new GradientPaint(28,0,new Color(0x100f29),148,0,new Color(accent|0x30000000,true)));
            g.fillRect(25,0,135,32);
            ink(0x0a0c24,145,1);g.fill(panel);
            ink(accent,240,.65);
            g.setClip(null);g.draw(panel);g.clip(panel);
            ink(accent,110,.45);
            for(int n=0;n<4;n++)ring(157,3,8+n*3);
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,7));
            ink(accent,255,1);
            g.drawString(new String[]{"STRIKE","FUSION","TIME","ECLIPSE","DRAGON"}[k],34,11);
            g.translate(3,3);medal(k,true);
            save(dir.resolve("toast"+k+".png"));
        }
    }
}
