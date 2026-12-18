package com.binhanngvn.betterorbitalstrike.client.mixin;
import com.binhanngvn.betterorbitalstrike.client.Insignia;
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
        String id=advancement.id().getPath();
        var badge=Insignia.forId(id);
        // Vanilla supplies time since the slide-in settled, independently per toast.
        int edge=32+Math.round(128*Insignia.reveal(ms,90,520));
        g.enableScissor(0,0,edge,32);
        g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,badge.toast,0,0,160,32);
        badge.animate(g::fill,ms);
        badge.unlock(g::fill,ms,edge);
        g.item(info.getIcon().create(),8,8);
        g.text(font,badge.label(id),34,5,badge.color);
        String title=info.getTitle().getString();
        float scale=Math.min(1f,120f/Math.max(1,font.width(title)));
        g.pose().pushMatrix();
        float titleIn=Insignia.reveal(ms,230,350);
        g.pose().translate(34,17+3*(1-titleIn));
        g.pose().scale(scale,scale);
        g.text(font,title,0,0,((int)(titleIn*255)<<24)|0xf8f6ff);
        g.pose().popMatrix();
        g.disableScissor();
    }
}
