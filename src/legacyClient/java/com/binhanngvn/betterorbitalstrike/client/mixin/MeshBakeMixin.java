package com.binhanngvn.betterorbitalstrike.client.mixin;

import com.binhanngvn.betterorbitalstrike.client.CelestialMesh;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.item.BlockModelWrapper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.QuadCollection;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockModelWrapper.Unbaked.class)
abstract class MeshBakeMixin {
    @Shadow @Final private Identifier model;

    @ModifyExpressionValue(method="bake", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/resources/model/ResolvedModel;bakeTopGeometry(Lnet/minecraft/client/renderer/block/model/TextureSlots;Lnet/minecraft/client/resources/model/ModelBaker;Lnet/minecraft/client/resources/model/ModelState;)Lnet/minecraft/client/resources/model/QuadCollection;"))
    private QuadCollection betterorbitalstrike$mesh(QuadCollection original) {
        if (!model.getNamespace().equals("betterorbitalstrike")) return original;
        BakedQuad[] atlas=new BakedQuad[6];
        for(var q:original.getAll()) atlas[q.direction().ordinal()]=q;
        var builder=new QuadCollection.Builder();
        boolean found=CelestialMesh.read(model.getPath(),(a,b,c,d,normal,slot) -> {
            var q=atlas[slot];
            builder.addUnculledFace(new BakedQuad(a,b,c,d,q.packedUV0(),q.packedUV1(),
                    q.packedUV2(),q.packedUV3(),-1,normal,q.sprite(),false,15));
        });
        return found ? builder.build() : original;
    }
}
