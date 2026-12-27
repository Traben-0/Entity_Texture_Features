package traben.entity_texture_features.features.texture_handlers;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.ETFApi;
import traben.entity_texture_features.config.ETFConfig;
import traben.entity_texture_features.features.ETFManager;
import traben.entity_texture_features.features.property_reading.PropertiesRandomProvider;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.features.state.ETFState;
import traben.entity_texture_features.utils.ETFLruCache;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.*;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import traben.entity_texture_features.utils.ScopedResourceManagerCache;

public abstract class ETFTextureVariator {


    public static @NotNull ETFTextureVariator of(@NotNull final ResourceLocation vanillaIdentifier) {
        try (var ignored = new ScopedResourceManagerCache(Minecraft.getInstance().getResourceManager())) {
            ETFApi.ETFVariantSuffixProvider variantProvider = ETFApi.ETFVariantSuffixProvider.getVariantProviderOrNull(
                    ETFUtils2.replaceIdentifier(vanillaIdentifier, ".png", ".properties"),
                    vanillaIdentifier, "skins", "textures");
            if (variantProvider != null) {
                return new ETFTextureMultiple(vanillaIdentifier, variantProvider);
            }
            return new ETFTextureSingleton(vanillaIdentifier);
        }
    }

    public ETFTexture getVariantOf(@NotNull ETFEntityRenderState entity) {
        final ETFTexture variantOfInternal = getVariantOfInternal(entity);
        logDebugMessageIfNeeded(variantOfInternal, entity);
        return variantOfInternal;
    }

    private void logDebugMessageIfNeeded(ETFTexture variant, ETFEntityRenderState entity) {
        if (ETFManager.getInstance().ENTITY_DEBUG != null && ETFManager.getInstance().ENTITY_DEBUG.equals(entity.uuid())) {
            boolean inChat = ETF.config().getConfig().debugLoggingMode == ETFConfig.DebugLogMode.Chat;
            ETFUtils2.logMessage(
                    "\n§e-----------ETF Debug Printout-------------§r" +
                            "\n" + ETFManager.getInstance().getGeneralPrintout() +
                            "\n§eEntity:§r" +
                            "\n§6 - type:§r " + (entity.entityType() != null ? entity.entityType().getDescriptionId() : null) +
                            "\n§6 - texture:§r " + variant +
                            "\n§6 - can_update_variant:§r " + (this instanceof ETFTextureMultiple multi && multi.suffixProvider.entityCanUpdate(entity.uuid())) +
//                            "\n§6 - last matching rule:§r " + ETFManager.getInstance().LAST_MET_RULE_INDEX.getInt(entity.etf$getUuid()) +
                            "\n" + getVanillaVariantDetails() +
                            "\n" + getPrintout() +
                            "\n§e----------------------------------------§r"
                    , inChat);
            ETFManager.getInstance().ENTITY_DEBUG = null;
        }
    }

    private String getVanillaVariantDetails() {
        ResourceLocation vanilla = getVanillaIdentifier();
        if (vanilla == null) return "§aProperty locations: NULL§r";
        ResourceLocation property = ETFUtils2.replaceIdentifier(vanilla, ".png", ".properties");
        if (property == null) return "§aProperty locations: NULL§r";

        ResourceLocation optifine = ETFDirectory.getIdentifierAsDirectory(property, ETFDirectory.OPTIFINE);
        ResourceLocation optifineOld = ETFDirectory.getIdentifierAsDirectory(property, ETFDirectory.OLD_OPTIFINE);
        ResourceLocation etf = ETFDirectory.getIdentifierAsDirectory(property, ETFDirectory.ETF);

        return "§aProperty locations:§r" +
                "\n§2 - regular:§r " + property +
                "\n§2 - etf:§r " + etf +
                "\n§2 - optifine:§r " + optifine +
                "\n§2 - optifine_old:§r " + optifineOld;
    }


    public abstract String getPrintout();

    protected abstract @NotNull ETFTexture getVariantOfInternal(@NotNull ETFEntityRenderState entity);

    protected abstract ResourceLocation getVanillaIdentifier();

    public static class ETFTextureSingleton extends ETFTextureVariator {
        private final ETFTexture self;
        private final ResourceLocation vanillaIdentifier;

