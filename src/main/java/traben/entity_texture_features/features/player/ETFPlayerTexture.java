package traben.entity_texture_features.features.player;

import com.google.common.hash.Hashing;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
//#if MC < 26.4
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.config.screens.skin.ETFConfigScreenSkinTool;
import traben.entity_texture_features.features.ETFManager;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.features.texture_handlers.ETFTexture;
import traben.entity_texture_features.utils.ETFUtils2;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import traben.entity_texture_features.ETFException;

//#if MC >= 12109
import com.mojang.authlib.minecraft.client.MinecraftClient;
import net.minecraft.core.ClientAsset;
import org.apache.commons.io.FilenameUtils;
//#endif


import traben.entity_texture_features.utils.UScreen;
//#if MC >= 12104
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
//#else
//$$ import net.minecraft.client.renderer.texture.HttpTexture;
//$$ import java.io.File;
//#endif

@SuppressWarnings("EnhancedSwitchMigration")
public class ETFPlayerTexture {

    public static final String SKIN_NAMESPACE = "etf_skin";
    
    private static ResourceLocation skinRes(String path) {
        return ETFUtils2.res(SKIN_NAMESPACE, "skins/" + path);
    }

    public static NativeImage clientPlayerOriginalSkinImageForTool = null;
    public static boolean remappingETFSkin = false;
    public ResourceLocation baseEnchantIdentifier = null;
    public ResourceLocation baseEnchantBlinkIdentifier = null;
    public ResourceLocation baseEnchantBlink2Identifier = null;
    public ResourceLocation texturedNoseIdentifier = null;
    public ResourceLocation texturedNoseIdentifierEmissive = null;
    public ResourceLocation texturedNoseIdentifierEnchanted = null;
    public boolean hasVillagerNose = false;
    public boolean hasFeatures = false;
    public int coatStyle = 0;
    public int coatLength = 1;
    public int blinkType = 0;
    public int blinkHeight = 1;
    public boolean hasEmissives = false;
    public boolean hasEnchant = false;
    public ETFTexture etfTextureOfFinalBaseSkin;
    public ETFConfigScreenSkinTool.NoseType noseType = ETFConfigScreenSkinTool.NoseType.NONE;
    public ETFPlayerEntity player;
    public boolean wasForcedSolid = false;
    ResourceLocation coatIdentifier = null;
    ResourceLocation coatEmissiveIdentifier = null;
    ResourceLocation coatEnchantedIdentifier = null;
    boolean hasFatCoat = false;
    private boolean isTextureReady = false;
    private NativeImage originalSkin;
    /**
     * True if {@link #originalSkin} was read back off the GPU texture the renderer was given, rather than loaded from the
     * skin file or a CPU side copy. Only happens in 26.4+, for skins registered outside vanilla's skin downloader.
     * <p>
     * Such a skin was already processed by whatever registered it (e.g. vanilla's legacy skin conversion and alpha
     * stripping), so ETF's own skin processing settings could not be applied to the raw skin.
     */
    public final boolean skinReadBackFromGpu;
    private ResourceLocation normalVanillaSkinIdentifier = null;

    public ResourceLocation getOriginal() {
        return normalVanillaSkinIdentifier;
    }

    public record Key(UUID uuid, @Nullable ResourceLocation skin) {
        String textureName() {
            return uuid + "_" + UUID.nameUUIDFromBytes(String.valueOf(skin).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private final Key mapKey;

    public Key getKey() {
        return mapKey;
    }

    public static ResourceLocation getClientPlayerSkin() {
        assert Minecraft.getInstance().player != null;
        //#if MC >= 12002
        return Minecraft.getInstance().player.getSkin()
                //#if MC >= 12109
                .body().texturePath();
                //#else
                //$$ .texture();
                //#endif
        //#else
        //$$ return Minecraft.getInstance().player.getSkinTextureLocation();
        //#endif
    }

    /**
     * A skin image ready for ETF to parse, and where it came from.
     *
     * @param readBackFromGpu see {@link #skinReadBackFromGpu}
     */
    public record LoadedSkin(NativeImage image, boolean readBackFromGpu) {
        static LoadedSkin fromCpu(NativeImage image) {
            return new LoadedSkin(image, false);
        }
    }

    // Needs to be called on the render thread
    public ETFPlayerTexture(ETFPlayerEntity player, ResourceLocation rendererGivenSkin, LoadedSkin loadedSkin) {
        this.player = player;
        this.normalVanillaSkinIdentifier = rendererGivenSkin;
        this.mapKey = new Key(player.etf$getUuid(), rendererGivenSkin);
        this.originalSkin = loadedSkin.image();
        this.skinReadBackFromGpu = loadedSkin.readBackFromGpu();

        if (player instanceof Player
                && Minecraft.getInstance().player != null
                && player.etf$getUuid().equals(Minecraft.getInstance().player.getUUID())) {
            clientPlayerOriginalSkinImageForTool = originalSkin;
        }
        checkTexture();
    }

    public static final ETFException TRY_AGAIN_LATER = new ETFException("try again later");

    private static final ExecutorService SKIN_LOAD_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ETF skin loader");
        thread.setDaemon(true);
        return thread;
    });

