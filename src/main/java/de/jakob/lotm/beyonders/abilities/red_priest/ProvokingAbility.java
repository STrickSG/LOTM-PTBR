package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import net.minecraft.network.chat.Component;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.tyrant.passives.FearResistanceAbility;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.damage.Destruction;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AbilityUtilClient;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class ProvokingAbility extends Ability {
    public ProvokingAbility(String id) {
        super(id, 5, "morale_boost");
        optimalDistance = 8.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 1, 1, 1, 2, 2, 3, 4));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(1600f, 640f, 400f, 200f, 200f, 125f, 100f, 62f, 16f));

        baseDamage = 7f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 15;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        Vec3 pos = entity.getEyePosition();

        if(!level.isClientSide) {
            List<LivingEntity> nearbyEntities = AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, pos, 18);
            FxHandler.play((ServerLevel) level, "provoking", entity.position(), 1);
            nearbyEntities.forEach(e -> {
                FxHandler.playAtHead((ServerLevel) level, "provoked", e);
                if(e instanceof Mob mob)
                    mob.setTarget(entity);

                e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (20 * 6* multiplier(entity)), 1, false, false, false)));
                e.addEffect(FearResistanceAbility.weaken(e, new MobEffectInstance(MobEffects.WEAKNESS, (int) (20 * 6* multiplier(entity)), 1, false, false, false)));
                e.hurt(Destruction.source(level, ModDamageTypes.PROVOCATION, entity, e), baseDamage);
                attackSanity(entity, e);
            });

            if(entity instanceof ServerPlayer player){
                if(BeyonderData.getSequence(player) != 3 ||
                        !BeyonderData.getPathway(player).equals("red_priest")) return;

                if(player.getMainHandItem().getItem() instanceof BeyonderCharacteristicItem item){
                    if(item.getPathway().equals("red_priest") && item.getSequence() == 2){
                        var component = player.getData(ModAttachments.RITUALS.get());
                        if(component.getStage() != 3){
                            component.setStage(component.getStage() + 1);
                        }
                    }
                }
            }
        }
        else {
            entity.playSound(SoundEvents.PILLAGER_AMBIENT, 1.0f, 0.6f + (float) Math.random() * 0.4f);
            entity.playSound(SoundEvents.WOLF_GROWL, 1.0f, 1);
        }
    }

    private void attackSanity(LivingEntity caster, LivingEntity target) {
        SanityComponent sanity = target.getData(ModAttachments.SANITY_COMPONENT);
        if (sanity.getSanity() >= SANITY_THRESHOLD) return;
        int casterSeq = AbilityUtil.getSeqWithArt(caster, this);
        sanity.decreaseSanityWithSequenceDifference(SANITY_DAMAGE * multiplier(caster) * FearResistanceAbility.factor(target), target,
 casterSeq, BeyonderData.getSequence(target));
        if (target instanceof ServerPlayer player) {
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.provoking_ability.mind_frays").withColor(0xFFc0392b));
        }
    }

    private static final float SANITY_THRESHOLD = 0.4f;
    private static final float SANITY_DAMAGE = 0.05f;

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 15);
    }
}
