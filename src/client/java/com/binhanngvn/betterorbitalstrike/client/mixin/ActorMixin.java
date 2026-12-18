package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Cinema;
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
        float lift=Math.clamp((age+71)/17,0f,1f);
        float turn=Math.clamp((age+31)/22,0f,1f);
        float toss=(float)Math.abs(Math.sin((age+125)*Math.PI/15))*(1-lift);
        float cast=Math.clamp((t-m.scene.launch()+9)/9,0f,1f);
        var arm=m.scene.left?p.leftArm:p.rightArm;
        p.head.xRot=.44f*(1-lift)-.43f*turn*(1-cast);
        p.head.zRot=sign*.23f*turn*(1-cast);
        p.head.yRot=sign*(.17f-.17f*cast);
        p.body.yRot=sign*.36f*turn*(1-cast);
        arm.xRot=-1.06f-.28f*toss-.72f*lift+.23f*cast;
        arm.yRot=sign*.19f*(1-cast);
        arm.zRot=sign*.14f*(1-cast);
        if(m.scene.panic>=0){
            float run=(float)Math.sin((t-m.scene.panic)*.68);
            p.rightLeg.xRot=run;p.leftLeg.xRot=-run;
            p.rightArm.xRot=-run;p.leftArm.xRot=run;
            if(t-m.scene.panic<5)arm.xRot=-2.1f;
            p.head.xRot=-.31f;p.body.xRot=.25f;
        }
    }
}
