package de.jakob.lotm.beyonders.abilities.hermit;

import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.custom.ability_entities.hermit_pathway.SpiritBarrierEntity;
import de.jakob.lotm.item.custom.hermit.PortraitItem;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitSightPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MysticRitesAbility extends SelectableAbility {

    public static final List<String[]> CONTRACTS = List.of(
            new String[]{"lotmcraft:spirit_bubbles", "9"},
            new String[]{"lotmcraft:rabbit_of_knowledge", "8"},
            new String[]{"lotmcraft:spirit_translucent_wizard", "6"},
            new String[]{"lotmcraft:spirit_blue_wizard", "5"});

    private static final int SUMMON_TICKS = 20 * 120;

    private final Map<UUID, Long> barrierReady = new HashMap<>();
    private final Map<UUID, Long> summonReady = new HashMap<>();
    private final Map<UUID, UUID> summoned = new HashMap<>();

    public MysticRitesAbility(String id) {
        super(id, 1f);
        canBeCopied = false;
        canBeReplicated = false;
        canBeUsedInCharm = false;
        canBeUsedInArtifact = false;
        doesNotIncreaseDigestion = true;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 9));
    }

    @Override
    protected float getSpiritualityCost() {
        return 10;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.mystic_rites.barrier",
                "ability.lotmcraft.mystic_rites.portrait",
                "ability.lotmcraft.mystic_rites.summoning",
                "ability.lotmcraft.mystic_rites.scrying"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        String[] all = getAllAbilityNames();
        return sequence <= 5 ? all : java.util.Arrays.copyOf(all, 3);
    }

    @Override
    public int getNPCSelectedAbility(LivingEntity entity, Level level) {
        if (!de.jakob.lotm.entity.goals.NPCAI.hasTarget(entity)) return -1;
        return 0;
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int index) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        switch (index) {
            case 0 -> barrier(serverLevel, entity);
            case 1 -> portrait(serverLevel, entity);
            case 2 -> summon(serverLevel, entity);
            case 3 -> scrying(serverLevel, entity);
        }
    }

    private boolean ready(Map<UUID, Long> map, LivingEntity entity) {
        long left = map.getOrDefault(entity.getUUID(), 0L) - entity.level().getGameTime();
        if (left <= 0) return true;
        HermitUtil.warn(entity, "lotm.hermit.recovering", (left + 19) / 20);
        return false;
    }

    private void refund(LivingEntity entity) {
        if (entity instanceof Player player) AbilityUtil.refund(player, this);
    }

    // ---- Spirit Barrier --------------------------------------------------------------------------------------------

    private void barrier(ServerLevel level, LivingEntity entity) {
        if (!ready(barrierReady, entity) || !HermitUtil.spend(entity, 40)) {
            refund(entity);
            return;
        }
        int seq = BeyonderData.getSequence(entity);
        float radius = seq <= 5 ? 5.5f : seq <= 7 ? 4.5f : 4f;
        int life = 20 * (seq <= 5 ? 30 : 20);
        barrierReady.put(entity.getUUID(), level.getGameTime() + 20 * 30);
        level.addFreshEntity(new SpiritBarrierEntity(level, entity, entity.position(), radius, life));
        FxHandler.play(level, "hermit_barrier_raise", entity.position(), radius / 4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1f, 1.4f);
        level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 0.7f);
    }

    // ---- Portrait ---------------------------------------------------------------------------------------------------

    private void portrait(ServerLevel level, LivingEntity entity) {
        if (!(entity instanceof Player player)) return;
        LivingEntity subject = AbilityUtil.getTargetEntity(entity, 24, 1.6f, false, true);
        if (subject == null) {
            HermitUtil.warn(entity, "lotm.hermit.no_target");
            refund(entity);
            return;
        }
        int paper = WarlockSpellsAbility.findMaterial(player, Items.PAPER);
        if (!player.hasInfiniteMaterials() && paper < 0) {
            HermitUtil.warn(entity, "lotm.hermit.missing_material", Items.PAPER.getDescription());
            refund(entity);
            return;
        }
        if (!player.hasInfiniteMaterials()) player.getInventory().getItem(paper).shrink(1);
        var stack = PortraitItem.of(subject);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        FxHandler.playOnEntity(level, "hermit_portrait", entity, -0.4, 1);
        level.playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1f, 1f);
        HermitUtil.message(entity, "lotm.hermit.portrait_drawn", subject.getDisplayName());
    }

    // ---- Spirit World contracts -------------------------------------------------------------------------------------

    public static String bindNextContract(ServerPlayer player) {
        HermitComponent data = HermitUtil.data(player);
        int seq = BeyonderData.getSequence(player);
        String next = null;
        for (String[] entry : CONTRACTS) {
            if (seq <= Integer.parseInt(entry[1]) && !data.contracts().contains(entry[0])) next = entry[0];
        }
        if (next == null) return null;
        data.contracts().add(next);
        HermitUtil.sync(player);
        return next;
    }

    private void summon(ServerLevel level, LivingEntity entity) {
        HermitComponent data = HermitUtil.data(entity);
        List<String> usable = new ArrayList<>();
        int seq = BeyonderData.getSequence(entity);
        for (String[] entry : CONTRACTS) {
            boolean mentor = HermitUtil.atLeast(entity, 0);
            if ((mentor || data.contracts().contains(entry[0])) && seq <= Integer.parseInt(entry[1])) usable.add(entry[0]);
        }

        if (usable.isEmpty()) {
            HermitUtil.warn(entity, "lotm.hermit.contract.missing");
            refund(entity);
            return;
        }
        if (!ready(summonReady, entity) || !HermitUtil.spend(entity, 30)) {
            refund(entity);
            return;
        }
        String id = entity.isShiftKeyDown() ? usable.get(0) : usable.get(usable.size() - 1);
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).orElse(null);
        if (type == null) {
            refund(entity);
            return;
        }
        UUID previous = summoned.remove(entity.getUUID());
        if (previous != null && level.getEntity(previous) instanceof Entity old) old.discard();

        Entity spirit = type.create(level);
        if (!(spirit instanceof LivingEntity living)) {
            refund(entity);
            return;
        }
        Vec3 look = entity.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 at = entity.position().add(look.scale(2.5)).add(0, 0.2, 0);
        spirit.moveTo(at.x, at.y, at.z, entity.getYRot() + 180, 0);
        level.addFreshEntity(spirit);
        SubordinateUtils.turnEntityIntoSubordinate(living, entity);
        if (living instanceof Mob mob) mob.setPersistenceRequired();
        summoned.put(entity.getUUID(), spirit.getUUID());
        summonReady.put(entity.getUUID(), level.getGameTime() + 20 * 45);
        FxHandler.play(level, "hermit_summon", at, 1);
        level.playSound(null, entity.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 1f, 1.3f);
        UUID spiritId = spirit.getUUID();
        ServerScheduler.scheduleDelayed(SUMMON_TICKS, () -> {
            if (level.getEntity(spiritId) instanceof Entity e && e.isAlive()) {
                FxHandler.play(level, "hermit_summon", e.position(), 0.7);
                e.discard();
            }
            summoned.remove(entity.getUUID(), spiritId);
        }, level);
    }

    // ---- Scrying (Constellations Master) ----------------------------------------------------------------------------

    private void scrying(ServerLevel level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !HermitUtil.spend(entity, 80)) {
            refund(entity);
            return;
        }
        Vec3 at = AbilityUtil.getTargetLocation(entity, 64, 1.5f);
        FxHandler.play(level, "hermit_scrying", at, 1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, 0.8f, 0.6f);
        PacketHandler.sendToPlayer(player, HermitSightPacket.at(HermitSightPacket.SCRYING, at, 18, 20 * 12));
        HermitUtil.message(entity, "lotm.hermit.scrying");
    }
}
