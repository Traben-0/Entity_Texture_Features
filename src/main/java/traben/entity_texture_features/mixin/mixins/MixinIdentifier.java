package traben.entity_texture_features.mixin.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.config.ETFConfig;
import traben.entity_texture_features.utils.ETFUtils2;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


@Mixin(ResourceLocation.class)
public abstract class MixinIdentifier {

    // identifiers can be created from any thread
    @Unique
    private static final Set<String> EXCUSED_ILLEGAL_PATHS = ConcurrentHashMap.newKeySet();


    // This is called for almost every identifier created, so avoid allocating here (e.g. CallbackInfoReturnable)
    @ModifyReturnValue(method = "isValidPath", at = @At("RETURN"), require = 0)
    private static boolean etf$illegalPathOverride(boolean isValid, String path) {
        if (isValid || path == null) return isValid;

        if (ETF.config().getConfig() != null) {
            if (ETF.config().getConfig().illegalPathSupportMode != ETFConfig.IllegalPathMode.None) {

                if (path.equals("DUMMY") // something uses this and relies on it's failure
                        || path.isBlank()
                ) return false;

                switch (ETF.config().getConfig().illegalPathSupportMode) {
                    case Entity -> {
                        if ((path.contains("/entity/") || path.contains("optifine/") || path.contains("etf/") || path.contains("emf/"))
                                && (path.endsWith(".png") || path.endsWith(".properties") || path.endsWith(".mcmeta") || path.endsWith(".jem") || path.endsWith(".jpm"))) {

                            etf$logAllowedPath(path);
                            return true;
                        }
                    }
                    case All -> {
                        etf$logAllowedPath(path);
                        return true;
                    }
                    default -> ETFUtils2.logWarn("this message should not appear #65164");
                }
            }
        }
        return false;
    }

    @Unique
    private static void etf$logAllowedPath(final String path) {
        if (EXCUSED_ILLEGAL_PATHS.add(path)) {
            ETFUtils2.logWarn(ETF.getTextFromTranslation("config.entity_texture_features.illegal_path_warn").getString() + " [" + path + "]");
        }
    }
}
