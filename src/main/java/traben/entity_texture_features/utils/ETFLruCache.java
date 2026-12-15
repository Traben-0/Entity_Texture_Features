package traben.entity_texture_features.utils;

import traben.entity_texture_features.ETF;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class ETFLruCache<X, Y> extends LinkedHashMap<X, Y> {

    /**
     * Every UUID keyed cache, so per entity results can be dropped everywhere at once when the inputs they were
     * computed from change, e.g. when Entity Data Features delivers an entity's server side spawn conditions after
     * the entity was already rendered. Weak references (not a weak set, maps compare by content), so caches belonging
     * to discarded property instances can still be collected.
     */
    private static final List<WeakReference<ETFLruCache<UUID, ?>>> UUID_CACHES = new ArrayList<>();

    /**
     * Removes the entity's entries from every UUID keyed cache.
     */
    public static void removeEntityFromAllCaches(UUID uuid) {
        forEachUUIDCache(cache -> cache.remove(uuid));
    }

    /**
     * Clears every UUID keyed cache.
     */
    public static void clearAllEntityCaches() {
        forEachUUIDCache(Map::clear);
    }

    private static void forEachUUIDCache(Consumer<ETFLruCache<UUID, ?>> action) {
        synchronized (UUID_CACHES) {
            var iterator = UUID_CACHES.iterator();
            while (iterator.hasNext()) {
                var cache = iterator.next().get();
                if (cache == null) {
                    iterator.remove();
                } else {
                    action.accept(cache);
                }
            }
        }
    }

    protected static void registerUUIDCache(ETFLruCache<UUID, ?> cache) {
        synchronized (UUID_CACHES) {
            UUID_CACHES.add(new WeakReference<>(cache));
        }
    }

    final int capacity;

    public ETFLruCache() {
        super(2048, 0.75f, true);
        this.capacity = 2048;
    }

    public ETFLruCache(int capacity) {
        super(capacity, 0.75f, true);
        this.capacity = capacity;
    }

    @Override
    protected boolean removeEldestEntry(final Map.Entry<X, Y> eldest) {
        double sizeModifier = Math.max(1, ETF.config().getConfig().advanced_IncreaseCacheSizeModifier);
        return size() >= capacity * sizeModifier;
    }

    public void removeEntryOnly(X key) {
        remove(key);
    }

    protected Y defaultReturn = null;

    @Override
    public Y get(Object key) {
        return super.getOrDefault(key, defaultReturn);
    }

    public void defaultReturnValue(Y value) {
        defaultReturn = value;
    }

    public static class UUIDBoolean extends ETFLruCache<UUID, Boolean> {
        public UUIDBoolean() {
            defaultReturnValue(false);
            registerUUIDCache(this);
        }
        public UUIDBoolean(int capacity) {
            super(capacity);
            defaultReturnValue(false);
            registerUUIDCache(this);
        }
    }
    public static class UUIDInteger extends ETFLruCache<UUID, Integer> {
        public UUIDInteger() {
            defaultReturnValue(-1);
            registerUUIDCache(this);
        }
        public UUIDInteger(int capacity) {
            super(capacity);
            defaultReturnValue(-1);
            registerUUIDCache(this);
        }
    }
}
