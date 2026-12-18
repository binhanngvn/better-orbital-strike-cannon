package com.binhanngvn.betterorbitalstrike.client;

import net.minecraft.client.Minecraft;

/** Hide the first-person hand and HUD only during playback. Respect an existing F1 choice. */
final class CameraHud {
    private static boolean cinematic,restore;

    static void update(Minecraft mc,boolean active) {
        var hud=mc.gui.hud;
        if(active && !cinematic && !hud.isHidden()){
            hud.toggle();
            restore=true;
        }
        if(!active && restore){
            if(hud.isHidden())hud.toggle();
            restore=false;
        }
        cinematic=active;
    }
}
