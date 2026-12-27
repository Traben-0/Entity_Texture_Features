package traben.entity_texture_features.features.texture_handlers;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * From 26.3 paletted textures, such as armor trims, are no longer atlas sprites with their own name, they are instead
 * baked into slots of a shared dynamic atlas by the PalettedTextureManager, and the handle used to render them only knows
 * that atlas and its slot coordinates.
 * <p>
 * This records which base texture and palette each handle was created from, so that it can be resolved back to the
 * same texture identifier ETF used for the atlas sprite of older versions, e.g.
 * {@code textures/trims/entity/humanoid/coast_gold.png}, keeping resource pack paths consistent across versions.
 */
public final class ETFPalettedTextures {

    private static final Map<Object, ResourceLocation> HANDLE_TEXTURES = new ConcurrentHashMap<>();

    private ETFPalettedTextures() {
    }

    /**
     * @param handle      the handle returned by the PalettedTextureManager
     * @param baseTexture the base texture id, without the "textures/" prefix or ".png" suffix, e.g. "minecraft:trims/entity/humanoid/coast"
     * @param paletteId   the palette id, e.g. "minecraft:trim/gold" or "minecraft:trim/gold_darker"
     */
    public static void register(Object handle, ResourceLocation baseTexture, ResourceLocation paletteId) {
        String palettePath = paletteId.getPath();
        String paletteName = palettePath.substring(palettePath.lastIndexOf('/') + 1);
        HANDLE_TEXTURES.put(handle, ETFUtils2.res(baseTexture.getNamespace(),
                "textures/" + baseTexture.getPath() + "_" + paletteName + ".png"));    }

    public static @Nullable ResourceLocation getTexture(Object handle) {
        return HANDLE_TEXTURES.get(handle);
    }

    public static void clear() {
        HANDLE_TEXTURES.clear();
    }
}
