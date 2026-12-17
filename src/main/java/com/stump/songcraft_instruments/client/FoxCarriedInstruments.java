package com.stump.songcraft_instruments.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.item.ModItems;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Places instruments in a fox's mouth like any plain item.
 * <p>Foxes draw what they carry with its dropped item (ground) placement, which several instruments move and turn
 * to stand them up off the ground (the microphone, saxophone, trombone, horns and GW2 instruments), throwing them
 * off the mouth. While a fox is drawn, instruments get the ground placement plain items get instead.</p>
 * <p>The fox tips what it carries forward to lie flat in its mouth, which suits flat sprites, but would point the top
 * of 3D instruments back into the fox. Those are each turned and placed in the mouth instead (see {@link #HOLDS}).</p>
 * The instruments' item models are wrapped to know when that is: a fox is the only thing drawn with the ground
 * placement while a fox is being drawn.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public abstract class FoxCarriedInstruments {

    /** The ground placement of plain (generated) items: half size, raised 2 pixels */
    private static final float SCALE = 0.5f, RAISE = 2 / 16f;

    /** How far the fox tips what it carries forward, in degrees */
    private static final float FOX_TIP = 90;
    /**
     * How 3D instruments are held in the fox's mouth (see {@link Hold}). Each is turned from how it stands when
     * placed or dropped, by angles around X, Y and Z in degrees, combined as model parts combine theirs.
     */
    private static final Map<Supplier<Item>, Hold> HOLDS = Map.of(
        // Blocks are held by their middle, the keyboard and koto lying level, the microphone stand across the mouth
        ModItems.KEYBOARD::get, hold(180, 0, 0, 0, 0, 0, new Vector3f(-0.5f, 0.15f, 0.026f)),
        ModItems.KOTO::get, hold(180, 0, 0, 0, 0, 0, new Vector3f(-0.503f, -0.4f, 0)),
        ModItems.DRUMSET::get, hold(180, 0, 0, 0, 0, 0, new Vector3f()),
        ModItems.MICROPHONE_STAND::get, hold(180, 0, 90, 0, 0, 0, new Vector3f(0.006f, 0.6f, -0.209f)),
        // The trombone and the horn point sideways, the trombone lying on its side
        ModItems.TROMBONE::get, hold(-90, 0, 90, 0, -1, 3, new Vector3f()),
        ModItems.NIGHTWIND_HORN::get, hold(0, 90, 180, 0, 0, 0, new Vector3f()),
        // The saxophone lies as the fox holds it, further ahead
        ModItems.SAXOPHONE::get, hold(FOX_TIP, 0, 0, 0, 0, 3, new Vector3f()),
        // The GW2 bass lies flat across the mouth
        ModItems.GW2_BASS::get, hold(0, 90, 0, 0, 0, 0, new Vector3f()),
        // The Verdarach lies as the fox holds it, turned around for its bell to point away from the fox,
        // and ahead of its chin, hanging from the mouth
        ModItems.GW2_VERDARACH::get, hold(FOX_TIP, 180, 0, 0, 0, 3, new Vector3f())
    );

    /**
     * How a 3D instrument is held in the fox's mouth
     * @param turn How it's turned, in the fox's head
     * @param offset How far it's moved from the mouth, in pixels in the fox's head (y down, -z ahead)
     * @param center The point of the model held at the mouth, in blocks in the model as its display settings place it
     */
    private record Hold(Quaternionf turn, Vector3f offset, Vector3f center) {}

    /**
     * @param right How far to the fox's right it's moved, in pixels
     * @param up How far up it's moved, in pixels
     * @param ahead How far ahead it's moved, in pixels
     */
    private static Hold hold(final float x, final float y, final float z, final float right, final float up,
                             final float ahead, final Vector3f center) {
        final Quaternionf turn = new Quaternionf().rotateZYX(
            (float) Math.toRadians(z), (float) Math.toRadians(y), (float) Math.toRadians(x));
        return new Hold(turn, new Vector3f(right, -up, -ahead), center);
    }

    /** Whether a fox is being drawn */
    private static boolean drawingFox;


    // Last, so a mod that skips drawing the fox has done so by then, and the fox is surely drawn
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(final RenderLivingEvent.Pre<?, ?> event) {
        drawingFox = event.getEntity() instanceof Fox;
    }

    @SubscribeEvent
    public static void onRenderPost(final RenderLivingEvent.Post<?, ?> event) {
        drawingFox = false;
    }


    /** Wraps the instruments' item models once they're baked */
    @OnlyIn(Dist.CLIENT)
    @EventBusSubscriber(bus = Bus.MOD, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
    public static abstract class Models {
        @SubscribeEvent
        public static void onModifyBakingResult(final ModelEvent.ModifyBakingResult event) {
            final Map<ResourceLocation, BakedModel> models = event.getModels();
            for (final Item item : ForgeRegistries.ITEMS) {
                final ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
                if ((id == null) || !SCInstrumentMod.MODID.equals(id.getNamespace())
                    || !MobInstrumentPoses.isInstrument(new ItemStack(item)))
                    continue;

                final ModelResourceLocation location = new ModelResourceLocation(id, "inventory");
                final BakedModel model = models.get(location);
                if (model != null)
                    models.put(location, new InstrumentModel(model, holdOf(item)));
            }
        }
    }

    /**
     * @return How the given instrument is held in the fox's mouth, or null if it's held as the fox holds it
     */
    private static @Nullable Hold holdOf(final Item item) {
        for (final Map.Entry<Supplier<Item>, Hold> entry : HOLDS.entrySet())
            if (entry.getKey().get() == item)
                return entry.getValue();
        return null;
    }

    /** An instrument's item model, placed as a plain item's in a fox's mouth */
    private static final class InstrumentModel extends BakedModelWrapper<BakedModel> {
        private final @Nullable Hold hold;

        private InstrumentModel(final BakedModel original, final @Nullable Hold hold) {
            super(original);
            this.hold = hold;
        }

        @Override
        public BakedModel applyTransform(final ItemDisplayContext context, final PoseStack poseStack,
                                         final boolean applyLeftHandTransform) {
            if (!drawingFox || (context != ItemDisplayContext.GROUND))
                return super.applyTransform(context, poseStack, applyLeftHandTransform);

            poseStack.translate(0, RAISE, 0);
            if (hold != null) {
                // Back in the fox's head, untipped
                poseStack.mulPose(Axis.XP.rotationDegrees(-FOX_TIP));
                poseStack.translate(hold.offset.x / 16, hold.offset.y / 16, hold.offset.z / 16);
            }
            poseStack.scale(SCALE, SCALE, SCALE);
            if (hold != null) {
                poseStack.mulPose(hold.turn);
                poseStack.translate(-hold.center.x, -hold.center.y, -hold.center.z);
            }
            return this;
        }
    }
}
