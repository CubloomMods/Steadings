package com.steadings.features.anchor.domain;

import com.google.gson.JsonObject;
import com.steadings.core.constants.Enums.AnchorTool;
import com.steadings.core.constants.Enums.ContactType;
import com.steadings.core.constants.Enums.Side;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * What one landmark's anchor is and how it behaves. Every value is optional: what is absent follows
 * {@code block}, and without that the plain anchor. Its {@link #json()} is what generated landmarks
 * keep, and AnchorSettingsParser reads it back.
 *
 * @param block block the anchor is, optionally with properties such as {@code
 *     minecraft:oak_log[axis=x]}
 * @param hardness {@code -1} cannot be mined
 * @param light light it gives off, 0 to 15
 * @param soundsLike block whose step and break sounds it has
 * @param ambientSound sound event heard now and then near it
 * @param particle particle seen now and then around it
 * @param contact what each face does to a living thing that touches it
 * @param sink how deep, in sixteenths of a block, one sinks into its top
 * @param drops loot table that says what it drops, in place of what {@code block} drops
 * @param flammable whether fire takes it, in place of what {@code block} does
 * @param quicksand whether one sinks through it, as through powder snow
 */
public record AnchorSettings(
        Optional<String> block,
        Optional<Float> hardness,
        Optional<Float> blastResistance,
        Optional<AnchorTool> tool,
        Optional<Integer> light,
        Optional<String> soundsLike,
        Optional<String> ambientSound,
        Optional<String> particle,
        Map<Side, Contact> contact,
        Optional<Integer> sink,
        Optional<String> drops,
        Optional<Boolean> flammable,
        Optional<Boolean> quicksand) {

    /** An anchor with nothing written for it. */
    public static final AnchorSettings NONE =
            new AnchorSettings(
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
                    Optional.empty());

    public AnchorSettings {
        Map<Side, Contact> faces = new EnumMap<>(Side.class);
        faces.putAll(contact);
        contact = Collections.unmodifiableMap(faces);
    }

    /** Whether nothing at all is written for this anchor. */
    public boolean isEmpty() {
        return equals(NONE);
    }

    /** Whether any face hurts, which mobs keep away from. */
    public boolean hurts() {
        return contact.values().stream().anyMatch(Contact::hurts);
    }

    /** Whether something written for the top takes the place of a magma block's own burn there. */
    public boolean replacesBurn() {
        Contact top = contact.get(Side.TOP);
        return top != null && top.type() != ContactType.MAGMA;
    }

    /** The same settings for a building turned so many quarters clockwise: its walls go with it. */
    public AnchorSettings turned(int quarters) {
        Map<Side, Contact> faces = new EnumMap<>(Side.class);
        contact.forEach((side, what) -> faces.put(side.turned(quarters), what));
        return new AnchorSettings(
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
                quicksand);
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

    /** Whether one sinks through this anchor as through powder snow. */
    public boolean isQuicksand() {
        return quicksand.orElse(false);
    }

    /**
     * One of fire's numbers for the anchor: how readily it burns away, or how fast fire spreads
     * from it.
     *
     * @param own its block's number, 0 for one fire leaves alone
     * @param burnable the number for {@code "flammable": true} on a block that would not burn
     */
    public int fire(int own, int burnable) {
        if (flammable.isEmpty()) return own;
        if (!flammable.get()) return 0;
        return own > 0 ? own : burnable;
    }

    /** The landmark file's form of these settings, holding only what is set. */
    public String json() {
        JsonObject json = new JsonObject();
        block.ifPresent(value -> json.addProperty("block", value));
        hardness.ifPresent(value -> json.addProperty("hardness", value));
        blastResistance.ifPresent(value -> json.addProperty("blastResistance", value));
        tool.ifPresent(value -> json.addProperty("tool", value.name().toLowerCase(Locale.ROOT)));
        light.ifPresent(value -> json.addProperty("light", value));
        soundsLike.ifPresent(value -> json.addProperty("soundsLike", value));
        ambientSound.ifPresent(value -> json.addProperty("ambientSound", value));
        particle.ifPresent(value -> json.addProperty("particle", value));
        if (!contact.isEmpty()) {
            JsonObject faces = new JsonObject();
            contact.forEach((side, what) -> {
                JsonObject face = new JsonObject();
                face.addProperty("type", what.type().name().toLowerCase(Locale.ROOT));
                face.addProperty("damage", what.damage());
                faces.add(side.name().toLowerCase(Locale.ROOT), face);
            });
            json.add("contact", faces);
        }
        sink.ifPresent(value -> json.addProperty("sink", value));
        drops.ifPresent(value -> json.addProperty("drops", value));
        flammable.ifPresent(value -> json.addProperty("flammable", value));
        quicksand.ifPresent(value -> json.addProperty("quicksand", value));
        return json.toString();
    }

    /** These settings without a named block, so that the plain anchor stays. */
    public AnchorSettings withoutBlock() {
        return withBlock(Optional.empty());
    }

    /** These settings with another block, such as the same one in another state. */
    public AnchorSettings withBlock(String changed) {
        return withBlock(Optional.of(changed));
    }

    private AnchorSettings withBlock(Optional<String> changed) {
        return new AnchorSettings(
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
                quicksand);
    }

    /** These settings without a borrowed sound. */
    public AnchorSettings withoutSoundsLike() {
        return new AnchorSettings(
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
                quicksand);
    }

    /** These settings without a particle. */
    public AnchorSettings withoutParticle() {
        return new AnchorSettings(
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
                quicksand);
    }
}
