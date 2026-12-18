package traben.entity_texture_features.compat.edf;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import traben.entity_data_features.api.EDFAccess;
import traben.entity_data_features.api.EDFApi;
import traben.entity_data_features.api.EDFFeature;
import traben.entity_data_features.api.EDFListener;
import traben.entity_data_features.api.EDFSnapshot;
import traben.entity_data_features.api.EDFSyncStatus;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.ETFApi;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFLruCache;
import traben.tconfig.gui.entries.TConfigEntryBoolean;
import traben.tconfig.gui.entries.TConfigEntryCategory;
import traben.tconfig.gui.entries.TConfigEntryText;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The only ETF class that references Entity Data Features, only ever loaded through {@link ETFDataSync} after EDF
 * was confirmed present.
 */
final class EDFBridge {

    private EDFBridge() {
    }

    private static boolean listenerRegistered = false;

    private static final EDFListener LISTENER = new EDFListener() {
        @Override
        public void onEntitySnapshot(UUID entityUuid, EDFSnapshot snapshot) {
            // usually arrives before the entity, but entities the client already tracked when syncing began get
            // theirs late, drop whatever ETF decided for them without it
            ETFLruCache.removeEntityFromAllCaches(entityUuid);
        }

        @Override
        public void onEntityNbt(UUID entityUuid) {
            // usually arrives before the entity, but also whenever its whitelisted NBT changes
            ETFLruCache.removeEntityFromAllCaches(entityUuid);
        }

        @Override
        public void onBlockEntityData(String dimension, long pos, EDFSnapshot snapshot, String name) {
            // block entity data is always requested after ETF first saw the block entity, so it always arrives late
            dropBlockEntityResults(dimension, pos);
        }

        @Override
        public void onBlockEntityRemoved(String dimension, long pos) {
            // ETF identifies block entities by position and state, a new one placed there would otherwise inherit
            // the results computed from this one's data, and never ask EDF about itself
            dropBlockEntityResults(dimension, pos);
        }

        private void dropBlockEntityResults(String dimension, long pos) {
            var level = Minecraft.getInstance().level;
            if (level == null || !dimension.equals(dimensionId(level))) return;
            var blockEntity = level.getBlockEntity(BlockPos.of(pos));
            if (blockEntity != null) {
                ETFLruCache.removeEntityFromAllCaches(ETFApi.getUUIDForBlockEntity(blockEntity));
            }
        }

        @Override
        public void onStatusChanged(EDFSyncStatus status) {
            // the available data changed wholesale, e.g. joined a server or the user toggled a setting
            ETFLruCache.clearAllEntityCaches();
        }
    };

    private static void ensureListener() {
        if (listenerRegistered || !EDFApi.isReady()) return;
        listenerRegistered = true;
        EDFApi.get().addListener(LISTENER);
    }

    static void requestFeatures() {
        // EDF may initialize after ETF, until it is ready requests would be dropped, the next reload retries
        if (!EDFApi.isReady()) return;
        ensureListener();

        var config = ETF.config().getConfig();
        // EMF tests its random model rules and nbt() animations with ETF's properties, whatever ETF's texture
        // settings are, so they need the data even when ETF's custom textures are off
        boolean emf = ETF.isThisModLoaded("entity_model_features"); //TODO probably move to EMF if it ever needs its own EDF integration
        Set<EDFFeature> features = EnumSet.noneOf(EDFFeature.class);
        if (emf || config.enableCustomTextures) {
            features.add(EDFFeature.SPAWN_CONDITIONS);
            features.add(EDFFeature.ENTITY_NBT);
            if (emf || config.enableCustomBlockEntities) {
                features.add(EDFFeature.BLOCK_ENTITY_SPAWN_CONDITIONS);
                features.add(EDFFeature.BLOCK_ENTITY_NAMES);
            }
        }
        EDFApi.get().requestFeatures(ETF.MOD_ID, features);
    }

