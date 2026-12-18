package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.Insignia;
import net.minecraft.advancements.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdvancementTab.class)
abstract class AtlasMixin {
    @Shadow @Final private AdvancementNode rootNode;
    @Unique private static final Identifier SKY=Identifier.fromNamespaceAndPath("betterorbitalstrike",
            "textures/gui/advancements/backgrounds/eclipse.png");

    @Inject(method="extractContents",at=@At(value="INVOKE",ordinal=0,
            target="Lnet/minecraft/client/gui/screens/advancements/AdvancementWidget;extractConnectivity(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZ)V"))
    private void orbital$map(GuiGraphicsExtractor g,int x,int y,CallbackInfo ci){
        if(!rootNode.holder().id().getNamespace().equals("betterorbitalstrike"))return;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,SKY,0,0,0,0,234,113,234,113);
        double time=System.nanoTime()*1e-9;
        for(int i=0;i<13;i++){
            int u=5+(i*103)%224,v=4+(i*37)%103;
            int opacity=(int)(130+110*Math.sin(time*1.6+i*3.2));
            g.fill(u,v,u+1,v+1,(opacity<<24)|0xdaeeff);
        }
    }
}
