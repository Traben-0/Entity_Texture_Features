package traben.entity_texture_features.utils;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;

//#if MC >= 26.1
//$$ import net.minecraft.client.renderer.rendertype.RenderTypes;
//$$ import net.minecraft.client.renderer.Sheets;
//#endif
//#if MC >= 12109
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
//#endif
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.config.ETFConfigWarning;
import traben.entity_texture_features.config.ETFConfigWarnings;
import traben.entity_texture_features.features.ETFManager;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.features.state.ETFState;
import traben.entity_texture_features.features.texture_handlers.ETFTexture;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

import net.minecraft.ChatFormatting;
import net.minecraft.ResourceLocationException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
//#if MC >= 26.4
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import com.mojang.renderpearl.api.GpuFormat;
//$$ import com.mojang.renderpearl.api.buffers.GpuBuffer;
//$$ import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
//$$ import com.mojang.renderpearl.api.commands.CommandEncoder;
//$$ import com.mojang.renderpearl.api.commands.RenderPass;
//$$ import com.mojang.renderpearl.api.device.GpuDevice;
//$$ import com.mojang.renderpearl.api.textures.FilterMode;
//$$ import com.mojang.renderpearl.api.textures.GpuTexture;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//$$ import net.minecraft.client.renderer.RenderPassLayouts;
//$$ import net.minecraft.client.renderer.pipeline.RenderPipelines;
//$$ import net.minecraft.client.renderer.texture.ExternalTextureProvider;
//$$ import net.minecraft.client.renderer.texture.TextureResources;
//$$ import java.util.concurrent.CompletableFuture;
//#else
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
import net.minecraft.network.chat.MutableComponent;

//#if MC >= 12103
import net.minecraft.util.ARGB;
//#endif

//#if MC >= 12004
import net.minecraft.network.chat.contents.PlainTextContents;
//#else
//$$ import net.minecraft.network.chat.contents.LiteralContents;
//#endif
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;


public abstract class ETFUtils2 {


    //#if MC < 1.21
    //$$ @SuppressWarnings("removal") // Forge moment
    //#endif
    public static @NotNull ResourceLocation res(String fullPath){
        //#if MC >= 1.21
        return ResourceLocation.parse(fullPath);
        //#else
        //$$ return new ResourceLocation(fullPath);
        //#endif
    }

    //#if MC < 1.21
    //$$ @SuppressWarnings("removal") // Forge moment
    //#endif
    public static @NotNull ResourceLocation res(String namespace, String path){
        //#if MC >= 1.21
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //#else
        //$$ return new ResourceLocation(namespace, path);
        //#endif
    }

    private static final Map<ResourceLocation, ResourceLocation> SPRITE_TEXTURES = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Infers the texture file an atlas sprite was stitched from,
     * e.g. {@code minecraft:entity/shulker/shulker_red} -> {@code minecraft:textures/entity/shulker/shulker_red.png}.
     * <p>
     * This holds for the block entity atlases (chests, shulker boxes, beds, decorated pots, etc.).
     */
    public static @NotNull ResourceLocation getTextureOfSprite(@NotNull ResourceLocation spriteName) {
        ResourceLocation texture = SPRITE_TEXTURES.get(spriteName);
        if (texture != null) return texture;

        if (spriteName.getPath().endsWith(".png")) return spriteName;

        texture = res(spriteName.getNamespace(), "textures/" + spriteName.getPath() + ".png");
        // Nonstandard paths depend on the current illegal-path support setting, so don't cache those.
        if (isStandardPath(spriteName.getPath())) {
            SPRITE_TEXTURES.put(spriteName, texture);
        }
        return texture;
    }

