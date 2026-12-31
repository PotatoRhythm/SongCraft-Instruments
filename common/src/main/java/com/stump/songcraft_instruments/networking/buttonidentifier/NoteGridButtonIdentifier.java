package com.stump.songcraft_instruments.networking.buttonidentifier;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Objects;

public class NoteGridButtonIdentifier extends NoteButtonIdentifier {

    public final int column, row;
    public NoteGridButtonIdentifier(final int column, final int row) {
        this.column = column;
        this.row = row;
    }

    public NoteGridButtonIdentifier(FriendlyByteBuf buf) {
        column = buf.readInt();
        row = buf.readInt();
    }
    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        super.writeToNetwork(buf);
        buf.writeInt(column);
        buf.writeInt(row);
    }


    @Override
    public boolean matches(NoteButtonIdentifier other) {
        return MatchType.forceMatch(other, this::gridMatch);
    }
    private boolean gridMatch(final NoteGridButtonIdentifier other) {
        return (column == other.column) && (row == other.row);
    }

    @Override
    public int hashCode() {
        return Objects.hash(column, row);
    }

}