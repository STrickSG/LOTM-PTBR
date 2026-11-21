package de.jakob.lotm.beyonders.abilities.mother;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.handlers.TwilightAging;
import de.jakob.lotm.beyonders.corruption.ability.CorruptionHealing;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.PlayPhotonBlockEffectPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class HealingAbility extends SelectableAbility {
    public HealingAbility(String id) {
        super(id, 10);
        hasOptimalDistance = false;

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(1, 1, 2, 4, 5, 7, 8, 9, 10));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1700f, 1100f, 625f, 550f, 310f, 240f, 190f, 66f));

    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("mother", 8));
    }

    @Override
    protected float getSpiritualityCost() {
        return 25;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{"ability.lotmcraft.healing.self", "ability.lotmcraft.healing.others", "ability.lotmcraft.healing.soul_suture"};
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int abilityIndex) {
        if(!(entity instanceof Player))
            abilityIndex = 0;

        switch(abilityIndex) {
            case 0 -> healYourself(level, entity);
            case 1 -> healOthers(level, entity);
            case 2 -> soulSuture(level, entity);
        }
    }
    private void soulSuture(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        LivingEntity looked = AbilityUtil.getTargetEntity(entity, 10, 2);
        LivingEntity target = looked != null ? looked : entity;
        if (!(target instanceof ServerPlayer player)) return;

        level.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1.3f);
        boolean healed = CorruptionHealing.CorruptionHeal(entity, player);
        AbilityUtil.sendActionBar(entity, Component.literal(healed ? "The wounds of the soul are sewn shut." : "There is nothing to mend.").withColor(0x6bdb94));
    }

    private void healOthers(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        level.playSound(null, entity.position().x, entity.position().y, entity.position().z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float restoredHealth = getAmount(entitySeq);

        for(LivingEntity e : AbilityUtil.getNearbyEntities(entity, (ServerLevel) level, entity.position(), 6, false, true)) {
            e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + restoredHealth));
            Wounds.treat(e, restoredHealth / 100f, 0f);
            if (BeyonderData.getSequence(entity) <= 0) TwilightAging.setYears(e, TwilightAging.years(e) - 500f);
            Vec3 pos = e.getEyePosition().subtract(0, .5, 0);
            BlockPos blockPos = BlockPos.containing(pos);

            double offsetX = pos.x - (blockPos.getX() + 0.5);
            double offsetY = pos.y - (blockPos.getY() + 0.5) + .25;
            double offsetZ = pos.z - (blockPos.getZ() + 0.5);

            PacketHandler.sendToNearbyPlayers(
                    new PlayPhotonBlockEffectPacket("healing", blockPos, offsetX, offsetY, offsetZ, 1, null, -1, false, true, null),
                    (ServerLevel) level, pos, 128
            );
        }
    }

    private void healYourself(Level level, LivingEntity entity) {
        if(level.isClientSide)
            return;

        level.playSound(null, entity.position().x, entity.position().y, entity.position().z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1);

        int entitySeq = AbilityUtil.getSeqWithArt(entity, this);
        float restoredHealth = getAmount(entitySeq);

        entity.setHealth(Math.min(entity.getMaxHealth(), entity.getHealth() + restoredHealth));
        Wounds.treat(entity, restoredHealth / 100f, 0f);
        if (BeyonderData.getSequence(entity) <= 0) TwilightAging.setYears(entity, TwilightAging.years(entity) - 500f);
        Vec3 pos = entity.getEyePosition().subtract(0, .5, 0);
        BlockPos blockPos = BlockPos.containing(pos);

        double offsetX = pos.x - (blockPos.getX() + 0.5);
        double offsetY = pos.y - (blockPos.getY() + 0.5) + .25;
        double offsetZ = pos.z - (blockPos.getZ() + 0.5);

        PacketHandler.sendToNearbyPlayers(
                new PlayPhotonBlockEffectPacket("healing", blockPos, offsetX, offsetY, offsetZ, 1, null, -1, false, true, null),
                (ServerLevel) level, pos, 128
        );
    }

    private static int getAmount(int seq){
        return switch (seq){
            case 8 -> 10;
            case 7 -> 15;
            case 6 -> 20;
            case 5 -> 25;
            case 4 -> 30;
            case 3 -> 35;
            case 2 -> 40;
            case 1 -> 45;
            case 0 -> 55;
            default -> 0;
        };
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        return NPCAI.health(entity) < (NPCAI.hasTarget(entity) ? 0.55f : 0.9f) ? npcFirst(entity, 0) : -1;
    }

    @Override
    public float getNPCPriority(LivingEntity entity) {
        return NPCAI.inDanger(entity) ? 5f : 2f;
    }
}