    // Call from render thread, may offload to another
    public static CompletableFuture<LoadedSkin> loadSkinAsync(ETFPlayerEntity player, ResourceLocation rendererGivenSkin) throws Exception {
        final boolean isPlayer = player instanceof Player;
        //#if MC < 12104
        //$$ HttpTexture skin =
        //#if MC >= 12002
        //$$         (HttpTexture) Minecraft.getInstance().getSkinManager().skinTextures.textureManager.getTexture(rendererGivenSkin, null);
        //#else
        //$$         (HttpTexture) Minecraft.getInstance().getSkinManager().textureManager.getTexture(rendererGivenSkin, null);
        //#endif
        //$$ File file = Objects.requireNonNull(skin.file);
        //$$ return CompletableFuture.supplyAsync(() -> {
        //$$     try (FileInputStream fileInputStream = new FileInputStream(file)) {
        //$$         return NativeImage.read(fileInputStream);
        //$$     } catch (IOException e) {
        //$$         throw new CompletionException(e);
        //$$     }
        //$$ }, SKIN_LOAD_EXECUTOR).handleAsync((img, error) -> {
        //$$     if (error != null) throw error instanceof CompletionException completion ? completion : new CompletionException(error);
        //$$     remappingETFSkin = true;
        //$$     try {
        //$$         return LoadedSkin.fromCpu(skin.processLegacySkin(img));
        //$$     } finally {
        //$$         remappingETFSkin = false;
        //$$     }
        //$$ }, Minecraft.getInstance());
        //#else
        //#if MC >= 26.4
        //$$ if (DEBUG_FORCE_GPU_READBACK && rendererGivenSkin != null) {
        //$$     return debugReadRendererSkinFromGpuAndCompare(rendererGivenSkin);
        //$$ }
        //#endif
        if (player instanceof AbstractClientPlayer abstractClientPlayer) {
            NativeImage fromRenderer = tryLoadSkinFromRendererIfProfileTextureIdDiffers(abstractClientPlayer, rendererGivenSkin);
            if (fromRenderer != null) return CompletableFuture.completedFuture(LoadedSkin.fromCpu(fromRenderer));
            //#if MC >= 26.4
            //$$ // the renderer was given a skin ETF has no CPU copy of, e.g. one a skin changer mod registered itself
            //$$ if (rendererSkinDiffersFromProfile(abstractClientPlayer, rendererGivenSkin)
            //$$         && !ETFUtils2.hasRegisteredNativeImage(rendererGivenSkin)) {
            //$$     return readRendererSkinFromGpu(rendererGivenSkin);
            //$$ }
            //#endif
        }

        final SkinSource source = getSkinSourceOfPlayer(player);
        return CompletableFuture.supplyAsync(() -> {
            try {
                return source.download();
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, SKIN_LOAD_EXECUTOR).thenApply(LoadedSkin::fromCpu).exceptionallyComposeAsync(error -> {
            Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
            if (cause instanceof IOException) {
                // skin changer mods may register a skin that was never downloaded to the skin cache folder
                NativeImage copy = getRendererSkinCopyElseNull(rendererGivenSkin);
                if (copy != null) return CompletableFuture.completedFuture(LoadedSkin.fromCpu(copy));
                //#if MC >= 26.4
                //$$ if (rendererGivenSkin != null) return readRendererSkinFromGpu(rendererGivenSkin);
                //#endif
            }
            return CompletableFuture.failedFuture(cause instanceof CompletionException ? cause : new CompletionException(cause));
        }, Minecraft.getInstance()).thenApply(skin -> {
            remappingETFSkin = true;
            try {
                return new LoadedSkin(SkinTextureDownloader.processLegacySkin(skin.image(), "ETF pre test, skin check"), skin.readBackFromGpu());
            } finally {
                remappingETFSkin = false;
            }
        });
        //#endif
    }

    //#if MC >= 26.4
    //$$ /**
    //$$  * Debug only, off by default. Launch with {@code -Detf.debug.forceGpuReadback=true} to load every player skin by
    //$$  * reading it back off the GPU, comparing it against ETF's CPU copy when one exists.
    //$$  */
    //$$ private static final boolean DEBUG_FORCE_GPU_READBACK = Boolean.getBoolean("etf.debug.forceGpuReadback");
    //$$
    //$$ private static CompletableFuture<LoadedSkin> debugReadRendererSkinFromGpuAndCompare(Identifier rendererGivenSkin) {
    //$$     NativeImage expected = ETFUtils2.getRegisteredNativeImageCopyElseNull(rendererGivenSkin);
    //$$     return readRendererSkinFromGpu(rendererGivenSkin).whenComplete((skin, error) -> {
    //$$         try {
    //$$             if (error != null) {
    //$$                 ETFUtils2.logError("[GPU readback debug] " + rendererGivenSkin + " failed: " + error);
    //$$             } else if (expected == null) {
    //$$                 ETFUtils2.logMessage("[GPU readback debug] " + rendererGivenSkin + " read back, no CPU copy to compare against");
    //$$             } else if (expected.getWidth() != skin.image().getWidth() || expected.getHeight() != skin.image().getHeight()) {
    //$$                 ETFUtils2.logError("[GPU readback debug] " + rendererGivenSkin + " size mismatch, CPU "
    //$$                         + expected.getWidth() + "x" + expected.getHeight() + " vs GPU " + skin.image().getWidth() + "x" + skin.image().getHeight());
    //$$             } else {
    //$$                 int diffs = 0;
    //$$                 int firstX = -1, firstY = -1, firstCpu = 0, firstGpu = 0;
    //$$                 for (int y = 0; y < expected.getHeight(); y++) {
    //$$                     for (int x = 0; x < expected.getWidth(); x++) {
    //$$                         int cpu = expected.getPixel(x, y);
    //$$                         int gpu = skin.image().getPixel(x, y);
    //$$                         if (cpu != gpu) {
    //$$                             if (diffs++ == 0) {
    //$$                                 firstX = x; firstY = y; firstCpu = cpu; firstGpu = gpu;
    //$$                             }
    //$$                         }
    //$$                     }
    //$$                 }
    //$$                 if (diffs == 0) {
    //$$                     ETFUtils2.logMessage("[GPU readback debug] " + rendererGivenSkin + " matches the CPU copy");
    //$$                 } else {
    //$$                     ETFUtils2.logError("[GPU readback debug] " + rendererGivenSkin + " has " + diffs + " differing pixels, first at "
    //$$                             + firstX + "," + firstY + " CPU #" + Integer.toHexString(firstCpu) + " vs GPU #" + Integer.toHexString(firstGpu));
    //$$                 }
    //$$             }
    //$$         } finally {
    //$$             if (expected != null) expected.close();
    //$$         }
    //$$     });
    //$$ }
    //$$
    //$$ /**
    //$$  * 26.4+ textures only live on the GPU, so a skin ETF has no CPU copy of has to be read back from its GPU texture.
    //$$  * The result is the skin as it was registered, after the registering code's own processing.
    //$$  * Must be called on the render thread.
    //$$  */
    //$$ private static CompletableFuture<LoadedSkin> readRendererSkinFromGpu(Identifier rendererGivenSkin) {
    //$$     return ETFUtils2.readTextureFromGpu(rendererGivenSkin).thenApply(image -> {
    //$$         if (image.getWidth() != 64 || (image.getHeight() != 64 && image.getHeight() != 32)) {
    //$$             int width = image.getWidth();
    //$$             int height = image.getHeight();
    //$$             image.close();
    //$$             throw new CompletionException(new ETFException("Skin read back from the GPU has invalid size " + width + "x" + height + ": " + rendererGivenSkin));
    //$$         }
    //$$         return new LoadedSkin(image, true);
    //$$     });
    //$$ }
    //#endif

    //#if MC >= 12104

    /**
     * ResourceLocation the skin manager associates with this profile (may lag behind the texture the renderer bound).
     * Used to detect mismatches so we sample pixels from the renderer texture for ETF markers (e.g. async skin updates).
     */
    private static @Nullable ResourceLocation profileSkinTextureLocation(GameProfile gameProfile) {
        //#if MC >= 12109
        return Minecraft.getInstance().getSkinManager().get(gameProfile).getNow(Optional.empty())
                .map(playerSkin -> playerSkin.body().texturePath())
                .orElse(null);
        //#else
        //$$ return Minecraft.getInstance().getSkinManager().getInsecureSkin(gameProfile).texture();
        //#endif
    }

    private static boolean rendererSkinDiffersFromProfile(AbstractClientPlayer abstractClientPlayer, @Nullable ResourceLocation rendererSkin) {
        if (rendererSkin == null) {
            return false;
        }
        ResourceLocation profileSkin = profileSkinTextureLocation(abstractClientPlayer.getGameProfile());
        return profileSkin != null && !profileSkin.equals(rendererSkin);
    }

    /**
     * If the renderer's skin id differs from the profile's skin id, copies the pixels of the renderer's skin texture.
     * Vanilla can show the correct skin while {@link #getSkinSourceOfPlayer} still resolves an older cache path.
     *
     * @return a copy of the renderer's skin texture, or null if the ids match or it could not be read
     */
    private static @Nullable NativeImage tryLoadSkinFromRendererIfProfileTextureIdDiffers(AbstractClientPlayer abstractClientPlayer, @Nullable ResourceLocation rendererSkin) {
        if (!rendererSkinDiffersFromProfile(abstractClientPlayer, rendererSkin)) {
            return null;
        }
        NativeImage fromRenderer = ETFUtils2.getNativeImageElseNull(rendererSkin);
        try (fromRenderer) {
            if (fromRenderer == null) {
                return null;
            }
            if (fromRenderer.getWidth() >= 64 && (fromRenderer.getHeight() >= 64 || fromRenderer.getHeight() == 32)) {
                NativeImage copy = new NativeImage(fromRenderer.getWidth(), fromRenderer.getHeight(), false);
                copy.copyFrom(fromRenderer);
                return copy;
            }
            return null;
        }
    }

    /**
     * Where a skin is cached and where to download it from. {@link #download()} blocks on file and network IO, so it
     * must not run on the render thread.
     */
    private record SkinSource(Path path, String url) {
        NativeImage download() throws IOException {
            //#if MC >= 12109
            return downloader.downloadSkin(path, url);
            //#else
            //$$ return SkinTextureDownloader.downloadSkin(path, url);
            //#endif
        }
    }

    private static @Nullable NativeImage getRendererSkinCopyElseNull(@Nullable ResourceLocation rendererGivenSkin) {
        if (rendererGivenSkin == null) return null;
        //#if MC > 26.4
        //$$ check this now that skin changer mods are probably updated
        //#elseif MC >= 26.4
        //$$ // only knows skins that went through vanilla's registerTextureInManager() or ETF's own registering,
        //$$ // anything else falls back to readRendererSkinFromGpu()
        //$$ return ETFUtils2.getRegisteredNativeImageCopyElseNull(rendererGivenSkin);
        //#else
        var texture = Minecraft.getInstance().getTextureManager().getTexture(rendererGivenSkin);
        if (texture instanceof DynamicTexture dynamicTexture) {
            NativeImage px = Objects.requireNonNull(dynamicTexture.getPixels());
            NativeImage copy = new NativeImage(px.getWidth(), px.getHeight(), false);
            copy.copyFrom(px);
            return copy;
        }
        return null;
        //#endif
    }

    //mostly a copy of new skin downloading code, except we want to grab the nativeImage of the skin itself without any edits
    private static @NotNull SkinSource getSkinSourceOfPlayer(final ETFPlayerEntity clientPlayer) throws Exception {

        String url;
        GameProfile gameProfile;
        if (clientPlayer instanceof AbstractClientPlayer abstractClientPlayer) {
            gameProfile = abstractClientPlayer.getGameProfile();

            //#if MC >= 12109
            try {
                var playerSkinOptional = Minecraft.getInstance().getSkinManager().get(gameProfile).getNow(Optional.empty());
                if (playerSkinOptional.isEmpty())
                    throw TRY_AGAIN_LATER;

                var minecraftProfileTexture = playerSkinOptional.get().body();
                if (!(minecraftProfileTexture instanceof ClientAsset.DownloadedTexture))
                    throw new ETFException("No profile texture found 2 for player: " + gameProfile.name());

                url = ((ClientAsset.DownloadedTexture) minecraftProfileTexture).url();
            } catch (ETFException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            //#else
            //$$ url = abstractClientPlayer.getSkin().textureUrl();
            //#endif
        } else if (clientPlayer instanceof SkullBlockEntity skull && skull.getOwnerProfile() != null) {

            //#if MC >= 12109
            gameProfile = skull.getOwnerProfile().partialProfile(); //todo is partial enough?
            try {
                var playerSkinOptional = Minecraft.getInstance().getSkinManager().get(gameProfile).getNow(Optional.empty());
                if (playerSkinOptional.isEmpty())
                    throw TRY_AGAIN_LATER;

                var minecraftProfileTexture = playerSkinOptional.get().body();
                if (!(minecraftProfileTexture instanceof ClientAsset.DownloadedTexture))
                    throw new ETFException("No profile texture found 2 for player: " + gameProfile.name());

                url = ((ClientAsset.DownloadedTexture) minecraftProfileTexture).url();
            } catch (ETFException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            //#else
            //$$ gameProfile = skull.getOwnerProfile().gameProfile();
            //$$ url = Minecraft.getInstance().getSkinManager().getInsecureSkin(gameProfile).textureUrl();
            //#endif
        } else {
            throw new ETFException("Invalid player type to get skin for ETF: " + clientPlayer.getClass());
        }

        //#if MC >= 12109
        String string = Hashing.sha1().hashUnencodedChars(FilenameUtils.getBaseName(url)).toString();
        //#else
        //$$ var minecraftProfileTexture = Minecraft.getInstance().getSkinManager().sessionService.getTextures(gameProfile).skin();
        //$$ if (minecraftProfileTexture == null) throw new ETFException("No profile texture found for player: " + gameProfile.getName());
        //$$
        //$$ String string = Hashing.sha1().hashUnencodedChars(minecraftProfileTexture.getHash()).toString();
        //#endif

        Path path = Minecraft.getInstance().getSkinManager().skinTextures.
                root.resolve(string.length() > 2 ? string.substring(0, 2) : "xx").resolve(string);
        return new SkinSource(path, url);
    }
    //#endif

    //#if MC >= 12109
    private static final SkinTextureDownloader downloader = new SkinTextureDownloader(Minecraft.getInstance().getProxy(), Minecraft.getInstance().getTextureManager(), Minecraft.getInstance());
    //#endif


    //THIS REPRESENTS A NON FEATURED SKIN
    // must still create an object as the identifier is important to detect skin changes from other mods
    private ETFPlayerTexture(Key key, boolean shouldRetryOnFail) {
        this.player = null;
        this.shouldRetryOnFail = shouldRetryOnFail;
        this.normalVanillaSkinIdentifier = key.skin();
        this.mapKey = key;
        this.skinReadBackFromGpu = false;
    }

    public ETFPlayerTexture() {
        //exists only for tool
        this.skinReadBackFromGpu = false;
        this.player = (ETFPlayerEntity) Minecraft.getInstance().player;
        assert player != null;
        this.normalVanillaSkinIdentifier = getClientPlayerSkin();
        this.mapKey = new Key(player.etf$getUuid(), normalVanillaSkinIdentifier);
        if (player.etf$getEntity() != null) {
            NativeImage skin = ETFUtils2.getNativeImageElseNull(normalVanillaSkinIdentifier);
            if (skin != null) {
                clientPlayerOriginalSkinImageForTool = skin;
                changeSkinToThisForTool(skin);
                return;
            }
        }

        ETFUtils2.logError("ETFPlayerTexture went wrong");
    }

    @Nullable
    private static NativeImage returnMatchPixels(NativeImage baseSkin, int[] boundsToCheck, boolean invertMatch) {
        return returnMatchPixels(baseSkin, boundsToCheck, null, invertMatch);
    }

    // returns a native image with only pixels that match those contained in the boundsToCheck region of baseSkin
    // if second is not null it will return an altered version of that instead of baseSkin
    // will also return null if there is nothing to check or no matching pixels
    @Nullable
    private static NativeImage returnMatchPixels(NativeImage baseSkin, int[] boundsToCheck, @Nullable NativeImage second, boolean invertMatch) {
        if (baseSkin == null || boundsToCheck == null) return null;

        boolean hasSecondImageToBeUsedAsBase = second != null;
        Set<Integer> matchColors = new HashSet<>();
        for (int x = boundsToCheck[0]; x <= boundsToCheck[2]; x++) {
            for (int y = boundsToCheck[1]; y <= boundsToCheck[3]; y++) {
                if (baseSkin.getLuminanceOrAlpha(x, y) != 0) {
                    matchColors.add(ETFUtils2.getPixel(baseSkin, x, y));
                }
            }
        }
        if (matchColors.isEmpty()) {
            return null;
        } else {
            NativeImage texture;
            if (!hasSecondImageToBeUsedAsBase) {
                texture = new NativeImage(baseSkin.getWidth(), baseSkin.getHeight(), false);
                texture.copyFrom(baseSkin);
            } else {
                texture = new NativeImage(second.getWidth(), second.getHeight(), false);
                texture.copyFrom(second);
            }
            for (int x = 0; x < texture.getWidth(); x++) {
                for (int y = 0; y < texture.getHeight(); y++) {
                    if (invertMatch) {
                        if (matchColors.contains(ETFUtils2.getPixel(texture, x, y))) {
                            ETFUtils2.setPixel(texture, x, y, 0);
                        }
                    } else {
                        if (!matchColors.contains(ETFUtils2.getPixel(texture, x, y))) {
                            ETFUtils2.setPixel(texture, x, y, 0);
                        }
                    }
                }
            }
            return returnNullIfEmptyImage(texture);
        }

    }

    @Nullable
    private static NativeImage returnNullIfEmptyImage(NativeImage imageToCheck) {
        boolean foundAPixel = false;
        upper:
        for (int x = 0; x < imageToCheck.getWidth(); x++) {
            for (int y = 0; y < imageToCheck.getHeight(); y++) {
                if (ETFUtils2.getPixel(imageToCheck, x, y) != 0) {
                    foundAPixel = true;
                    break upper;
                }
            }
        }
        return foundAPixel ? imageToCheck : null;
    }

    private static int[] getSkinPixelBounds(String choiceKey) {
        return switch (choiceKey) {
            case "marker1" -> new int[]{56, 16, 63, 23};
            case "marker2" -> new int[]{56, 24, 63, 31};
            case "marker3" -> new int[]{56, 32, 63, 39};
            case "marker4" -> new int[]{56, 40, 63, 47};
            case "optimizedEyeSmall" -> new int[]{12, 16, 19, 16};
            case "optimizedEye2High" -> new int[]{12, 16, 19, 17};
            case "optimizedEye2High_second" -> new int[]{12, 18, 19, 19};
            case "optimizedEye4High" -> new int[]{12, 16, 19, 19};
            case "optimizedEye4High_second" -> new int[]{36, 16, 43, 19};
            case "face1" -> new int[]{0, 0, 7, 7};
            case "face2" -> new int[]{24, 0, 31, 7};
            case "face3" -> new int[]{32, 0, 39, 7};
            case "face4" -> new int[]{56, 0, 63, 7};
            case "cape1" -> new int[]{12, 32, 19, 35};
            case "cape2" -> new int[]{36, 32, 43, 35};
            case "cape3" -> new int[]{12, 48, 19, 51};
            case "cape4" -> new int[]{28, 48, 35, 51};
            case "cape5" -> new int[]{44, 48, 51, 51};
            case "cape5.1" -> new int[]{44, 48, 45, 51};
            case "cape5.2" -> new int[]{46, 48, 47, 51};
            case "cape5.3" -> new int[]{48, 48, 49, 51};
            case "cape5.4" -> new int[]{50, 48, 51, 51};
            case "capeVertL" -> new int[]{1, 1, 1, 16};
            case "capeVertR" -> new int[]{10, 1, 10, 16};
            case "capeHorizL" -> new int[]{1, 1, 10, 1};
            case "capeHorizR" -> new int[]{1, 16, 10, 16};
            default -> new int[]{0, 0, 0, 0};
        };
    }

    private static NativeImage returnOptimizedBlinkFace(NativeImage baseSkin, int[] eyeBounds, int eyeHeightFromTopDown) {
        return returnOptimizedBlinkFace(baseSkin, eyeBounds, eyeHeightFromTopDown, null);
    }

    private static NativeImage returnOptimizedBlinkFace(NativeImage baseSkin, int[] eyeBounds, int eyeHeightFromTopDown, int[] secondLayerBounds) {
        NativeImage texture = new NativeImage(64, 64, false);
        texture.copyFrom(baseSkin);
        //copy face
        copyToPixels(baseSkin, texture, eyeBounds, 8, 8 + (eyeHeightFromTopDown - 1));
        //copy face overlay
        if (secondLayerBounds != null) {
            copyToPixels(baseSkin, texture, secondLayerBounds, 40, 8 + (eyeHeightFromTopDown - 1));
        }
        return texture;
    }

    private static void forceSolidLowerSkin(NativeImage skin) {
        try {
            stripAlphaInclusive(skin, 8, 0, 23, 15);
            stripAlphaInclusive(skin, 0, 20, 55, 31);
            stripAlphaInclusive(skin, 0, 8, 7, 15);
            stripAlphaInclusive(skin, 24, 8, 31, 15);
            stripAlphaInclusive(skin, 0, 16, 11, 19);
            stripAlphaInclusive(skin, 20, 16, 35, 19);
            stripAlphaInclusive(skin, 44, 16, 51, 19);
            stripAlphaInclusive(skin, 20, 48, 27, 51);
            stripAlphaInclusive(skin, 36, 48, 43, 51);
            stripAlphaInclusive(skin, 16, 52, 47, 63);
        } catch (Exception ignored) {
        }
    }

    private static NativeImage getCoatTexture(NativeImage skin, int lengthOfCoat, boolean ignoreTopTexture) {

        NativeImage coat = new NativeImage(64, 64, false);
        coat.fillRect(0, 0, 64, 64, 0);

        //top
        if (!ignoreTopTexture) {
            copyToPixels(skin, coat, 4, 32, 7, 35 + lengthOfCoat, 20, 32);
            copyToPixels(skin, coat, 4, 48, 7, 51 + lengthOfCoat, 24, 32);
        }
        //sides
        copyToPixels(skin, coat, 0, 36, 7, 36 + lengthOfCoat, 16, 36);
        copyToPixels(skin, coat, 12, 36, 15, 36 + lengthOfCoat, 36, 36);
        copyToPixels(skin, coat, 4, 52, 15, 52 + lengthOfCoat, 24, 36);
        return coat;

    }

    private static void copyToPixels(NativeImage source, NativeImage dest, int[] bounds, int copyToX, int CopyToY) {
        copyToPixels(source, dest, bounds[0], bounds[1], bounds[2], bounds[3], copyToX, CopyToY);
    }

    private static void copyToPixels(NativeImage source, NativeImage dest, int x1, int y1, int x2, int y2, int copyToX, int copyToY) {
        int copyToXRelative = copyToX - x1;
        int copyToYRelative = copyToY - y1;
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                ETFUtils2.setPixel(dest, x + copyToXRelative, y + copyToYRelative, ETFUtils2.getPixel(source, x, y));
            }
        }
    }

    private static void deletePixels(NativeImage source, int x1, int y1, int x2, int y2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                ETFUtils2.setPixel(source, x, y, 0);
            }
        }
    }

