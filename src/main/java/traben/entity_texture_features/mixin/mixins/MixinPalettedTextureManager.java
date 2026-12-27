package traben.entity_texture_features.mixin.mixins;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 26.3
//$$ import net.minecraft.client.resources.palette.PalettedTextureManager;
//$$ import net.minecraft.resources.Identifier;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//$$ import traben.entity_texture_features.features.texture_handlers.ETFPalettedTextures;
//$$
//$$ /**
//$$  * Records which base texture and palette each paletted texture handle was made from, as armor trims are no longer
//$$  * identifiable from what they render with from 26.3.
//$$  * @see ETFPalettedTextures
//$$  */
//$$ @Mixin(PalettedTextureManager.class)
//$$ public class MixinPalettedTextureManager {
//$$
//$$     @Inject(method = "getOrPrepare", at = @At("RETURN"))
//$$     private void etf$recordHandleTexture(final Identifier baseTexture, final Identifier paletteId,
//$$                                          final CallbackInfoReturnable<PalettedTextureManager.Handle> cir) {
//$$         ETFPalettedTextures.register(cir.getReturnValue(), baseTexture, paletteId);
//$$     }
//$$
//$$     @Inject(method = "close", at = @At("HEAD"))
//$$     private void etf$clearHandleTextures(final CallbackInfo ci) {
//$$         ETFPalettedTextures.clear();
//$$     }
//$$ }
//#else
@Mixin(traben.entity_texture_features.mixin.CancelTarget.class)
public interface MixinPalettedTextureManager { }
//#endif