    private static boolean isStandardPath(String path) {
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (!(c >= 'a' && c <= 'z') && !(c >= '0' && c <= '9')
                    && c != '_' && c != '-' && c != '.' && c != '/') {
                return false;
            }
        }
        return true;
    }

    public static void setPixel(NativeImage image, int x, int y, int color) {
        //#if MC >= 12103
        image.setPixel(x, y, ARGB.toABGR(color));
        //#else
        //$$ image.setPixelRGBA(x, y, color);
        //#endif
    }

    public static int getPixel(NativeImage image, int x, int y) {
        //#if MC >= 12103
        return ARGB.fromABGR( image.getPixel(x, y));
        //#else
        //$$ return image.getPixelRGBA(x, y);
        //#endif
    }

    //#if MC >= 26.1
    //$$ public static final int FULL_BRIGHT = 15728880;
    //#else
    public static final int FULL_BRIGHT = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
    //#endif

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int packLight(int sky, int block) {
        //#if MC >= 26.1
        //$$ return sky << 4 | block << 20;
        //#else
        return net.minecraft.client.renderer.LightTexture.pack(sky, block);
        //#endif
    }

    //#if MC >= 12109
    public static void submitModelPart(final PoseStack matrixStack, final SubmitNodeCollector submit, final int light, final ModelPart modelPart, final ETFTexture etfTexture, @Nullable ETFEntityRenderState state) {
        var texture = etfTexture.getTextureIdentifier(state);
        var emissive = etfTexture.getEmissiveIdentifierOfCurrentState();
        var enchanted = etfTexture.getEnchantIdentifierOfCurrentState();
        submitModelPart(matrixStack, submit, light, modelPart, texture, emissive, enchanted);
    }

    public static void submitModelPart(final PoseStack matrixStack, final SubmitNodeCollector submit, final int light, final ModelPart modelPart, @NotNull final ResourceLocation texture, @Nullable final ResourceLocation emissive, @Nullable final ResourceLocation enchanted) {
        submit.submitModelPart(modelPart, matrixStack,
                //#if MC>= 12111
                //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                //#else
                RenderType
                //#endif
                        .entityTranslucent(texture), light, OverlayTexture.NO_OVERLAY, null);
        if (emissive != null) {
            submitEmissiveModelPart(matrixStack, submit, modelPart, emissive);
        }
    }

    public static void submitEmissiveModelPart(final PoseStack matrixStack, final SubmitNodeCollector submit, final ModelPart modelPart, final @NotNull ResourceLocation emissive) {
        submit.submitModelPart(modelPart, matrixStack,
                //#if MC>= 12111
                //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                //#else
                RenderType
                //#endif
                        .entityTranslucent(emissive), ETF.EMISSIVE_FEATURE_LIGHT_VALUE, OverlayTexture.NO_OVERLAY, null);
    }

    public static void submitEnchantedModelPart(final PoseStack matrixStack, final SubmitNodeCollector submit, final int light, final ModelPart modelPart, final @NotNull ResourceLocation enchanted) {
        //#if MC == 26.2
        //$$ // From what I can see 26.2 applies the glint to a matching depth render, so we need to submit this first
        //$$ // using the armor offset layer for it to match depth with
        //$$ submit.submitModelPart(modelPart, matrixStack,net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(enchanted), light, OverlayTexture.NO_OVERLAY, null);
        //#endif
        submit.submitModelPart(modelPart, matrixStack,
                //#if MC >= 26.3
                //$$ net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCullGlint(enchanted), light, OverlayTexture.NO_OVERLAY, null);
                //#elseif MC >= 26.2
                //$$ net.minecraft.client.renderer.rendertype.RenderTypes.armorEntityGlint(), light, OverlayTexture.NO_OVERLAY, null);
                //#elseif MC >= 1.21.11
                //$$ net.minecraft.client.renderer.rendertype.RenderTypes.armorCutoutNoCull(enchanted), light, OverlayTexture.NO_OVERLAY, null, false, true);
                //#else
                RenderType.armorCutoutNoCull(enchanted), light, OverlayTexture.NO_OVERLAY, null, false, true);
                //#endif
    }
    //#endif

    public static int optifineHashing(int x) {
        // OptiFine integer hashing algorithm
        x ^= 0x3D ^ x >> 16;
        x += x << 3;
        x ^= x >> 4;
        x *= 668265261;
        x ^= x >> 15;
        return x;
    }

    @Deprecated // just to ide highlight usages
    public static void printDebugImage(NativeImage image) {
        if ((ETF.isFabric() == ETF.FABRIC_API) && ETF.getConfigDirectory() != null) {
            Path outputDirectory = Path.of(ETF.getConfigDirectory().toFile().getParent(), "\\ETF_debug_printout.png");
            try {
                image.writeToFile(outputDirectory);
                ETFUtils2.logMessage("printed debug image to: " + outputDirectory, false);
            } catch (Exception e) {
                ETFUtils2.logError(e.toString(), false);
            }
        }
    }

    public static ResourceLocation getETFVariantNotNullForInjector(ResourceLocation identifier) {
        // do not modify texture
        if (identifier == null
                || !ETFState.isStateActive()
                || !ETFState.isAllowedToRenderLayerTextureModify())
            return identifier;

        // get etf modified texture
        ETFTexture etfTexture = ETFManager.getInstance().parseETFTexture(identifier, ETFState.state());
        if (etfTexture == null) return identifier;

        if (ETFState.allowTexturePatching) {
            etfTexture.assertPatchedTextures();
        }
        ResourceLocation modified = etfTexture.getTextureIdentifier(ETFState.state());

        // check not null just to be safe, it shouldn't be however
        //noinspection ConstantValue
        if (modified == null) return identifier;

        // blinking & patched textures aren't known until now
        ETFManager.getInstance().TEXTURE_RENDER_LAYER_OVERRIDES.inherit(etfTexture.thisIdentifier, modified);
        return modified;
    }

    public static VertexConsumer replaceIfEnded(VertexConsumer consumer) {
        //#if MC >= 1.21
        if (!(consumer instanceof ETFVertexConsumer etf)) return consumer;

        if (consumer instanceof BufferBuilder builder) {
            if (builder.building) return consumer;
            var provider = etf.etf$getProvider();
            var layer = etf.etf$getRenderLayer();
            return provider == null || layer == null ? consumer : provider.getBuffer(layer);
        }

        etf.etf$replaceEndedDelegates();
        //#endif
        return consumer;
    }

    public static boolean isZOffsetLayer(RenderType layer, Optional<ResourceLocation> texture) {
        if (texture.isEmpty()) return false;
        ETFState.pushRenderLayerModifyState(false);
        try {
            return layer == zOffsetLayer(texture.get(), true) || layer == zOffsetLayer(texture.get(), false);
        } finally {
            ETFState.popRenderLayerModifyState();
        }
    }

    private static RenderType zOffsetLayer(ResourceLocation texture, boolean affectsOutline) {
        //#if MC >= 26.1
        //$$ return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutZOffset(texture, affectsOutline);
        //#elseif MC >= 12111
        //$$ return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutNoCullZOffset(texture, affectsOutline);
        //#else
        return RenderType.entityCutoutNoCullZOffset(texture, affectsOutline);
        //#endif
    }

    @Deprecated
    public static boolean renderEmissive(ETFTexture texture, URenderTypeToVertexConsumer provider, RenderMethodForOverlay renderer) {
        return renderEmissive(texture, provider, null, renderer);
    }

    public static boolean renderEmissive(ETFTexture texture, URenderTypeToVertexConsumer provider, @Nullable RenderType baseLayer, RenderMethodForOverlay renderer) {
        if (!ETF.config().getConfig().canDoEmissiveTextures()) return false;
        ResourceLocation emissive = texture.getEmissiveIdentifierOfCurrentState();
        if (emissive != null) {
            ETFState.pushRenderLayerModifyState(false);

            RenderType emissiveLayer =
                    // equipment layers (armor & trims) are offset towards the camera, use the same layering to match depth
                    texture.isEquipmentLayer() ?
                            //#if MC>= 12111
                            //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                            //#else
                            RenderType
                            //#endif
                                    .armorCutoutNoCull(emissive) :
                    baseLayer instanceof ETFRenderLayerWithTexture withTexture && withTexture.etf$isZOffset() ?
                            zOffsetLayer(emissive, true) :
                    ETFState.canRenderInBrightMode() ?

                            //#if MC>= 12111
                            //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                            //#else
                            RenderType
                            //#endif
                                    .beaconBeam(emissive, true) :
                            //#if MC >= 26.4
                            //$$     ETFState.shouldEmissiveUseCullingLayer() ?
                            //$$         net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentCull(emissive) :
                            //#elseif MC < 12103
                            //$$     ETFState.shouldEmissiveUseCullingLayer() ?
                            //$$         RenderType.entityTranslucentCull(emissive) :
                            //#endif

                            //#if MC>= 12111
                            //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                            //#else
                            RenderType
                            //#endif
                                    .entityTranslucent(emissive);
            // keep Iris's wrapper, if aplicable
            if (baseLayer instanceof ETFWrappedRenderType wrapper) emissiveLayer = wrapper.etf$wrapInstead(emissiveLayer);

            VertexConsumer emissiveConsumer = provider.getBuffer(emissiveLayer);

            ETFState.popRenderLayerModifyState();

            ETFState.startSpecialRenderOverlayPhase();
            try {
                renderer.render(emissiveConsumer, ETF.EMISSIVE_FEATURE_LIGHT_VALUE);
            } finally {
                ETFState.endSpecialRenderOverlayPhase();
            }
            return true;
        }
        return false;
    }

    //#if MC >= 26.3
    //$$ public static VertexConsumer getFoilBuffer(URenderTypeToVertexConsumer multiBufferSource, Identifier location) {
    //$$     return multiBufferSource.getBuffer(RenderTypes.armorCutoutNoCullGlint(location));
    //$$ }
    //#elseif MC >= 26.2
    //$$ public static VertexConsumer getFoilBuffer(URenderTypeToVertexConsumer multiBufferSource, RenderType renderType) {
    //$$     return multiBufferSource.getBuffer(RenderTypes.armorEntityGlint());
    //$$ }
    //#elseif MC >= 26.1
    //$$ public static VertexConsumer getFoilBuffer(URenderTypeToVertexConsumer multiBufferSource, RenderType renderType) {
    //$$     return com.mojang.blaze3d.vertex.VertexMultiConsumer.create(multiBufferSource.getBuffer(RenderTypes.entityGlint()), multiBufferSource.getBuffer(renderType));
    //$$ }
    //#endif

    @Deprecated
    public static boolean renderEnchanted(ETFTexture texture, URenderTypeToVertexConsumer provider, int light, RenderMethodForOverlay renderer) {
        return renderEnchanted(texture, provider, null, light, renderer);
    }

    public static boolean renderEnchanted(ETFTexture texture, URenderTypeToVertexConsumer provider, @Nullable RenderType baseLayer, int light, RenderMethodForOverlay renderer) {
        // Attempt enchanted render
        ResourceLocation enchanted = texture.getEnchantIdentifierOfCurrentState();
        if (enchanted != null) {

            //#if MC == 26.2
            //$$ // From what I can see 26.2 applies the glint to a matching depth render, so we need to render this first
            //$$ // using the armor offsetting layer for it to match depth with
            //$$ ETFState.pushRenderLayerModifyState(false);
            //$$ VertexConsumer baseVertexConsumer = provider.getBuffer(RenderTypes.armorCutoutNoCull(enchanted));
            //$$ ETFState.popRenderLayerModifyState();
            //$$
            //$$ ETFState.startSpecialRenderOverlayPhase();
            //$$ try {
            //$$     renderer.render(baseVertexConsumer, light);
            //$$ } finally {
            //$$     ETFState.endSpecialRenderOverlayPhase();
            //$$ }
            //#endif

            ETFState.pushRenderLayerModifyState(false);
            //#if MC >= 26.3
            //$$ RenderType enchantedLayer = RenderTypes.armorCutoutNoCullGlint(enchanted);
            //$$ // Keep Iris's wrapper for block entities. Not in prior versions, where the glint is a second pass that only
            //$$ // renders at the exact depth of the first, but shader packs can offset block entities and not the glint
            //$$ if (baseLayer instanceof ETFWrappedRenderType wrapper) enchantedLayer = wrapper.etf$wrapInstead(enchantedLayer);
            //#endif
            VertexConsumer enchantedVertex =
                    //#if MC >= 26.3
                    //$$ provider.getBuffer(enchantedLayer);
                    //#elseif MC >= 26.1
                    //$$ getFoilBuffer(provider, RenderTypes.armorCutoutNoCull(enchanted));
                    //#elseif MC>=12109
                    ItemRenderer.getFoilBuffer(provider.delegate,
                            //#if MC>= 12111
                            //$$ net.minecraft.client.renderer.rendertype.RenderTypes
                            //#else
                            RenderType
                            //#endif
                                    .armorCutoutNoCull(enchanted), false, true);
                    //#else
                    //$$ ItemRenderer.getArmorFoilBuffer(provider.delegate,
                    //$$ RenderType.armorCutoutNoCull(enchanted),
                        //#if MC < 12100
                        //$$ false,
                        //#endif
                    //$$     true);
                    //#endif
            ETFState.popRenderLayerModifyState();

            ETFState.startSpecialRenderOverlayPhase();
            try {
                renderer.render(enchantedVertex, light);
            } finally {
                ETFState.endSpecialRenderOverlayPhase();
            }
            return true;
        }
        return false;
    }

    @Nullable
    public static ResourceLocation addVariantNumberSuffix(@NotNull ResourceLocation identifier, int variant) {
        var changed = ETFUtils2.res(addVariantNumberSuffix(identifier.toString(), variant));
        return identifier.equals(changed) ? null : changed;
    }

    private static final Pattern NUMBERED_PNG = Pattern.compile("\\D+\\d+\\.png");

    @NotNull
    public static String addVariantNumberSuffix(String identifierString, int variant) {
        if (variant < 2) return identifierString;

        String file = identifierString.endsWith(".png") ? "png" : identifierString.substring(identifierString.lastIndexOf('.') + 1);

        if ("png".equals(file) ? NUMBERED_PNG.matcher(identifierString).matches()
                : identifierString.matches("\\D+\\d+\\." + file)) {
            return identifierString.replace("." + file, "." + variant + "." + file);
        }
        return identifierString.replace("." + file, variant + "." + file);
    }

    @Nullable
    public static ResourceLocation replaceIdentifier(ResourceLocation id, String regex, String replace) {
        if (id == null) return null;
        try {
            return ETFUtils2.res(id.getNamespace(), id.getPath().replaceFirst(regex, replace));
        } catch (ResourceLocationException idFail) {
            ETFUtils2.logError(ETF.getTextFromTranslation("config.entity_texture_features.illegal_path_recommendation").getString() + "\n" + idFail);
        } catch (Exception ignored) {}
        return null;
    }

    @Nullable
    public static String returnNameOfHighestPackFromTheseMultiple(String[] packNameList) {
        ArrayList<String> packNames = new ArrayList<>(Arrays.asList(packNameList));
        // loop through and remove the one from the lowest pack of the first 2 entries
        // this iterates over the whole array
        final ArrayList<String> knownResourcepackOrder = ETFManager.getInstance().KNOWN_RESOURCEPACK_ORDER;
        while (packNames.size() > 1) {
            packNames.remove(knownResourcepackOrder.indexOf(packNames.get(0)) >= knownResourcepackOrder.indexOf(packNames.get(1)) ? 1 : 0);
        }
        // here the array is down to 1 entry which should be the one in the highest pack
        return packNames.get(0);
    }

    @Nullable
    public static String returnNameOfHighestPackFromTheseTwo(@Nullable String pack1, @Nullable String pack2) {
        if (pack1 == null) return null;
        if (pack1.equals(pack2) || pack2 == null) return pack1;

        return ETFManager.getInstance().KNOWN_RESOURCEPACK_ORDER.indexOf(pack1) >= ETFManager.getInstance().KNOWN_RESOURCEPACK_ORDER.indexOf(pack2) ? pack1 : pack2;
    }

    public static void loadProperties(Properties properties, InputStream in) throws IOException {
        byte[] bytes = in.readAllBytes();
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            // not valid UTF-8, legacy ISO-8859-1 file
            properties.load(new ByteArrayInputStream(bytes));
            return;
        }
        // strip a UTF-8 byte order mark, otherwise it becomes part of the first key
        if (!text.isEmpty() && text.charAt(0) == 0xFEFF) text = text.substring(1);
        properties.load(new StringReader(text));
    }

    @Nullable
    public static Properties readAndReturnPropertiesElseNull(ResourceLocation path) {
        Properties props = new Properties();
        try (InputStream in = ScopedResourceManagerCache.lookup(Minecraft.getInstance().getResourceManager(), path).get().open()) {
            loadProperties(props, in);
            return props;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    public static List<Properties> readAndReturnAllLayeredPropertiesElseNull(ResourceLocation path) {
        List<Properties> props = new ArrayList<>();
        try {
            var resources = Minecraft.getInstance().getResourceManager().getResourceStack(path);
            for (Resource resource : resources) {
                if (resource == null) continue;
                try (InputStream in = resource.open()) {
                    Properties prop = new Properties();
                    loadProperties(prop, in);
                    if (!prop.isEmpty()) {
                        props.add(prop);
                    }
                } catch (Exception ignored) {}
            }
            return props.isEmpty() ? null : props;
        } catch (Exception e) {
            return null;
        }
    }

    public static NativeImage getNativeImageElseNull(@Nullable ResourceLocation identifier) {

        try {
            // try catch is intended
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(identifier);
            if (resource.isPresent()) {
                try (InputStream in = resource.get().open()) {
                    return NativeImage.read(in);
                } catch (Exception e) {
                    return null;
                }
            } else {
                //#if MC >= 26.4
                //$$ return getRegisteredNativeImageCopyElseNull(identifier);
                //#else
                AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(identifier);
                if (texture instanceof DynamicTexture nativeImageBackedTexture) {
                    var image2 = nativeImageBackedTexture.getPixels();
                    if (image2 == null) return null;
                    NativeImage image3 = new NativeImage(image2.getWidth(), image2.getHeight(), false);
                    image3.copyFrom(image2);
                    return image3;
                }
                return null;
                //#endif
            }
        } catch (Exception e) {
            return null;
        }
    }

    // improvements to logging by @Maximum#8760
    public static void logMessage(String obj) {
        logMessage(obj, false);
    }

    public static void logMessage(String obj, boolean inChat) {
        if (inChat) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                //#if MC >= 26.1
                //$$ player.sendSystemMessage(MutableComponent.create(new PlainTextContents.LiteralContents(
                //$$     "§a[INFO]§r [ETF]: " + obj)));
                //#else
                player.displayClientMessage(MutableComponent.create(
                        //#if MC >= 12004
                        new PlainTextContents.LiteralContents
                        //#else
                        //$$ new LiteralContents
                        //#endif
                            ("§a[INFO]§r [ETF]: " + obj))/*.formatted(Formatting.GRAY, Formatting.ITALIC)*/ , false);
                //#endif
            } else {
                ETF.LOGGER.info("[ETF]: {}", obj);
            }
        } else {
            ETF.LOGGER.info("[ETF]: {}", obj);
        }
    }

    //improvements to logging by @Maximum#8760
    public static void logWarn(String obj) {
        logWarn(obj, false);
    }

    public static void logWarn(String obj, boolean inChat) {
        if (inChat) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                //#if MC >= 26.1
                //$$ player.sendSystemMessage(MutableComponent.create(new PlainTextContents.LiteralContents(
                //$$     "§e[WARN]§r [Entity Texture Features]: " + obj)).withStyle(ChatFormatting.YELLOW));
                //#else
                player.displayClientMessage(MutableComponent.create(
                        //#if MC >= 12004
                        new PlainTextContents.LiteralContents
                        //#else
                        //$$ new LiteralContents
                        //#endif
                                ("§e[WARN]§r [Entity Texture Features]: " + obj)).withStyle(ChatFormatting.YELLOW), false);
                //#endif
            } else {
                ETF.LOGGER.warn("[ETF]: {}", obj);
            }
        } else {
            ETF.LOGGER.warn("[ETF]: {}", obj);
        }
    }

    public static void logError(String obj) {
        logError(obj, false);
    }

    public static void logError(String obj, boolean inChat) {
        if (inChat) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                //#if MC >= 26.1
                //$$ player.sendSystemMessage(MutableComponent.create(new PlainTextContents.LiteralContents(
                //$$     "§4[ERROR]§r [Entity Texture Features]: " + obj)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                //#else
                player.displayClientMessage(MutableComponent.create(
                        //#if MC >= 12004
                        new PlainTextContents.LiteralContents
                        //#else
                        //$$ new LiteralContents
                        //#endif
                                ("§4[ERROR]§r [Entity Texture Features]: " + obj)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
                //#endif
            } else {
                ETF.LOGGER.error("[ETF]: {}", obj);
            }
        } else {
            ETF.LOGGER.error("[ETF]: {}", obj);
        }
    }

    public static NativeImage emptyNativeImage() {
        return emptyNativeImage(64, 64);
    }

    public static NativeImage emptyNativeImage(int Width, int Height) {
        NativeImage empty = new NativeImage(Width, Height, false);
        empty.fillRect(0, 0, Width, Height, 0);
        return empty;
    }

    //#if MC >= 26.4
    //$$ private static final Map<Identifier, TextureResources> REGISTERED_TEXTURES = new java.util.concurrent.ConcurrentHashMap<>();
    //$$ private static final Map<Identifier, NativeImage> REGISTERED_IMAGES = new java.util.concurrent.ConcurrentHashMap<>();
    //$$
    //$$ // used to keep pixels of textures vanilla registers itself, such as downloaded player skins
    //$$ public static void keepNativeImageCopy(Identifier identifier, NativeImage image) {
    //$$     NativeImage copy = new NativeImage(image.getWidth(), image.getHeight(), false);
    //$$     copy.copyFrom(image);
    //$$     NativeImage old = REGISTERED_IMAGES.put(identifier, copy);
    //$$     if (old != null) old.close();
    //$$ }
    //$$
    //$$ // ExternalTextureProvider never closes the texture it was given, so ETF closes its own when the texture manager closes
    //$$ public static void closeRegisteredTextures() {
    //$$     REGISTERED_TEXTURES.values().forEach(TextureResources::close);
    //$$     REGISTERED_TEXTURES.clear();
    //$$     REGISTERED_IMAGES.values().forEach(NativeImage::close);
    //$$     REGISTERED_IMAGES.clear();
    //$$ }
    //$$
    //$$ public static boolean hasRegisteredNativeImage(@Nullable Identifier identifier) {
    //$$     return identifier != null && REGISTERED_IMAGES.containsKey(identifier);
    //$$ }
    //$$
    //$$ public static @Nullable NativeImage getRegisteredNativeImageCopyElseNull(@Nullable Identifier identifier) {
    //$$     NativeImage image = REGISTERED_IMAGES.get(identifier);
    //$$     if (image == null) return null;
    //$$     NativeImage copy = new NativeImage(image.getWidth(), image.getHeight(), false);
    //$$     copy.copyFrom(image);
    //$$     return copy;
    //$$ }
    //$$
    //$$ /**
    //$$  * Reads a registered texture's pixels back off the GPU, for textures ETF has no CPU copy of
    //$$  * (e.g. skins registered by other mods without going through vanilla's skin downloader).
    //$$  * <p>
    //$$  * Copying a texture into a buffer needs {@link GpuTexture#USAGE_COPY_SRC}, which vanilla's
    //$$  * {@link TextureResources#from2dImage} does not set. Such textures are first blitted into a temporary
    //$$  * copyable texture of the same size, sampling them like any other bound texture, then read back from that.
    //$$  * <p>
    //$$  * The read back image holds the texture exactly as it was uploaded, so any processing the registering code did
    //$$  * (e.g. vanilla's legacy skin conversion and alpha stripping) has already been applied.
    //$$  * <p>
    //$$  * Must be called on the render thread. The future completes on the render thread once the GPU has finished the
    //$$  * copy, usually within a frame or two, and the caller owns the returned image.
    //$$  */
    //$$ public static CompletableFuture<NativeImage> readTextureFromGpu(Identifier identifier) {
    //$$     RenderSystem.assertOnRenderThread();
    //$$     GpuTexture blitTexture = null;
    //$$     GpuTextureView blitTextureView = null;
    //$$     GpuBuffer buffer = null;
    //$$     try {
    //$$         GpuTextureView sourceView = Minecraft.getInstance().getTextureManager().getTexture(identifier).textureView();
    //$$         GpuTexture source = sourceView.texture();
    //$$         int sourceMip = sourceView.baseMipLevel();
    //$$         int width = source.getWidth(sourceMip);
    //$$         int height = source.getHeight(sourceMip);
    //$$
    //$$         GpuDevice device = RenderSystem.getDevice();
    //$$         CommandEncoder encoder = device.createCommandEncoder();
    //$$
    //$$         GpuTexture readTexture;
    //$$         int readMip;
    //$$         if ((source.usage() & GpuTexture.USAGE_COPY_SRC) != 0
    //$$                 && source.getFormat() == GpuFormat.RGBA8_UNORM
    //$$                 && source.getDepthOrLayers() == 1) {
    //$$             readTexture = source;
    //$$             readMip = sourceMip;
    //$$         } else {
    //$$             blitTexture = device.createTexture(() -> "ETF read back " + identifier,
    //$$                     GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC,
    //$$                     GpuFormat.RGBA8_UNORM, width, height, 1, 1);
    //$$             blitTextureView = device.createTextureView(blitTexture);
    //$$             // a plain full screen copy, unblended and writing alpha, with matching sizes and nearest sampling each
    //$$             // output pixel takes exactly its source texel
    //$$             try (RenderPass pass = encoder.createRenderPass(() -> "ETF read back " + identifier, RenderPassLayouts.COLOR_ONLY, blitTextureView)) {
    //$$                 pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.TRACY_BLIT, pass.activeSubpass()));
    //$$                 RenderSystem.bindDefaultUniforms(pass);
    //$$                 pass.setUniform("InSampler", sourceView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
    //$$                 pass.draw(3, 1, 0, 0);
    //$$             }
    //$$             readTexture = blitTexture;
    //$$             readMip = 0;
    //$$         }
    //$$
    //$$         int blockSize = readTexture.getFormat().blockSize();
    //$$         buffer = device.createBuffer(() -> "ETF read back " + identifier,
    //$$                 GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST, (long) width * height * blockSize);
    //$$         encoder.copyTextureToBuffer(readTexture, buffer, 0L, readMip);
    //$$
    //$$         CompletableFuture<NativeImage> result = new CompletableFuture<>();
    //$$         final GpuBuffer finalBuffer = buffer;
    //$$         final GpuTexture finalBlitTexture = blitTexture;
    //$$         final GpuTextureView finalBlitTextureView = blitTextureView;
    //$$         RenderSystem.queueFencedTask(() -> {
    //$$             NativeImage image = null;
    //$$             try (GpuBufferSlice.MappedView read = finalBuffer.map(true, false)) {
    //$$                 image = new NativeImage(width, height, false);
    //$$                 for (int y = 0; y < height; y++) {
    //$$                     for (int x = 0; x < width; x++) {
    //$$                         image.setPixelABGR(x, y, read.data().getInt((x + y * width) * blockSize));
    //$$                     }
    //$$                 }
    //$$                 result.complete(image);
    //$$             } catch (Throwable e) {
    //$$                 if (image != null) image.close();
    //$$                 result.completeExceptionally(e);
    //$$             } finally {
    //$$                 closeReadBackResources(finalBuffer, finalBlitTextureView, finalBlitTexture);
    //$$             }
    //$$         });
    //$$         return result;
    //$$     } catch (Throwable e) {
    //$$         closeReadBackResources(buffer, blitTextureView, blitTexture);
    //$$         return CompletableFuture.failedFuture(e);
    //$$     }
    //$$ }
    //$$
    //$$ private static void closeReadBackResources(@Nullable GpuBuffer buffer, @Nullable GpuTextureView view, @Nullable GpuTexture texture) {
    //$$     if (buffer != null) buffer.close();
    //$$     if (view != null) view.close();
    //$$     if (texture != null) texture.close();
    //$$ }
    //#endif

    public static boolean registerNativeImageToIdentifier(NativeImage image, ResourceLocation identifier) {
        if (image == null || identifier == null) {
            logError("registering native image failed: " + image + ", " + identifier);
            return false;
        }
        try {
            Minecraft.getInstance().execute(() -> {
                try {
                    NativeImage closableImage = new NativeImage(image.getWidth(), image.getHeight(), true);
                    closableImage.copyFrom(image);

                    //#if MC >= 26.4
                    //$$ // 26.4+ textures no longer keep their pixels on the CPU, so ETF keeps its own copy for read back
                    //$$ // and owns the GPU resources it registers, closing them when replaced
                    //$$ TextureResources gpuTexture = TextureResources.from2dImage(identifier::toString, closableImage);
                    //$$ Minecraft.getInstance().getTextureManager().registerProvider(identifier, new ExternalTextureProvider(gpuTexture));
                    //$$ TextureResources oldGpuTexture = REGISTERED_TEXTURES.put(identifier, gpuTexture);
                    //$$ if (oldGpuTexture != null) oldGpuTexture.close();
                    //$$ NativeImage oldImage = REGISTERED_IMAGES.put(identifier, closableImage);
                    //$$ if (oldImage != null) oldImage.close();
                    //#else
                    Minecraft.getInstance().getTextureManager().release(identifier);

                    DynamicTexture closableBackedTexture = new DynamicTexture(
                            //#if MC>=12105
                            null,
                            //#endif
                            closableImage);
                    Minecraft.getInstance().getTextureManager().register(identifier, closableBackedTexture);
                    //#endif
                } catch (Exception e) {
                    logError("registering native image failed (inner): " + e);
                }
            });

            return true;
        } catch (Exception e) {
            logError("registering native image failed: " + e);
            return false;
        }

    }

    public static void checkModCompatibility() {
        for (ETFConfigWarning warning :
                ETFConfigWarnings.getRegisteredWarnings()) {
            warning.testWarningAndApplyFixIfEnabled();
        }
    }


    public interface RenderMethodForOverlay {
        void render(VertexConsumer consumer, int light);
    }

}
