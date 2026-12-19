package com.binhanngvn.betterorbitalstrike.client.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(AdvancementsScreen.class)
abstract class AtlasFrameMixin {
    @Shadow private AdvancementTab selectedTab;
    @Unique private boolean orbital$selected(){
        return selectedTab!=null&&selectedTab.getRootNode().holder().id().getNamespace().equals("betterorbitalstrike");
    }
    @ModifyArg(method="renderWindow",index=1,at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private Identifier orbital$border(Identifier original){
        return orbital$selected()?Identifier.fromNamespaceAndPath("betterorbitalstrike","textures/gui/atlas_frame.png"):original;
    }
    @ModifyArg(method="renderWindow",index=1,at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"))
    private Component orbital$caption(Component title){
        return orbital$selected()?Component.empty():title;
    }
}
