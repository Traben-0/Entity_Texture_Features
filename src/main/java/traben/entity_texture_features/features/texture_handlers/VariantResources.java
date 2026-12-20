package traben.entity_texture_features.features.texture_handlers;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashMap;
import java.util.Optional;

/** Shares resource handles, including misses, only while constructing one variator. */
public final class VariantResources implements AutoCloseable {
    private static final int LIMIT = 256;
    private static final ThreadLocal<VariantResources> CURRENT = new ThreadLocal<>();

    private final VariantResources parent;
    private final ResourceManager manager;
    private final HashMap<ResourceLocation, Optional<Resource>> seen = new HashMap<>();

    VariantResources(ResourceManager manager) {
        this.manager = manager;
        parent = CURRENT.get();
        CURRENT.set(this);
    }

    public static Optional<Resource> lookup(ResourceManager manager, ResourceLocation id) {
        var scope = CURRENT.get();
        if (scope == null || scope.manager != manager) return manager.getResource(id);

        var hit = scope.seen.get(id);
        if (hit != null) return hit;

        // A pack lookup can re-enter ETF. Do not compute inside a map callback.
        var value = manager.getResource(id);
        if (scope.seen.size() < LIMIT) scope.seen.put(id, value);
        return value;
    }

    @Override
    public void close() {
        if (parent == null) CURRENT.remove();
        else CURRENT.set(parent);
    }
}