    public static int getSkinPixelColourToNumber(int color) {
        //            pink   cyan     red       green      brown    blue     orange     yellow
        //colours = -65281, -256, -16776961, -16711936, -16760705, -65536, -16744449, -14483457
        return switch (color) {
            case -65281 -> 1;
            case -256 -> 2;
            case -16776961 -> 3;
            case -16711936 -> 4;
            case -16760705 -> 5;
            case -65536 -> 6;
            case -16744449 -> 7;
            case -14483457 -> 8;
            case -12362096 -> 666; //villager nose color
            default -> color;
        };
    }

    public static int getSkinNumberToPixelColour(int color) {
        //            pink   cyan     red       green      brown    blue     orange     yellow
        //colours = -65281, -256, -16776961, -16711936, -16760705, -65536, -16744449, -14483457
        return switch (color) {
            case 1 -> -65281;
            case 2 -> -256;
            case 3 -> -16776961;
            case 4 -> -16711936;
            case 5 -> -16760705;
            case 6 -> -65536;
            case 7 -> -16744449;
            case 8 -> -14483457;
            case 666 -> -12362096; //villager nose color
            default -> color;
        };
    }

    private static void stripAlphaInclusive(NativeImage image, int x1, int y1, int x2, int y2) {
        for (int i = x1; i <= x2; ++i) {
            for (int j = y1; j <= y2; ++j) {
                ETFUtils2.setPixel(image, i, j, ETFUtils2.getPixel(image, i, j) | -16777216);
            }
        }

    }


