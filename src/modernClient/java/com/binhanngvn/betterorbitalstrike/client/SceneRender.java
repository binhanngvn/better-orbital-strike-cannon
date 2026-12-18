package com.binhanngvn.betterorbitalstrike.client;

final class SceneRender {
    static void register(){
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(ctx->
                Cinema.submit(ctx.poseStack(),ctx.submitNodeCollector(),ctx.levelState().cameraRenderState.pos));
    }
}
