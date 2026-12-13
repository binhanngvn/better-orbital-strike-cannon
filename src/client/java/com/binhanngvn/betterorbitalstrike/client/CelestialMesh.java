package com.binhanngvn.betterorbitalstrike.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Loaded once per item bake. The vanilla item model provides the atlas coordinates. */
public final class CelestialMesh {
    public interface Sink {
        void add(Vector3f a,Vector3f b,Vector3f c,Vector3f d,Direction normal,int slot);
    }

    public static boolean read(String path,Sink sink) {
        var data=CelestialMesh.class.getResourceAsStream("/assets/betterorbitalstrike/mesh/"+path+".bin");
        if(data==null) return false;
        try(var in=new DataInputStream(new BufferedInputStream(data))) {
            int count=in.readInt();
            if(count<1 || count>30000) throw new IOException("Bad mesh size for "+path);
            for(int i=0;i<count;i++) {
                int slot=in.readUnsignedByte();
                Vector3f a=point(in),b=point(in),c=point(in),d=point(in);
                var n=new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
                float x=Math.abs(n.x),y=Math.abs(n.y),z=Math.abs(n.z);
                Direction normal=y>=x && y>=z ? (n.y>0?Direction.UP:Direction.DOWN)
                        : x>z ? (n.x>0?Direction.EAST:Direction.WEST) : (n.z>0?Direction.SOUTH:Direction.NORTH);
                sink.add(a,b,c,d,normal,slot);
            }
            return true;
        } catch(IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Vector3f point(DataInputStream in) throws IOException {
        return new Vector3f(in.readFloat(),in.readFloat(),in.readFloat());
    }

    private CelestialMesh() {}
}