        public ETFTextureSingleton(ResourceLocation singletonId) {
            vanillaIdentifier = singletonId;
            self = ETFManager.getInstance().getETFTextureNoVariation(singletonId);

            if (ETF.config().getConfig().logTextureDataInitialization) {
                ETFUtils2.logMessage("Initializing texture for the first time: " + singletonId);
                ETFUtils2.logMessage(" - no variants for: " + self);
            }
        }


        public @NotNull ETFTexture texture() {
            return self;
        }

        @Override
        protected @NotNull ETFTexture getVariantOfInternal(@NotNull ETFEntityRenderState entity) {
            return self;
        }

        @Override
        protected ResourceLocation getVanillaIdentifier() {
            return vanillaIdentifier;
        }

        public String getPrintout() {
            return "§bTexture: §r" +
                    "\n§3 - base texture:§r " + self.toString() +
                    "\n§3 - variates:§r no"
                    ;
        }
    }

    private static class ETFTextureMultiple extends ETFTextureVariator {

        // Suffix cache and refresh flow, for the timed update frequencies (Slow, Average, Fast):
        //  - Each entity has one update tick every 'delay' ticks, offset by its UUID to spread out the work.
        //  - The first lookup in that tick expires the cached suffix but still returns it. The next lookup re-evaluates.
        //  - The new suffix is stamped with the tick it was evaluated in, so further lookups in the same tick (multiple
        //    render passes, features, or a paused game) reuse it instead of expiring it again.
        //  - Base and feature lookups share an entry, but only a base evaluation updates LAST_SUFFIX_OF_ENTITY.
        private final ETFLruCache<UUID, CachedSuffix> entitySuffixMap = new ETFLruCache<>(500);
        private @Nullable Map<Level, ObservedTick> observedTicks;
        private long tickEpoch;

        final @NotNull ETFApi.ETFVariantSuffixProvider suffixProvider;
        private final @NotNull Map<Integer, ETFTexture> variantMap;
        private final @NotNull ResourceLocation vanillaIdentifier;

        ETFTextureMultiple(@NotNull ResourceLocation vanillaIdentifier, @NotNull ETFApi.ETFVariantSuffixProvider suffixProvider) {
            this.vanillaIdentifier = vanillaIdentifier;
            this.suffixProvider = suffixProvider;

            if (suffixProvider instanceof PropertiesRandomProvider) {
                ((PropertiesRandomProvider) suffixProvider).setOnMeetsRuleHook((entity, rule) -> {
                    if (rule == null) {
                        ETFManager.getInstance().LAST_RULE_INDEX_OF_ENTITY.remove(entity.uuid());
                    } else {
                        ETFManager.getInstance().LAST_RULE_INDEX_OF_ENTITY.put(entity.uuid(), rule.ruleNumber);
                    }
                });
            }
            ResourceLocation directorized = ETF.config().getConfig().optifine_preventBaseTextureInOptifineDirectory
                    ? null : ETFDirectory.getDirectoryVersionOf(vanillaIdentifier);
            ETFTexture vanilla = ETFManager.getInstance().getETFTextureNoVariation(directorized == null ? vanillaIdentifier : directorized);

            variantMap = new HashMap<>() {
                @Override
                public ETFTexture get(final Object key) {
                    return super.getOrDefault(key, vanilla);
                }
            };

            variantMap.put(1, vanilla);
            //variantMap.defaultReturnValue(vanilla);

            boolean logging = ETF.config().getConfig().logTextureDataInitialization;
            if (logging) ETFUtils2.logMessage("Initializing texture for the first time: " + vanillaIdentifier);

            Set<Integer> suffixes = suffixProvider.getAllSuffixes();
            suffixes.remove(0);
            suffixes.remove(1);
            for (int suffix :
                    suffixes) {
                ResourceLocation variant = ETFDirectory.getDirectoryVersionOf(ETFUtils2.addVariantNumberSuffix(vanillaIdentifier, suffix));
                if (logging) ETFUtils2.logMessage(" - looked for variant: " + variant);
                if (variant != null) {
                    variantMap.put(suffix, ETFManager.getInstance().getETFTextureNoVariation(variant));
                } else {
                    if (logging) ETFUtils2.logMessage("   - failed to find variant: " + suffix);
                    variantMap.put(suffix, vanilla);
                }
            }
            var layerOverrides = ETFManager.getInstance().TEXTURE_RENDER_LAYER_OVERRIDES;
            variantMap.values().forEach(variant -> layerOverrides.inherit(vanillaIdentifier, variant.thisIdentifier));

            if (logging) {
                ETFUtils2.logMessage("Final variant map for: " + vanillaIdentifier);
                variantMap.forEach((k, v) -> ETFUtils2.logMessage(" - " + k + " = " + v));
            }
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ETFTextureMultiple that = (ETFTextureMultiple) o;
            return vanillaIdentifier.equals(that.vanillaIdentifier);
        }

