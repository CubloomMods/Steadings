package com.steadings.anchor;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * How one landmark's anchor looks and behaves. Every value is optional: what is absent follows {@code block}, and without that the plain
 * anchor. Its {@link #json()} is what generated landmarks keep, and AnchorSettingsParser reads it back.
 *
 * @param block           block it is disguised as, optionally with properties such as {@code minecraft:oak_log[axis=x]}
 * @param hardness        {@code -1} cannot be mined
 * @param light           light it gives off, 0 to 15
 * @param soundsLike      block whose step and break sounds it has
 * @param ambientSound    sound event heard now and then near it
 * @param particle        particle seen now and then around it
 * @param contactDamage   damage to a living thing that stands on or against it
 * @param sink            how deep, in sixteenths of a block, one sinks into its top
 * @param drops           loot table that says what it drops, in place of what {@code block} drops
 * @param flammable       whether fire takes it, in place of what {@code block} does
 * @param quicksand       whether one sinks through it, as through powder snow
 * @param real            whether the anchor is {@code block} itself rather than a copy of it
 * @param contactType     how {@code contactDamage} hurts
 */
public record AnchorSettings(Optional<String> block, Optional<Float> hardness, Optional<Float> blastResistance,
                             Optional<AnchorTool> tool, Optional<Integer> light, Optional<String> soundsLike,
                             Optional<String> ambientSound, Optional<String> particle, Optional<Float> contactDamage,
                             Optional<Integer> sink, Optional<String> drops, Optional<Boolean> flammable,
                             Optional<Boolean> quicksand,
                             Optional<Boolean> real, Optional<ContactType> contactType) {
    /** Planks', for an anchor told to burn whose block would not. */
    public static final int PLANK_FLAMMABILITY = 20;
    public static final int PLANK_SPREAD_SPEED = 5;

    public static final AnchorSettings NONE = new AnchorSettings(Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty());

    public boolean isEmpty() {
        return equals(NONE);
    }

    public boolean isReal() {
        return real.orElse(false);
    }

    public ContactType contact() {
        return contactType.orElse(ContactType.PRICK);
    }

    /** The settings that only a copy can give: a real block cannot be told them. */
    public List<String> needsCopy() {
        List<String> needs = new ArrayList<>();
        hardness.ifPresent(value -> needs.add("hardness"));
        blastResistance.ifPresent(value -> needs.add("blastResistance"));
        tool.ifPresent(value -> needs.add("tool"));
        soundsLike.ifPresent(value -> needs.add("soundsLike"));
        ambientSound.ifPresent(value -> needs.add("ambientSound"));
        particle.ifPresent(value -> needs.add("particle"));
        sink.ifPresent(value -> needs.add("sink"));
        return needs;
    }

    /** The same settings for an anchor that is a copy after all. */
    public AnchorSettings asCopy() {
        return new AnchorSettings(block, hardness, blastResistance, tool, light, soundsLike, ambientSound, particle,
                contactDamage, sink, drops, flammable, quicksand, Optional.empty(), contactType);
    }

    public boolean isQuicksand() {
        return quicksand.orElse(false);
    }

    /** Whether the disguise's own particles and noises are wanted: a written one replaces them, since the block makes them as one. */
    public boolean keepsOwnAmbience() {
        return particle.isEmpty() && ambientSound.isEmpty();
    }

    /**
     * A written {@code contactDamage} takes the place of a burning disguise's burn, and 0 takes both away.
     *
     * @param burningDisguise whether the disguise burns by itself
     */
    public AnchorHazard hazard(boolean burningDisguise) {
        if (contactDamage.isPresent()) return contactDamage.get() > 0.0F ? AnchorHazard.CONTACT : AnchorHazard.NONE;
        return burningDisguise ? AnchorHazard.BURN : AnchorHazard.NONE;
    }

    /**
     * One of fire's numbers for the anchor: how readily it burns away, or how fast fire spreads from it.
     *
     * @param disguise the disguise's number, 0 for one fire leaves alone
     * @param burnable the number for {@code "flammable": true} on a disguise that would not burn
     */
    public int fire(int disguise, int burnable) {
        return fire(flammable, disguise, burnable);
    }

    /** The same, for a real block, whose own number takes the disguise's place. */
    public static int fire(Optional<Boolean> flammable, int own, int burnable) {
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
        contactDamage.ifPresent(value -> json.addProperty("contactDamage", value));
        sink.ifPresent(value -> json.addProperty("sink", value));
        drops.ifPresent(value -> json.addProperty("drops", value));
        flammable.ifPresent(value -> json.addProperty("flammable", value));
        quicksand.ifPresent(value -> json.addProperty("quicksand", value));
        real.ifPresent(value -> json.addProperty("real", value));
        contactType.ifPresent(value -> json.addProperty("contactType", value.name().toLowerCase(Locale.ROOT)));
        return json.toString();
    }

    public AnchorSettings withoutBlock() {
        return withBlock(Optional.empty());
    }

    public AnchorSettings withBlock(String changed) {
        return withBlock(Optional.of(changed));
    }

    private AnchorSettings withBlock(Optional<String> changed) {
        return new AnchorSettings(changed, hardness, blastResistance, tool, light, soundsLike, ambientSound, particle,
                contactDamage, sink, drops, flammable, quicksand, real, contactType);
    }

    public AnchorSettings withoutSoundsLike() {
        return new AnchorSettings(block, hardness, blastResistance, tool, light, Optional.empty(), ambientSound, particle,
                contactDamage, sink, drops, flammable, quicksand, real, contactType);
    }

    public AnchorSettings withoutParticle() {
        return new AnchorSettings(block, hardness, blastResistance, tool, light, soundsLike, ambientSound, Optional.empty(),
                contactDamage, sink, drops, flammable, quicksand, real, contactType);
    }
}
