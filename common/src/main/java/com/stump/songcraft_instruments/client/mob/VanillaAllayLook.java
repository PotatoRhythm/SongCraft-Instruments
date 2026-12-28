package com.stump.songcraft_instruments.client.mob;

import com.mojang.blaze3d.platform.NativeImage;
import com.stump.songcraft_instruments.SCInstrumentMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AllayModel;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.allay.Allay;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * <p>Has allays holding an instrument drawn with vanilla's model and animations, whatever resource packs
 * do to allays, so they hold it as they should, and those of a band move together.</p>
 * Packs as Fresh Animations bring a model of their own (.jem), which mods as Entity Model Features and OptiFine put in the
 * place of vanilla's when the game bakes its models. Allays with an instrument are given a model baked here instead,
 * which such mods don't touch (see {@link com.stump.songcraft_instruments.mixins.optional.LivingEntityRendererMixin}).
 */
public abstract class VanillaAllayLook {

    private static final ResourceLocation ALLAY_TEXTURE = new ResourceLocation("textures/entity/allay/allay.png");
    /** Not a file: it's registered with a {@link VanillaTexture} */
    private static final ResourceLocation VANILLA_TEXTURE =
        new ResourceLocation(SCInstrumentMod.MODID, "textures/entity/allay/vanilla_allay.png");
    /** Where packs may have models of their own */
    private static final List<String> MODEL_FOLDERS = List.of("optifine/cem", "emf/cem");

    private static AllayModel model;
    private static VanillaTexture texture;

    /** @return Whether the mob is an allay holding an instrument in either hand, to be drawn with vanilla's looks */
    public static boolean isFor(final LivingEntity entity) {
        return (entity instanceof Allay)
            && (MobInstrumentPoses.isInstrument(entity.getMainHandItem()) || MobInstrumentPoses.isInstrument(entity.getOffhandItem()));
    }

    /** @return Vanilla's allay model, out of reach of resource packs */
    public static AllayModel model() {
        if (model == null)
            model = new AllayModel(AllayModel.createBodyLayer().bakeRoot());
        return model;
    }

    /**
     * @param usual The texture allays have
     * @return The texture that goes with {@link #model()}
     */
    public static ResourceLocation texture(final ResourceLocation usual) {
        if (texture == null) {
            texture = new VanillaTexture();
            Minecraft.getInstance().getTextureManager().register(VANILLA_TEXTURE, texture);
        }
        return texture.isNeeded ? VANILLA_TEXTURE : usual;
    }

    /**
     * The allay texture from below any pack with an allay model of its own, as such a pack's texture is drawn for that
     * model: Fresh Animations' lacks the eyes. Loaded again along with all others when resource packs change
     */
    private static class VanillaTexture extends SimpleTexture {

        /** Whether any pack has an allay model of its own */
        private boolean isNeeded = false;

        private VanillaTexture() {
            super(ALLAY_TEXTURE);
        }

        @Override
        protected TextureImage getTextureImage(final ResourceManager resourceManager) {
            IoSupplier<InputStream> file = null;
            boolean modelFound = false;
            // From the lowest up
            for (final PackResources pack : resourceManager.listPacks().toList()) {
                if (hasAllayModel(pack)) {
                    modelFound = true;
                    break;
                }
                final IoSupplier<InputStream> packFile = pack.getResource(PackType.CLIENT_RESOURCES, ALLAY_TEXTURE);
                if (packFile != null)
                    file = packFile;
            }
            isNeeded = modelFound && (file != null);
            if (!isNeeded)
                return super.getTextureImage(resourceManager);

            try (InputStream stream = file.get()) {
                return new TextureImage(null, NativeImage.read(stream));
            } catch (IOException e) {
                isNeeded = false;
                return super.getTextureImage(resourceManager);
            }
        }

        private static boolean hasAllayModel(final PackResources pack) {
            final boolean[] found = {false};
            for (final String folder : MODEL_FOLDERS)
                pack.listResources(PackType.CLIENT_RESOURCES, ResourceLocation.DEFAULT_NAMESPACE, folder, (path, file) -> {
                    // Also allay2.jem and so on, for variants, and allay/allay.jem
                    if (path.getPath().matches(".*/allay\\d*\\.jem"))
                        found[0] = true;
                });
            return found[0];
        }
    }
}
