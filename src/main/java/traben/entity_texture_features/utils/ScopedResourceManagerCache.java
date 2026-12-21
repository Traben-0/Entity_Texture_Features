package traben.entity_texture_features.utils;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashMap;
import java.util.Optional;

//TODO a pr added this for a specific scope but, I've generalized it as it can probably be reused in EMF

/** Shares resource handles, including misses, during its defined scope. */
public final class ScopedResourceManagerCache implements AutoCloseable {
    private static final int LIMIT = 256;
    private static final ThreadLocal<ScopedResourceManagerCache> CURRENT = new ThreadLocal<>();

    private final ScopedResourceManagerCache parent;
    private final ResourceManager manager;
    private final HashMap<ResourceLocation, Optional<Resource>> seen = new HashMap<>();

    /**
     * Creates a static thread local instance of this class that will cache all static {@link lookup} calls until closed.
     * Supports nested scopes automatically.
     * Ensure scope is closed.
     *
     * @param manager the cache source.
     */
    public ScopedResourceManagerCache(ResourceManager manager) {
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
        seen.clear();
    }
}
