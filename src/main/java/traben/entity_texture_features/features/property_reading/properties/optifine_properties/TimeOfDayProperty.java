package traben.entity_texture_features.features.property_reading.properties.optifine_properties;


import traben.entity_texture_features.compat.edf.ETFSpawnConditions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.LongRangeFromStringArrayProperty;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFEntity;

import java.util.Properties;


public class TimeOfDayProperty extends LongRangeFromStringArrayProperty {


    protected TimeOfDayProperty(Properties properties, int propertyNum) throws RandomPropertyException {
        super(readPropertiesOrThrow(properties, propertyNum, "dayTime"));
    }

    public static TimeOfDayProperty getPropertyOrNull(Properties properties, int propertyNum) {
        try {
            return new TimeOfDayProperty(properties, propertyNum);
        } catch (RandomPropertyException e) {
            return null;
        }
    }


    @Nullable
    @Override
    protected Long getRangeValueFromEntity(ETFEntityRenderState entity) {
        if (entity.world() != null)
            //#if MC >= 26.1
            //$$ return entity.world().getOverworldClockTime() % 24000;
            //#else
            return entity.world().getDayTime() % 24000;
            //#endif
        return null;
    }


    @Override
    public @NotNull String[] getPropertyIds() {
        return new String[]{"dayTime"};
    }

    @Override
    protected @Nullable Boolean testSpawnConditions(ETFEntityRenderState entity, ETFSpawnConditions conditions) {
        Long dayTime = conditions.dayTime();
        return dayTime == null ? null : testValue(dayTime % 24000);
    }
}
