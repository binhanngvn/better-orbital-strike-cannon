package com.binhanngvn.betterorbitalstrike.client.mixin;
import com.binhanngvn.betterorbitalstrike.client.Cinema;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(AdvancementToast.class)
abstract class ToastMixin {
    @Shadow @Final private AdvancementHolder advancement;
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void orbital$panel(GuiGraphicsExtractor g,Font font,long ms,CallbackInfo ci){
        if(!advancement.id().getNamespace().equals("betterorbitalstrike"))return;
        var info=advancement.value().display().orElse(null);if(info==null)return;
        ci.cancel();
        g.fill(1,2,159,30,0xf5111126);
        g.fill(4,1,156,2,0xffffc354);g.fill(4,30,156,31,0xff865be2);
        for(int i=0;i<16;i++){
            int h=(int)Math.clamp((ms-i*20)/8,0,8);
            g.fill(4+i*9,29-h/3,11+i*9,29,i%3==0?0xffa780ff:0xff584682);
        }
        g.fill(4,4,28,28,0xff372556);
        g.item(info.getIcon().create(),8,8);
        g.text(font,"ORBITAL",34,5,0xffffcf72);
        g.text(font,font.plainSubstrByWidth(info.getTitle().getString(),119),34,16,0xffeeeaff);
    }
}
