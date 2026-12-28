package traben.entity_texture_features.mixin.mixins;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.config.ETFConfig;
import traben.entity_texture_features.features.player.ETFPlayerTexture;

//#if MC >= 12104
import net.minecraft.client.renderer.texture.SkinTextureDownloader;

@Mixin(SkinTextureDownloader.class)
//#else
//$$ import net.minecraft.client.renderer.texture.HttpTexture;
//$$
//$$ @Mixin(HttpTexture.class)
//#endif

//TODO ew, rework later to avoid cancelling as much as possible for other mods like ears

public abstract class MixinPlayerSkinTexture {


    @Shadow
    private static void setNoAlpha(final NativeImage image, final int x, final int y, final int width, final int height) {
    }

    @Shadow
    private static void doNotchTransparencyHack(final NativeImage image, final int x, final int y, final int width, final int height) {
    }

    @Inject(method = "setNoAlpha", cancellable = true, at = @At("HEAD"))
    private static void etf$cancelling(final NativeImage image, final int x1, final int y1, final int x2, final int y2, final CallbackInfo ci) {
        if (ETF.config().getConfig() != null && !ETF.EARS_DETECTED) {
            var mode = ETF.config().getConfig().skinTransparencyMode;

            if (mode == ETFConfig.SkinTransparencyMode.ETF_SKINS_ONLY && ETFPlayerTexture.remappingETFSkin) {
                ci.cancel();
            } else if (mode == ETFConfig.SkinTransparencyMode.ALL) {
                ci.cancel();
            }
        }
    }


//#if MC >= 12104
    @Inject(method = "processLegacySkin",
            cancellable = true,
            require = 0, //minecraft china will crash with this due to one of their inbuilt mods "netease_official-studio-1.20.jar"
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/SkinTextureDownloader;setNoAlpha(Lcom/mojang/blaze3d/platform/NativeImage;IIII)V"
                    , ordinal = 0))
    private static void etf$differentAlpha(final NativeImage nativeImage, final String string, final CallbackInfoReturnable<NativeImage> cir, @Local(ordinal = 0) boolean isLegacySkin) {
        if (etf$shouldLimitAlphaRegions()) {
            //limit the alpha regions to the uv specifically mapped to the vanilla model only
            etf$alpha(nativeImage, cir, isLegacySkin);
        }
    }
//#else
//$$     @Inject(method = "processLegacySkin",
//$$             cancellable = true,
//$$             require = 0, //minecraft china will crash with this due to one of their inbuilt mods "netease_official-studio-1.20.jar"
//$$             at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/HttpTexture;setNoAlpha(Lcom/mojang/blaze3d/platform/NativeImage;IIII)V"
//$$                     , ordinal = 0))
//$$     private void etf$differentAlpha(final NativeImage image, final CallbackInfoReturnable<NativeImage> cir, @Local(ordinal = 0) boolean isLegacySkin) {
//$$         if (etf$shouldLimitAlphaRegions()) {
//$$             //limit the alpha regions to the uv specifically mapped to the vanilla model only
//$$             etf$alpha(image, cir, isLegacySkin);
//$$         }
//$$     }
//#endif

    //#if MC >= 26.4
    //$$ // 26.4+ textures no longer keep their pixels on the CPU, so keep a copy of each downloaded skin for ETF to read
    //$$ // back later. Skins not seen here can still be read back off the GPU (see ETFUtils2.readTextureFromGpu()), but
    //$$ // that is asynchronous and costs a blit, so the CPU copy stays the fast path
    //$$ @Inject(method = "registerTextureInManager", at = @At("HEAD"))
    //$$ private void etf$keepSkinPixels(final net.minecraft.core.ClientAsset.Texture texture, final NativeImage image, final CallbackInfoReturnable<java.util.concurrent.CompletableFuture<net.minecraft.core.ClientAsset.Texture>> cir) {
    //$$     traben.entity_texture_features.utils.ETFUtils2.keepNativeImageCopy(texture.texturePath(), image);
    //$$ }
    //#endif

    @Unique
    private static boolean etf$shouldLimitAlphaRegions() {
        // The Ears mod reads its skin data when vanilla makes its first setNoAlpha() call, which etf$alpha() would skip.
        // Ears already leaves the same extra pixels transparent, so nothing is lost by leaving it to Ears
        return !ETF.EARS_DETECTED
                && ETF.config().getConfig() != null
                && ETF.config().getConfig().skinTransparencyInExtraPixels;
    }

    @Unique
    private static void etf$alpha(final NativeImage image, final CallbackInfoReturnable<NativeImage> cir, final boolean isLegacySkin) {
        //head
        setNoAlpha(image, 8, 0, 24, 8);
        setNoAlpha(image, 0, 8, 32, 16);

        if (isLegacySkin) {
            doNotchTransparencyHack(image, 32, 0, 64, 32);
        }

        //og body
        setNoAlpha(image, 4, 16, 12, 20);
        setNoAlpha(image, 20, 16, 36, 20);
        setNoAlpha(image, 44, 16, 52, 20);
        //main
        setNoAlpha(image, 0, 20, 56, 32);

        //alt limbs
        setNoAlpha(image, 20, 48, 28, 52);
        setNoAlpha(image, 36, 48, 44, 52);
        //main
        setNoAlpha(image, 16, 52, 48, 64);

        cir.setReturnValue(image);
    }
}