        @Override
        public int hashCode() {
            return Objects.hash(vanillaIdentifier);
        }

        public String getPrintout() {
            return "§bTexture: §r" +
                    "\n§3 - base texture:§r " + vanillaIdentifier +
                    "\n§3 - variates:§r yes" +
                    "\n§3 - set by properties:§r " + (suffixProvider instanceof PropertiesRandomProvider) +
                    "\n§3 - variant count:§r " + variantMap.size() +
                    "\n§3 - all suffixes:§r " + variantMap.keySet()
                    ;
        }

        // Stores the suffix, its last timed evaluation stamp, and any pending refresh.
        // A feature lookup can leave a base refresh pending until the base is requested.
        private static final class CachedSuffix {
            final int suffix;
            // Stamp from observeTick(), or 0 if this was not a timed evaluation.
            final long evaluationEpoch;
            // True if a feature lookup evaluated this, meaning LAST_SUFFIX_OF_ENTITY was not updated.
            final boolean evaluatedAsFeature;
            // The next lookup of any kind must re-evaluate.
            boolean suffixRefreshPending;
            // The next base lookup must re-evaluate. Feature lookups can keep using the cached suffix.
            boolean baseRefreshPending;

            CachedSuffix(int suffix, long evaluationEpoch, boolean evaluatedAsFeature) {
                this.suffix = suffix;
                this.evaluationEpoch = evaluationEpoch;
                this.evaluatedAsFeature = evaluatedAsFeature;
            }
        }

        // Tracks the last game time seen for a Level and a stamp for that observation.
        // A server correction can revisit the same game time in the same Level.
        private static final class ObservedTick {
            long tick;
            long epoch;

            ObservedTick(long tick, long epoch) {
                this.tick = tick;
                this.epoch = epoch;
            }
        }

        private long observeTick(Level world, long tick) {
            if (observedTicks == null) observedTicks = new WeakHashMap<>();
            ObservedTick observed = observedTicks.get(world);
            if (observed == null) {
                observed = new ObservedTick(tick, ++tickEpoch);
                observedTicks.put(world, observed);
            } else if (observed.tick != tick) {
                observed.tick = tick;
                observed.epoch = ++tickEpoch;
            }
            return observed.epoch;
        }

        private void checkIfShouldExpireEntity(@NotNull ETFEntityRenderState entity, UUID id, CachedSuffix cached, boolean isNotFeature) {
            if (suffixProvider.entityCanUpdate(id)) {
                var frequency = ETF.config().getConfig().textureUpdateFrequency_V2;
                switch (frequency) {
                    case Never -> {
                    }
                    case Instant -> this.entitySuffixMap.remove(id);
                    default -> {
                        var world = entity.world();
                        if (world == null) return;
                        long tick = world.getGameTime();
                        long epoch = observeTick(world, tick);
                        int delay = frequency.getDelay();
                        // Is this the entity's update tick?
                        if (tick % delay == Math.abs(id.hashCode()) % delay) {
                            if (cached.evaluationEpoch != epoch) {
                                // Not evaluated yet this tick, so it is due a refresh.
                                if (cached.baseRefreshPending) {
                                    // Keep the entry, removing it would also discard the pending base refresh.
                                    cached.suffixRefreshPending = true;
                                } else {
                                    this.entitySuffixMap.remove(id);
                                }
                            } else if (isNotFeature && cached.evaluatedAsFeature) {
                                // Already evaluated this tick, but by a feature. The base still needs its own
                                // evaluation as only that updates LAST_SUFFIX_OF_ENTITY.
                                cached.baseRefreshPending = true;
                            }
                        }
                    }
                }
            }
        }

