package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.ArcaneField;
import com.mojang.math.Transformation;
import com.binhanngvn.betterorbitalstrike.FieldLayout;
import static com.binhanngvn.betterorbitalstrike.FieldLayout.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Unit truncated icosahedron. Each pentagon/hexagon shares its edges with its neighbours. */
public final class FieldShell {
    // Use the same sampled timeline for rotation, clipping and erasure.
    // Anchor to integer ticks so all panels stay aligned within a frame.
    private static final java.util.Map<net.minecraft.world.entity.Display,int[]> clocks = new java.util.WeakHashMap<>();
    public static float age(net.minecraft.world.entity.Display entity,float encoded,float partial) {
        int sample=Math.round((encoded-Math.round(encoded))*8192);
        int[] anchor=clocks.computeIfAbsent(entity,key -> new int[2]);
        if(anchor[0]!=sample){
            anchor[0]=sample;
            anchor[1]=entity.tickCount;
        }
        return sample+Math.clamp(entity.tickCount-anchor[1]+partial,0f,4f);
    }

    // All display entities are anchored at the field center. Cull their actual
    // moving bounds instead, with padding for one tick of interpolation.
    public static boolean visible(int index,float age,net.minecraft.world.entity.Display entity,
                                  net.minecraft.client.renderer.culling.Frustum frustum) {
        if (age<ArcaneField.GROWTH+1 || index<0 || index>46 || (index>=32 && index<35)) return true;
        Vector3f offset;
        double r;
        if(index<32){
            Face face=face(index);
            offset=FieldLayout.orientation(age)
                    .transform(new Vector3f(face.center())).mul(96);
            r=face.width()*48+3;
        }else{
            Cloud cloud=cloudAt(index-35,age,96);
            offset=cloud.pos();
            r=cloud.width()*.5+5;
        }
        double x=entity.getX()+offset.x, y=entity.getY()+offset.y, z=entity.getZ()+offset.z;
        return frustum.isVisible(new net.minecraft.world.phys.AABB(x-r,y-r,z-r,x+r,y+r,z+r));
    }

    public static Transformation frame(int index,float age) {
        return frame(index,age,false);
    }
    public static Transformation frame(int index,float age,boolean assembled) {
        float radius=assembled?96:96*ArcaneField.size(age);
        var orientation=FieldLayout.orientation(age);
        if (index>=0 && index<32) {
            Face face=face(index);
            var offset=orientation.transform(new Vector3f(face.center())).mul(radius);
            float width=face.width()*radius;
            return new Transformation(offset,orientation.mul(face.basis()),new Vector3f(width,width*.20f,width),null);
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

    private static Transformation constellation(int i,float age,float radius) {
        Cloud cloud=cloudAt(i,age,radius);
        return new Transformation(cloud.pos(),cloud.turn(),new Vector3f(cloud.width()),null);
    }

    // The two smaller copies of each inner constellation start at the original
    // star positions and fly apart. Surface clusters leave along their normals.
    public static Transformation fragments(int group,float age) {
        boolean second=group>=47;
        int index=second?group-12:group;
        float split=split(index);
        float travel=1-(float)Math.exp(-age/15f);
        float a=index*2.399963f;
        Vector3f direction=new Vector3f((float)Math.cos(a),.8f*(float)Math.sin(3*a),(float)Math.sin(a)).normalize();
        Vector3f pos;
        Quaternionf turn;
        float width;
        if(index<35) {
            turn=FieldLayout.orientation(split);
            pos=index<32 ? turn.transform(new Vector3f(face(index).center())).mul(96) : new Vector3f(direction).mul(91);
            direction.mul(.36f).add(new Vector3f(pos).normalize()).normalize();
            width=44+10*travel;
        } else {
            Cloud cloud=cloudAt(index-35,split,96);
            pos=cloud.pos();
            turn=cloud.turn();
            width=cloud.width()*(1+.09f*travel);
            if(second)direction.negate();
        }
        pos.fma(travel*(index<32?14:33),direction);
        float bob=age*.047f+a;
        pos.add(travel*3.4f*(float)Math.sin(bob*.71f),travel*3.8f*(float)Math.sin(bob),
                travel*3.4f*(float)Math.cos(bob*.71f));
        turn.rotateY(age*(second?-.012f:.012f));
        turn.rotateX((second?-1:1)*travel*1.5f).rotateY(travel*a*.024f);
        return new Transformation(pos,turn,new Vector3f(width),null);
    }

    private FieldShell() {}
}
