package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Cinema;
import com.binhanngvn.betterorbitalstrike.client.CastPose;
import static com.binhanngvn.betterorbitalstrike.client.CastPose.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

@Mixin(PlayerModel.class)
abstract class ActorMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",at=@At("TAIL"))
    private void orbital$cast(AvatarRenderState state,CallbackInfo ci){
        Cinema.Marker m=Cinema.actor(state.id);if(m==null)return;
        var p=(PlayerModel)(Object)this;
        float t=m.age(net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        float age=t-m.scene.fracture;
        int sign=m.scene.left?-1:1;
        var k=new CastPose(age);
        var arm=m.scene.left?p.leftArm:p.rightArm;
        var free=m.scene.left?p.rightArm:p.leftArm;
        var lead=m.scene.left?p.leftLeg:p.rightLeg;
        var support=m.scene.left?p.rightLeg:p.leftLeg;
        // The gaze finds the fracture before the chest and the planted foot pivot.
        p.head.xRot=.38f*(1-k.lift)+.105f*k.grip+.055f*k.release+.018f+k.breath;
        p.head.zRot=sign*(.025f+.21f*k.look-.035f*k.release)*(1-k.rest);
        p.head.yRot=sign*(.39f-.066f*k.lift-1.24f*k.glance-.324f*k.reach);
        p.body.yRot=sign*(-.16f*k.glance-.085f*k.draw+.085f*k.release);
        p.body.xRot=k.lean;
        p.body.zRot=-sign*k.bank*.5f;
        arm.xRot=-k.shoulder;
        arm.yRot=0;
        arm.zRot=0;
        free.xRot=.035f+.052f*k.grip-.095f*k.draw+.12f*k.release;
        free.yRot=0;
        free.zRot=-sign*.025f;
        lead.xRot=-.28f*pulse(age,-8,2,13)+.11f*k.release;
        support.xRot=.17f*pulse(age,-12,1,14)-.19f*k.release;
        lead.yRot=sign*.28f*pulse(age,-13,-3,11);
        support.zRot=-sign*.06f*k.draw;
        if(m.scene.panic>=0){
            float run=(float)Math.sin((t-m.scene.panic)*.68);
            p.rightLeg.xRot=run;p.leftLeg.xRot=-run;
            p.rightArm.xRot=-run;p.leftArm.xRot=run;
            if(t-m.scene.panic<5)arm.xRot=-2.1f;
            p.head.xRot=.11f;p.body.xRot=.25f;
        }
    }
}
