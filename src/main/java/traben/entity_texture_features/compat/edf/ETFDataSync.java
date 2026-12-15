package traben.entity_texture_features.compat.edf;

import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.tconfig.gui.entries.TConfigEntryCategory;

/**
 * ETF's side of the optional Entity Data Features (EDF) connection, EDF syncs server side data (currently spawn
 * conditions and block entity names) to the client.
 * <p>
 * This class never references EDF, it is safe to call whether or not EDF is installed. Every EDF reference lives in
 * {@link EDFBridge}, which is only class-loaded once EDF is confirmed present.
 * <p>
 * EMF and ESF will need their own copy of this bridge pattern: EMF to request {@code SPAWN_CONDITIONS} for its own
 * random model properties (sharing ETF's results where it already defers to ETF's property code), ESF for the
 * planned {@code SOUND_SOURCES} feature.
 */
public final class ETFDataSync {

    public static final String EDF_MOD_ID = "entity_data_features";

    private static Boolean present = null;

    private ETFDataSync() {
    }

    /**
     * @return true if EDF is installed on this client (whether or not the current server has it)
     */
    public static boolean isEDFPresent() {
        if (present == null) {
            boolean found;
            try {
                found = ETF.isThisModLoaded(EDF_MOD_ID)
                        && Class.forName("traben.entity_data_features.api.EDFApi", false, ETFDataSync.class.getClassLoader()) != null;
            } catch (Throwable e) {
                found = false;
            }
            present = found;
        }
        return present;
    }

    /**
     * Tells EDF which features ETF currently needs, based on ETF's config. Called on every resource reload (which
     * includes game start, after every mod initialized) and when ETF's config changes.
     */
    public static void refreshRequests() {
        if (!isEDFPresent()) return;
        try {
            EDFBridge.requestFeatures();
        } catch (Throwable e) {
            disable(e);
        }
    }

    /**
     * @return the spawn conditions the server recorded for this entity or block entity, or null if unavailable (no
     * EDF, server without EDF, user disabled it, or not received yet), in which case properties test the live world
     */
    public static @Nullable ETFSpawnConditions getSpawnConditions(ETFEntityRenderState entity) {
        if (entity == null || !isEDFPresent()) return null;
        try {
            return EDFBridge.getSpawnConditions(entity);
        } catch (Throwable e) {
            disable(e);
            return null;
        }
    }

    /**
     * @return a block entity's custom name as the server knows it (clients aren't told most block entity names), or
     * null if unavailable or unnamed
     */
    public static @Nullable String getBlockEntityName(ETFEntityRenderState blockEntity) {
        if (blockEntity == null || !blockEntity.isBlockEntity() || !isEDFPresent()) return null;
        try {
            return EDFBridge.getBlockEntityName(blockEntity);
        } catch (Throwable e) {
            disable(e);
            return null;
        }
    }

    /**
     * @return whether the server provides spawn conditions right now, for display
     */
    public static boolean isSpawnConditionSyncActive() {
        if (!isEDFPresent()) return false;
        try {
            return EDFBridge.isSpawnConditionSyncActive();
        } catch (Throwable e) {
            disable(e);
            return false;
        }
    }

    /**
     * @return ETF's config screen category for EDF's settings, or null without EDF
     */
    public static @Nullable TConfigEntryCategory getConfigCategory() {
        if (!isEDFPresent()) return null;
        try {
            return EDFBridge.createConfigCategory();
        } catch (Throwable e) {
            disable(e);
            return new TConfigEntryCategory("config.entity_texture_features.edf.title", "config.entity_texture_features.edf.tooltip");
        }
    }

    /**
     * An incompatible EDF version (e.g. an older API missing a method) must never break ETF, stop using it.
     */
    private static void disable(Throwable e) {
        present = false;
        ETF.LOGGER.error("[ETF] Entity Data Features integration failed, disabling it. Is EDF up to date?", e);
    }
}
