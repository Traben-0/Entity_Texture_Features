package traben.entity_texture_features.mixin.mixins;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import traben.entity_texture_features.utils.ETFUtils2;


//#if MC >= 12111
//$$ import net.minecraft.client.renderer.rendertype.RenderTypes;
//$$ @Mixin(RenderTypes.class)
//#else
@Mixin(RenderType.class)
//#endif
public abstract class MixinRenderLayer {


    @SuppressWarnings("UnresolvedMixinReference")
    @ModifyVariable(
            method = {
                    "entitySolid",
                    "eyes",
                    "energySwirl",
                    "entitySmoothCutout",
                    "itemEntityTranslucentCull",
                    "entityCutout",
                    "entityCutoutNoCull(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;",
                    "entityCutoutNoCullZOffset(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;",
                    "entityDecal",
                    "entityNoOutline",
                    "entitySmoothCutout",
                    "entityTranslucent(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;",
                    //#if MC < 12103 || MC >= 26.3
                    //$$ "entityTranslucentCull",
                    //#endif
                    "entityTranslucentEmissive(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;",
                    "armorCutoutNoCull",
                    "entityShadow",
                    "entityTranslucentCullItemTarget",
                    "entityCutoutZOffset(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;",
                    "entityCutoutDissolve",
                    "entitySolidZOffsetForward",
                    //#if MC >= 26.1
                    //$$ "endCrystalBeam",
                    //#endif
                    //#if MC >= 26.3
                    //$$ "armorCutoutNoCullGlint", // enchanted armor & elytra
                    //$$ "entitySolidGlint", // enchanted tridents & shields
                    //$$ "entityTranslucentEmissive", // lost its boolean overload in 26.3
                    //#endif
            },
            at = @At(value = "HEAD"),
            index = 0, argsOnly = true)
    private static ResourceLocation etf$mixinAllEntityLayers(ResourceLocation value) {
        return ETFUtils2.getETFVariantNotNullForInjector(value);
    }

}
