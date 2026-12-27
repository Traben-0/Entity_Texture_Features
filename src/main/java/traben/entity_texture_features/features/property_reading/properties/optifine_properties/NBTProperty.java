package traben.entity_texture_features.features.property_reading.properties.optifine_properties;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.ETFException;
import traben.entity_texture_features.compat.edf.ETFDataSync;
import traben.entity_texture_features.features.property_reading.properties.RandomProperty;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.SimpleIntegerArrayProperty;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.StringArrayOrRegexProperty;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFEntity;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;

import static traben.entity_texture_features.features.property_reading.properties.generic_properties.StringArrayOrRegexProperty.getStringMatcher_Regex_Pattern_List_Single;

public class NBTProperty extends RandomProperty {

    private final Map<String, NBTTester> NBT_MAP;
    /** the top level keys tested, e.g. "Inventory" for "Inventory.0.id" */
    private final Set<String> topLevelKeys = new HashSet<>();
    private boolean printAll = false;

    private final String prefix;

    protected NBTProperty(Properties properties, int propertyNum, String nbtPrefix) throws RandomPropertyException {
        prefix = nbtPrefix;
        final String keyPrefix = prefix+"." + propertyNum + '.';
        NBT_MAP = new LinkedHashMap<>();
        for (Map.Entry<Object, Object> entry : properties.entrySet()) {
            String key = entry.getKey().toString();//are null keys allowed in properties?
            if (key != null && key.startsWith(keyPrefix)) {
                String nbtName = key.replaceFirst(keyPrefix, "");
                String instruction = entry.getValue().toString().trim()
                        .replace("print_raw:","print:raw:");//old format compat
                if (!nbtName.isBlank() && !instruction.isBlank()) {
                    printAll = printAll || instruction.startsWith("print_all:");

                    NBT_MAP.put(nbtName, NBTTester.of(nbtName, instruction));
                } else {
                    throw new RandomPropertyException("NBT failed, as instruction or nbt name was blank: " + keyPrefix + nbtName + "=" + instruction);
                }
            }
        }
        if (NBT_MAP.isEmpty()) throw new RandomPropertyException("NBT failed as the final testing map was empty");
        for (String nbtName : NBT_MAP.keySet()) {
            int dot = nbtName.indexOf('.');
            topLevelKeys.add(dot == -1 ? nbtName : nbtName.substring(0, dot));
        }
    }

    /**
     * @return the type of the entity whose NBT this property tests, or null if none (block entities)
     */
    protected @Nullable EntityType<?> getNBTEntityType(ETFEntityRenderState entity) {
        return entity.isBlockEntity() ? null : entity.entityType();
    }

    public static NBTProperty getPropertyOrNull(Properties properties, int propertyNum) {
        try {
            return new NBTProperty(properties, propertyNum, "nbt");
        } catch (RandomPropertyException e) {
            return null;
        }
    }

