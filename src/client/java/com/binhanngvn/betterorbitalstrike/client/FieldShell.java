package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.ArcaneField;
import com.mojang.math.Transformation;
import com.binhanngvn.betterorbitalstrike.StrikeVfx;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Unit truncated icosahedron. Each pentagon/hexagon shares its edges with its neighbours. */
public final class FieldShell {
    private record Face(Vector3f center, Quaternionf basis, float width) {}
    private static final Face[] FACES = build();

    private static Face face(Vector3f normal, Vector3f a, Vector3f b) {
        // Truncate each edge one third of the way from its first vertex.
        var corner = new Vector3f(a).mul(2).add(b).normalize();
        var center = new Vector3f(normal).mul(normal.dot(corner));
        var x = corner.sub(center);
        float width = 2*x.length()*512/488;
        x.normalize();
        var z = new Vector3f(x).cross(normal);
        var basis = new Quaternionf().setFromNormalized(new Matrix3f(x,normal,z));
        // ItemDisplayRenderer turns the item 180 degrees around local Y.
        return new Face(center,basis.rotateY((float)Math.PI),width);
    }

    private static Face[] build() {
        Vector3f[] vertices = new Vector3f[12];
        int n=0;
        for (int a : new int[]{-1,1}) for (int b : new int[]{-1,1}) {
            float phi = b*1.618034f;
            vertices[n++]=new Vector3f(0,a,phi);
            vertices[n++]=new Vector3f(a,phi,0);
            vertices[n++]=new Vector3f(phi,0,a);
        }
        Face[] result = new Face[32];
        int next=12;
        for (int i=0;i<12;i++) {
            var a=vertices[i];
            for (int j=0;j<12;j++) {
                var b=vertices[j];
                if (i==j || a.distanceSquared(b)>4.01f) continue;
                if (result[i]==null) result[i]=face(new Vector3f(a).normalize(),a,b);
                if (j<=i) continue;
                for (int k=j+1;k<12;k++) {
                    var c=vertices[k];
                    if (a.distanceSquared(c)<4.01f && b.distanceSquared(c)<4.01f)
                        result[next++]=face(new Vector3f(a).add(b).add(c).normalize(),a,b);
                }
            }
        }
        return result;
    }

    // All display entities are anchored at the field center. Cull their actual
    // moving bounds instead, with padding for one tick of interpolation.
    public static boolean visible(int index,float age,net.minecraft.world.entity.Display entity,
                                  net.minecraft.client.renderer.culling.Frustum frustum) {
        if (age<29 || index<0 || index>46 || (index>=32 && index<35)) return true;
        Vector3f offset;
        double r;
        if(index<32){
            Face face=FACES[index];
            offset=new Quaternionf().rotateY(age*.006f).rotateX(.31f+age*.003f)
                    .transform(new Vector3f(face.center)).mul(96);
            r=face.width*48+3;
        }else{
            Cloud cloud=cloudAt(index-35,age,96);
            offset=cloud.pos;
            r=cloud.width*.5+5;
        }
        double x=entity.getX()+offset.x, y=entity.getY()+offset.y, z=entity.getZ()+offset.z;
        return frustum.isVisible(new net.minecraft.world.phys.AABB(x-r,y-r,z-r,x+r,y+r,z+r));
    }

    public static Transformation frame(int index,float age) {
        float radius=96*ArcaneField.size(age);
        var orientation=new Quaternionf().rotateY(age*.006f).rotateX(.31f+age*.003f);
        if (index>=0 && index<FACES.length) {
            Face face=FACES[index];
            var offset=orientation.transform(new Vector3f(face.center)).mul(radius);
            float width=face.width*radius;
            return new Transformation(offset,orientation.mul(face.basis),new Vector3f(width,width*.20f,width),null);
        }
        if (index>=35) return constellation(index-35,age,radius);
        // Three orbits, with different inclinations and radii. None shares a pole.
        int orbit=Math.clamp(index-32,0,2);
        float width=radius*(1.90f+.12f*orbit);
        var turn=new Quaternionf().rotateY(orbit*2.0944f+age*.009f)
                .rotateX(.5f+orbit*.64f).rotateY(age*(orbit==1?-.021f:.016f));
        return new Transformation(null,turn,new Vector3f(width,width*.62f,width),null);
    }

    // Each cloud is one baked mesh. Its stars move in an inclined orbit with a
    // slow vertical drift and radial breathing, all bounded by the inner hull.
    private record Cloud(Vector3f pos,Quaternionf turn,float width) {}
    private static Transformation constellation(int i,float age,float radius) {
        Cloud cloud=cloudAt(i,age,radius);
        return new Transformation(cloud.pos,cloud.turn,new Vector3f(cloud.width),null);
    }

    private static Cloud cloudAt(int i,float age,float radius) {
        float phase = i*2.399963f;
        float t = age*(.011f + (i%5)*.0023f);
        float a = phase + ((i&1)==0 ? t : -t);
        float distance = radius*(.19f + .20f*(i%3) + .055f*(float)Math.sin(t+phase));
        var plane = new Quaternionf().rotateY(phase).rotateX(.36f + i*.39f);
        var pos = new Vector3f(distance*(float)Math.cos(a),radius*.085f*(float)Math.sin(1.6f*t+phase),
                distance*(float)Math.sin(a));
        float span = radius*(.39f+.038f*(float)Math.sin(phase+t*1.7f));
        return new Cloud(plane.transform(pos),plane.rotateZ(a).rotateY(t*1.3f),span);
    }

    // The two smaller copies of each inner constellation start at the original
    // star positions and fly apart. Surface clusters leave along their normals.
    public static Transformation fragments(int group,float age) {
        boolean second=group>=47;
        int index=second?group-12:group;
        float split=StrikeVfx.DISSOLVE+index%6;
        float t=Math.clamp(age/(ArcaneField.DURATION-split),0f,1f);
        float travel=1-(1-t)*(1-t);
        float fade=1-Math.max(0,(t-.63f)/.37f);
        float a=index*2.399963f;
        Vector3f direction=new Vector3f((float)Math.cos(a),.8f*(float)Math.sin(3*a),(float)Math.sin(a)).normalize();
        Vector3f pos;
        Quaternionf turn;
        float width;
        if(index<35) {
            turn=new Quaternionf().rotateY(split*.006f).rotateX(.31f+split*.003f);
            pos=index<32 ? turn.transform(new Vector3f(FACES[index].center)).mul(96) : new Vector3f(direction).mul(94);
            direction.mul(.36f).add(new Vector3f(pos).normalize()).normalize();
            width=39+26*travel;
        } else {
            Cloud cloud=cloudAt(index-35,split,96);
            pos=cloud.pos;
            turn=cloud.turn;
            width=cloud.width;
            if(second)direction.negate();
        }
        pos.fma(travel*(index<35?54:90),direction);
        turn.rotateX((second?-1:1)*travel*1.5f).rotateY(travel*a*.024f);
        return new Transformation(pos,turn,new Vector3f(width*Math.max(.001f,fade)),null);
    }

    private FieldShell() {}
}
