package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Calamity;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.ForesightAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.PassiveLuckAbility;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.EntityCleanup;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CalamityAttractionAbility extends SelectableAbility {
    private static final Calamity[] CALAMITIES = {new Tornado(), new Earthquake(), new Meteor()};
    private static final Map<UUID, Long> dodgeUntil = EntityCleanup.track(new HashMap<>());
    private static final Map<UUID, Boolean> attractionDisabled = EntityCleanup.track(new HashMap<>());

    public CalamityAttractionAbility(String id) {
        super(id, 10);
        optimalDistance = 10.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4800f, 1950f, 1500f, 1050f, 840f, 540f, 360f));

        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(4, 5, 6, 7, 8, 9, 10));

        baseDamage = 5.2f;
    }

    private static final float METEOR_DAMAGE = 25f;
    private static final float TORNADO_DAMAGE = 0.8f;
    private static final float QUAKE_DAMAGE = (4f / 3f + 1.3f) / 2f;

    public static float damageFor(int sequence, Calamity calamity) {
        float scale = (14 - Math.clamp(sequence, 0, 9)) / 12f;
        if (calamity instanceof Meteor) return METEOR_DAMAGE * scale;
        if (calamity instanceof Tornado) return TORNADO_DAMAGE * scale;
        return QUAKE_DAMAGE * scale;
    }

    public static boolean guaranteesDodge(LivingEntity entity) {
        Long until = dodgeUntil.get(entity.getUUID());
        return until != null && entity.level().getGameTime() < until;
    }

    public static void spawnAt(ServerLevel level, Vec3 pos, int sequence, boolean grief, LivingEntity caster) {
        Calamity calamity = CALAMITIES[level.getRandom().nextInt(CALAMITIES.length)];
        calamity.spawnCalamity(level, pos, damageFor(sequence, calamity), grief, caster);
    }

    public static boolean attractionOff(LivingEntity entity) {
        Boolean stored = attractionDisabled.get(entity.getUUID());
        if (stored != null) return stored;
        return BeyonderData.getSequence(entity) <= 4;
    }

    public static void spawnOwned(ServerLevel level, LivingEntity owner, Vec3 pos, int sequence, boolean grief) {
        spawnAt(level, pos, sequence, grief, null);
        if (PassiveLuckAbility.luckOff(owner)) PassiveLuckAbility.payDisaster(owner);
        else maybeReverse(owner, level);
    }

    public static void maybeReverse(LivingEntity entity, ServerLevel level) {
        if (BeyonderData.getSequence(entity) <= 4) return;
        int luck = entity.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (luck <= 0 || level.getRandom().nextFloat() >= 0.35f) return;
        AbilityUtil.setTargetLuck(entity, entity, -luck);
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.calamity_attraction.reversed").withColor(0xFFc0f6fc));
    }

    public static void showLanding(ServerLevel level, LivingEntity entity, Vec3 pos) {
        if (entity instanceof ServerPlayer player) {
            level.sendParticles(player, ParticleTypes.END_ROD, true, pos.x, pos.y + 0.2, pos.z, 6, 0.15, 0.5, 0.15, 0.01);
        }
        AbilityUtil.sendActionBar(entity, Component.translatable(
                "ability.lotmcraft.passive_calamity_attraction.landing",
                (int) pos.x, (int) pos.y, (int) pos.z
        ).withColor(0xFFc0f6fc));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 6));
    }

    @Override
    public float getSpiritualityCost() {
        return 96;

    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.calamity_attraction.calamity",
                "ability.lotmcraft.calamity_attraction.unluck",
                "ability.lotmcraft.calamity_attraction.toggle"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence > 4) {
            return new String[]{
                    "ability.lotmcraft.calamity_attraction.calamity",
                    "ability.lotmcraft.calamity_attraction.unluck"
            };
        }
        return getAllAbilityNames();
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (selectedAbility == 0) calamity(level, entity);
        else if (selectedAbility == 1) unluck(level, entity);
        else if (selectedAbility == 2) toggleAttraction(entity);
    }

    private void toggleAttraction(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        boolean off = !attractionOff(entity);
        attractionDisabled.put(entity.getUUID(), off);
        AbilityUtil.sendActionBar(entity, Component.translatable(off
                ? "ability.lotmcraft.calamity_attraction.off"
                : "ability.lotmcraft.calamity_attraction.on").withColor(0xFFc0f6fc));
    }

    private void unluck(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel)) return;
        AbilityUtil.addTargetLuckWithMin(entity, entity, -500, -5200);
    }

    private void calamity(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        LivingEntity looked = AbilityUtil.getTargetEntity(entity, baseDistance, 2);
        Vec3 targetPos = looked != null ? looked.position() : AbilityUtil.getTargetBlock(entity, baseDistance).getCenter();
        int delay = random.nextInt(200, 400);
        int sequence = AbilityUtil.getSeqWithArt(entity, this);
        dodgeUntil.put(entity.getUUID(), serverLevel.getGameTime() + delay + 200L);
        if (ForesightAbility.sees(entity)) {
            showLanding(serverLevel, entity, targetPos);
            ServerScheduler.scheduleForDuration(0, 10, delay, () -> {
                if (entity instanceof ServerPlayer player) {
                    serverLevel.sendParticles(player, ParticleTypes.END_ROD, true, targetPos.x, targetPos.y + 0.2, targetPos.z, 4, 0.1, 0.4, 0.1, 0.01);
                }
            }, null, serverLevel);
        } else {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.passive_calamity_attraction.approaching_calamity").withColor(0xFFc0f6fc));
        }
        ServerScheduler.scheduleDelayed(delay, () -> {
            spawnOwned(serverLevel, entity, targetPos, sequence, BeyonderData.isGriefingEnabled(entity));
        }, serverLevel);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!NPCAI.attack(entity, NPCAI.castRange(entity))) return -1;
        return npcPick(entity, 0, 1);
    }
}
