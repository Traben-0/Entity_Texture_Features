package traben.entity_texture_features.features.property_reading.properties.generic_properties;


import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETFException;
import traben.entity_texture_features.features.property_reading.PropertiesRandomProvider;
import traben.entity_texture_features.features.property_reading.properties.RandomProperty;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFEntity;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.*;
import java.util.regex.Pattern;


/**
 * A simpler implementation of {@link NumberRangeFromStringArrayProperty} utilizing an Integer set containing all valid
 * integers for property.<p>
 * I.E. a property of  "1-4 8-10" would have an internal set here of {1,2,3,4,8,9,10}
 * instead of parsing the ranges each time
 * <p>
 * also holding some static methods used by {@link PropertiesRandomProvider}
 */
public abstract class SimpleIntegerArrayProperty extends RandomProperty {


    private final Set<Integer> ARRAY;

    protected SimpleIntegerArrayProperty(Integer[] array) throws RandomPropertyException {
        if (array == null || array.length == 0)
            throw new RandomPropertyException(getPropertyId() + " property was broken");
        ARRAY = new HashSet<>(List.of(array));
    }

    @Nullable
    public static Integer[] getGenericIntegerSplitWithRanges(Properties props, int num, String... propertyNames) {
        if (propertyNames.length == 0)
            throw new IllegalArgumentException("propertyNames is empty in IntegerArrayProperty");
        for (String propertyName :
                propertyNames) {
            if (propertyName != null && !propertyName.isBlank() && props.containsKey(propertyName + "." + num)) {
                String dataFromProps = props.getProperty(propertyName + "." + num).strip().replaceAll("[)(]", "");
                ArrayList<Integer> integers = new ArrayList<>();
                for (String data : dataFromProps.split("\\s+")) {
                    // check if range
                    data = data.strip();
                    if (!data.replaceAll("\\D", "").isEmpty()) {
                        try {
                            if (data.contains("-")) {
                                integers.addAll(Arrays.asList(getIntRange(data).getAllWithinRangeAsList()));
                            } else {
                                integers.add(Integer.parseInt(data.replaceAll("\\D", "")));
                            }
                        } catch (NumberFormatException e) {
                            ETFUtils2.logWarn("properties files number error in " + propertyName + " category");
                            return null;
                        }
                    }
                }
                return integers.toArray(new Integer[0]);
            }
        }
        return null;
    }

    private static final Pattern RANGE_PATTERN = Pattern.compile("(\\d+|-\\d+)-(\\d+|-\\d+)");

    public static IntRange getIntRange(String rawRange) {
        // assume rawRange =  "20-56"  but can be "-64-56", "-30--10"  or "-14"
        String numberOnlyString = rawRange.trim().replaceAll("[^0-9-]", "");
        try {
            if (RANGE_PATTERN.matcher(numberOnlyString).matches()) {
                String[] str = numberOnlyString.split("(?<!^|-)-");
                int small = Integer.parseInt(str[0]);
                int large = Integer.parseInt(str[1]);
                return new IntRange(small, large);
            } else {
                int single = Integer.parseInt(numberOnlyString);
                return new IntRange(single, single);
            }
        } catch (Exception e) {
            ETFUtils2.logError("Error parsing range: " + rawRange);
            throw new ETFException("Error parsing range: " + rawRange, e);
        }
    }


    @Override
    public boolean testEntityInternal(ETFEntityRenderState entity) {
        return testValue(getValueFromEntity(entity));
    }

    /**
     * Tests a value as found on the entity, also used to test values from spawn conditions.
     */
    protected boolean testValue(int entityInteger) {
        return ARRAY.contains(entityInteger);
    }

    protected abstract int getValueFromEntity(ETFEntityRenderState entity);

    @Override
    protected String getPrintableRuleInfo() {
        return String.valueOf(ARRAY);
    }

    public static class IntRange {
        private final int lower;
        private final int higher;

        public IntRange(int left, int right) {
            if (left > right) {
                higher = left;
                lower = right;
            } else {
                higher = right;
                lower = left;
            }
        }

        public boolean isWithinRange(int value) {
            return value >= getLower() && value <= getHigher();
        }

        public Integer[] getAllWithinRangeAsList() {
            if (lower == higher) {
                return new Integer[]{lower};
            }

            List<Integer> builder = new ArrayList<>();
            for (int i = lower; i <= higher; i++) {
                builder.add(i);
            }
            return builder.toArray(new Integer[0]);
        }

        public int getLower() {
            return lower;
        }

        public int getHigher() {
            return higher;
        }
    }
}
