package traben.entity_texture_features.compat.edf;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.utils.ETFUtils2;

import static traben.entity_data_features.api.EDFSnapshotKeys.*; // consts only

import java.util.Map;
import java.util.Optional;

/**
 * The spawn conditions the server recorded for an entity or block entity, delivered by Entity Data Features (EDF).
 * <p>
 * Free of EDF types on purpose, so property classes can use it whether or not EDF is installed. Only
 * {@link EDFBridge} creates these, from an EDF snapshot's fields.
 * <p>
 * Every getter returns null (or a fallback) when the value is missing, a property then falls back to testing the
 * live world as it would without EDF.
 */
public final class ETFSpawnConditions {

    private final Map<String, String> fields;

    ETFSpawnConditions(Map<String, String> fields) {
        this.fields = fields;
    }

    private @Nullable Integer integer(String key) {
        String value = fields.get(key);
        if (value == null) return null;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private @Nullable Long longValue(String key) {
        String value = fields.get(key);
        if (value == null) return null;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private @Nullable Float floatValue(String key) {
        String value = fields.get(key);
        if (value == null) return null;
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static @Nullable BlockState state(@Nullable Integer id) {
        if (id == null || id < 0) return null;
        // global block state ids should match between server and client
        return Block.stateById(id);
    }

    /**
     * @return the block y the conditions were recorded at (the x and z are kept on the server because that's a stupid easy way to find secret bases)
     */
    public @Nullable Integer blockY() {
        return integer(Y);
    }

    /**
     * @return the biome id, e.g. "minecraft:plains"
     */
    public @Nullable String biome() {
        return fields.get(BIOME);
    }

    /**
     * @return the biome holder from the client's synced biome registry, for tags and temperature
     */
    public @Nullable Holder<Biome> biomeHolder(@Nullable Level level) {
        String biome = biome();
        if (level == null || biome == null) return null;
        try {
            ResourceLocation id = ETFUtils2.res(biome);
            Optional<? extends Holder<Biome>> holder = level.registryAccess()
                    //#if MC >= 1.21.2
                    .lookupOrThrow(Registries.BIOME)
                    .get(ResourceKey.create(Registries.BIOME, id));
                    //#else
                    //$$ .registryOrThrow(Registries.BIOME)
                    //$$ .getHolder(ResourceKey.create(Registries.BIOME, id));
                    //#endif
            return holder.orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * @return the biome's height adjusted temperature at the recorded position, computed by the server
     */
    public @Nullable Float temperature() {
        return floatValue(TEMPERATURE);
    }

    /**
     * @return the dimension type id, e.g. "minecraft:overworld"
     */
    public @Nullable String dimensionType() {
        return fields.get(DIMENSION_TYPE);
    }

    /**
     * @return the block at and below the position, plus the ground within 3 blocks below if both were air, as
     * ETF's {@code blocks} property tests them
     */
    public @Nullable BlockState[] blocks() {
        String value = fields.get(BLOCKS);
        if (value == null || value.isEmpty()) return null;
        String[] parts = value.split(",");
        BlockState[] states = new BlockState[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                states[i] = state(Integer.parseInt(parts[i]));
                if (states[i] == null) return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return states;
    }

    /**
     * @return whether the snapshot recorded the scans for the block below/above properties at all (an absent above
     * scan result means none was found, not missing data)
     */
    public boolean hasBlockScans() {
        return fields.containsKey(BLOCKS);
    }

    public @Nullable BlockState blockBelow() {
        return state(integer(BLOCK_BELOW));
    }

    public @Nullable BlockState blockBelowSolid() {
        return state(integer(BLOCK_BELOW_SOLID));
    }

    public @Nullable BlockState blockAbove() {
        return state(integer(BLOCK_ABOVE));
    }

    public @Nullable BlockState blockAboveSolid() {
        return state(integer(BLOCK_ABOVE_SOLID));
    }

    public @Nullable Integer light() {
        return integer(LIGHT);
    }

    public @Nullable Long dayTime() {
        return longValue(DAY_TIME);
    }

    public @Nullable Integer moonPhase() {
        return integer(MOON_PHASE);
    }

    /**
     * @return "clear", "rain" or "thunder"
     */
    public @Nullable String weather() {
        return fields.get(WEATHER);
    }

    public @Nullable Integer difficulty() {
        return integer(DIFFICULTY);
    }

    public @Nullable Float regionalDifficulty() {
        return floatValue(REGIONAL_DIFFICULTY);
    }

    /**
     * @return the lower case spawn reason, e.g. "natural", "spawner", "breeding", or "unknown"
     */
    public @Nullable String spawnReason() {
        return fields.get(SPAWN_REASON);
    }

    @Override
    public String toString() {
        return "ETFSpawnConditions" + fields;
    }
}
