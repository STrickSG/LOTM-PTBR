package de.jakob.lotm.attachments;

import de.jakob.lotm.beyonders.abilities.darkness.handlers.NightmareWorld;
import de.jakob.lotm.beyonders.abilities.paragon.EducationAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.paragon.handler.BodyModificationHandler;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.MentalEnhancementsTyrantAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.MentalEnhancementsWheelOfFortuneAbility;
import de.jakob.lotm.beyonders.abilities.white_tower.StabilizationArtAbility;
import de.jakob.lotm.beyonders.abilities.abyss.passives.AbyssMentalResistanceAbility;
import de.jakob.lotm.beyonders.permanentWounds.MentalHealth;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.SyncSanityPacket;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;

public class SanityComponent {

    private float sanity = 1.0f;

    public SanityComponent() {
    }

    public float getSanity() {
        return sanity;
    }

    public void setSanity(float sanity) {
        this.sanity = sanity;
    }

    public void setSanityAndSync(float sanity, LivingEntity entity) {
        float maxSanity = maxSanityFor(entity);
        this.sanity = anchored(Math.clamp(sanity, 0.0f, maxSanity), this.sanity, entity);

        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncSanityPacket(this.sanity, entity.getId()));
        }
    }

    public void increaseSanityAndSync(float amount, LivingEntity entity) {
        increaseSanityAndSync(amount, entity, true);
    }

    public void increaseSanityAndSync(float amount, LivingEntity entity, boolean restoresMind) {
        if (amount > 0) amount *= de.jakob.lotm.beyonders.corruption.effect.abyss.AbyssMinorEffects.sanityGainMultiplier(entity);
        if (amount < 0) {
            amount *= NightmareWorld.resistance(entity);

            var virtualPersonas = entity.getData(ModAttachments.VIRTUAL_PERSONAS.get());
            amount = virtualPersonas.block(amount);

            if (BeyonderData.isBeyonder(entity)) {
                amount *= (float) BeyonderData.getSanityDecreaseMultiplierForSequence(BeyonderData.getSequence(entity, false, true));
                amount *= MentalEnhancementsWheelOfFortuneAbility.sanityDrain(entity);
                amount *= MentalEnhancementsTyrantAbility.sanityDrain(entity);
                amount *= de.jakob.lotm.beyonders.corruption.effect.CorruptionModifiers.sanityDamageMultiplier(entity);
            }

            amount *= AbyssMentalResistanceAbility.reduceSanityDrain(entity);
            amount *= EducationAuthorityAbility.intelligenceDrain(entity);
            amount *= de.jakob.lotm.beyonders.abilities.sun.passives.HorrorImmunityAbility.sanityFactor(entity);
            amount *= de.jakob.lotm.beyonders.abilities.red_priest.passive.CourageAbility.sanityFactor(entity);
            if (de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.isMindWarded(entity)) amount = 0;
            amount *= de.jakob.lotm.beyonders.abilities.error.handler.TimeHandler.getProcessMultiplier(entity);
            amount *= BodyModificationHandler.sanityDamageMultiplier(entity);
            amount *= StabilizationArtAbility.factor(entity);
        }

        float before = this.sanity;
        this.sanity += amount;

        float maxSanity = maxSanityFor(entity);
        if (this.sanity > maxSanity) this.sanity = maxSanity;
        else if (this.sanity < 0.0f) this.sanity = 0.0f;
        this.sanity = anchored(this.sanity, before, entity);
        MentalHealth.onSanityChange(entity, before, amount, restoresMind);

        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncSanityPacket(sanity, entity.getId()));
        }
    }

    public void increaseSanityAndSyncIgnoreSequence(float amount, LivingEntity entity) {
        float before = this.sanity;
        this.sanity += amount;

        float maxSanity = maxSanityFor(entity);
        if (this.sanity > maxSanity) this.sanity = maxSanity;
        else if (this.sanity < 0.0f) this.sanity = 0.0f;
        this.sanity = anchored(this.sanity, before, entity);
        MentalHealth.onSanityChange(entity, before, amount, true);

        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncSanityPacket(sanity, entity.getId()));
        }
    }

    public void decreaseSanityAndSync(float amount, LivingEntity entity) {
        increaseSanityAndSync(-amount, entity);
    }

    public void increaseSanityWithSequenceDifference(float amount, LivingEntity entity, int casterSequence, int targetSequence) {
        if (amount < 0) {

            var virtualPersonas = entity.getData(ModAttachments.VIRTUAL_PERSONAS.get());
            amount = virtualPersonas.block(amount );

            if (entity instanceof ServerPlayer player && BeyonderData.isBeyonder(player)) {
                amount *= (float) BeyonderData.getSanityDecreaseMultiplierForSequence(BeyonderData.getSequence(player, false, true));
                amount *= de.jakob.lotm.beyonders.corruption.effect.CorruptionModifiers.sanityDamageMultiplier(entity);
            }
            amount *= MentalEnhancementsWheelOfFortuneAbility.sanityDrain(entity);
            amount *= MentalEnhancementsTyrantAbility.sanityDrain(entity);
        }

        amount *= getSanityDifferenceMultiplier(casterSequence, targetSequence);
        if (amount > 0) amount *= de.jakob.lotm.beyonders.corruption.effect.abyss.AbyssMinorEffects.sanityGainMultiplier(entity);

        if (amount < 0) {
            amount *= de.jakob.lotm.beyonders.abilities.error.passives.MentalResistanceAbility.getSanityAttackMultiplier(entity);
            amount *= AbyssMentalResistanceAbility.reduceSanityDrain(entity);
            amount *= EducationAuthorityAbility.intelligenceDrain(entity);
            amount *= de.jakob.lotm.beyonders.abilities.sun.passives.HorrorImmunityAbility.sanityFactor(entity);
            amount *= de.jakob.lotm.beyonders.abilities.red_priest.passive.CourageAbility.sanityFactor(entity);
            if (de.jakob.lotm.beyonders.abilities.sun.notarization.decree.Decrees.isMindWarded(entity)) amount = 0;
            amount *= de.jakob.lotm.beyonders.abilities.error.handler.TimeHandler.getProcessMultiplier(entity);
            amount *= BodyModificationHandler.sanityDamageMultiplier(entity);
            amount *= StabilizationArtAbility.factor(entity);
        }

        float before = this.sanity;
        this.sanity += amount;

        float maxSanitySeq = maxSanityFor(entity);
        if (this.sanity > maxSanitySeq) this.sanity = maxSanitySeq;
        else if (this.sanity < 0.0f) this.sanity = 0.0f;
        this.sanity = anchored(this.sanity, before, entity);
        MentalHealth.onSanityChange(entity, before, amount, true);

        if (entity instanceof ServerPlayer player) {
            PacketHandler.sendToPlayer(player, new SyncSanityPacket(sanity, entity.getId()));
        }
    }

    public void decreaseSanityWithSequenceDifference(float amount, LivingEntity entity, int casterSequence, int targetSequence) {
        increaseSanityWithSequenceDifference(-amount, entity, casterSequence, targetSequence);
    }

    /**
     * Âncoras (fiéis): a sanidade não cai abaixo do piso dos fiéis.
     * Se já estava abaixo dele, só não cai mais do que já estava.
     */
    private static float anchored(float sanity, float before, LivingEntity entity) {
        float floor = Math.min(de.jakob.lotm.addons.rituals.Believers.anchorFloor(entity), before);
        return Math.max(sanity, floor);
    }

    private float getSanityDifferenceMultiplier(int casterSequence, int targetSequence) {
        if(casterSequence < targetSequence) {
            return (targetSequence - casterSequence) * 0.4f + 1;
        }
        else if (casterSequence > targetSequence) {
            return 1.0f / ((casterSequence - targetSequence) * 0.4f + 1);
        }
        else {
            return 1.0f;
        }
    }
    private static float maxSanityFor(LivingEntity entity) {
        return de.jakob.lotm.util.helper.SanityCapHelper.getEffectiveCap(entity);
    }

    public static final IAttachmentSerializer<CompoundTag, SanityComponent> SERIALIZER =
            new IAttachmentSerializer<>() {
                @Override
                public SanityComponent read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider lookup) {
                    SanityComponent component = new SanityComponent();
                    component.sanity = tag.getFloat("sanity");
                    return component;
                }

                @Override
                public CompoundTag write(SanityComponent component, HolderLookup.Provider lookup) {
                    CompoundTag tag = new CompoundTag();
                    tag.putFloat("sanity", component.sanity);
                    return tag;
                }
            };
}
