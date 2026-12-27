package com.steadings.features.anchor.domain.entities;

import static com.steadings.core.constants.Constants.Anchor.KEEP_BLOCK;

import com.steadings.core.constants.Enums.AnchorTool;
import com.steadings.core.constants.Enums.ContactType;
import com.steadings.core.constants.Enums.Side;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * What one landmark's anchor is and how it behaves; absent values follow {@code block}, or else the
 * plain anchor. Generated landmarks keep its JSON, which AnchorSettingsParser reads back.
 */
public record AnchorSettingsEntity(
        /**
         * The block the anchor is, optionally with properties, such as {@code
         * minecraft:oak_log[axis=x]}.
         */
        Optional<String> block,
        /** {@code -1} cannot be mined. */
        Optional<Float> hardness,
        Optional<Float> blastResistance,
        Optional<AnchorTool> tool,
        /** The light it gives off, 0 to 15. */
        Optional<Integer> light,
        /** The block whose step and break sounds it has. */
        Optional<String> soundsLike,
        /** A sound event heard now and then near it. */
        Optional<String> ambientSound,
        /** A particle seen now and then around it. */
        Optional<String> particle,
        /** What each face does to a living thing that touches it. */
        Map<Side, ContactEntity> contact,
        /** How deep, in sixteenths of a block, one sinks into its top. */
        Optional<Integer> sink,
        /** The loot table that says what it drops, in place of what {@code block} drops. */
        Optional<String> drops,
        /** Whether fire takes it, in place of what {@code block} does. */
        Optional<Boolean> flammable,
        /** Whether one sinks through it, as through powder snow. */
        Optional<Boolean> quicksand,
        /** How near, in blocks, a player must be for its particles and sound. */
        Optional<Float> ambienceRange,
        /** How often they happen, compared with the usual. */
        Optional<Float> ambienceRate) {

    /** An anchor with nothing written for it. */
    public static final AnchorSettingsEntity NONE =
            new AnchorSettingsEntity(
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Map.of(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty());

    public AnchorSettingsEntity {
        Map<Side, ContactEntity> faces = new EnumMap<>(Side.class);
        faces.putAll(contact);
        contact = Collections.unmodifiableMap(faces);
    }

    /** Whether nothing at all is written for this anchor. */
    public boolean isEmpty() {
        return equals(NONE);
    }

    /** Whether any face hurts, which mobs keep away from. */
    public boolean hurts() {
        return contact.values().stream().anyMatch(ContactEntity::hurts);
    }

    /** Whether something written for the top takes the place of a magma block's own burn there. */
    public boolean replacesBurn() {
        ContactEntity top = contact.get(Side.TOP);
        return top != null && top.type() != ContactType.MAGMA;
    }

    /** The same settings for a building turned so many quarters clockwise: its walls go with it. */
    public AnchorSettingsEntity turned(int quarters) {
        Map<Side, ContactEntity> faces = new EnumMap<>(Side.class);
        contact.forEach((side, what) -> faces.put(side.turned(quarters), what));
        return new AnchorSettingsEntity(
                block,
                hardness,
                blastResistance,
                tool,
                light,
                soundsLike,
                ambientSound,
                particle,
                faces,
                sink,
                drops,
                flammable,
                quicksand,
                ambienceRange,
                ambienceRate);
    }

    /** Whether anything written has to be answered by position, rather than by the block itself. */
    public boolean asksByPosition() {
        return isQuicksand()
                || hardness.isPresent()
                || blastResistance.isPresent()
                || tool.isPresent()
                || light.isPresent()
                || soundsLike.isPresent()
                || ambientSound.isPresent()
                || particle.isPresent()
                || sink.isPresent()
                || flammable.isPresent()
                || hurts();
    }

    /** Whether the block the template has at the anchor's position stays and is the anchor. */
    public boolean keepsBlock() {
        return block.filter(KEEP_BLOCK::equals).isPresent();
    }

    /** Whether one sinks through this anchor as through powder snow. */
    public boolean isQuicksand() {
        return quicksand.orElse(false);
    }

    /**
     * One of fire's numbers for the anchor, such as how readily it burns away. {@code own} is its
     * block's number, 0 for one fire leaves alone; {@code burnable} is used for {@code "flammable":
     * true} on a block that would not burn.
     */
    public int fire(int own, int burnable) {
        if (flammable.isEmpty()) return own;
        if (!flammable.get()) return 0;
        return own > 0 ? own : burnable;
    }

    /** These settings without a named block, so that the plain anchor stays. */
    public AnchorSettingsEntity withoutBlock() {
        return copy(Optional.empty());
    }

    /** These settings with another block, such as the same one in another state. */
    public AnchorSettingsEntity withBlock(String changed) {
        return copy(Optional.of(changed));
    }

    /** These settings with the block replaced; empty means no named block. */
    private AnchorSettingsEntity copy(Optional<String> changed) {
        return new AnchorSettingsEntity(
                changed,
                hardness,
                blastResistance,
                tool,
                light,
                soundsLike,
                ambientSound,
                particle,
                contact,
                sink,
                drops,
                flammable,
                quicksand,
                ambienceRange,
                ambienceRate);
    }

    /** These settings without a borrowed sound. */
    public AnchorSettingsEntity withoutSoundsLike() {
        return new AnchorSettingsEntity(
                block,
                hardness,
                blastResistance,
                tool,
                light,
                Optional.empty(),
                ambientSound,
                particle,
                contact,
                sink,
                drops,
                flammable,
                quicksand,
                ambienceRange,
                ambienceRate);
    }

    /** These settings without a particle. */
    public AnchorSettingsEntity withoutParticle() {
        return new AnchorSettingsEntity(
                block,
                hardness,
                blastResistance,
                tool,
                light,
                soundsLike,
                ambientSound,
                Optional.empty(),
                contact,
                sink,
                drops,
                flammable,
                quicksand,
                ambienceRange,
                ambienceRate);
    }
}
