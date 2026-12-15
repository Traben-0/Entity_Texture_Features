package traben.entity_texture_features.features.property_reading.properties.etf_properties;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.compat.edf.ETFDataSync;
import traben.entity_texture_features.compat.edf.ETFSpawnConditions;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.StringArrayOrRegexProperty;
import traben.entity_texture_features.features.state.ETFEntityRenderState;

import java.util.Properties;

/**
 * Why the entity spawned, e.g. "natural", "spawner", "breeding", "spawn_egg", "structure", or "unknown" (spawned
 * before the server had Entity Data Features, or by a path that doesn't report a reason).
 * <p>
 * Only the server knows this, so the property only works with Entity Data Features installed on both sides, without
 * it the value is missing and the property never matches.
 */
public class SpawnReasonProperty extends StringArrayOrRegexProperty {

    protected SpawnReasonProperty(Properties properties, int propertyNum) throws RandomPropertyException {
        super(readPropertiesOrThrow(properties, propertyNum, "spawnReason", "spawnReasons"));
    }

    public static SpawnReasonProperty getPropertyOrNull(Properties properties, int propertyNum) {
        try {
            return new SpawnReasonProperty(properties, propertyNum);
        } catch (RandomPropertyException e) {
            return null;
        }
    }

    @Override
    protected boolean shouldForceLowerCaseCheck() {
        return true;
    }

    @Override
    protected @Nullable String getValueFromEntity(ETFEntityRenderState entity) {
        // the spawn reason never changes, so read it from the server data even if this property was set to update
        ETFSpawnConditions conditions = ETFDataSync.getSpawnConditions(entity);
        return conditions == null ? null : conditions.spawnReason();
    }

    @Override
    protected @Nullable Boolean testSpawnConditions(ETFEntityRenderState entity, ETFSpawnConditions conditions) {
        String reason = conditions.spawnReason();
        // testValue already lower cases, see shouldForceLowerCaseCheck()
        return reason == null ? null : testValue(reason);
    }

    @Override
    public @NotNull String[] getPropertyIds() {
        return new String[]{"spawnReason", "spawnReasons"};
    }
}
