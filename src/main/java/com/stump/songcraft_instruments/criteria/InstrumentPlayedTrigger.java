package com.stump.songcraft_instruments.criteria;

import com.stump.songcraft_instruments.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.advancements.critereon.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * <p>The class holding the songcraft_instruments_instrument_played trigger.</p>
 *
 * <p>
 * It is triggered in {@link C2SNoteSoundPacket} such that every sound
 * produced by an instrument will trigger this criteria.
 * It will pass the played instrument from within the {@code instrument} JSON item object.
 * </p>
 *
 * <p>
 * The optional {@code sound} condition narrows it down to notes of certain sounds,
 * given as one sound ID or a list of them, e.g. {@code "songcraft_instruments:microphone_dog"}.
 * Any of them matches.
 * </p>
 *
 * Internally, used for triggering advancements for the player.
 */
public class InstrumentPlayedTrigger extends SimpleCriterionTrigger<InstrumentPlayedTrigger.TriggerInstance> {
    // It doesn't account for namespaces, so will use songcraft_instruments_ prefix instead
    public static final ResourceLocation ID = new ResourceLocation("songcraft_instruments_instrument_played");


    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected TriggerInstance createInstance(JsonObject pJson, ContextAwarePredicate player, DeserializationContext pContext) {
        return new TriggerInstance(player, ItemPredicate.fromJson(pJson.get("instrument")), readSounds(pJson));
    }

    private static Set<ResourceLocation> readSounds(final JsonObject json) {
        final Set<ResourceLocation> sounds = new HashSet<>();
        if (!json.has("sound"))
            return sounds;

        final JsonElement sound = json.get("sound");
        if (sound.isJsonArray()) {
            for (final JsonElement element : sound.getAsJsonArray())
                sounds.add(new ResourceLocation(GsonHelper.convertToString(element, "sound")));
        } else {
            sounds.add(new ResourceLocation(GsonHelper.convertToString(sound, "sound")));
        }

        return sounds;
    }

    public void trigger(final ServerPlayer player, final ItemStack instrument, final @Nullable ResourceLocation sound) {
        trigger(player, (triggerInstance) ->
            triggerInstance.matches(instrument, sound)
        );
    }


    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final ItemPredicate item;
        /**
         * The sounds a played note must be of. Empty for any sound.
         */
        private final Set<ResourceLocation> sounds;

        public TriggerInstance(ContextAwarePredicate pPlayer, ItemPredicate item, Set<ResourceLocation> sounds) {
            super(ID, pPlayer);
            this.item = item;
            this.sounds = sounds;
        }

        public boolean matches(final ItemStack instrument, final @Nullable ResourceLocation sound) {
            return item.matches(instrument) && (sounds.isEmpty() || sounds.contains(sound));
        }

        @Override
        public JsonObject serializeToJson(SerializationContext pConditions) {
            final JsonObject json = super.serializeToJson(pConditions);
            json.add("instrument", item.serializeToJson());

            if (sounds.size() == 1) {
                json.add("sound", new JsonPrimitive(sounds.iterator().next().toString()));
            } else if (!sounds.isEmpty()) {
                final JsonArray array = new JsonArray();
                sounds.forEach((sound) -> array.add(sound.toString()));
                json.add("sound", array);
            }

            return json;
        }
    }

}