    private static boolean isStringValidInt(String string) {
        try {
            Integer.parseInt(string);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }


    protected @Nullable CompoundTag getEntityNBT(ETFEntityRenderState entity) {
        // might return null, empty, INTENTIONAL_FAILURE, or throw an exception
        return entity.nbt();
    }

    public static final CompoundTag INTENTIONAL_FAILURE = new CompoundTag();

    private static final Set<String> crashMessages = new HashSet<>();
    private boolean nullMessage = true;

    @Override
    protected boolean testEntityInternal(ETFEntityRenderState entity) {
        if (entity == null) {
            if (printAll || nullMessage) { // reduce spam
                nullMessage = false;
                ETFUtils2.logError(prefix + " test failed reading null entity NBT: ");
            }
            return false;
        }

        // if the server syncs any tested key, have it sync them for this entity type, they are merged into the NBT
        ETFDataSync.subscribeEntityNbt(getNBTEntityType(entity), topLevelKeys);

        CompoundTag entityNBT;
        try {
            // return for child property instances
            entityNBT = getEntityNBT(entity);
        }catch (Exception e){
            var crashMessage = e.getMessage();
            if (printAll || !crashMessages.contains(crashMessage)) { // reduce spam
                if (!printAll) crashMessages.add(crashMessage);
                ETFUtils2.logError(prefix + " test crashed reading entity NBT: " + crashMessage);
                e.printStackTrace();
            }
            return false;
        }

        // dont log expected failure unless printing
        if (entityNBT == INTENTIONAL_FAILURE) {
            if (printAll) {
                ETFUtils2.logMessage(prefix+" property [full] print:\n<NBT is missing>");
            }
            return false;
        }

        if (entityNBT == null || entityNBT.isEmpty()) {
            if (printAll) {
                ETFUtils2.logMessage(prefix+" property [full] print:\n<NBT is empty or missing>");
            }
            // log unexpected failure
            ETFUtils2.logError(prefix+" test failed, as could not read entity NBT");
            return false;
        }

        if (printAll) {
            ETFUtils2.logMessage(prefix+" property [full] print:\n" + formatNbtPretty(entityNBT));
            return testAllNBTCases(entityNBT);
        }

        if (entityNBT != lastTestedNBT) {
            lastTestedResult = testAllNBTCases(entityNBT);
            lastTestedNBT = entityNBT;
        }
        return lastTestedResult;
    }

    private CompoundTag lastTestedNBT = null;
    private boolean lastTestedResult = false;

    protected boolean testAllNBTCases(final CompoundTag entityNBT) {
        for (Map.Entry<String, NBTTester> nbtPropertyEntry : NBT_MAP.entrySet()) {
            NBTTester data = nbtPropertyEntry.getValue();
            List<Tag> finalNBTElement = findNBTElements(entityNBT, nbtPropertyEntry.getKey());


            boolean doesTestPass;
            if (finalNBTElement == null) {
                doesTestPass = data.wantsBlank;
            } else {
                boolean found = false;
                for (Tag nbt : finalNBTElement) {
                    if (nbt == null) continue; // skip null elements
                    found = data.tester.apply(nbt);
                    if (found) break;
                }
                doesTestPass = found;
            }

            if (data.print) {
                String printString = finalNBTElement == null
                        ? "<NBT component not found>"
                        : finalNBTElement.stream().map(NBTProperty::getAsString).reduce("", (a,b) -> a + "\n" + b);
                ETFUtils2.logMessage(prefix+" NBT property [single] print data: " + nbtPropertyEntry.getKey() + "=" + printString);
                ETFUtils2.logMessage(prefix+" NBT property [single] print result: " + (data.inverts != doesTestPass));

            }
            //break if test fails
            if (data.inverts == doesTestPass){
                return false;
            }
            //otherwise check further nbt
        }
        return true;
    }

    private static String getAsString(Tag nbt) {
        return
                //#if MC < 12105
                //$$ nbt.getAsString();
                //#else
                nbt.asString().orElseGet(nbt::toString);
                //#endif
    }

    private static Number getAsNumber(NumericTag nbt) {
        return
        //#if MC < 12105
        //$$         nbt.getAsNumber();
        //#else
             nbt.asNumber().orElse(0);
        //#endif
    }

    public String formatNbtPretty(CompoundTag nbt) {
        String input = getAsString(nbt);
        StringBuilder output = new StringBuilder();
        int indent = 1;
        boolean inString = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (inString && c != '"') {
                output.append(c);
                continue;
            }

            switch (c) {
                case '{', '[' -> {
                    output.append(c).append('\n');
                    indent += 4;
                    output.append(" ".repeat(indent));
                }
                case '}', ']' -> {
                    indent -= 4;
                    output.append('\n').append(" ".repeat(indent)).append(c);
                }
                case ',' -> output.append(c).append('\n').append(" ".repeat(indent));
                case '"' -> {
                    inString = !inString;
                    output.append(c);
                }
                case ':' -> output.append(c).append(" ");
                default -> output.append(c);
            }
        }
        return output.toString()
                .replaceAll("\\{\\s+}","{}")
                .replaceAll("\\[\\s+]","[]");
    }

    private @Nullable List<Tag> findNBTElements(CompoundTag entityNBT, String nbtIdentifier) {
        var instructions = nbtIdentifier.split("\\.");
        var index = 0;
        return findByIteration(entityNBT, instructions, index);
    }

    private @Nullable List<Tag> findByIteration(Tag element, String[] instructions, int index) {
        if (index >= instructions.length || element == null) {
            return null;
        }

        String instruction = instructions[index];

        List<Tag> nextElements = null;

        if (element instanceof CompoundTag nbtCompound) {
            var single = nbtCompound.get(instruction);
            if (single != null) {
                boolean notFinalInstruction = index < instructions.length - 1;
                nextElements = notFinalInstruction
                        ? findByIteration(single, instructions, index + 1)
                        : Collections.singletonList(single); // final instruction, return the single element
            }
        } else if (element instanceof CollectionTag nbtList) {
            nextElements = handleListInstruction(nbtList, instructions, index);
        }

        if (nextElements == null || nextElements.isEmpty()) {
            return null;
        }

        return nextElements;
    }

    private @Nullable List<Tag> handleListInstruction(CollectionTag
                                                              //#if MC < 12105
                                                              //$$ <Tag>
                                                              //#endif
                                                              nbtList, String[] instructions, int index) {
        if (index >= instructions.length || nbtList == null) {
            return null;
        }

        String instruction = instructions[index];
        boolean notFinalInstruction = index < instructions.length - 1;

        if ("*".equals(instruction)) {
            if (notFinalInstruction) {
                // at least 1 more instruction remaining, so we need to iterate through the list
                List<Tag> result = new ArrayList<>();
                for (Tag tag : nbtList) {
                    var find = findByIteration(tag, instructions, index + 1);
                    if (find != null) {
                        result.addAll(find);
                    }
                }
                return result.isEmpty() ? null : result;
            }
            // else just return the list itself
            return nbtList.stream().toList();
        } else if (isStringValidInt(instruction)) {
            int listIndex = Integer.parseInt(instruction);
            if (listIndex < 0 || listIndex >= nbtList.size()) {
                return null;
            }
            Tag tag = nbtList.get(listIndex);
            return notFinalInstruction
                    ? findByIteration(tag, instructions, index + 1) // descend into the element
                    : Collections.singletonList(tag); // final instruction, return the element itself
        } else {
            return null;
        }
    }

