package traben.entity_texture_features.mixin.mixins.entity.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//#if MC >= 12105
import net.minecraft.world.entity.EquipmentSlot;
//#endif
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
//#if MC >= 12004
import net.minecraft.world.scores.PlayerTeam;
//#endif
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import traben.entity_texture_features.compat.edf.ETFDataSync;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.features.state.ETFState;
import traben.entity_texture_features.utils.ETFEntity;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static traben.entity_texture_features.features.property_reading.properties.optifine_properties.NBTProperty.INTENTIONAL_FAILURE;

@Mixin(Entity.class)
public abstract class MixinEntity implements ETFEntity {


    @Shadow
    public abstract EntityType<?> getType();


    @Shadow
    public abstract int getBlockY();


    @Shadow
    public abstract boolean hasCustomName();

    @Shadow
    @Nullable
    public abstract Component getCustomName();


//    @Shadow
//    public abstract Iterable<ItemStack> getItemsEquipped();
//
//    @Shadow
//    public abstract Iterable<ItemStack> getHandItems();
//
//    @Shadow
//    public abstract Iterable<ItemStack> getArmorItems();

    @Shadow
    public abstract float distanceTo(Entity entity);


    @Shadow
    public abstract Pose getPose();


    @Shadow
    public abstract UUID getUUID();

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract BlockPos blockPosition();


    @Shadow
    @Nullable
    public abstract
    //#if MC >= 12004
    PlayerTeam
    //#else
    //$$ Team
    //#endif
    getTeam();


    @Shadow
    public abstract Vec3 getDeltaMovement();


    @Shadow
    @Nullable
    public abstract Entity getVehicle();

    @Override
    public EntityType<?> etf$getType() {
        return getType();
    }

    @Override
    public UUID etf$getUuid() {
        return getUUID();
    }

    @Override
    public int etf$getOptifineId() {
        return (int) (etf$getUuid().getLeastSignificantBits() & 0x7FFFFFFFL);
    }

    @Override
    public int etf$getOptifineVehicleId() {
        return getVehicle() == null
                ? etf$getOptifineId()
                : ((ETFEntity) getVehicle()).etf$getOptifineId();
    }

    @Override
    public Level etf$getWorld() {
        return level();
    }

    @Override
    public BlockPos etf$getBlockPos() {
        return blockPosition();
    }

    @Override
    public int etf$getBlockY() {
        return getBlockY();
    }

    @Override
    public CompoundTag etf$getNbt() {
        var state = ETFState.state();
        if (state == null) return INTENTIONAL_FAILURE;
        return state.cacheEntityNBTForState(etf$getUuid(), this::etf$getNbtThisTick);
    }

    @Unique
    private CompoundTag etf$cachedNbt = null;
    @Unique
    private long etf$cachedNbtTime = Long.MIN_VALUE;
    @Unique
    private long etf$cachedNbtExpiry = Long.MIN_VALUE;
    @Unique
    private static final java.util.Set<EntityType<?>> NBT_FAILURE_LOGGED = new java.util.HashSet<>();

    @Unique
    private CompoundTag etf$getNbtThisTick() {
        long time = level().getGameTime();
        if (etf$cachedNbt == null || time < etf$cachedNbtTime || time >= etf$cachedNbtExpiry) {
            etf$cachedNbtTime = time;
            try {
                etf$cachedNbt = etf$computeNbt();
                etf$cachedNbtExpiry = time + 1;
            } catch (Exception e) {
                etf$cachedNbt = INTENTIONAL_FAILURE;
                etf$cachedNbtExpiry = time + 100;
                if (NBT_FAILURE_LOGGED.add(getType())) {
                    ETFUtils2.logError("nbt property could not read the entity NBT of ["+EntityType.getKey(getType()) +"], nbt rules will fail for it. Further errors for this entity type will not be logged: " + e);
                }
            }
        }
        return etf$cachedNbt;
    }

    @Unique
    private CompoundTag etf$computeNbt() {
        var tag =
                //#if MC >= 26.2
                //$$ net.minecraft.advancements.predicates.NbtPredicate
                //#else
                net.minecraft.advancements.critereon.NbtPredicate
                //#endif
                    .getEntityTagToCompare(((Entity) ((Object) this)));

        if (!tag.contains("id")) {
            try {
                tag.putString("id", EntityType.getKey(getType()).toString());
            } catch (Exception ignore) { }
        }

        // the keys only the server knows (command tags, status effects...), when Entity Data Features syncs them
        ETFDataSync.mergeServerNbt(getUUID(), tag);

        return tag;
    }

    @Override
    public boolean etf$hasCustomName() {
        return hasCustomName();
    }

    @Override
    public Component etf$getCustomName() {
        return getCustomName();
    }

    @Override
    public Team etf$getScoreboardTeam() {
        return getTeam();
    }

    @Override
    public Iterable<ItemStack> etf$getItemsEquipped() {
        var alive = etf$getLivingOrNull();
        if (alive != null) {
            //#if MC>=12105
            return alive.lastEquipmentItems.values();
            //#else
            //$$ return alive.getAllSlots();
            //#endif
        }
        return null;
    }

    @Override
    public Iterable<ItemStack> etf$getHandItems() {
        var alive = etf$getLivingOrNull();
        if (alive != null) {
            //#if MC>=12105
            var equipment = alive.lastEquipmentItems;
            var list = new ArrayList<ItemStack>();
            for (Map.Entry<EquipmentSlot, ItemStack> entry : equipment.entrySet()) {
                if (entry.getKey().getType() == EquipmentSlot.Type.HAND) {
                    list.add(entry.getValue());
                }
            }
            return list;
            //#else
            //$$ return alive.getHandSlots();
            //#endif
        }
        return null;
    }

    @Override
    public Iterable<ItemStack> etf$getArmorItems() {
        var alive = etf$getLivingOrNull();
        if (alive != null) {
            //#if MC>=12105
            var equipment = alive.lastEquipmentItems;
            var list = new ArrayList<ItemStack>();
            for (Map.Entry<EquipmentSlot, ItemStack> entry : equipment.entrySet()) {
                if (entry.getValue() != null && (entry.getKey().getType() == EquipmentSlot.Type.HUMANOID_ARMOR || entry.getKey().getType() == EquipmentSlot.Type.ANIMAL_ARMOR)) {
                    list.add(entry.getValue());
                }
            }
            return list;
            //#else
            //$$ return alive.getArmorSlots();
            //#endif
        }
        return null;
    }

    @Unique
    private LivingEntity etf$getLivingOrNull() {
        Object self = this;
        if (self instanceof LivingEntity alive) {
            return alive;
        }
        return null;
    }

    @Override
    public float etf$distanceTo(Entity entity) {
        return distanceTo(entity);
    }

    @Override
    public Vec3 etf$getVelocity() {
        return getDeltaMovement();
    }

    @Override
    public Pose etf$getPose() {
        return getPose();
    }

    @Override
    public boolean etf$canBeBright() {
        Object self = this;
        return self instanceof Player;
    }

    @Override
    public boolean etf$isBlockEntity() {
        return false;
    }

    @Override
    public String etf$getEntityKey() {
        return getType().getDescriptionId();
    }
}
