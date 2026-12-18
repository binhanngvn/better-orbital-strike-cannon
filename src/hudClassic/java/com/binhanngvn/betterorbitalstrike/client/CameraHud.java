package com.binhanngvn.betterorbitalstrike.client;

import net.minecraft.client.Minecraft;

/** Hide the first-person hand and HUD only during playback. Respect an existing F1 choice. */
final class CameraHud {
    private static boolean cinematic,restore;

    static void update(Minecraft mc,boolean active) {
        if(active && !cinematic && !mc.options.hideGui){
            mc.options.hideGui=true;
            restore=true;
        }
        if(!active && restore){
            mc.options.hideGui=false;
            restore=false;
        }
        cinematic=active;
    }
}
