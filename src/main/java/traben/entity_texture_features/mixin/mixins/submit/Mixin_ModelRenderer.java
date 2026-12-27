package traben.entity_texture_features.mixin.mixins.submit;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 12109
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.features.state.ETFState;
import traben.entity_texture_features.features.state.ETFSubmitData;
import traben.entity_texture_features.features.state.HoldsETFRenderState;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
//#if MC >= 26.2
//$$ import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//$$ import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//$$ import com.llamalad7.mixinextras.sugar.Share;
//$$ import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
//$$ import com.mojang.blaze3d.vertex.VertexConsumer;
//$$ import net.minecraft.client.model.Model;
//$$ import net.minecraft.client.renderer.rendertype.RenderType;
//$$ import net.minecraft.client.renderer.rendertype.RenderTypes;
//$$ import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//$$ import net.minecraft.resources.Identifier;
//$$ import org.jetbrains.annotations.Nullable;
//$$ import traben.entity_texture_features.features.ETFManager;
//$$ import traben.entity_texture_features.features.texture_handlers.ETFTexture;
//$$ import traben.entity_texture_features.utils.ETFUtils2;
//$$ import traben.entity_texture_features.utils.ETFWrappedRenderType;
//$$ import java.util.List;
//$$ import java.util.Map;
//$$ import java.util.concurrent.ConcurrentHashMap;
//$$ import java.util.function.Function;
//#endif

@Mixin(ModelFeatureRenderer.class)
public class Mixin_ModelRenderer {

    @Unique
    private <S> void headLogic(
            //#if MC >= 26.2
            //$$ net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit<S> modelSubmit
            //#else
            net.minecraft.client.renderer.SubmitNodeStorage.ModelSubmit<S> modelSubmit
            //#endif
    ) {
        var state = modelSubmit.state();
        ETFSubmitData data = ETFSubmitData.from(modelSubmit);

        // Set up the current entity context for this render
        if (state instanceof HoldsETFRenderState holds && holds.etf$getState() != null) {
            var etf = holds.etf$getState();
            etf.preSubmitActivate(data, modelSubmit);
            ETFState.mount(etf);
        } else if (data != null && data.backupState != null) { // block entity backup
            var etf = data.backupState;
            etf.preSubmitActivate(data, modelSubmit);
            ETFState.mount(etf);
        } else {
            ETFState.mountNone();
        }

        // Handle emissive/eyes lighting setup
        var light = modelSubmit.lightCoords();
        if (light == ETF.EMISSIVE_FEATURE_LIGHT_VALUE || light == ETF.EYES_FEATURE_LIGHT_VALUE) {
            ETFState.startSpecialRenderOverlayPhase();
        }

        if (data != null) {
            var out = ETFSubmitData.DATA_OUT;
            for (int i = 0, n = out.size(); i < n; i++) out.get(i).accept(data, modelSubmit); // no lambda or iterator alloc per submit
        }
    }

    @Unique
    private static <S> void tailLogic(
            //#if MC >= 26.2
            //$$ net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit<S> modelSubmit
            //#else
            net.minecraft.client.renderer.SubmitNodeStorage.ModelSubmit<S> modelSubmit
            //#endif
    ) {
        var light = modelSubmit.lightCoords();
        if (light == ETF.EMISSIVE_FEATURE_LIGHT_VALUE || light == ETF.EYES_FEATURE_LIGHT_VALUE) {
            ETFState.endSpecialRenderOverlayPhase();
        }

        ETFState.unMount();
    }

