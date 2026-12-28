package com.stump.songcraft_instruments.sound.held;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A tuple holding an initiator type and identifier.
 */
public record InitiatorID(String type, String identifier) {
    public static final int MAX_UTF_LEN = 65; // account for ":"

    public InitiatorID {
        if ((type.length() + identifier.length()) > MAX_UTF_LEN - 1) {
            throw new IllegalArgumentException("Initiator type and ID must not exceed length " + MAX_UTF_LEN);
        }
    }

    /**
     * @param level The level the entity initiator is in
     * @param initiatorId The entity initiator's ID
     * @param oInitiatorId The custom initiator ID
     * @return The custom initiator ID if possible, otherwise
     * the entity's.
     */
    public static InitiatorID getEither(final Level level, final Optional<Integer> initiatorId, final Optional<InitiatorID> oInitiatorId) {
        return oInitiatorId.orElseGet(() -> assertIIDPresent(
            initiatorId
                .map(level::getEntity)
                .map(InitiatorID::fromEntity)
        ));
    }

    /**
     * Asserts that the initiator ID provided is present, and returns it.
     * Throws an {@link AssertionError} otherwise.
     */
    private static InitiatorID assertIIDPresent(Optional<InitiatorID> initiatorID) {
        assert initiatorID.isPresent() : "Must either have an entity initiator or an initiator ID!";
        return initiatorID.get();
    }


    public static InitiatorID fromEntity(@NotNull Entity entity) {
        return new InitiatorID("entity", String.valueOf(entity.getId()));
    }


    public static InitiatorID readFromNetwork(final FriendlyByteBuf buf) {
        return new InitiatorID(
            buf.readUtf(),
            buf.readUtf()
        );
    }

    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeUtf(type);
        buf.writeUtf(identifier);
    }


    public String toString() {
        return String.format("%s:%s", type, identifier);
    }

}
