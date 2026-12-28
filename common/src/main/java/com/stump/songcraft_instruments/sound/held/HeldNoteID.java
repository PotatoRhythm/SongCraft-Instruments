package com.stump.songcraft_instruments.sound.held;

/**
 * Tells a note that's being held apart from every other. Its start and its release share it.
 */
public record HeldNoteID(InitiatorID initiator, HeldNoteSound sound, int pitch) {}