    //#if MC >= 26.2
    //$$ @Inject(method = "prepareModel", at = @At(value = "HEAD"))
    //$$ private <S> void emf$initRender(final CallbackInfo ci, @Local(argsOnly = true) net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit<S> modelSubmit) {
    //$$     headLogic(modelSubmit);
    //$$ }
    //$$
    //$$ @Inject(method = "prepareModel", at = @At(value = "TAIL"))
    //$$ private <S> void emf$endRender(final CallbackInfo ci, @Local(argsOnly = true) net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit<S> modelSubmit) {
    //$$     tailLogic(modelSubmit);
    //$$ }
    //$$
    //$$ // Block entity sprite textures (shulker boxes, decorated pots, chests, beds, etc.)
    //$$ // These render a sprite from a shared atlas, so their render type only knows the atlas texture and ETF can't
    //$$ // apply variants or emissives to it. Prior to 26.2 MixinSpriteIdentifier handled this when the buffer was created.
    //$$ // If ETF has a variant, emissive, enchant, or render layer for the sprite's own texture, render that texture directly like any
    //$$ // other entity texture instead, without the sprite's atlas uv remapping.
    //$$
    //$$ @WrapOperation(method = "prepareModel", at = @At(value = "INVOKE",
    //$$         target = "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer;getVertexBuilder(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    //$$ private <S> VertexConsumer etf$useSpriteTexture(final ModelFeatureRenderer instance, final RenderType renderType, final Operation<VertexConsumer> original,
    //$$                                                 @Local(argsOnly = true) ModelFeatureRenderer.Submit<S> modelSubmit,
    //$$                                                 @Share("skip_sprite_uv_etf") LocalBooleanRef skipSpriteUv) {
    //$$     RenderType spriteTextureType = etf$getSpriteTextureRenderType(modelSubmit, renderType);
    //$$     skipSpriteUv.set(spriteTextureType != null);
    //$$     return original.call(instance, spriteTextureType != null ? spriteTextureType : renderType);
    //$$ }
    //$$
    //$$ @WrapOperation(method = "prepareModel", at = @At(value = "INVOKE",
    //#if MC >= 26.3
    //$$         target = "Lnet/minecraft/client/renderer/texture/UvMapping;wrap(Lcom/mojang/blaze3d/vertex/VertexConsumer;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    //$$ private VertexConsumer etf$skipSpriteUv(final net.minecraft.client.renderer.texture.UvMapping instance, final VertexConsumer buffer, final Operation<VertexConsumer> original,
    //#else
    //$$         target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;wrap(Lcom/mojang/blaze3d/vertex/VertexConsumer;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    //$$ private VertexConsumer etf$skipSpriteUv(final TextureAtlasSprite instance, final VertexConsumer buffer, final Operation<VertexConsumer> original,
    //#endif
    //$$                                          @Share("skip_sprite_uv_etf") LocalBooleanRef skipSpriteUv) {
    //$$     // the buffer is for the sprite's own texture, so the model's uvs are already correct
    //$$     return skipSpriteUv.get() ? buffer : original.call(instance, buffer);
    //$$ }
    //$$
    //$$ @Unique
    //$$ private static @Nullable RenderType etf$getSpriteTextureRenderType(final ModelFeatureRenderer.Submit<?> modelSubmit, final RenderType renderType) {
    //$$     if (modelSubmit.sheetedDecalPose() != null // crumbling overlay, not a sprite render
    //$$             || renderType.isOutline() // only use outline render types in the outline pass
    //$$             || !ETFState.isStateActive()
    //$$             || !ETFState.isAllowedToRenderLayerTextureModify()) return null;
    //$$
    //#if MC >= 26.3
    //$$     // also excludes paletted trims, see MixinSpriteCoordExpander
    //$$     if (!(modelSubmit.uvMapping() instanceof TextureAtlasSprite sprite)) return null;
    //#else
    //$$     TextureAtlasSprite sprite = modelSubmit.sprite();
    //$$     if (sprite == null) return null;
    //#endif
    //$$
    //$$     var texture = ETFUtils2.getTextureOfSprite(sprite.contents().name());
    //$$     ETFTexture etfTexture = ETFManager.getInstance().getETFTextureVariant(texture, ETFState.state());
    //$$     if (texture.equals(etfTexture.thisIdentifier) && !etfTexture.isEmissive() && !etfTexture.isEnchanted()
    //$$             && ETFManager.getInstance().TEXTURE_RENDER_LAYER_OVERRIDES.get(texture) == null) return null;
    //$$
    //$$     // the variant has already been chosen, don't let the render type factories vary it again
    //$$     ETFState.pushRenderLayerModifyState(false);
    //$$     try {
    //$$         var wrapper = renderType instanceof ETFWrappedRenderType wrapped ? wrapped : null;
    //$$         var factory = etf$getRenderTypeFactory(modelSubmit.model(), wrapper == null ? renderType : wrapper.etf$getWrapped(), sprite.atlasLocation());
    //$$         if (factory == null) return null;
    //$$         var spriteTextureType = factory.apply(etfTexture.thisIdentifier);
    //$$         return wrapper == null ? spriteTextureType : wrapper.etf$wrapInstead(spriteTextureType);
    //$$     } finally {
    //$$         ETFState.popRenderLayerModifyState();
    //$$     }
    //$$ }
    //$$
    //$$ @Unique
    //$$ private static final Function<Identifier, RenderType> etf$NO_FACTORY = id -> null;
    //$$
    //$$ /** Vanilla's render types that block entities use with sprites, see {@link #etf$getRenderTypeFactory}. */
    //$$ @Unique
    //$$ private static final List<Function<Identifier, RenderType>> etf$SPRITE_FACTORIES = List.of(
    //$$         RenderTypes::entitySolid,
    //$$         RenderTypes::entityCutout,
    //$$         id -> RenderTypes.entityCutout(id, false),
    //$$         RenderTypes::entityCutoutCull,
    //$$         RenderTypes::entityCutoutZOffset,
    //$$         id -> RenderTypes.entityCutoutZOffset(id, false),
    //$$         RenderTypes::entityTranslucent,
    //$$         id -> RenderTypes.entityTranslucent(id, false)
    //$$ );
    //$$
    //$$ @Unique
    //$$ private static final Map<RenderType, Function<Identifier, RenderType>> etf$SPRITE_FACTORY_CACHE = new ConcurrentHashMap<>();
    //$$
    //$$ /**
    //$$  * Finds the factory that created the sprite's atlas render type, so the same kind of render type can be made for
    //$$  * the sprite's own texture. Vanilla's render type factories are memoized, so identity comparison works.
    //$$  */
    //$$ @Unique
    //$$ private static @Nullable Function<Identifier, RenderType> etf$getRenderTypeFactory(final Model<?> model, final RenderType renderType, final Identifier atlas) {
    //$$     // models are usually given their render type by their own factory, e.g. chests and shulker boxes.
    //$$     // Model.Simple wraps a single model part, e.g. decorated pots, and its factory always returns the original render type
    //$$     if (!(model instanceof Model.Simple)) {
    //$$         var modelFactory = model.renderType();
    //$$         if (modelFactory.apply(atlas) == renderType) return modelFactory;
    //$$     }
    //$$
    //$$     var factory = etf$SPRITE_FACTORY_CACHE.computeIfAbsent(renderType, type -> {
    //$$         for (var candidate : etf$SPRITE_FACTORIES) {
    //$$             if (candidate.apply(atlas) == type) return candidate;
    //$$         }
    //$$         return etf$NO_FACTORY; // unknown render type
    //$$     });
    //$$     return factory == etf$NO_FACTORY ? null : factory;
    //$$ }
    //#else
    @Inject(method = "renderModel", at = @At(value = "HEAD"))
    private <S> void emf$initRender(final CallbackInfo ci, @Local(argsOnly = true) net.minecraft.client.renderer.SubmitNodeStorage.ModelSubmit<S> modelSubmit) {
        headLogic(modelSubmit);
    }

    @Inject(method = "renderModel", at = @At(value = "TAIL"))
    private <S> void emf$endRender(final CallbackInfo ci, @Local(argsOnly = true) net.minecraft.client.renderer.SubmitNodeStorage.ModelSubmit<S> modelSubmit) {
        tailLogic(modelSubmit);
    }
    //#endif

}
//#else
//$$ @Mixin(traben.entity_texture_features.mixin.CancelTarget.class)
//$$ public interface Mixin_ModelRenderer { }
//#endif