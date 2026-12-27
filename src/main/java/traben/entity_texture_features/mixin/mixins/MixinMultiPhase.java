package traben.entity_texture_features.mixin.mixins;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import traben.entity_texture_features.utils.ETFRenderLayerWithTexture;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.Optional;

//#if MC >= 12111
//$$ import net.minecraft.client.renderer.rendertype.RenderSetup;
//$$ @Pseudo
//$$ @Mixin(value = RenderType.class)
//$$ public abstract class MixinMultiPhase implements ETFRenderLayerWithTexture {
//$$
//$$     @Shadow @Final private RenderSetup state;
//$$
//$$     @org.spongepowered.asm.mixin.Unique private Optional<Identifier> etf$id;
//$$
//$$     @Override
//$$     public Optional<Identifier> etf$getId() {
//$$         if (etf$id == null) etf$id = state.textures.values().stream().findFirst().map(it -> it.location());
//$$         return etf$id;
//$$     }
//$$
//$$     @Unique private Boolean etf$zOffset;
//$$
//$$     @Override
//$$     public boolean etf$isZOffset() {
//$$         if (etf$zOffset == null) etf$zOffset = ETFUtils2.isZOffsetLayer((RenderType) (Object) this, etf$getId());
//$$         return etf$zOffset;
//$$     }
//$$ }
//$$
//#else
@Pseudo
@Mixin(value = RenderType.CompositeRenderType.class)
public abstract class MixinMultiPhase implements ETFRenderLayerWithTexture {


    @Shadow
    @Final
    public RenderType.CompositeState state;

    @Override
    public Optional<ResourceLocation> etf$getId() {
        return state.textureState.cutoutTexture();
    }

    @Unique
    private Boolean etf$zOffset;

    @Override
    public boolean etf$isZOffset() {
        if (etf$zOffset == null) etf$zOffset = ETFUtils2.isZOffsetLayer((RenderType) (Object) this, etf$getId());
        return etf$zOffset;
    }
}
//#endif
