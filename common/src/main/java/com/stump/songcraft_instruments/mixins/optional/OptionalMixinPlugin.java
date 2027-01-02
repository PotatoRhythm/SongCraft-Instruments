package com.stump.songcraft_instruments.mixins.optional;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;

/**
 * Applies the mixins into other mods only when those are installed. Mixin would skip them otherwise too,
 * but not without warning in the log that the mod's class is missing.
 */
public class OptionalMixinPlugin implements IMixinConfigPlugin {
    /** The names of the mixins into other mods' classes */
    private static final Set<String> OTHER_MODS_MIXINS = Set.of("BlurMixin", "WatutMixin");

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !OTHER_MODS_MIXINS.contains(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1))
            || exists(targetClassName);
    }

    private static boolean exists(final String className) {
        try {
            return MixinService.getService().getBytecodeProvider().getClassNode(className.replace('/', '.')) != null;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
