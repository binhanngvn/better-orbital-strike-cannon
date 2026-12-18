package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Cinema;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Draw before vanilla checks F1. The cinematic hides the normal HUD and held item.
@Mixin(Gui.class)
abstract class SkipHintMixin {
    @ModifyVariable(method="extractRenderState",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private GuiGraphicsExtractor orbital$hint(GuiGraphicsExtractor g){
        if(!Cinema.playing())return g;
        var mc=Minecraft.getInstance();
        String label="["+mc.options.keyShift.getTranslatedKeyMessage().getString()+"]  Bỏ qua cảnh";
        int x=g.guiWidth()-mc.font.width(label)-14,y=g.guiHeight()-21;
        g.fill(x-6,y-4,g.guiWidth()-8,y+12,0xca140f29);
        g.fill(x-7,y-4,x-5,y+12,0xffffcc73);
        g.text(mc.font,label,x,y,0xffffe6aa);
        return g;
    }
}
