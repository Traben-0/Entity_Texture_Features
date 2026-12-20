package traben.entity_texture_features.mixin.mixins;

import org.spongepowered.asm.mixin.Mixin;

//#if MC >= 26.4
//$$ import net.minecraft.client.renderer.texture.TextureManager;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//$$ import traben.entity_texture_features.utils.ETFUtils2;
//$$
//$$ /**
//$$  * Closes the GPU textures ETF registers itself, as their providers leave closing them to ETF.
//$$  * Otherwise they are still alive when the graphics device is destroyed on shutdown.
//$$  */
//$$ @Mixin(TextureManager.class)
//$$ public class MixinTextureManager {
//$$
//$$     @Inject(method = "close", at = @At("RETURN"))
//$$     private void etf$closeRegisteredTextures(final CallbackInfo ci) {
//$$         ETFUtils2.closeRegisteredTextures();
//$$     }
//$$ }
//#else
@Mixin(traben.entity_texture_features.mixin.CancelTarget.class)
public interface MixinTextureManager { }
//#endif