    // building an entity type's id string on every property test would be wasteful
    private static final Map<EntityType<?>, String> ENTITY_TYPE_IDS = new IdentityHashMap<>();

    static void subscribeEntityNbt(EntityType<?> type, Set<String> topLevelKeys) {
        var edf = EDFApi.get();
        Set<String> serverKeys = edf.getServerEntityNbtKeys();
        if (serverKeys.isEmpty()) return;
        for (String key : topLevelKeys) {
            if (serverKeys.contains(key)) {
                edf.subscribeEntityNbt(ENTITY_TYPE_IDS.computeIfAbsent(type, t -> EntityType.getKey(t).toString()));
                return;
            }
        }
    }

    static void mergeServerNbt(UUID entityUuid, CompoundTag clientNbt) {
        ensureListener();
        if (!(EDFApi.get().getEntityNbt(entityUuid) instanceof CompoundTag serverNbt)) return;
        // EDF's tag is shared, its values are only read by the nbt property, never modified
        for (String key :
                //#if MC >= 12105
                serverNbt.keySet()
                //#else
                //$$ serverNbt.getAllKeys()
                //#endif
        ) {
            var value = serverNbt.get(key);
            if (value != null) clientNbt.put(key, value);
        }
    }

    // the name property can ask about every block entity each frame, so the level's id string is built once
    private static WeakReference<Level> lastLevel = new WeakReference<>(null);
    private static String lastDimensionId = "";

    private static String dimensionId(Level level) {
        if (lastLevel.get() != level) {
            lastDimensionId = level.dimension().location().toString();
            lastLevel = new WeakReference<>(level);
        }
        return lastDimensionId;
    }

    static @Nullable ETFSpawnConditions getSpawnConditions(ETFEntityRenderState entity) {
        ensureListener();
        EDFSnapshot snapshot;
        if (entity.isBlockEntity()) {
            Level level = entity.world();
            BlockPos pos = entity.blockPos();
            if (level == null || pos == null) return null;
            snapshot = EDFApi.get().getBlockEntitySnapshot(dimensionId(level), pos.asLong());
        } else {
            snapshot = EDFApi.get().getEntitySnapshot(entity.uuid());
        }
        return snapshot == null || snapshot.isEmpty() ? null : new ETFSpawnConditions(snapshot.fields());
    }

    static @Nullable String getBlockEntityName(ETFEntityRenderState blockEntity) {
        ensureListener();
        Level level = blockEntity.world();
        BlockPos pos = blockEntity.blockPos();
        if (level == null || pos == null) return null;
        return EDFApi.get().getBlockEntityName(dimensionId(level), pos.asLong());
    }

    static boolean isSpawnConditionSyncActive() {
        return EDFApi.get().isFeatureActive(EDFFeature.SPAWN_CONDITIONS);
    }

