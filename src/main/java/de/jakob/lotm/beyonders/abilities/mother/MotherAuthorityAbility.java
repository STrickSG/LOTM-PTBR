package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.entity.ModEntities;
import de.jakob.lotm.entity.custom.BeyonderNPCEntity;
import de.jakob.lotm.item.custom.UniquenessItem;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class MotherAuthorityAbility extends Ability {
    private static final int LIFE_LIMIT = 24;

    public MotherAuthorityAbility(String id) {
        super(id, 8);
        hasOptimalDistance = false;
        canBeUsedByNPC = false;
        canBeCopied = false;
        canBeReplicated = false;
        canBeShared = false;
        cannotBeStolen = true;
        canBeUsedInArtifact = false;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(6000f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 0));
    }

    @Override
    protected float getSpiritualityCost() {
        return 6000;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        ItemStack held = entity.getMainHandItem();
        boolean creative = entity instanceof Player player && player.getAbilities().instabuild;
        Vec3 at = spawnPoint(entity);

        String pathway = null;
        int sequence = 9;
        if (held.getItem() instanceof BeyonderCharacteristicItem characteristic) {
            pathway = characteristic.getPathway();
            sequence = characteristic.getSequence();
        } else if (held.getItem() instanceof UniquenessItem uniqueness) {
            pathway = uniqueness.getPathway();
            sequence = 1;
        }

        if (pathway != null) {
            BeyonderNPCEntity beyonder = new BeyonderNPCEntity(ModEntities.BEYONDER_NPC.get(), serverLevel, false,
                    BeyonderNPCEntity.getRandomBeyonderSkin(), pathway, sequence, false, false);
            beyonder.moveTo(at.x, at.y, at.z, entity.getYRot() + 180, 0);
            serverLevel.addFreshEntity(beyonder);
            AllyUtil.makeAllies(entity, beyonder, false);
            if (!creative) held.shrink(1);
            born(serverLevel, at, 1.6);
            serverLevel.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4f, 0.6f);
            MotherUtil.msg(entity, "ability.lotmcraft.mother_authority.beyonder_born", beyonder.getDisplayName());
            return;
        }

        EntityType<?> type = ArtificialLifeCreationAbility.creatureOf(held);
        if (type == null) {
            MotherUtil.warn(entity, "ability.lotmcraft.mother_authority.nothing");
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        if (MotherUtil.countServants(entity, ArtificialLifeCreationAbility.LIFE) >= LIFE_LIMIT) {
            MotherUtil.warn(entity, "ability.lotmcraft.artificial_life_creation.limit", LIFE_LIMIT);
            if (entity instanceof Player player) AbilityUtil.refund(player, this);
            return;
        }
        LivingEntity life = ArtificialLifeCreationAbility.createLife(serverLevel, entity, type, at);
        if (life == null) return;
        if (!creative) held.shrink(1);
        born(serverLevel, at, Math.max(0.8, life.getBbHeight() / 1.8));
        MotherUtil.msg(entity, "ability.lotmcraft.artificial_life_creation.created", life.getType().getDescription());
    }

    private static void born(ServerLevel level, Vec3 at, double scale) {
        FxHandler.play(level, "mother_authority_birth", at.add(0, 0.05, 0), scale);
        level.playSound(null, BlockPos.containing(at), SoundEvents.SNIFFER_EGG_HATCH, SoundSource.PLAYERS, 1.6f, 0.5f);
    }

    private static Vec3 spawnPoint(LivingEntity entity) {
        Vec3 ahead = entity.position().add(entity.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
        BlockPos pos = BlockPos.containing(ahead);
        Level level = entity.level();
        for (int i = 0; i < 5 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) pos = pos.below();
        for (int i = 0; i < 5 && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(); i++) pos = pos.above();
        return Vec3.atBottomCenterOf(pos);
    }
}
