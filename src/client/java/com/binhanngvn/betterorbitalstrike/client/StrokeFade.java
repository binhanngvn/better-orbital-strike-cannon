package com.binhanngvn.betterorbitalstrike.client;

import com.binhanngvn.betterorbitalstrike.ArcaneField;
import com.binhanngvn.betterorbitalstrike.FieldLayout;
import com.binhanngvn.betterorbitalstrike.StrikeVfx;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Removal order for the original full-size meshes. Never modify shared baked quads. */
public final class StrokeFade {
    private record Key(String model,int index) {}
    private record Section(int first,int sides,float order) {}
    private static final Map<Key,float[]> MASKS=new ConcurrentHashMap<>();

    public static void apply(String model,int index,float age,List<?> quads) {
        if(index<0 || index>=59 || quads.isEmpty()) return;
        boolean sparks=model.equals("arc_shards") || model.equals("arc_sparks");
        int source=index>=47?index-12:index;
        int end=FieldLayout.split(source);
        int length=source>=32 && source<35?StrikeVfx.MELT:FieldLayout.TRACE_TICKS;
        if(sparks){
            end=StrikeVfx.VISUAL_END-end;
            length=18;
        }
        float progress=(age-end+length)/length;
        if(progress<=0)return;
        if(progress>=1){quads.clear();return;}
        float[] cut=MASKS.computeIfAbsent(new Key(model,index),StrokeFade::load);
        if(cut.length!=quads.size())return;
        int[] cursor={0};
        quads.removeIf(q -> cut[cursor[0]++]<=progress);
    }

    private static float[] load(Key key){
        var stream=StrokeFade.class.getResourceAsStream("/assets/betterorbitalstrike/mesh/item/"+key.model+".strokes");
        if(stream==null)return new float[0];
        try(var input=new DataInputStream(new BufferedInputStream(stream))){
            float[] cut=new float[input.readInt()];
            List<Section> sequence=new ArrayList<>();
            Quaternionf rotation=new Quaternionf();
            boolean panel=key.index<32 && !key.model.equals("arc_shards");
            boolean orbit=key.model.equals("arc_sphere");
            if(panel){
                // Y stays constant while the panel spins around the world's vertical axis.
                rotation=FieldLayout.orientation(ArcaneField.DURATION)
                        .mul(FieldLayout.face(key.index).basis()).rotateY((float)Math.PI);
            }
            int first=0;
            while(first<cut.length){
                int n=input.readUnsignedShort(),sides=input.readUnsignedByte();
                boolean loop=input.readBoolean();
                if(n==0 || sides==0 || first+n*sides>cut.length)throw new IOException("Invalid stroke map");
                float[] position=new float[n];
                float mean=0;
                for(int i=0;i<n;i++){
                    Vector3f p=new Vector3f(input.readFloat()-.5f,input.readFloat()-.5f,input.readFloat()-.5f);
                    if(panel)p.y*=.20f;
                    rotation.transform(p);
                    // Orbit ornaments disappear as the rotating gap sweeps past them.
                    position[i]=orbit?(float)Math.atan2(p.z,p.x):-p.y;
                    mean+=position[i]/n;
                }
                for(int i=0;i<n;i++){
                    float order;
                    if(orbit){
                        order=position[i]+key.index*2.094395f;
                        order-=(float)(Math.floor(order/Math.TAU)*Math.TAU);
                    }else if(!panel){
                        // Scatter the remaining stars one ray at a time, at different phases.
                        order=(float)Math.sin((first+key.index*13)*.618)+i*.017f;
                    }else if(loop){
                        order=position[i];
                    }else{
                        // Advance along each stroke from its higher endpoint, with adjacent
                        // strokes slightly overlapping so the front moves continuously.
                        float u=(i+.5f)/n;
                        if(position[0]>position[n-1])u=1-u;
                        float span=Math.max(.038f,Math.abs(position[n-1]-position[0]));
                        order=mean+(u-.5f)*span;
                    }
                    sequence.add(new Section(first+i*sides,sides,order));
                }
                first+=n*sides;
            }
            sequence.sort(Comparator.comparingDouble(Section::order));
            for(int i=0;i<sequence.size();i++){
                Section s=sequence.get(i);
                Arrays.fill(cut,s.first,s.first+s.sides,(i+1f)/sequence.size());
            }
            return cut;
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    private StrokeFade(){}
}
