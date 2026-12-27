package traben.entity_texture_features.mixin.mixins.mods.iris;
//#if !IRIS || MC == 12002 || MC < 12000
//$$ import net.minecraft.client.Minecraft;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.Pseudo;
//$$ import traben.entity_texture_features.mixin.CancelTarget;
//$$
//$$ @Pseudo
//$$ @Mixin(CancelTarget.class)
//$$ public class MixinOuterWrappedRenderType {}
//#else
import net.irisshaders.iris.layer.OuterWrappedRenderType;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import traben.entity_texture_features.utils.ETFRenderLayerWithTexture;
import traben.entity_texture_features.utils.ETFWrappedRenderType;

import java.util.Optional;


/**
 * Required in case Iris wraps an instance of {@link ETFRenderLayerWithTexture}
 */
@Pseudo
@Mixin(value = OuterWrappedRenderType.class)
public abstract class MixinOuterWrappedRenderType implements ETFRenderLayerWithTexture, ETFWrappedRenderType {


    @Shadow
            //#if !FABRIC && MC < 12100
            //$$ (remap = false)
            //#endif
    public abstract RenderType unwrap();

    @Override
    public Optional<ResourceLocation> etf$getId() {
        if (unwrap() instanceof ETFRenderLayerWithTexture etf)
            return etf.etf$getId();
        return Optional.empty();
    }

    @Override
    public boolean etf$isZOffset() {
        return unwrap() instanceof ETFRenderLayerWithTexture etf && etf.etf$isZOffset();
    }

    @Shadow
            //#if !FABRIC && MC < 1.21
            //$$ (remap = false)
            //#endif
    @Final
    //#if MC >= 1.21.11
    //$$ private net.irisshaders.iris.layer.RenderingWrapper extra;
    //#else
    private net.minecraft.client.renderer.RenderStateShard extra;
    //#endif

    @Override
    public RenderType etf$getWrapped() {
        return unwrap();
    }

    @Override
    public RenderType etf$wrapInstead(RenderType renderType) {
        return OuterWrappedRenderType.wrapExactlyOnce(toString(), renderType, extra);
    }
}
//#endif