    @Nullable
    public ResourceLocation getBaseTextureIdentifierOrNullForVanilla(Player player) {
        return getBaseTextureIdentifierOrNullForVanilla(ETFEntityRenderState.forEntity((ETFPlayerEntity) player));
    }

    @Nullable
    public ResourceLocation getBaseTextureIdentifierOrNullForVanilla(ETFEntityRenderState player) {
        this.player = (ETFPlayerEntity) player.entity();//refresh player data
        if (etfTextureOfFinalBaseSkin != null && (canUseFeaturesForThisPlayer())) {
            return etfTextureOfFinalBaseSkin.getTextureIdentifier(player);
        }
        return null;
    }


    @Nullable
    public ResourceLocation getBaseHeadTextureIdentifierOrNullForVanilla() {
        if (etfTextureOfFinalBaseSkin != null && (canUseFeaturesForThisPlayer())) {
            return etfTextureOfFinalBaseSkin.getTextureIdentifier(null);
        }
        return null;
    }

    @Nullable
    public ResourceLocation getBaseTextureEmissiveIdentifierOrNullForNone() {
        if (hasEmissives && canUseFeaturesForThisPlayer() && etfTextureOfFinalBaseSkin != null) {
            return etfTextureOfFinalBaseSkin.getEmissiveIdentifierOfCurrentState();
        }
        return null;
    }

