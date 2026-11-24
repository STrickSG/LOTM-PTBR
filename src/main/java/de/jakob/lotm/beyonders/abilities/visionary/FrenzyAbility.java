package de.jakob.lotm.beyonders.abilities.visionary;

import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryHandler;
import de.jakob.lotm.beyonders.abilities.visionary.handlers.VisionaryLoosingControlHandler;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class FrenzyAbility extends Ability {
    public FrenzyAbility(String id) {
        super(id, 5f, "corruption");
        optimalDistance = 10.0f;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 2, 3, 3, 4, 5, 5, 6, 10, 10));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2500f, 1000f, 750f, 360f, 280f, 200f, 150f, 100f, 40f, 40f));

        baseDamage = 5f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(
                "visionary", 7
        ));
    }

    @Override
    public float getSpiritualityCost() {
        return 35;
    }

    private final DustParticleOptions dust = new DustParticleOptions(
            new Vector3f(250 / 255f, 201 / 255f, 102 / 255f),
            1.5f
    );

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        String path = BeyonderData.getPathway(entity);
        if(VisionaryHandler.shouldBeAffectedWithMindWorldSeal(entitySeq, path)){
            AbilityUtil.sendActionBar(entity,
                    Component.translatable("ability.lotmcraft.mind_world_authority_ability.is_sealed")
                            .withColor(0xFFff124d));
            return;
        }

        LivingEntity target = null;

        if(DiscernmentAbility.discerning.contains(entity.getUUID())){
            target = AbilityUtil.getTargetEntity(entity, baseDistance, 2, true,
                    false, false, true);
        }
        else{
            target = AbilityUtil.getTargetEntity(entity, baseDistance, 2, true);
        }

        if (level.isClientSide) return;

        if(target == null) {
            if(entity instanceof ServerPlayer player) {
                ClientboundSetActionBarTextPacket packet = new ClientboundSetActionBarTextPacket(Component.translatable("ability.lotmcraft.frenzy.no_target").withColor(0xFFff124d));
                player.connection.send(packet);
            }
            return;
        }

        if (de.jakob.lotm.beyonders.abilities.sun.passives.HorrorImmunityAbility.blocks(entity, target, entitySeq)) return;
        VisionaryHandler.shouldTrigger(entitySeq, entity, target, this);

        if (entity instanceof ServerPlayer caster) FxHandler.playAtHeadFor(caster, "frenzy_mark", target);

        VisionaryLoosingControlHandler.applyEffect(entity, target, this);

        if(entitySeq <= 4) {
            for(int i = entitySeq; i <= 4; i++)
                BattleHypnosisAbility.performRandomEffect((ServerLevel) level, entity, target, entitySeq);
        }

        target.hurt(ModDamageTypes.source(level, ModDamageTypes.LOOSING_CONTROL, entity), baseDamage);

        target.getData(ModAttachments.SANITY_COMPONENT).decreaseSanityWithSequenceDifference((0.05f), target, entitySeq, BeyonderData.getSequence(target));

    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, NPCAI.castRange(entity));
    }
}
