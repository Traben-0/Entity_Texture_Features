package traben.entity_texture_features.utils;

import net.minecraft.client.renderer.RenderType;

/**
 * A render type that another mod has wrapped around the original, e.g. Iris while a shader pack is active.
 */
public interface ETFWrappedRenderType {

    RenderType etf$getWrapped();
    RenderType etf$wrapInstead(RenderType renderType);
}