        @NotNull
        private CachedSuffix cacheSuffix(@NotNull ETFEntityRenderState entity, UUID id, int suffix, boolean isNotFeature) {
            var frequency = ETF.config().getConfig().textureUpdateFrequency_V2;
            if (frequency != ETFConfig.UpdateFrequency.Never && frequency != ETFConfig.UpdateFrequency.Instant
                    && suffixProvider.entityCanUpdate(id)) {
                var world = entity.world();
                if (world != null) {
                    return new CachedSuffix(suffix, observeTick(world, world.getGameTime()), !isNotFeature);
                }
            }
            // 0 never matches an issued epoch
            return new CachedSuffix(suffix, 0, false);
        }

        @Override
        protected @NotNull ETFTexture getVariantOfInternal(@NotNull ETFEntityRenderState entity) {
            ETFManager.TextureSource source = determineTextureSource(entity);
            boolean isNotFeature = source != ETFManager.TextureSource.ENTITY_FEATURE;

            UUID id = entity.uuid();
            CachedSuffix knownSuffix = entitySuffixMap.get(id);
            // Use the cached suffix unless a refresh that applies to this type of lookup is pending.
            if (knownSuffix != null && knownSuffix.suffix != -1
                    && !knownSuffix.suffixRefreshPending
                    && !(isNotFeature && knownSuffix.baseRefreshPending)) {
                checkIfShouldExpireEntity(entity, id, knownSuffix, isNotFeature);
                return variantMap.get(knownSuffix.suffix);
            }

            int newSuffix = determineNewSuffix(entity, source);
            CachedSuffix refreshed = cacheSuffix(entity, id, newSuffix, isNotFeature);
            // A feature evaluation does not satisfy a pending base refresh, so carry it over to the new entry.
            // Skipped if the entry was changed while evaluating, as knownSuffix is then out of date.
            if (!isNotFeature && knownSuffix != null && knownSuffix.baseRefreshPending
                    // Possibly redundant but seems like a good guard
                    && entitySuffixMap.get(id) == knownSuffix) {
                refreshed.baseRefreshPending = true;
            }
            entitySuffixMap.put(id, refreshed);
            return variantMap.get(newSuffix);
        }

        private ETFManager.TextureSource determineTextureSource(@NotNull ETFEntityRenderState entity) {
            if (ETFState.isRenderingFeatures) {
                return ETFManager.TextureSource.ENTITY_FEATURE;
            } else if (entity.isBlockEntity()) {
                return ETFManager.TextureSource.BLOCK_ENTITY;
            } else {
                return ETFManager.TextureSource.ENTITY;
            }
        }

        private int determineNewSuffix(@NotNull ETFEntityRenderState entity, ETFManager.TextureSource source) {
            if (source == ETFManager.TextureSource.ENTITY_FEATURE) {
                if (suffixProvider instanceof PropertiesRandomProvider) {
                    return suffixProvider.getSuffixForETFEntity(entity);
                } else {
                    return getBaseEntitySuffixOrNew(entity);
                }
            } else {
                int newSuffix = suffixProvider.getSuffixForETFEntity(entity);
                ETFManager.getInstance().LAST_SUFFIX_OF_ENTITY.put(entity.uuid(), newSuffix);
                return newSuffix;
            }
        }

        private int getBaseEntitySuffixOrNew(@NotNull ETFEntityRenderState entity) {
            var state = ETFState.state();
            int baseEntitySuffix = state == null ? -1 : // note this needs to refer to the entity set at the render dispatcher cant just used passes state
                    ETFManager.getInstance().LAST_SUFFIX_OF_ENTITY.get(state.uuid());
            if (baseEntitySuffix != -1 && variantMap.containsKey(baseEntitySuffix)) {
                return baseEntitySuffix;
            } else {
                return suffixProvider.getSuffixForETFEntity(entity);
            }
        }

        @Override
        protected @NotNull ResourceLocation getVanillaIdentifier() {
            return vanillaIdentifier;
        }
    }
}
