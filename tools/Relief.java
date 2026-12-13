import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import static java.lang.Math.*;

/** Bake the illuminated outlines once, never scan textures on a render thread. */
class Relief {
    record Point(int x,int z) {}
    static final List<String> mesh = new ArrayList<>();
    static String number(double v) { return Double.toString(round(v*10000)/10000.); }
    static String xyz(double x,double y,double z) { return "["+number(x)+","+number(y)+","+number(z)+"]"; }
    static String face(String texture) { return "{\"texture\":\"#"+texture+"\",\"uv\":[0,0,16,16]}"; }
    static void cap(String texture,double r,double y,double depth) {
        mesh.add("{\"from\":"+xyz(8-r,y-depth,8-r)+",\"to\":"+xyz(8+r,y+depth,8+r)
                +",\"shade\":false,\"faces\":{\"up\":"+face(texture)+",\"down\":"+face(texture)+"}}");
    }
    static void wall(Point a,Point b,double unit,double y,double depth) {
        double x=(a.x+b.x)*unit/2, z=(a.z+b.z)*unit/2;
        double len=hypot(b.x-a.x,b.z-a.z)*unit*.501;
        double angle=toDegrees(atan2(a.z-b.z,b.x-a.x));
        mesh.add("{\"from\":"+xyz(x-len,y-depth,z)+",\"to\":"+xyz(x+len,y+depth,z)
                +",\"rotation\":{\"origin\":"+xyz(x,y,z)+",\"axis\":\"y\",\"angle\":"+number(angle)
                +"},\"shade\":false,\"faces\":{\"north\":"+face("edge")+",\"south\":"+face("edge")+"}}");
    }
    // Douglas-Peucker simplification keeps the curves smooth without a quad per texel.
    static void simplify(List<Point> loop,int first,int last,double tolerance,double unit,double depth) {
        Point a=loop.get(first), b=loop.get(last);
        double worst=tolerance*tolerance;
        int split=-1;
        for (int i=first+1;i<last;i++) {
            Point p=loop.get(i);
            double d=java.awt.geom.Line2D.ptSegDistSq(a.x,a.z,b.x,b.z,p.x,p.z);
            if (d>worst) { worst=d; split=i; }
        }
        if (split<0) {
            if (!a.equals(b)) wall(a,b,unit,8,depth);
        } else {
            simplify(loop,first,split,tolerance,unit,depth);
            simplify(loop,split,last,tolerance,unit,depth);
        }
    }
    static void outline(BufferedImage im,boolean panel,double depth) {
        int n=im.getWidth();
        boolean[][] ink=new boolean[n+2][n+2];
        for(int z=0;z<n;z++) for(int x=0;x<n;x++) ink[z+1][x+1]=(im.getRGB(x,z)>>>24)>143;
        Map<Point,Deque<Point>> edges=new LinkedHashMap<>();
        for(int z=0;z<n;z++) for(int x=0;x<n;x++) if(ink[z+1][x+1]) {
            if(!ink[z][x+1]) link(edges,x,z,x+1,z);
            if(!ink[z+1][x+2]) link(edges,x+1,z,x+1,z+1);
            if(!ink[z+2][x+1]) link(edges,x+1,z+1,x,z+1);
            if(!ink[z+1][x]) link(edges,x,z+1,x,z);
        }
        while(!edges.isEmpty()){
            var loop=new ArrayList<Point>();
            Point start=edges.keySet().iterator().next(), p=start;
            do {
                loop.add(p);
                var next=edges.get(p);
                if(next.size()==1) edges.remove(p);
                p=next.removeFirst();
            } while(!p.equals(start));
            loop.add(start);
            // Fine filigree stays on the caps, only structural strokes get side faces.
            if(loop.size()>=n*(panel?.53:.13))
                simplify(loop,0,loop.size()-1,n*(panel?.005:.0022),16./n,depth);
        }
    }
    static void link(Map<Point,Deque<Point>> edges,int x,int z,int u,int v){
        edges.computeIfAbsent(new Point(x,z),k->new ArrayDeque<>()).add(new Point(u,v));
    }
    static void stars(){
        Random rng=new Random(517);
        for(int i=0;i<12;i++){
            double x,y,z;
            do {
                x=rng.nextDouble(-7,7); y=rng.nextDouble(-7,7); z=rng.nextDouble(-7,7);
            } while(x*x+y*y+z*z>49);
            x+=8; y+=8; z+=8;
            double r=rng.nextDouble(.36,.85);
            for(String pair:new String[]{"up down","north south","east west"}){
                double dx=pair.startsWith("east")?r*.08:r;
                double dy=pair.startsWith("up")?r*.08:r;
                double dz=pair.startsWith("north")?r*.08:r;
                String[] dir=pair.split(" ");
                mesh.add("{\"from\":"+xyz(x-dx,y-dy,z-dz)+",\"to\":"+xyz(x+dx,y+dy,z+dz)
                        +",\"shade\":false,\"faces\":{\""+dir[0]+"\":"+face("ring")+",\""+dir[1]+"\":"+face("ring")+"}}");
            }
        }
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0],"assets/betterorbitalstrike");
        Path textures=root.resolve("textures/item");
        for(String id:List.of("arc_stars","arc_hex","arc_pent","arc_seal","arc_cross","arc_gate","arc_sphere",
                "stab_halo","stab_mark","solar_rim","solar_core","solar_dial","solar_wave","ion_rim","ion_core","ion_dial","ion_wave")){
            mesh.clear();
            boolean panel=id.equals("arc_hex")||id.equals("arc_pent");
            String theme=id.startsWith("solar")||id.equals("arc_cross")?"gold":id.startsWith("arc")?"violet":"blue";
            double depth=panel?.16:id.startsWith("stab")?.24:.064;
            if(id.equals("arc_stars")) stars();
            else {
                cap("ring",8,8,depth);
                if(panel) cap("jewel",1,4,.10);
                outline(ImageIO.read(textures.resolve(id+".png").toFile()),panel,depth);
            }
            System.out.println(id+" "+mesh.size());
            String path="betterorbitalstrike:item/";
            Files.writeString(root.resolve("models/item/"+id+".json"),
                    "{\"ambientocclusion\":false,\"gui_light\":\"front\",\"textures\":{\"ring\":\""+path+id
                    +"\",\"particle\":\"#ring\",\"edge\":\""+path+"edge_"+theme+"\""
                    +(panel?",\"jewel\":\""+path+"arc_jewel\"":"")+"},\"elements\":["+String.join(",\n",mesh)+"]}");
        }
    }
}
