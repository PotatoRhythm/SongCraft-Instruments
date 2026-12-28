package com.stump.songcraft_instruments.entity.performer;

import com.stump.songcraft_instruments.entity.performer.BandSounds.DrumRole;
import com.stump.songcraft_instruments.entity.performer.BandSounds.Kind;
import com.stump.songcraft_instruments.recording.Recording;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The tracks of a recording, as allays playing along with a looper take them over ({@link AllayBand}).
 * A track is what one performer played on one instrument, of one {@link Kind}: a performer who switched instruments
 * while recording plays a track on each. Tracks are in the order allays take them: by performer,
 * then by when they're first heard.
 */
final class BandTracks {

    /**
     * @param roles The hits a drum track plays
     * @param soundTypes The sound types the track was played with
     * @param onsets The ticks notes start at, in order
     */
    record Track(int performer, String instrumentId, Kind kind, Set<DrumRole> roles, Set<String> soundTypes, int[] onsets) {}

    private record Key(int performer, int instrumentId, Kind kind) {}

    private final List<Track> tracks = new ArrayList<>();
    private final Map<Key, Integer> indices = new HashMap<>();
    /** The kind of each sound type of the recording's palette */
    private final Kind[] kinds;

    BandTracks(final Recording recording) {
        kinds = recording.soundTypes().stream()
            .map((soundType) -> BandSounds.kind(ResourceLocation.tryParse(soundType)))
            .toArray(Kind[]::new);

        final Map<Key, TrackBuilder> builders = new LinkedHashMap<>();
        for (int i = 0; i < recording.noteCount(); i++) {
            final int[] note = recording.note(i);
            if (note[Recording.TYPE] == Recording.TYPE_DAMPEN)
                continue;

            final Key key = key(note);
            final TrackBuilder builder = builders.computeIfAbsent(key, (k) -> new TrackBuilder());
            final String soundType = recording.soundType(note);
            builder.soundTypes.add(soundType);

            if (key.kind() == Kind.DRUM) {
                final ResourceLocation location = ResourceLocation.tryParse(soundType);
                final DrumRole role = (location == null) ? null : BandSounds.role(location, note[Recording.SOUND_INDEX]);
                if (role != null)
                    builder.roles.add(role);
            }

            final int tick = note[Recording.TIMESTAMP];
            if (isAttack(note) && (builder.onsets.isEmpty() || builder.onsets.get(builder.onsets.size() - 1) != tick))
                builder.onsets.add(tick);
        }

        // By performer, keeping the order they're first heard in otherwise
        final List<Map.Entry<Key, TrackBuilder>> entries = new ArrayList<>(builders.entrySet());
        entries.sort(Comparator.comparingInt((entry) -> entry.getKey().performer()));
        for (final Map.Entry<Key, TrackBuilder> entry : entries) {
            final Key key = entry.getKey();
            final TrackBuilder builder = entry.getValue();
            indices.put(key, tracks.size());
            tracks.add(new Track(key.performer(), recording.instrumentIds().get(key.instrumentId()), key.kind(),
                builder.roles, builder.soundTypes, builder.onsets.stream().mapToInt(Integer::intValue).toArray()));
        }
    }

    private static final class TrackBuilder {
        final Set<DrumRole> roles = EnumSet.noneOf(DrumRole.class);
        final Set<String> soundTypes = new LinkedHashSet<>();
        final List<Integer> onsets = new ArrayList<>();
    }

    private Key key(final int[] note) {
        return new Key(note[Recording.PERFORMER], note[Recording.INSTRUMENT_ID], kinds[note[Recording.SOUND_TYPE]]);
    }

    /** @return Whether the note starts a sound: a regular note, or a held note's attack */
    static boolean isAttack(final int[] note) {
        return (note[Recording.TYPE] == Recording.TYPE_REGULAR)
            || ((note[Recording.TYPE] == Recording.TYPE_HELD) && (note[Recording.HELD_PHASE] == Recording.PHASE_ATTACK));
    }


    int size() {
        return tracks.size();
    }
    Track get(final int track) {
        return tracks.get(track);
    }

    /** @return The track of the note, or -1 for a dampen, which stops all of its performer's tracks */
    int trackOf(final int[] note) {
        return (note[Recording.TYPE] == Recording.TYPE_DAMPEN) ? -1 : indices.getOrDefault(key(note), -1);
    }

    /** @return The next tick after the given one a note of the track starts at, or -1 if none does */
    int nextOnset(final int track, final int tick) {
        final int[] onsets = tracks.get(track).onsets();
        int index = Arrays.binarySearch(onsets, tick + 1);
        if (index < 0)
            index = -index - 1;
        return (index < onsets.length) ? onsets[index] : -1;
    }
}
