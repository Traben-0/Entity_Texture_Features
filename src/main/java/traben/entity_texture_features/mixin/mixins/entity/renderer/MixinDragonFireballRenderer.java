package traben.entity_texture_features.mixin.mixins.entity.renderer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DragonFireballRenderer;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_texture_features.ETF;

@Mixin(DragonFireballRenderer.class)
public abstract class MixinDragonFireballRenderer {

    @Shadow @Final private static ResourceLocation TEXTURE_LOCATION;

    // 26.2+ reads the field again for the glowing outline, all reads need to match
    @ModifyExpressionValue(method =
            //#if MC >= 12109
            "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            //#elseif MC >= 12103
            //$$ "render(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            //#else
            //$$ "render(Lnet/minecraft/world/entity/projectile/DragonFireball;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            //#endif
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = "Lnet/minecraft/client/renderer/entity/DragonFireballRenderer;RENDER_TYPE:Lnet/minecraft/client/renderer/RenderType;"))
    private static RenderType etf$modifyTexture(final RenderType renderType) {
        if (ETF.config().getConfig().canDoCustomTextures()) {
            // recreate each frame so ETF can modify
            return
                    //#if MC >= 1.21.11
                    //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                    //#else
                    RenderType
                    //#endif
                            .entityCutoutNoCull(TEXTURE_LOCATION);
        }
        return renderType;
    }
}
