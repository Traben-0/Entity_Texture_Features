package traben.entity_texture_features.mixin.mixins.submit;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 12109 && MC < 26.2
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import traben.entity_texture_features.features.state.ETFState;

/**
 * Fixes entityRenderLayerOverride.
 * Because from 1.21.9 until 26.2, models are rendered in batches grouped by render type, and the buffer for each batch is
 * fetched before any entity's state is mounted, so the override applied there never applies.
 * 26.2+ fetches the buffer per model, so it is handled there instead.
 */
@Mixin(SubmitNodeCollection.class)
public class Mixin_SubmitNodeCollection_RenderLayerOverride {

    @ModifyVariable(method = "submitModel", at = @At(value = "HEAD"), argsOnly = true)
    private RenderType etf$overrideModelRenderLayer(RenderType value) {
        return ETFState.modifyRenderLayerIfRequired(value);
    }

    @ModifyVariable(method = "submitModelPart", at = @At(value = "HEAD"), argsOnly = true)
    private RenderType etf$overrideModelPartRenderLayer(RenderType value) {
        return ETFState.modifyRenderLayerIfRequired(value);
    }
}
//#else
//$$ @Mixin(traben.entity_texture_features.mixin.CancelTarget.class)
//$$ public interface Mixin_SubmitNodeCollection_RenderLayerOverride { }
//#endif
