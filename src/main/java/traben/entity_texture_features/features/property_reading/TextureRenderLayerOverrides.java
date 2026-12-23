package traben.entity_texture_features.features.property_reading;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.config.ETFConfig.RenderLayerOverride;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Render layer overrides set by the {@code entityRenderLayerOverride} property.
 * <p>
 * These are stored per texture, not per entity, as an entity can render several textures that each need their own layer.
 * E.g. {@code creeper.properties} must not affect the charged creeper's {@code creeper_armor.png}, and vice versa.
 */
public class TextureRenderLayerOverrides {

    private final Map<ResourceLocation, RenderLayerOverride> overrides = new ConcurrentHashMap<>();

    /**
     * Reads the override, if there is one, from the properties file belonging to this texture.
     */
    public void readFrom(@NotNull Properties props, @NotNull ResourceLocation texture) {
        String layer = props.getProperty("entityRenderLayerOverride");
        if (layer == null) return;
        switch (layer) {
            case "translucent" -> overrides.put(texture, RenderLayerOverride.TRANSLUCENT);
            case "translucent_cull" -> overrides.put(texture, RenderLayerOverride.TRANSLUCENT_CULL);
            case "end_portal" -> overrides.put(texture, RenderLayerOverride.END);
            case "outline" -> overrides.put(texture, RenderLayerOverride.OUTLINE);
            default -> { }
        }
    }

    /**
     * Gives a texture the override of the texture it is rendered in place of, e.g. variants, unless it has its own.
     */
    public void inherit(@NotNull ResourceLocation from, @NotNull ResourceLocation to) {
        if (overrides.isEmpty() || from.equals(to)) return;
        RenderLayerOverride layer = overrides.get(from);
        if (layer != null) overrides.putIfAbsent(to, layer);
    }

    public @Nullable RenderLayerOverride get(@NotNull ResourceLocation texture) {
        return overrides.isEmpty() ? null : overrides.get(texture);
    }

    public boolean isEmpty() {
        return overrides.isEmpty();
    }
}