    @Override
    public @NotNull String[] getPropertyIds() {
        return new String[]{"nbt"};
    }

    @Override
    protected String getPrintableRuleInfo() {
        return null;
    }

    /**
     * Whole number ranges truncate the tested value, e.g. "18" accepts 18.5.
     * Ranges containing a decimal point compare the exact value instead, e.g. "0.5-1.5".
     */
    private static Predicate<Number> getRangeTester(String rawRange) {
        if (rawRange.contains(".")) {
            return DecimalRange.of(rawRange);
        }
        SimpleIntegerArrayProperty.IntRange range = SimpleIntegerArrayProperty.getIntRange(rawRange);
        return number -> range.isWithinRange(number.intValue());
    }

    private record DecimalRange(double lower, double higher) implements Predicate<Number> {

        private static final String DECIMAL = "(-?(?:\\d+\\.?\\d*|\\.\\d+))";
        private static final Pattern PATTERN = Pattern.compile(DECIMAL + "(?:-" + DECIMAL + ")?");

        static DecimalRange of(String rawRange) {
            Matcher matcher = PATTERN.matcher(rawRange.replaceAll("[^0-9.-]", ""));
            if (!matcher.matches()) {
                ETFUtils2.logError("Error parsing decimal range: " + rawRange);
                throw new ETFException("Error parsing decimal range: " + rawRange);
            }
            double left = Double.parseDouble(matcher.group(1));
            double right = matcher.group(2) == null ? left : Double.parseDouble(matcher.group(2));
            return new DecimalRange(Math.min(left, right), Math.max(left, right));
        }

        @Override
        public boolean test(Number number) {
            if (number instanceof Float) {
                // compare as floats, as 0.1f widens to a double slightly larger than 0.1
                float value = number.floatValue();
                return value >= (float) lower && value <= (float) higher;
            }
            double value = number.doubleValue();
            return value >= lower && value <= higher;
        }
    }

    public record NBTTester(boolean inverts, Function<Tag, Boolean> tester, boolean wantsBlank,
                            boolean print) {

        public static NBTTester of(String nbtId, String instructionMaybePrint) throws RandomPropertyException {
            try {
                String step1 = instructionMaybePrint.replaceFirst("^print_all:", "");

                boolean printSingle = step1.startsWith("print:");
                String step2 = printSingle ? step1.substring(6) : step1;

                boolean invert = step2.startsWith("!");
                String instruction = invert ? step2.substring(1) : step2;

                if (instruction.startsWith("raw:")) {
                    String raw = instruction.replaceFirst("raw:", "");
                    boolean blank = raw.isBlank();
                    StringArrayOrRegexProperty.RegexAndPatternPropertyMatcher matcher = blank ? String::isBlank :
                            getStringMatcher_Regex_Pattern_List_Single(raw);
                    if (matcher == null)
                        throw new RandomPropertyException("NBT failed, as raw: instruction was invalid: " + instruction);

                    return new NBTTester(invert,
                            s -> matcher.testString(getAsString((Tag) s)), blank, printSingle);
                }
                if (instruction.startsWith("exists:")) {
                    boolean exists = instruction.contains("exists:true");
                    boolean notExists = instruction.contains("exists:false");
                    return new NBTTester(invert, s -> exists, notExists, printSingle);
                }
                if (instruction.startsWith("range:")) {
                    Predicate<Number> range = getRangeTester(instruction.replaceFirst("range:", ""));
                    return new NBTTester(invert, s -> {
                        if (s instanceof NumericTag nbtNumber) {
                            return range.test(getAsNumber(nbtNumber));
                        }
                        ETFUtils2.logWarn("Invalid range for non-number NBT: " + nbtId + "=" + instruction);
                        return false;
                    }, false, printSingle);
                }

                StringArrayOrRegexProperty.RegexAndPatternPropertyMatcher matcher =
                        getStringMatcher_Regex_Pattern_List_Single(instruction);
                if (matcher == null)
                    throw new RandomPropertyException("NBT failed, as instruction was invalid: " + instruction);

                return new NBTTester(invert, s -> {
                    String test = (s instanceof NumericTag) ? getAsString((Tag) s).replaceAll("[^\\d.]", "") : getAsString((Tag) s);
                    return matcher.testString(test);
                }, false, printSingle);
            } catch (RandomPropertyException e) {
                throw e;
            } catch (Exception e) {
                e.printStackTrace();
                throw new RandomPropertyException("NBT failed, unexpected exception: " + e.getMessage());
            }
        }
    }
}
