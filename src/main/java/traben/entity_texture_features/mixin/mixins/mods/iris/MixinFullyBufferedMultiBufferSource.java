package traben.entity_texture_features.mixin.mixins.mods.iris;
// Iris's builds for 1.21.9 and newer do not have this class
//#if !IRIS || MC == 12002 || MC < 12000 || MC >= 1.21.9
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import traben.entity_texture_features.mixin.CancelTarget;

@Pseudo
@Mixin(CancelTarget.class)
public class MixinFullyBufferedMultiBufferSource {}
//#else
//$$ import com.mojang.blaze3d.vertex.VertexConsumer;
//$$ import net.irisshaders.batchedentityrendering.impl.FullyBufferedMultiBufferSource;
//$$ import net.minecraft.client.renderer.MultiBufferSource;
//$$ import net.minecraft.client.renderer.RenderType;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.Pseudo;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.ModifyVariable;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//$$ import traben.entity_texture_features.features.state.ETFState;
//$$ import traben.entity_texture_features.utils.URenderTypeToVertexConsumer;
//$$
//$$
//$$ /**
//$$  * this is a copy of {@link net.minecraft.client.renderer.MultiBufferSource.BufferSource} but for iris's
//$$  * custom entity {@link MultiBufferSource}
//$$  * <p>
//$$  * this should have no negative impact on iris's render process, other than of course adding more code that needs to run
//$$  */
//$$ @Pseudo
//$$ @Mixin(FullyBufferedMultiBufferSource.class)
//$$ public class MixinFullyBufferedMultiBufferSource {
//$$
//$$
//$$     @ModifyVariable(
//$$             method = "getBuffer",
//$$             at = @At(value = "HEAD"),
//$$             index = 1, argsOnly = true
            //#if !FABRIC && MC == 12004
            //$$ , remap = false
            //#endif
//$$             )
//$$     private RenderType etf$modifyRenderLayer(RenderType value) {
//$$         RenderType newLayer = ETFState.modifyRenderLayerIfRequired(value);
//$$         return newLayer == null ? value : newLayer;
//$$     }
//$$
//$$
//$$     @Inject(
//$$             method = "getBuffer",
//$$             at = @At(value = "RETURN")
            //#if !FABRIC && MC == 12004
            //$$ , remap = false
            //#endif
//$$             )
//$$     private void etf$injectIntoGetBufferReturn(RenderType renderLayer, CallbackInfoReturnable<VertexConsumer> cir) {
//$$         ETFState.insertETFDataIntoVertexConsumer(
//$$                 new URenderTypeToVertexConsumer((MultiBufferSource) this),
//$$                 renderLayer,
//$$                 cir.getReturnValue());
//$$     }
//$$
//$$ }
//#endif