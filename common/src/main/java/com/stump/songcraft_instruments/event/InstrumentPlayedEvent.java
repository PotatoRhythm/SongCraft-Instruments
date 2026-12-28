package com.stump.songcraft_instruments.event;

import com.stump.songcraft_instruments.block.partial.InstrumentBlockEntity;
import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * An abstract implementation of a sound played event.
 * @param <T> The sound object type
 */
public abstract class InstrumentPlayedEvent<T> {

    private final T sound;
    private final NoteSoundMetadata soundMeta;
    private final Level level;

    /**
     * Information about the entity initiator.
     * Present if there is indeed an entity initiator.
     */
    private final Optional<EntityInfo> entityInfo;
    public boolean isByEntity() {
        return entityInfo.isPresent();
    }
    public boolean isByPlayer() {
        return isByEntity() && (entityInfo.get().entity instanceof Player);
    }


    /**
     * Constructor for creating a non-entity event
     */
    public InstrumentPlayedEvent(Level level, T sound, NoteSoundMetadata soundMeta) {
        this.level = level;
        this.sound = sound;
        this.soundMeta = soundMeta;

        this.entityInfo = Optional.empty();
    }

    /**
     * Constructor for creating a by-entity event
     */
    public InstrumentPlayedEvent(Entity entity, T sound, NoteSoundMetadata soundMeta) {
        this.level = entity.level();
        this.sound = sound;
        this.soundMeta = soundMeta;

        this.entityInfo = Optional.of(new EntityInfo(entity));
    }


    public T sound() {
        return sound;
    }
    public NoteSoundMetadata soundMeta() {
        return soundMeta;
    }
    public Level level() {
        return level;
    }
    public Optional<EntityInfo> entityInfo() {
        return entityInfo;
    }

    /**
     * Convenience method to convert the volume of the note
     * into a {@code float} percentage
     */
    public float volume() {
        return soundMeta.volume() / 100f;
    }


    /**
     * An object containing information
     * about the entity who initiated the event
     */
    public class EntityInfo {
        public final Entity entity;

        /**
         * The hand carrying the <b>item</b> instrument.
         * Empty for when not played by an instrument
         * or is not a player.
         */
        public final Optional<InteractionHand> hand;

        protected final InstrumentPlayedEvent<T> baseEvent = InstrumentPlayedEvent.this;

        public EntityInfo(Entity entity) {
            this.entity = entity;

            if (
                (entity instanceof Player player)
                && (InstrumentOpenProvider.isItem(player))
            ) {
                hand = Optional.of(InstrumentOpenProvider.getHand(player));
            } else {
                hand = Optional.empty();
            }
        }

        /**
         * <p>Returns whether this event was fired by an item instrument.</p>
         * A {@code false} result does NOT indicate a block instrument.
         * @see EntityInfo#isBlockInstrument
         */
        public boolean isItemInstrument() {
            return hand.isPresent();
        }
        /**
         * <p>Returns whether this event was fired by a block instrument.</p>
         * A {@code false} result does NOT indicate an instrument item.
         * @see EntityInfo#isItemInstrument()
         */
        public boolean isBlockInstrument() {
            return !isItemInstrument()
                && level.getBlockEntity(baseEvent.soundMeta.pos())
                    instanceof InstrumentBlockEntity;
        }
    }

}
