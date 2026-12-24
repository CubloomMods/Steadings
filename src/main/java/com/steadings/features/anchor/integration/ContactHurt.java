package com.steadings.features.anchor.integration;

import static com.steadings.core.constants.AnchorConstants.FIRE_SECONDS;
import static com.steadings.core.constants.AnchorConstants.LAVA_SECONDS;
import static com.steadings.core.constants.AnchorConstants.WITHER_TICKS;

import com.steadings.core.constants.Enums.ContactType;
import com.steadings.features.anchor.domain.Contact;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** What a face of an anchor does to something touching it. */
public final class ContactHurt {

    private ContactHurt() {}

    /** Applies what one face does to something touching it. */
    public static void hurt(LivingEntity entity, Contact contact) {
        if (!contact.hurts()) return;
        var sources = entity.level().damageSources();
        switch (contact.type()) {
            case PRICK -> entity.hurt(sources.cactus(), contact.damage());
            case FIRE, LAVA -> {
                if (entity.fireImmune()) return;
                boolean lava = contact.type() == ContactType.LAVA;
                entity.igniteForSeconds(lava ? LAVA_SECONDS : FIRE_SECONDS);
                entity.hurt(lava ? sources.lava() : sources.inFire(), contact.damage());
            }
            case WITHER -> {
                entity.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS));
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
