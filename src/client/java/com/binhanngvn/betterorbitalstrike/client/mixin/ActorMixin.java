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
        float t=m.age(state.ageInTicks%1);
        float age=t-m.scene.fracture;
        int sign=m.scene.left?-1:1;
        var k=new CastPose(age);
        var arm=m.scene.left?p.leftArm:p.rightArm;
        var free=m.scene.left?p.rightArm:p.leftArm;
        var lead=m.scene.left?p.leftLeg:p.rightLeg;
        var support=m.scene.left?p.rightLeg:p.leftLeg;
        // The gaze finds the fracture before the chest and the planted foot pivot.
        p.head.xRot=.43f*(1-k.lift)-.38f*k.toss+.085f*k.catching-.48f*k.look+.19f*k.release+k.breath;
        p.head.zRot=sign*(.055f+.27f*k.look-.13f*k.release)*(1-k.rest);
        p.head.yRot=sign*(.34f-.13f*k.lift-1.32f*k.glance-.21f*k.reach);
        p.body.yRot=sign*(-.34f*k.glance-.12f*k.draw+.18f*k.release);
        p.body.xRot=k.lean;
        p.body.zRot=-sign*k.bank*.5f;
        arm.xRot=-k.shoulder;
        arm.yRot=sign*(-.205f*k.lift+.27f*k.draw+.16f*k.reach);
        arm.zRot=sign*(.045f+.18f*k.draw+.055f*k.toss-.045f*k.release);
        free.xRot=.12f+.16f*k.toss-.41f*k.draw+.52f*k.release;
        free.zRot=-sign*(.13f+.14f*k.lift+.23f*k.glance+.31f*k.release)*(1-k.rest);
        lead.xRot=-.28f*pulse(age,-8,2,13)+.11f*k.release;
        support.xRot=.17f*pulse(age,-12,1,14)-.19f*k.release;
        lead.yRot=sign*.28f*pulse(age,-13,-3,11);
        support.zRot=-sign*.06f*k.draw;
        if(m.scene.panic>=0){
            float run=(float)Math.sin((t-m.scene.panic)*.68);
            p.rightLeg.xRot=run;p.leftLeg.xRot=-run;
            p.rightArm.xRot=-run;p.leftArm.xRot=run;
            if(t-m.scene.panic<5)arm.xRot=-2.1f;
            p.head.xRot=-.31f;p.body.xRot=.25f;
        }
    }
}
