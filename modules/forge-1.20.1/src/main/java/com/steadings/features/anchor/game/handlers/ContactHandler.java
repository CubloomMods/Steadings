package com.steadings.features.anchor.game.handlers;

import static com.steadings.core.constants.Constants.Mod.TICKS_PER_SECOND;

import com.steadings.core.constants.Enums.ContactType;
import com.steadings.features.anchor.domain.entities.ContactEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** What a face of an anchor does to something touching it. */
public final class ContactHandler {

    /** No instances: only static members. */
    private ContactHandler() {}

    /** Applies what one face does to something touching it. */
    public static void hurt(LivingEntity entity, ContactEntity contact) {
        if (!contact.hurts()) return;
        var sources = entity.level().damageSources();
        switch (contact.type()) {
            case PRICK -> entity.hurt(sources.cactus(), contact.damage());
            case FIRE, LAVA -> {
                if (entity.fireImmune()) return;
                boolean lava = contact.type() == ContactType.LAVA;
                entity.setSecondsOnFire((int) Math.ceil(contact.seconds()));
                entity.hurt(lava ? sources.lava() : sources.inFire(), contact.damage());
            }
            case WITHER -> {
                entity.addEffect(
                        new MobEffectInstance(
                                MobEffects.WITHER,
                                Math.round(contact.seconds() * TICKS_PER_SECOND)));
                entity.hurt(sources.wither(), contact.damage());
            }
            case MAGMA -> {
                if (!entity.isSteppingCarefully())
                    entity.hurt(sources.hotFloor(), contact.damage());
            }
            case NONE -> {}
        }
    }
}
