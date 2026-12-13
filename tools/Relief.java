import java.io.*;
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
    static final P UP=new P(0,1,0);
    static P polar(double a,double r,double h){return new P(r*cos(a),h,r*sin(a));}
    static void tri(int tone,P a,P b,P c){mesh.add(new Quad(tone,a,b,c,c));}

    // Parallel section rings share their vertices. Open curves taper to a single point.
    static void sweep(Path3 path,int steps,double width,int tone,boolean loop){
        int sides=panel?4:width<.074?6:8;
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
            int shade=tone+new int[]{0,1,2,1,0,1,2,1}[((j+1)*8/sides+7)%8];
            P a=section[i][j],b=section[i][k],c=section[i+1][k],d=section[i+1][j];
            if(!loop && i==0)tri(shade,a,c,d);
            else if(!loop && i==steps-1)tri(shade,a,b,c);
            else mesh.add(new Quad(shade,a,b,c,d));
        }
    }
    static void ring(double r,double h,double w,int tone){
        sweep(t->polar(TAU*t,r,h),panel?32:max(48,(int)(r*24)),w,tone,true);
    }
    static void arc(double a,double length,double r,double h,double w,int tone){
        sweep(t->polar(a+length*t,r,h),max(10,(int)(abs(length)*r*4)),w,tone,false);
    }
    static void petal(double a,double start,double end,double bend,double h,double w,int tone){
        sweep(t->polar(a+bend*sin(PI*t),start+(end-start)*t,h+.08*sin(PI*t)),panel?7:12,w,tone,false);
    }
    static void star(P center,double radius,double angle,int tone,boolean large){
        // Long cardinal rays, shorter diagonal rays and two raised poles form a single solid.
        int n=large?16:8;
        P[] border=new P[n];
        for(int i=0;i<n;i++){
            double length=(i&1)==1?(large?.23:.245):large && i%4==2?.53:1;
            border[i]=center.add(polar(angle+TAU*i/n,radius*length,0));
        }
        // Pinch the shoulders in toward both poles so a side view also has a star silhouette.
        for(int side:new int[]{1,-1}){
            P tip=center.add(UP.times(radius*side));
            P[] waist=new P[n];
            for(int i=0;i<n;i++){
                double a=angle+TAU*i/n;
                waist[i]=center.add(polar(a,radius*((i&1)==0?.19:.126),radius*side*.17));
            }
            for(int i=0;i<n;i++){
                int j=(i+1)%n;
                int light=i%2==0?2:0;
                int k=side>0?i:j,l=side>0?j:i;
                int shade=light==0?max(1,tone-1):min(5,tone+2+(i%4==0?1:0));
                mesh.add(new Quad(shade,border[k],waist[k],waist[l],border[l]));
                tri(light==0?min(5,tone+2):tone,tip,waist[l],waist[k]);
            }
        }
    }
    static void cloud(boolean shards,boolean small){
        Random rng=new Random(517);
        for(int i=0;i<(shards?6:12);i++){
            double x,y,z;
            do{x=rng.nextDouble(-7,7);y=rng.nextDouble(-7,7);z=rng.nextDouble(-7,7);}
            while(x*x+y*y+z*z>49);
            double r=rng.nextDouble(.34,.64);
            star(new P(x,y,z),small?r*.48:r,i*2.4,i%3==0?3:2,true);
        }
    }
    static void facet(int n){
        // Recess borders into their own face to avoid coincident seams between neighbours.
        for(int i=0;i<n;i++){
            double a=TAU*i/n;
            P p=polar(a,7.44,0),q=polar(a+TAU/n,7.44,0);
            sweep(t->p.times(1-t).add(q.times(t)),4,.105,1,false);
            P u=polar(a+.05,7,-.29),v=polar(a+TAU/n-.05,7,-.29);
            sweep(t->u.times(1-t).add(v.times(t)),4,.058,2,false);
            star(polar(a,6.79,-.34),.37,a,2,false);
            petal(a,1.71,3.92,.145,-.6,.095,1);
            petal(a,1.71,3.92,-.145,-.6,.095,2);
        }
        ring(1.43,-.68,.082,2);
        star(new P(0,-.75,0),1.12,PI/4,2,true);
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
            default -> {
                boolean solar=id.startsWith("solar");
                int n=solar?12:6;
                switch(id.split("_")[1]){
                    case "rim" -> {
                        ring(7.68,0,.114,1);
                        ring(7.48,.02,.041,2);
                        for(int i=0;i<n;i++){
                            double a=i*TAU/n;
                            arc(a+.056,TAU/n-.112,7.15,.14,.079,3);
                            star(polar(a,7.15,.14),.248,a,2,false);
                            for(int j=-2;j<=2;j++)
                                petal(a+PI/n+j*.032,7.29,7.4,0,.18,j==0?.076:.042,2);
                        }
                    }
                    case "wave" -> {
                        for(int i=0;i<n;i++){
                            double a=i*TAU/n;
                            if(solar){
                                for(int s:new int[]{1,-1})
                                    sweep(t->polar(a+s*.16*t,5.57+1.34*t,.1+.13*sin(t*PI)),15,.128,s==1?1:2,false);
                                star(polar(a,6.45,.14),.318,a,2,true);
                            } else {
                                sweep(t->polar(a+.95*t,5.71+1.09*t,.23*sin(TAU*t)),30,.162,2,false);
                                arc(a+.24,.49,5.71,.08,.062,1);
                            }
                        }
                    }
                    case "dial" -> {
                        ring(5.21,-.16,.094,1);
                        for(int i=0;i<n;i++){
                            double a=i*TAU/n;
                            arc(a+.043,TAU/n-.086,4.91,.1,.067,2);
                            for(int s:new int[]{1,-1})
                                petal(a,3.23,4.77,s*(solar?.124:.213),.21,.086,s==1?2:1);
                            star(polar(a,4.04,.24),solar?.207:.32,a,2,false);
                        }
                    }
                    case "core" -> {
                        ring(.68,.18,.112,2);
                        star(polar(0,0,.18),.445,0,2,true);
                        for(int i=0;i<4;i++){
                            double a=i*PI/2;
                            arc(a+.086,PI/2-.172,2.55,0,.127,1);
                            arc(a+.163,PI/2-.326,2.12,.24,.121,3);
                            petal(a,1.03,3.06,0,.15,.197,2);
                        }
                    }
                }
            }
        }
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
        palette(root,"sun",0xac2111,0xef4812,0xff8a1d,0xffc249,0xffeca3,0xfffced);
        palette(root,"ice",0x173bb7,0x2269ed,0x229dff,0x50ddff,0xb2f9ff,0xf7ffff);
        palette(root,"astral",0x4a1b91,0x7a42ef,0xb079ff,0xe1bdff,0x88ffff,0xfbffff);
        for(String id:List.of("arc_stars","arc_shards","arc_sparks","arc_hex","arc_pent","arc_seal","arc_cross","arc_gate","arc_sphere",
                "stab_halo","stab_mark","solar_rim","solar_core","solar_dial","solar_wave","ion_rim","ion_core","ion_dial","ion_wave")){
            mesh.clear();
            panel=id.equals("arc_hex")||id.equals("arc_pent");
            shape(id);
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
