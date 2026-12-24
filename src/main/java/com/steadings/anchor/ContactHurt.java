package com.steadings.anchor;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** A landmark's contact damage, dealt to something touching its anchor, however that anchor is made. */
public final class ContactHurt {
    private static final float FIRE_SECONDS = 3.0F;
    private static final int WITHER_TICKS = 60;

    private ContactHurt() {}

    public static void hurt(LivingEntity entity, float damage, ContactType type) {
        var sources = entity.level().damageSources();
        switch (type) {
            case PRICK -> entity.hurt(sources.cactus(), damage);
            case FIRE -> {
                if (entity.fireImmune()) return;
                entity.igniteForSeconds(FIRE_SECONDS);
                entity.hurt(sources.inFire(), damage);
            }
            case WITHER -> {
                entity.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS));
                entity.hurt(sources.wither(), damage);
            }
        }
    }
}
