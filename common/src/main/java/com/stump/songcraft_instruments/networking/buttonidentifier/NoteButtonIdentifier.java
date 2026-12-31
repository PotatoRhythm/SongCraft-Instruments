package com.stump.songcraft_instruments.networking.buttonidentifier;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Function;

/**
 * <p>
 * A class used for identifying {@link com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton note button}s' UI placement over network.
 * </p>
 * All implementors must include a constructor that gets a type {@link FriendlyByteBuf}.
 */
public abstract class NoteButtonIdentifier {
    
    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeUtf(getClass().getName());
    }


    public abstract boolean matches(final NoteButtonIdentifier other);


    @Override
    public boolean equals(Object other) {
        return (this == other) || (
            (other instanceof NoteButtonIdentifier _other)
            && matches(_other)
        );
    }
    /**
     * Must be the same for identifiers that {@link #matches match}
     */
    @Override
    public abstract int hashCode();

    public static NoteButtonIdentifier readFromNetwork(FriendlyByteBuf buf) {

        try {
            return NoteButtonIdentifiers.getIdentifier(buf.readUtf())
                .getDeclaredConstructor(FriendlyByteBuf.class).newInstance(buf);
        } catch (Exception e) {
            // Logged along with the packet it is a part of, which can't be read without it
            throw new IllegalArgumentException("Error initializing button identifier", e);
        }
    }



    /**
     * A class holding methods to simplify the usage of the {@link NoteButtonIdentifier#matches matches} function
     */
    public static abstract class MatchType {

        /**
         * Executes the given match method such that if the expected type does not match {@code other},
         * {@code false} will be returned.
         * @param <T> The type of the identifier to expect
         * @param other
         * @param matchFunction The function for when the type is as expected
         * @return The result of the identification process, or {@code false} if the expected type does not match
         * 
         * 
         * @apiNote It is generally recommended not to use this match method,
         * because a lower type of identifier may be triggered as a result of 3rd-party initiation of notes.
         */
        @SuppressWarnings("unchecked")
        public static <T extends NoteButtonIdentifier> boolean forceMatch(NoteButtonIdentifier other,
                Function<T, Boolean> matchFunction) {
            // Not every button has an identifier
            if (other == null)
                return false;

            try {
                return matchFunction.apply((T)other);
            } catch (ClassCastException e) {
                return false;
            }
        }
    }

}