    public boolean canUseFeaturesForThisPlayer() {
        return isTextureReady
                && hasFeatures
                && (//not on enemy team or doesn't matter
                ETF.config().getConfig().enableEnemyTeamPlayersSkinFeatures
                        || (player.etf$isTeammate(Minecraft.getInstance().player)
                        || player.etf$getScoreboardTeam() == null));
    }

    public boolean shouldRetryOnFail = false;

    private void skinFailed(String reason) {
        skinFailed(reason, false);
    }

    private void skinFailed(@Nullable String reason, boolean retryLater) {
        if (!(UScreen.currentScreen() instanceof ETFConfigScreenSkinTool)) {
            ETFManager.getInstance().PLAYER_TEXTURE_MAP.put(mapKey, new ETFPlayerTexture(mapKey, retryLater));
        } else if (reason != null) {
            ETFUtils2.logError("something went wrong applying skin in tool, or skin features are not added: " + reason);
        }
    }

    public void checkTexture() {
        if (originalSkin == null) {
            skinFailed("null skin");
            return;
        }

        if (originalSkin != null) {
            if (
                    //region marker check
                    ETFUtils2.getPixel(originalSkin, 1, 16) == -16776961 &&
                    ETFUtils2.getPixel(originalSkin, 0, 16) == -16777089 &&
                    ETFUtils2.getPixel(originalSkin, 0, 17) == -16776961 &&
                    ETFUtils2.getPixel(originalSkin, 2, 16) == -16711936 &&
                    ETFUtils2.getPixel(originalSkin, 3, 16) == -16744704 &&
                    ETFUtils2.getPixel(originalSkin, 3, 17) == -16711936 &&
                    ETFUtils2.getPixel(originalSkin, 0, 18) == -65536 &&
                    ETFUtils2.getPixel(originalSkin, 0, 19) == -8454144 &&
                    ETFUtils2.getPixel(originalSkin, 1, 19) == -65536 &&
                    ETFUtils2.getPixel(originalSkin, 3, 18) == -1 &&
                    ETFUtils2.getPixel(originalSkin, 2, 19) == -1 &&
                    ETFUtils2.getPixel(originalSkin, 3, 18) == -1
                    //endregion
            ) {
                String textureName = mapKey.textureName();

                NativeImage modifiedSkin = ETFUtils2.emptyNativeImage(originalSkin.getWidth(), originalSkin.getHeight());
                modifiedSkin.copyFrom(originalSkin);

                hasFeatures = true;
                ETFUtils2.logMessage("Found skin for Player {" + player.etf$getName().getString() + "} with ETF texture features in skin. " + normalVanillaSkinIdentifier);
                if (skinReadBackFromGpu) {
                    ETFUtils2.logWarn(" - Skin had to be read from the GPU directly (probably because of a skin changer mod), so some ETF skin settings such as custom transparency, may not have been applied.");
                }

                //region pixel choices

                //locate and convert choices to ints
                int[] choiceBoxChoices = {
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 52, 16)), //blink
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 52, 17)), //jacket choice
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 52, 18)), //jacket height
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 52, 19)), //blink height
                        0, /// REMOVED getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 53, 16)), //cape choice
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 53, 17)), //nose choice
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 53, 18)), //no transparency choice
                        // getSkinPixelColourToNumber(originalSkin.getColor(53, 18)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(53, 19)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(54, 16)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(54, 17)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(54, 18)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(54, 19)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(55, 16)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(55, 17)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(55, 18)),
                        // getSkinPixelColourToNumber(originalSkin.getColor(55, 19))
                };
                if (choiceBoxChoices[2] < 1 || choiceBoxChoices[2] > 8) {
                    choiceBoxChoices[2] = 1;
                }

                //endregion
                //region villager nose

                //deprecated old villager nose method
                boolean noseUpper = (getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 43, 13)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 44, 13)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 43, 14)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 44, 14)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 43, 15)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 44, 15)) == 666);
                boolean noseLower = (getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 11, 13)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 12, 13)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 11, 14)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 12, 14)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 11, 15)) == 666
                        && getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 12, 15)) == 666);
                hasVillagerNose = noseLower || noseUpper;
                boolean removeNosePixels = noseUpper;
                if (noseUpper) {
                    deletePixels(modifiedSkin, 43, 13, 44, 15);
                }

                //endregion
                //region nose texture

                NativeImage noseTexture = null;
                int noseChoice = choiceBoxChoices[5];
                if (noseChoice >= 1 && noseChoice <= 9) {
                    if (noseChoice == 1 || noseChoice == 7 || noseChoice == 8 || noseChoice == 9) {
                        hasVillagerNose = true;
                        noseType = ETFConfigScreenSkinTool.NoseType.NONE.getByColorId(noseChoice);
                        if (noseChoice > 7) {
                            removeNosePixels = true;
                            deletePixels(modifiedSkin, 43, 13, 44, 15);
                        }
                    } else {
                        noseTexture = ETFUtils2.emptyNativeImage(8, 8);
                        int[] bounds;
                        switch (noseChoice) {
                            case 3:
                                noseType = ETFConfigScreenSkinTool.NoseType.TEXTURED_2;
                                bounds = getSkinPixelBounds("cape2");
                                break;
                            case 4:
                                noseType = ETFConfigScreenSkinTool.NoseType.TEXTURED_3;
                                bounds = getSkinPixelBounds("cape3");
                                break;
                            case 5:
                                noseType = ETFConfigScreenSkinTool.NoseType.TEXTURED_4;
                                bounds = getSkinPixelBounds("cape4");
                                break;
                            case 6:
                                noseType = ETFConfigScreenSkinTool.NoseType.TEXTURED_5;
                                bounds = getSkinPixelBounds("cape5");
                                break;
                            default:
                                noseType = ETFConfigScreenSkinTool.NoseType.TEXTURED_1;
                                bounds = getSkinPixelBounds("cape1");
                                break;
                        }

                        int noseY = 0;
                        for (int x = bounds[0]; x <= bounds[2]; x++) {
                            int noseX = 0;
                            for (int y = bounds[1]; y <= bounds[3]; y++) {
                                ETFUtils2.setPixel(noseTexture, noseX, noseY, ETFUtils2.getPixel(originalSkin, x, y));
                                noseX++;
                            }
                            noseY++;
                        }
                        //copy flip to other side
                        for (int x = 4; x < 8; x++) {
                            for (int y = 0; y < 8; y++) {
                                ETFUtils2.setPixel(noseTexture, x, y, ETFUtils2.getPixel(noseTexture, 7 - x, y));
                            }
                        }
                        //correct vertical alignment
                        for (int x = 0; x < 8; x++) {
                            for (int y = 0; y < 4; y++) {
                                int lowerColour = ETFUtils2.getPixel(noseTexture, x, y + 4);
                                ETFUtils2.setPixel(noseTexture, x, y + 4, ETFUtils2.getPixel(noseTexture, x, y));
                                ETFUtils2.setPixel(noseTexture, x, y, lowerColour);
                            }
                        }

                        texturedNoseIdentifier = skinRes(textureName + "_nose.png");
                        ETFUtils2.registerNativeImageToIdentifier(noseTexture, texturedNoseIdentifier);
                    }
                }

                //endregion
                //region coat

                //check for coat bottom
                //pink to copy coat    light blue to remove from legs
                NativeImage coatSkin = null;
                int controllerCoat = choiceBoxChoices[1];
                if (controllerCoat >= 1 && controllerCoat <= 8) {
                    coatStyle = controllerCoat;
                    int lengthOfCoat = choiceBoxChoices[2] - 1;
                    coatLength = lengthOfCoat + 1;
                    coatIdentifier = skinRes(textureName + "_coat.png");
                    coatSkin = getCoatTexture(originalSkin, lengthOfCoat, controllerCoat >= 5);
                    ETFUtils2.registerNativeImageToIdentifier(coatSkin, coatIdentifier);
                    if (controllerCoat == 2 || controllerCoat == 4 || controllerCoat == 6 || controllerCoat == 8) {
                        //delete original pixel from skin
                        deletePixels(modifiedSkin, 4, 32, 7, 35);
                        deletePixels(modifiedSkin, 4, 48, 7, 51);
                        deletePixels(modifiedSkin, 0, 36, 15, 36 + lengthOfCoat);
                        deletePixels(modifiedSkin, 0, 52, 15, 52 + lengthOfCoat);
                    }
                    //red or green make fat coat
                    hasFatCoat = controllerCoat == 3 || controllerCoat == 4 || controllerCoat == 7 || controllerCoat == 8;
                } else {
                    coatIdentifier = null;
                }

                //endregion
                //region force solid skin

                wasForcedSolid = choiceBoxChoices[6] == 1;

                if (wasForcedSolid) {
                    forceSolidLowerSkin(modifiedSkin);
                }

                //endregion
                //region blink texture

                //create and register blink textures this will allow the ETFTexture to build these automatically
                NativeImage blinkSkinFile = null;
                NativeImage blinkSkinFile2 = null;
                ResourceLocation blinkIdentifier = skinRes(textureName + "_blink.png");
                ResourceLocation blink2Identifier = skinRes(textureName + "_blink2.png");

                int blinkChoice = choiceBoxChoices[0];
                this.blinkType = blinkChoice;
                if (blinkChoice >= 1 && blinkChoice <= 5) {

                    //check if lazy blink
                    if (blinkChoice <= 2) {
                        if (removeNosePixels) {
                            deletePixels(modifiedSkin, 35, 5, 36, 7);
                        }
                        //blink 1 frame if either pink or blue optional
                        blinkSkinFile = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("face1"), 1, getSkinPixelBounds("face3"));
                        ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile, blinkIdentifier);

                        //blink is 2 frames with blue optional
                        if (blinkChoice == 2) {
                            if (removeNosePixels) {
                                deletePixels(modifiedSkin, 59, 5, 60, 7);
                            }
                            blinkSkinFile2 = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("face2"), 1, getSkinPixelBounds("face4"));
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile2, blink2Identifier);
                        }
                    } else {
                        //Optimized blink
                        int eyeHeightTopDown = choiceBoxChoices[3];
                        this.blinkHeight = eyeHeightTopDown;
                        if (eyeHeightTopDown > 8 || eyeHeightTopDown < 1) {
                            eyeHeightTopDown = 1;
                        }
                        // Optimized 1p high eyes
                        if (blinkChoice == 3) {
                            blinkSkinFile = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("optimizedEyeSmall"), eyeHeightTopDown);
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile, blinkIdentifier);

                        } else if (blinkChoice == 4) {
                            blinkSkinFile = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("optimizedEye2High"), eyeHeightTopDown);
                            blinkSkinFile2 = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("optimizedEye2High_second"), eyeHeightTopDown);

                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile, blinkIdentifier);
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile2, blink2Identifier);
                        } else /*if( blinkChoice == 5)*/ {
                            blinkSkinFile = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("optimizedEye4High"), eyeHeightTopDown);
                            blinkSkinFile2 = returnOptimizedBlinkFace(modifiedSkin, getSkinPixelBounds("optimizedEye4High_second"), eyeHeightTopDown);
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile, blinkIdentifier);
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile2, blink2Identifier);
                        }
                    }
                }
                if (blinkSkinFile == null) blinkIdentifier = null;
                if (blinkSkinFile2 == null) blink2Identifier = null;

                //endregion
                //region emissives and enchants

                //check for marker choices
                //  1 = Emissives,  2 = Enchanted
                List<Integer> markerChoices = List.of(getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 1, 17)),
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 1, 18)),
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 2, 17)),
                        getSkinPixelColourToNumber(ETFUtils2.getPixel(originalSkin, 2, 18)));

                //region emissives

                //emissives
                NativeImage emissiveImage = null;
                NativeImage emissiveBlinkImage = null;
                NativeImage emissiveBlink2Image = null;
                ResourceLocation emissiveIdentifier = null;
                ResourceLocation blinkEmissiveIdentifier = null;
                ResourceLocation blink2EmissiveIdentifier = null;
                hasEmissives = markerChoices.contains(1);
                if (hasEmissives) {
                    int[] boxChosenBounds = getSkinPixelBounds("marker" + (markerChoices.indexOf(1) + 1));
                    emissiveImage = returnMatchPixels(modifiedSkin, boxChosenBounds, false);

                    if (emissiveImage != null) {
                        emissiveIdentifier = skinRes(textureName + "_e.png");
                        ETFUtils2.registerNativeImageToIdentifier(emissiveImage, emissiveIdentifier);
                        if (blinkSkinFile != null) {
                            emissiveBlinkImage = returnMatchPixels(blinkSkinFile, boxChosenBounds, false);
                            if (emissiveBlinkImage != null) {
                                blinkEmissiveIdentifier = skinRes(textureName + "_blink_e.png");
                                ETFUtils2.registerNativeImageToIdentifier(emissiveBlinkImage, blinkEmissiveIdentifier);
                            }
                        }
                        if (blinkSkinFile2 != null) {
                            emissiveBlink2Image = returnMatchPixels(blinkSkinFile2, boxChosenBounds, false);
                            if (emissiveBlink2Image != null) {
                                blink2EmissiveIdentifier = skinRes(textureName + "_blink2_e.png");
                                ETFUtils2.registerNativeImageToIdentifier(emissiveBlink2Image, blink2EmissiveIdentifier);
                            }
                        }
                        if (coatSkin != null) {
                            NativeImage checkCoat = returnMatchPixels(modifiedSkin, boxChosenBounds, coatSkin, false);

                            if (checkCoat != null) {
                                coatEmissiveIdentifier = skinRes(textureName + "_coat_e.png");
                                ETFUtils2.registerNativeImageToIdentifier(checkCoat, coatEmissiveIdentifier);
                            }
                        }
                        if (noseTexture != null) {
                            NativeImage checkNose = returnMatchPixels(modifiedSkin, boxChosenBounds, noseTexture, false);
                            if (checkNose != null) {
                                texturedNoseIdentifierEmissive = skinRes(textureName + "_nose_e.png");
                                ETFUtils2.registerNativeImageToIdentifier(checkNose, texturedNoseIdentifierEmissive);
                            }
                        }
                    } else {
                        hasEmissives = false;
                    }
                }

                //endregion
                //region enchant

                //enchant
                hasEnchant = markerChoices.contains(2);
                if (hasEnchant) {

                    //#if MC >= 12109 && MC < 26.2
                    boolean invertMatch = true;
                    //#else
                    //$$ boolean invertMatch = false;
                    //#endif

                    int[] boxChosenBounds = getSkinPixelBounds("marker" + (markerChoices.indexOf(2) + 1));
                    NativeImage check = returnMatchPixels(modifiedSkin, boxChosenBounds, invertMatch);
                    if (check != null) {
                        baseEnchantIdentifier = skinRes(textureName + "_enchant.png");
                        ETFUtils2.registerNativeImageToIdentifier(check, baseEnchantIdentifier);
                        if (blinkSkinFile != null) {
                            NativeImage checkBlink = returnMatchPixels(blinkSkinFile, boxChosenBounds, invertMatch);
                            if (checkBlink != null) {
                                baseEnchantBlinkIdentifier = skinRes(textureName + "_blink_enchant.png");
                                ETFUtils2.registerNativeImageToIdentifier(checkBlink, baseEnchantBlinkIdentifier);
                            }
                        }
                        if (blinkSkinFile2 != null) {
                            NativeImage checkBlink = returnMatchPixels(blinkSkinFile2, boxChosenBounds, invertMatch);
                            if (checkBlink != null) {
                                baseEnchantBlink2Identifier = skinRes(textureName + "_blink2_enchant.png");
                                ETFUtils2.registerNativeImageToIdentifier(checkBlink, baseEnchantBlink2Identifier);
                            }
                        }
                        if (coatSkin != null) {
                            NativeImage checkCoat = returnMatchPixels(modifiedSkin, boxChosenBounds, coatSkin, invertMatch);

                            if (checkCoat != null) {
                                coatEnchantedIdentifier = skinRes(textureName + "_coat_enchant.png");
                                ETFUtils2.registerNativeImageToIdentifier(checkCoat, coatEnchantedIdentifier);
                            }
                        }

                        if (noseTexture != null) {
                            NativeImage checkNose = returnMatchPixels(modifiedSkin, boxChosenBounds, noseTexture, invertMatch);

                            if (checkNose != null) {
                                texturedNoseIdentifierEnchanted = skinRes(textureName + "_nose_enchant.png");
                                ETFUtils2.registerNativeImageToIdentifier(checkNose, texturedNoseIdentifierEnchanted);
                            }
                        }
                    } else {
                        hasEnchant = false;
                    }
                }

                //endregion
                //endregion
                //region patched texture

                ResourceLocation modifiedSkinBlinkPatchedIdentifier = null;
                ResourceLocation modifiedSkinPatchedIdentifier = null;
                ResourceLocation modifiedSkinBlink2PatchedIdentifier = null;

                if (hasEmissives) {
                    if (emissiveImage != null) {
                        modifiedSkinPatchedIdentifier = skinRes(textureName + "_e_patched.png");
                        ETFTexture.patchTextureToRemoveZFightingWithOtherTexture(modifiedSkin, emissiveImage);

                        ETFUtils2.registerNativeImageToIdentifier(modifiedSkin, modifiedSkinPatchedIdentifier);
                        ETFManager.getInstance().ETF_TEXTURE_CACHE.put(modifiedSkinPatchedIdentifier,
                                ETFTexture.manual(modifiedSkinPatchedIdentifier, emissiveIdentifier, baseEnchantIdentifier));
                        if (blinkSkinFile != null) {
                            modifiedSkinBlinkPatchedIdentifier = skinRes(textureName + "_blink_e_patched.png");
                            ETFTexture.patchTextureToRemoveZFightingWithOtherTexture(blinkSkinFile, emissiveBlinkImage);
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile, modifiedSkinBlinkPatchedIdentifier);
                            ETFManager.getInstance().ETF_TEXTURE_CACHE.put(modifiedSkinBlinkPatchedIdentifier,
                                    ETFTexture.manual(modifiedSkinBlinkPatchedIdentifier, blinkEmissiveIdentifier, baseEnchantBlinkIdentifier));
                        }
                        if (blinkSkinFile2 != null) {
                            modifiedSkinBlink2PatchedIdentifier = skinRes(textureName + "_blink2_e_patched.png");
                            ETFTexture.patchTextureToRemoveZFightingWithOtherTexture(blinkSkinFile2, emissiveBlink2Image);
                            ETFUtils2.registerNativeImageToIdentifier(blinkSkinFile2, modifiedSkinBlink2PatchedIdentifier);
                            ETFManager.getInstance().ETF_TEXTURE_CACHE.put(modifiedSkinBlink2PatchedIdentifier,
                                    ETFTexture.manual(modifiedSkinBlink2PatchedIdentifier, blink2EmissiveIdentifier, baseEnchantBlink2Identifier));
                        }
                    }
                }

                //endregion

                ResourceLocation modifiedSkinIdentifier = skinRes(textureName + ".png");
                ETFUtils2.registerNativeImageToIdentifier(modifiedSkin, modifiedSkinIdentifier);

                //create etf texture with player initiator
                etfTextureOfFinalBaseSkin = ETFTexture.manual(modifiedSkinIdentifier,
                        blinkIdentifier,
                        blink2Identifier,
                        emissiveIdentifier,
                        blinkEmissiveIdentifier,
                        blink2EmissiveIdentifier,
                        baseEnchantIdentifier,
                        baseEnchantBlinkIdentifier,
                        baseEnchantBlink2Identifier,
                        modifiedSkinPatchedIdentifier,
                        modifiedSkinBlinkPatchedIdentifier,
                        modifiedSkinBlink2PatchedIdentifier);

                if (normalVanillaSkinIdentifier != null)
                    ETFManager.getInstance().ETF_TEXTURE_CACHE.put(normalVanillaSkinIdentifier, etfTextureOfFinalBaseSkin);
            } else {
                skinFailed("no marker");
            }
        } else {
            skinFailed("null skin");
        }
        isTextureReady = true;
    }

    public void changeSkinToThisForTool(NativeImage image) {
        if (this.player == null) this.player = (ETFPlayerEntity) Minecraft.getInstance().player;
        this.baseEnchantBlinkIdentifier = null;
        this.baseEnchantIdentifier = null;
        this.coatEmissiveIdentifier = null;
        this.coatEnchantedIdentifier = null;
        this.baseEnchantBlink2Identifier = null;
        this.etfTextureOfFinalBaseSkin = null;
        this.coatIdentifier = null;
        this.hasEmissives = false;
        this.hasEnchant = false;
        this.hasFatCoat = false;
        this.hasFeatures = false;
        this.hasVillagerNose = false;
        this.isTextureReady = false;

        this.coatStyle = 0;
        this.coatLength = 1;
        this.blinkHeight = 1;
        this.blinkType = 0;
        this.texturedNoseIdentifier = null;
        this.texturedNoseIdentifierEmissive = null;
        this.texturedNoseIdentifierEnchanted = null;
        this.noseType = ETFConfigScreenSkinTool.NoseType.NONE;

        this.originalSkin = image;
        checkTexture();

        if (etfTextureOfFinalBaseSkin != null)
            etfTextureOfFinalBaseSkin.setGUIBlink();
    }

}
