package com.stump.songcraft_instruments.mixins.soundphysics;

import com.mojang.logging.LogUtils;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Applies the Sound Physics Remastered integration only when it is installed.
 * <p>Both the 1.4.x and 1.5.x sound APIs are supported: {@code SoundPhysicsApi} bridges the one call whose
 * signature differs between them. If a future version removes the expected method entirely, the bridge becomes
 * a no-op at runtime rather than crashing.</p>
 * <p>The {@code processSound} injector for each version is in its own mixin, applied only when its exact overload
 * exists: when it doesn't, Mixin falls back to another overload of the same name and fails the whole mixin,
 * despite {@code require = 0}.</p>
 */
public class SoundPhysicsMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String SOUND_PHYSICS_CLASS = "com.sonicether.soundphysics.SoundPhysics";

    // Matched by patterns, as Minecraft's classes go by other names in Fabric's mods
    /**
     * The parameters of {@code processSound} in Sound Physics 1.5.0+, whose sound identifier is a ResourceLocation
     */
    private static final String PROCESS_SOUND_DESCRIPTOR = "^\\(IDDDL[^;]+;L(?!java)[^;]+;Z\\)";
    /**
     * The parameters of {@code processSound} in Sound Physics 1.4.x, whose sound identifier is a String
     */
    private static final String PROCESS_SOUND_LEGACY_DESCRIPTOR = "^\\(IDDDL[^;]+;Ljava[^;]+String;Z\\)";

    static final String PROCESS_SOUND = "name=/^processSound$/ desc=/" + PROCESS_SOUND_DESCRIPTOR + "/";
    static final String PROCESS_SOUND_LEGACY = "name=/^processSound$/ desc=/" + PROCESS_SOUND_LEGACY_DESCRIPTOR + "/";

    /**
     * Sound Physics' main class, or null if it isn't installed. Read once it is first needed
     */
    private @Nullable ClassNode soundPhysics;
    private boolean soundPhysicsRead;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (getSoundPhysics() == null)
            return false;

        if (mixinClassName.endsWith(".SoundPhysicsProcessSoundMixin"))
            return hasProcessSound(PROCESS_SOUND_DESCRIPTOR);
        if (mixinClassName.endsWith(".SoundPhysicsProcessSoundLegacyMixin"))
            return hasProcessSound(PROCESS_SOUND_LEGACY_DESCRIPTOR);
        return true;
    }

    private boolean hasProcessSound(String descriptor) {
        final Pattern pattern = Pattern.compile(descriptor);
        for (final MethodNode method : getSoundPhysics().methods)
            if (method.name.equals("processSound") && pattern.matcher(method.desc).find())
                return true;
        return false;
    }

    private @Nullable ClassNode getSoundPhysics() {
        if (!soundPhysicsRead) {
            soundPhysicsRead = true;
            try {
                soundPhysics = MixinService.getService().getBytecodeProvider().getClassNode(SOUND_PHYSICS_CLASS);
            } catch (ClassNotFoundException e) {
                LOGGER.debug("Sound Physics Remastered isn't installed");
            } catch (Exception e) {
                LOGGER.error("Failed to read Sound Physics Remastered; instruments won't be evaluated by it", e);
            }
        }
        return soundPhysics;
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
