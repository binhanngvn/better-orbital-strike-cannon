package com.binhanngvn.betterorbitalstrike;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Shared geometry keeps the server's disintegration order aligned with the rendered faces. */
public final class FieldLayout {
    public record Face(Vector3f center, Quaternionf basis, float width) {}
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

    public static Face face(int index) { return FACES[index]; }
    public record Cloud(Vector3f pos,Quaternionf turn,float width) {}
    public static Cloud cloudAt(int i,float age,float radius) {
        float drift=Math.max(0,age-ArcaneField.DURATION);
        age-=drift;
        float phase = i*2.399963f;
        float t = age*(.011f + (i%5)*.0023f);
        float a = phase + ((i&1)==0 ? t : -t);
        float distance = radius*(.19f + .20f*(i%3) + .055f*(float)Math.sin(t+phase));
        var plane = new Quaternionf().rotateY(phase).rotateX(.36f + i*.39f);
        var pos = new Vector3f(distance*(float)Math.cos(a),radius*.085f*(float)Math.sin(1.6f*t+phase),
                distance*(float)Math.sin(a));
        float span = radius*(.39f+.038f*(float)Math.sin(phase+t*1.7f));
        plane.transform(pos);
        pos.rotateY(drift*.006f);
        return new Cloud(pos,plane.rotateZ(a).rotateY(t*1.3f+drift*.013f),span);
    }

    // Once the front reaches the top, keep latitude fixed but allow the shell to rotate.
    public static Quaternionf orientation(float age) {
        return new Quaternionf().rotateY(age*.006f).rotateX(.31f+Math.min(age,ArcaneField.DURATION)*.003f);
    }

    public static final int TRACE_TICKS=20;
    private static final int[] SPLITS=splitTimes();
    private static int[] splitTimes(){
        int[] result=new int[47];
        var rotation=orientation(ArcaneField.DURATION);
        float max=0;
        float[] heights=new float[47];
        for(int i=0;i<32;i++){
            heights[i]=rotation.transform(new Vector3f(FACES[i].center)).y;
            max=Math.max(max,Math.abs(heights[i]));
        }
        for(int i=35;i<47;i++) heights[i]=cloudAt(i-35,ArcaneField.DURATION,1).pos.y;
        for(int i=0;i<47;i++){
            int delay=Math.round((1-heights[i]/max)*.5f*(StrikeVfx.MELT-TRACE_TICKS))+TRACE_TICKS;
            result[i]=ArcaneField.DURATION+(i>=32 && i<35 ? StrikeVfx.MELT : delay);
        }
        return result;
    }
    public static int split(int index){return SPLITS[index];}
    private FieldLayout(){}
}
