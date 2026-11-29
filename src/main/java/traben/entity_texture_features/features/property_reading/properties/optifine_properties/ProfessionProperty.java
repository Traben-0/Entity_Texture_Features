package traben.entity_texture_features.features.property_reading.properties.optifine_properties;

import org.jetbrains.annotations.NotNull;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.SimpleIntegerArrayProperty;
import traben.entity_texture_features.features.property_reading.properties.generic_properties.StringArrayOrRegexProperty;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Properties;

import net.minecraft.world.entity.npc.VillagerDataHolder;

public class ProfessionProperty extends StringArrayOrRegexProperty {


    protected ProfessionProperty(Properties properties, int propertyNum) throws RandomPropertyException {
        super(readPropertiesOrThrow(properties, propertyNum, "professions"));
    }


    public static ProfessionProperty getPropertyOrNull(Properties properties, int propertyNum) {
        try {
            return new ProfessionProperty(properties, propertyNum);
        } catch (RandomPropertyException e) {
            return null;
        }
    }

    @Override
    public boolean testEntityInternal(ETFEntityRenderState entity) {
        if (entity != null && entity.entity() instanceof VillagerDataHolder villagerEntity) {
            String entityProfession = villagerEntity.getVillagerData()
            //#if MC >= 1.21.5
                    .profession().unwrapKey().map(key -> key.location().toString()).orElse("")
            //#else
            //$$    .getProfession().toString()
            //#endif
                    .toLowerCase().replace("minecraft:", "");
            int entityProfessionLevel = villagerEntity.getVillagerData()
            //#if MC >= 1.21.5
                    .level();
            //#else
            //$$     .getLevel();
            //#endif
            boolean check = false;
            for (String str :
                    ARRAY) {
                if (str != null) {
                    //str could be   librarian:1,3-4
                    str = str.toLowerCase().replaceAll("\\s*", "").replace("minecraft:", "");
                    //could be   "minecraft:cleric:1-4
                    //levels only follow the last ':' and are only digits, ',' and '-', otherwise the ':' is part of a modded id
                    int levelSeparator = str.lastIndexOf(':');
                    if (levelSeparator != -1 && str.substring(levelSeparator + 1).matches("[\\d,-]+")) {
                        //splits at seperator for profession level check only
                        String[] data = {str.substring(0, levelSeparator), str.substring(levelSeparator + 1)};
                        if (entityProfession.contains(data[0]) || data[0].contains(entityProfession)) {
                            //has profession now check level
                            String[] levels = data[1].split(",");
                            ArrayList<Integer> levelData = new ArrayList<>();
                            for (String lvls :
                                    levels) {
                                if (lvls.contains("-")) {
                                    levelData.addAll(Arrays.asList(SimpleIntegerArrayProperty.getIntRange(lvls).getAllWithinRangeAsList()));
                                } else {
                                    levelData.add(Integer.parseInt(lvls.replaceAll("\\D", "")));
                                }
                            }
                            //now check levels
                            for (Integer i :
                                    levelData) {
                                if (i == entityProfessionLevel) {
                                    check = true;
                                    break;
                                }
                            }
                        }
                    } else {
                        if (entityProfession.contains(str) || str.contains(entityProfession)) {
                            check = true;
                            break;
                        }
                    }
                }
            }
            return check;
        }
        return false;
    }

    @Override
    protected boolean shouldForceLowerCaseCheck() {
        return false;
    }

    @Override
    protected String getValueFromEntity(ETFEntityRenderState entity) {
        return null;
    }


    @Override
    public @NotNull String[] getPropertyIds() {
        return new String[]{"professions"};
    }

}
