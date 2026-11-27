package traben.entity_texture_features.mixin.mixins.entity.misc;
//#if MC >= 12103

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.features.player.ETFPlayerSkinHolder;
import traben.entity_texture_features.features.player.ETFPlayerTexture;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.features.state.HoldsETFRenderState;
import traben.entity_texture_features.utils.ETFEntity;

@Mixin(EntityRenderState.class)
public class MixinEntityRenderState implements HoldsETFRenderState, ETFPlayerSkinHolder {

    @Unique
    private ETFEntityRenderState etf$state = null;

    @Unique
    private ETFPlayerTexture etf$playerTexture = null;

    @Override
    public @Nullable ETFPlayerTexture etf$getETFPlayerTexture() {
        return etf$playerTexture;
    }

    @Override
    public void etf$setETFPlayerTexture(@Nullable final ETFPlayerTexture texture) {
        etf$playerTexture = texture;
    }

    @Override
    public @NotNull ETFEntityRenderState etf$getState() {
        assert this.etf$state != null; // something has gone badly wrong usage wise otherwise
        return etf$state;
    }

    @Override
    public void etf$initState(@NotNull final ETFEntity entity) {
        etf$state = ETFEntityRenderState.forEntity(entity);
        etf$state.setVanillaState((EntityRenderState) (Object) this);
    }
}
//#else
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import traben.entity_texture_features.mixin.CancelTarget;
//$$
//$$ @Mixin(CancelTarget.class)
//$$ public class MixinEntityRenderState {
//$$ }
//#endif
