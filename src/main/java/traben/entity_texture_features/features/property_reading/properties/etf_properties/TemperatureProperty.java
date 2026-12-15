package traben.entity_texture_features.features.property_reading.properties.etf_properties;


import traben.entity_texture_features.compat.edf.ETFSpawnConditions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.FloatRangeFromStringArrayProperty;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFEntity;

import java.util.Properties;

public class TemperatureProperty extends FloatRangeFromStringArrayProperty {


    protected TemperatureProperty(Properties properties, int propertyNum) throws RandomPropertyException {
        super(readPropertiesOrThrow(properties, propertyNum, "temperature"));
    }

    public static TemperatureProperty getPropertyOrNull(Properties properties, int propertyNum) {
        try {
            return new TemperatureProperty(properties, propertyNum);
        } catch (RandomPropertyException e) {
            return null;
        }
    }

    @Nullable
    @Override
    protected Float getRangeValueFromEntity(ETFEntityRenderState entity) {
        if (entity == null) return null;

        var level = entity.world();
        if (level == null) return null;

        var biome = level.getBiome(entity.blockPos());
        return biome.value().getHeightAdjustedTemperature(entity.blockPos()
            //#if MC >= 12103
            , entity.world().getSeaLevel()
            //#endif
        );
    }


    @Override
    public @NotNull String[] getPropertyIds() {
        return new String[]{"temperature"};
    }

    @Override
    protected @Nullable Boolean testSpawnConditions(ETFEntityRenderState entity, ETFSpawnConditions conditions) {
        Float temperature = conditions.temperature();
        return temperature == null ? null : testValue(temperature);
    }
}
