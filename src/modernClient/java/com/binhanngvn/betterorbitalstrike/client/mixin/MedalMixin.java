package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Insignia;
import net.minecraft.advancements.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdvancementWidget.class)
abstract class MedalMixin {
    @Shadow @Final private AdvancementNode advancementNode;
    @Shadow private AdvancementProgress progress;

    @ModifyArg(method="extractRenderState",index=1,at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private Identifier orbital$medal(Identifier vanilla){
        var id=advancementNode.holder().id();
        if(!id.getNamespace().equals("betterorbitalstrike"))return vanilla;
        var badge=Insignia.forId(id.getPath());
        return progress!=null&&progress.isDone()?badge.earned:badge.locked;
    }
}
