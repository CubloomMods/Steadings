package com.steadings.features.anchor.integration;

import com.steadings.features.anchor.domain.Contact;
import com.steadings.features.anchor.domain.ContactType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** What a face of an anchor does to something touching it. */
public final class ContactHurt {
    private static final float FIRE_SECONDS = 3.0F;
    private static final float LAVA_SECONDS = 15.0F;
    private static final int WITHER_TICKS = 60;

    private ContactHurt() {}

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
