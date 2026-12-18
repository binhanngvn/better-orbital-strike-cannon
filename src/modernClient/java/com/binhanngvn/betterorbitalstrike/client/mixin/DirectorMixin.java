package com.binhanngvn.betterorbitalstrike.client.mixin;
import com.binhanngvn.betterorbitalstrike.client.Cinema;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

@Mixin(Camera.class)
abstract class DirectorMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Shadow protected abstract void setPosition(Vec3 p);
    @Inject(method="alignWithEntity",at=@At("TAIL"))
    private void orbital$view(float partial,CallbackInfo ci){
        var view=Cinema.camera(partial);
        if(view!=null){
            detached=view.outside();setRotation(view.yaw(),view.pitch());setPosition(view.eye());
        }
    }
}
