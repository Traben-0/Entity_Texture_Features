package traben.entity_texture_features.mixin.mixins.entity.renderer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.GuardianRenderer;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.features.state.ETFState;

@Mixin(GuardianRenderer.class)
public abstract class MixinGuardianRenderer {

    @Shadow @Final private static ResourceLocation GUARDIAN_BEAM_LOCATION;

    @ModifyExpressionValue(method =
            //#if MC >= 12109
            "renderBeam",
            //#elseif MC >= 12103
            //$$ "render(Lnet/minecraft/client/renderer/entity/state/GuardianRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            //#else
            //$$ "render(Lnet/minecraft/world/entity/monster/Guardian;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            //#endif
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = "Lnet/minecraft/client/renderer/entity/GuardianRenderer;BEAM_RENDER_TYPE:Lnet/minecraft/client/renderer/RenderType;"))
    private static RenderType etf$modifyBeamTexture(final RenderType renderType) {
        if (ETF.config().getConfig().canDoCustomTextures()) {
            // recreate each frame so ETF can modify
            return ETFState.asFeature(() ->
                    //#if MC >= 1.21.11
                    //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                    //#else
                    RenderType
                    //#endif
                            .entityCutoutNoCull(GUARDIAN_BEAM_LOCATION));
        }
        return renderType;
    }
}