    /**
     * The settings live in EDF's own config (global, with per server overrides), shared by ETF, EMF and ESF, ETF's
     * screen only edits them. The values are written when the screen saves, like ETF's own settings.
     * <p>
     * In a world, the "this server only" toggle picks which of the two the feature toggles show and edit. Turning it
     * on gives the server its own copy of every feature setting, turning it off deletes that copy.
     */
    static TConfigEntryCategory createConfigCategory() {
        var access = EDFApi.get();
        var category = new TConfigEntryCategory("config.entity_texture_features.edf.title", "config.entity_texture_features.edf.tooltip");
        category.add(new TConfigEntryText(
                switch (access.getStatus()) {
                    case ACTIVE -> "config.entity_texture_features.edf.status.active";
                    case INACTIVE -> "config.entity_texture_features.edf.status.inactive";
                    case SERVER_MISSING -> "config.entity_texture_features.edf.status.server_missing";
                    case CONNECTING -> "config.entity_texture_features.edf.status.connecting";
                    case NOT_CONNECTED -> "config.entity_texture_features.edf.status.not_connected";
                },
                serverInfoTooltip(access)
        ));

        boolean inWorld = access.getStatus() != EDFSyncStatus.NOT_CONNECTED;
        // the toggle's live (unsaved) value, the feature toggles read and write the settings it points at
        boolean[] serverOnly = {inWorld && hasServerOverrides()};

        List<TConfigEntryBoolean> featureEntries = new ArrayList<>();
        if (inWorld) {
            // added before the features so it saves first: the features then save into the settings it just set up
            category.add(new TConfigEntryBoolean("config.entity_texture_features.edf.server_only",
                    "config.entity_texture_features.edf.server_only.tooltip",
                    EDFBridge::hasServerOverrides,
                    enabled -> {
                        var edf = EDFApi.get();
                        for (EDFFeature feature : EDFFeature.values()) {
                            // copy the current values, the features then save over any the user changed
                            edf.setFeatureEnabledForCurrentServer(feature, enabled ? edf.isFeatureEnabledByUser(feature) : null);
                        }
                    },
                    false).setWidgetListener(enabled -> {
                serverOnly[0] = enabled;
                featureEntries.forEach(TConfigEntryBoolean::reloadFromGetter);
            }));
        }

        for (EDFFeature feature : EDFFeature.values()) {
            String key = "config.entity_texture_features.edf.feature." + feature.id();
            var entry = new TConfigEntryBoolean(key, key + ".tooltip",
                    () -> serverOnly[0] ? EDFApi.get().isFeatureEnabledByUser(feature) : EDFApi.get().isFeatureEnabledGlobally(feature),
                    enabled -> {
                        if (serverOnly[0]) {
                            EDFApi.get().setFeatureEnabledForCurrentServer(feature, enabled);
                        } else {
                            EDFApi.get().setFeatureEnabledGlobally(feature, enabled);
                        }
                    },
                    true);
            featureEntries.add(entry);
            category.add(entry);
        }
        return category;
    }

    /**
     * Lists what the server's hello allowed, the features and the whitelisted top level entity NBT keys, or explains
     * why there is no server response to describe.
     */
    private static Component serverInfoTooltip(EDFAccess access) {
        switch (access.getStatus()) {
            case SERVER_MISSING -> {
                return Component.translatable("config.entity_texture_features.edf.server_info.server_missing");
            }
            case CONNECTING -> {
                return Component.translatable("config.entity_texture_features.edf.server_info.connecting");
            }
            case NOT_CONNECTED -> {
                return Component.translatable("config.entity_texture_features.edf.server_info.not_connected");
            }
            default -> {
            }
        }

        var tooltip = Component.translatable("config.entity_texture_features.edf.server_info.features");
        boolean anyFeature = false;
        for (EDFFeature feature : EDFFeature.values()) {
            if (!access.isFeatureAllowedByServer(feature)) continue;
            anyFeature = true;
            tooltip.append("\n - ").append(Component.translatable("config.entity_texture_features.edf.feature." + feature.id()));
        }
        if (!anyFeature) tooltip.append("\n - ").append(Component.translatable("config.entity_texture_features.edf.server_info.none"));

        tooltip.append("\n\n").append(Component.translatable("config.entity_texture_features.edf.server_info.nbt"));
        Set<String> nbtKeys = access.getServerEntityNbtKeys();
        if (nbtKeys.isEmpty()) {
            tooltip.append("\n - ").append(Component.translatable("config.entity_texture_features.edf.server_info.none"));
        } else {
            nbtKeys.stream().sorted().forEach(key -> tooltip.append("\n - " + key));
        }
        return tooltip.append("\n").append(Component.translatable("config.entity_texture_features.edf.server_info.command"));
    }

    private static boolean hasServerOverrides() {
        var edf = EDFApi.get();
        for (EDFFeature feature : EDFFeature.values()) {
            if (edf.getFeatureOverrideForCurrentServer(feature) != null) return true;
        }
        return false;
    }
}
