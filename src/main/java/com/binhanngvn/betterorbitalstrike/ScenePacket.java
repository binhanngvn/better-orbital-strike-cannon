package com.binhanngvn.betterorbitalstrike;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** A timeline sample, not a stream of per-star positions. */
public record ScenePacket(int kind,long key,int owner,Vec3 center,Vec3 stand,int age,int portal,
                          int seal,int fracture,int end,int panic,boolean left,boolean cancelled) implements CustomPacketPayload {
    public static final Type<ScenePacket> TYPE=new Type<>(Identifier.fromNamespaceAndPath("betterorbitalstrike","scene"));
    public Type<ScenePacket> type(){return TYPE;}
    public ScenePacket(Sequence s,int event){
        this(event,s.key,s.owner,s.center,s.stand,s.age,s.portal,s.seal,s.fracture,s.end,s.panic,s.left,s.cancelled);
    }
    public void apply(Sequence s){
        s.age=age;s.portal=portal;s.seal=seal;s.fracture=fracture;s.end=end;s.panic=panic;s.left=left;s.cancelled=cancelled;
    }
    public static final StreamCodec<RegistryFriendlyByteBuf,ScenePacket> CODEC=new StreamCodec<>(){
        public ScenePacket decode(RegistryFriendlyByteBuf b){
            return new ScenePacket(b.readInt(),b.readLong(),b.readInt(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),
                    b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readBoolean(),b.readBoolean());
        }
        public void encode(RegistryFriendlyByteBuf b,ScenePacket m){
            b.writeInt(m.kind);b.writeLong(m.key);b.writeInt(m.owner);for(Vec3 v:new Vec3[]{m.center,m.stand}){b.writeDouble(v.x);b.writeDouble(v.y);b.writeDouble(v.z);}
            b.writeInt(m.age);b.writeInt(m.portal);b.writeInt(m.seal);b.writeInt(m.fracture);b.writeInt(m.end);
            b.writeInt(m.panic);b.writeBoolean(m.left);b.writeBoolean(m.cancelled);
        }
    };
}
