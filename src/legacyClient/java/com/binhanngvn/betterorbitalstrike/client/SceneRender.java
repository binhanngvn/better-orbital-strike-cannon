package com.binhanngvn.betterorbitalstrike.client;

final class SceneRender {
    static void register(){
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(ctx->
                Cinema.submit(ctx.matrices(),ctx.commandQueue(),ctx.worldState().cameraRenderState.pos));
    }
}
