package com.stump.songcraft_instruments.networking.buttonidentifier;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Objects;

public class GloriousDrumNoteIdentifier extends NoteButtonIdentifier {

    public final GloriousDrumButtonType noteType;
    public final boolean isRight;

    public GloriousDrumNoteIdentifier(final GloriousDrumButtonType noteType, final boolean isRight) {
        this.noteType = noteType;
        this.isRight = isRight;
    }

    public GloriousDrumNoteIdentifier(FriendlyByteBuf buf) {
        noteType = buf.readEnum(GloriousDrumButtonType.class);
        isRight = buf.readBoolean();
    }
    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        super.writeToNetwork(buf);
        buf.writeEnum(noteType);
        buf.writeBoolean(isRight);
    }

    @Override
    public boolean matches(NoteButtonIdentifier other) {
        return MatchType.forceMatch(other, this::drumMatch);
    }
    private boolean drumMatch(final GloriousDrumNoteIdentifier other) {
        return (noteType == other.noteType) && (isRight == other.isRight);
    }

    @Override
    public int hashCode() {
        return Objects.hash(noteType, isRight);
    }

    
}
