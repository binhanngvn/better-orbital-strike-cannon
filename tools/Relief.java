import java.nio.file.*;
import java.util.*;
import static java.lang.Math.*;

/** Bake closed prisms instead of alpha-masked sheets and per-pixel contour walls. */
class Relief {
    static final List<String> mesh=new ArrayList<>();
    static final double TAU=2*PI;
    static String number(double x){ return Double.toString(round(x*10000)/10000.); }
    static String xyz(double x,double y,double z){ return "["+number(x)+","+number(y)+","+number(z)+"]"; }
    static void box(double x,double y,double z,double dx,double dy,double dz,double angle,String color){
        StringJoiner faces=new StringJoiner(",");
        for(String side:List.of("north","south","east","west","up","down")){
            boolean cap=side.equals("up")||side.equals("down");
            faces.add("\""+side+"\":{\"texture\":\"#"+color+"\",\"uv\":[0,0,16,16]"
                    +(cap?",\"rotation\":0":"")+"}");
        }
        mesh.add("{\"from\":"+xyz(x-dx,y-dy,z-dz)+",\"to\":"+xyz(x+dx,y+dy,z+dz)
                +",\"rotation\":{\"origin\":"+xyz(x,y,z)+",\"axis\":\"y\",\"angle\":"+number(-toDegrees(IEEEremainder(angle,TAU)))
                +"},\"shade\":false,\"faces\":{"+faces+"}}");
    }
    static void beam(double a,double r,double b,double s,double h,double w,String color){
        double x=r*cos(a),z=r*sin(a),u=s*cos(b),v=s*sin(b);
        box(8+(x+u)/2,8+h,8+(z+v)/2,hypot(u-x,v-z)/2+w*.085,w*.53,w/2,atan2(v-z,u-x),color);
    }
    static void arc(double start,double sweep,int count,double r,double h,double w,String color){
        for(int i=0;i<count;i++)
            beam(start+sweep*i/count,r,start+sweep*(i+1)/count,r,h,w,color);
    }
    static void star(double x,double y,double z,double r,double a,String color){
        box(x,y,z,r,.21*r,.19*r,a,color);
        box(x,y,z,r*.87,.20*r,.17*r,a+PI/2,color);
        box(x,y,z,.15*r,r*1.2,.15*r,a+PI/4,"light");
    }
    static void cloud(boolean shards,boolean small){
        Random rng=new Random(517);
        for(int i=0;i<(shards?6:12);i++){
            double x,y,z;
            do {
                x=rng.nextDouble(-7,7); y=rng.nextDouble(-7,7); z=rng.nextDouble(-7,7);
            } while(x*x+y*y+z*z>49);
            double r=rng.nextDouble(.27,.56);
            star(8+x,8+y,8+z,small?r*.48:r,i*2.4,i%3==0?"light":"edge");
        }
    }
    static void facet(int n){
        // Lift the inner filigree off the cage. Only hexagons need the shared border.
        if(n==6) arc(0,TAU,n,7.594,0,.086,"edge");
        arc(0,TAU,n,7.13,-.40,.054,"light");
        for(int i=0;i<n;i++){
            double a=i*TAU/n;
            beam(a,6.05,a,7.3,-.35,.12,"edge");
            beam(a,1.32,a+PI/n,2.42,-.75,.115,"light");
            beam(a,1.32,a-PI/n,2.42,-.75,.115,"edge");
        }
        star(8,6.75,8,.91,PI/4,"light");
    }
    static void shape(String id){
        switch(id){
            case "arc_stars","arc_shards","arc_sparks" -> cloud(id.endsWith("shards"),!id.endsWith("stars"));
            case "arc_hex","arc_pent" -> facet(id.endsWith("hex")?6:5);
            case "arc_cross" -> {
                for(int i=0;i<4;i++){
                    double a=PI/4+i*PI/2;
                    for(int j:new int[]{-1,1}){
                        beam(a,5.42,a+j*.128,7.18,.12,.27,"edge");
                        beam(a,5.98,a+j*.082,7.06,.38,.115,"light");
                    }
                    star(8+6.75*cos(a),8.17,8+6.75*sin(a),.32,a,"light");
                }
            }
            case "arc_seal","arc_gate","arc_sphere" -> {
                boolean orbit=id.equals("arc_sphere");
                arc(0,TAU,orbit?48:72,7.59,0,orbit?.062:.104,"edge");
                int n=orbit?4:12;
                for(int i=0;i<n;i++){
                    double a=i*TAU/n;
                    arc(a+.05,TAU/n-.1,orbit?5:4,7.19,.23,.063,"light");
                    star(8+7.23*cos(a),8.18,8+7.23*sin(a),.26,a,"edge");
                    if(id.equals("arc_gate"))beam(a,4.35,a+.19,6.93,-.27,.13,"edge");
                }
            }
            case "stab_halo","stab_mark" -> {
                boolean halo=id.endsWith("halo");
                arc(0,TAU,32,halo?6.8:5.54,0,.27,"edge");
                for(int i=0;i<4;i++){
                    double a=i*PI/2;
                    if(halo)star(8+6.8*cos(a),8,8+6.8*sin(a),.6,a,"light");
                    else {
                        beam(a,2.1,a,7.65,.28,.39,"light");
                        beam(a,3.1,a+.38,4.53,.64,.23,"edge");
                        beam(a,3.1,a-.38,4.53,.64,.23,"edge");
                    }
                }
            }
            default -> {
                boolean solar=id.startsWith("solar");
                int n=solar?12:6;
                switch(id.split("_")[1]){
                    case "rim" -> {
                        arc(0,TAU,solar?72:60,7.61,0,.107,"edge");
                        for(int i=0;i<n;i++){
                            double a=i*TAU/n;
                            arc(a+.052,(solar?TAU/n:.55)-.104,(solar?60:24)/n,7.25,.2,.062,"light");
                            beam(a,6.98,a,7.81,.13,.137,"edge");
                        }
                    }
                    case "wave" -> {
                        for(int i=0;i<n;i++){
                            double a=i*TAU/n;
                            if(solar){
                                beam(a,5.83,a+.16,6.94,.08,.11,"edge");
                                beam(a,5.83,a-.16,6.94,.08,.11,"light");
                                star(8+6.61*cos(a),8.23,8+6.61*sin(a),.205,a,"light");
                            } else {
                                arc(a,.83,9,6.41,.09,.135,"light");
                                beam(a+.83,6.41,a+.97,5.8,.09,.15,"edge");
                            }
                        }
                    }
                    case "dial" -> {
                        arc(0,TAU,solar?48:40,5.26,-.16,.085,"edge");
                        for(int i=0;i<n;i++){
                            double a=i*TAU/n;
                            if(solar) arc(a+.054,TAU/n-.108,36/n,4.92,.15,.062,"light");
                            for(int j:new int[]{1,-1}){
                                beam(a,3.19,a+j*.13,4.15,.22,.078,"edge");
                                beam(a,4.83,a+j*.13,4.15,.22,.078,"light");
                            }
                        }
                    }
                    case "core" -> {
                        arc(0,TAU,32,2.51,0,.097,"edge");
                        arc(0,TAU,12,.65,.21,.115,"light");
                        for(int i=0;i<4;i++){
                            double a=i*PI/2;
                            arc(a+.16,PI/2-.32,6,1.99,.24,.114,"light");
                            beam(a,1.13,a,3.19,.12,.18,"edge");
                        }
                    }
                }
            }
        }
    }
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[0],"assets/betterorbitalstrike/models/item");
        for(String id:List.of("arc_stars","arc_shards","arc_sparks","arc_hex","arc_pent","arc_seal","arc_cross","arc_gate","arc_sphere",
                "stab_halo","stab_mark","solar_rim","solar_core","solar_dial","solar_wave","ion_rim","ion_core","ion_dial","ion_wave")){
            mesh.clear();
            shape(id);
            String theme=id.startsWith("solar")||id.equals("arc_cross")?"gold":id.startsWith("arc")?"violet":"blue";
            String path="betterorbitalstrike:item/edge_";
            Files.writeString(root.resolve(id+".json"),
                    "{\"ambientocclusion\":false,\"gui_light\":\"front\",\"textures\":{\"light\":\""+path+"light\",\"particle\":\"#edge\",\"edge\":\""+path+theme+"\"},\"elements\":["+String.join(",\n",mesh)+"]}");
        }
    }
}
