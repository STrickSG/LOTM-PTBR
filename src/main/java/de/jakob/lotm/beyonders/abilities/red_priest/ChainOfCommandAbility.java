package de.jakob.lotm.beyonders.abilities.red_priest;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.TeamComponent;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.gui.custom.command.CommandMenuData;
import de.jakob.lotm.gui.custom.command.CommandMenuService;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.CohortUtil;
import de.jakob.lotm.util.helper.ParticleUtil;
import de.jakob.lotm.util.helper.TeamUtils;
import de.jakob.lotm.util.helper.subordinates.SubordinateUtils;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ChainOfCommandAbility extends SelectableAbility {

    public static ChainOfCommandAbility instance;

    private static final int FOCUS_COST = 20;
    private static final int ALLEVIATION_COST = 20;
    private static final int UPKEEP_INTERVAL = 5;

    private static final Map<UUID, AtomicBoolean> FOCUS_LOOPS = new ConcurrentHashMap<>();
    private static final Map<UUID, AtomicBoolean> ALLEVIATION_LOOPS = new ConcurrentHashMap<>();
    // Stops shared damage from triggering another round of sharing
    private static boolean sharingDamage = false;

    private final DustParticleOptions dust = new DustParticleOptions(new Vector3f(.55f, .08f, .06f), 1.6f);
    private final DustParticleOptions gold = new DustParticleOptions(new Vector3f(.95f, .72f, .3f), 1.1f);

    public ChainOfCommandAbility(String id) {
        super(id, 1);

        instance = this;

        canBeUsedByNPC = false;
        canBeUsedInCharm = false;
        hasDynamicCooldown = true;
        dynamicCooldown = new LinkedList<>(List.of(3, 4, 4, 5, 5));

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(4000f, 1600f, 890f, 570f, 624f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("red_priest", 4));
    }

    @Override
    protected float getSpiritualityCost() {
        return 0;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.chain_of_command.invite_soldier",
                "ability.lotmcraft.chain_of_command.damage_focus",
                "ability.lotmcraft.chain_of_command.damage_alleviation",
                "ability.lotmcraft.chain_of_command.manage",
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        switch (selectedAbility) {
            case 0 -> invite(serverLevel, player);
            case 1 -> toggleFocus(serverLevel, player);
            case 2 -> toggleAlleviation(serverLevel, player);
            case 3 -> manage(player);
            default -> {
            }
        }
    }

    private void invite(ServerLevel level, ServerPlayer player) {
        LivingEntity target = AbilityUtil.getTargetEntity(player, 3, 1.5f);
        if (target == null) {
            fail(player, Component.translatable("ability.lotmcraft.chain_of_command.no_entity_found"));
            return;
        }

        if (target instanceof ServerPlayer targetPlayer) {
            if (CohortUtil.addMember(player, targetPlayer) == 0) AbilityUtil.refund(player, this);
            return;
        }

        if (SubordinateUtils.isSubordinateOf(target, player.getUUID())) {
            fail(player, Component.translatable("ability.lotmcraft.chain_of_command.already_yours", target.getDisplayName()));
            return;
        }

        int casterSeq = AbilityUtil.getSeqWithArt(player, this);
        boolean weakEnough = !BeyonderData.isBeyonder(target) || BeyonderData.getSequence(target) > casterSeq;
        ParticleUtil.spawnParticles(level, dust, target.position().add(0, target.getBbHeight() / 2, 0), 70, .45, target.getBbHeight() / 2, .45, 0);

        if (!weakEnough || SubordinateUtils.isSubordinate(target) || !SubordinateUtils.turnEntityIntoSubordinate(target, player)) {
            fail(player, Component.translatable("ability.lotmcraft.chain_of_command.no_consent"));
            return;
        }

        ParticleUtil.spawnParticles(level, gold, target.position().add(0, target.getBbHeight() + 0.2, 0), 25, .3, .1, .3, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1f, 0.8f);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.chain_of_command.enlisted", target.getDisplayName())
                .withColor(0xD9AE5B));
    }

    private void toggleFocus(ServerLevel level, ServerPlayer player) {
        TeamComponent team = TeamUtils.get(player);
        if (CohortUtil.isFocus(player)) {
            stopLoop(FOCUS_LOOPS, player.getUUID());
            CohortUtil.setFocus(player, false);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.chain_of_command.focus_off").withStyle(ChatFormatting.RED));
            return;
        }
        if (team.isInTeam()) {
            refundWith(player, Component.translatable("ability.lotmcraft.chain_of_command.not_leader"));
            return;
        }
        if (!team.hasMembers()) {
            refundWith(player, Component.translatable("ability.lotmcraft.chain_of_command.no_cohort"));
            return;
        }

        CohortUtil.setFocus(player, true);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.chain_of_command.focus_on").withStyle(ChatFormatting.GREEN));
        startUpkeep(level, player.getUUID(), FOCUS_LOOPS, FOCUS_COST, CohortUtil::isFocus, p -> CohortUtil.setFocus(p, false));
    }

    private void toggleAlleviation(ServerLevel level, ServerPlayer player) {
        TeamComponent team = TeamUtils.get(player);
        if (CohortUtil.isAlleviation(player)) {
            stopLoop(ALLEVIATION_LOOPS, player.getUUID());
            CohortUtil.setAlleviation(player, false);
            AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.chain_of_command.alleviation_off").withStyle(ChatFormatting.RED));
            return;
        }
        if (team.isInTeam()) {
            refundWith(player, Component.translatable("ability.lotmcraft.chain_of_command.not_leader"));
            return;
        }
        if (!team.hasMembers() && SubordinateUtils.getLoadedSubordinates(player).isEmpty()) {
            refundWith(player, Component.translatable("ability.lotmcraft.chain_of_command.no_followers"));
            return;
        }

        CohortUtil.setAlleviation(player, true);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.chain_of_command.alleviation_on").withStyle(ChatFormatting.GREEN));
        startUpkeep(level, player.getUUID(), ALLEVIATION_LOOPS, ALLEVIATION_COST, CohortUtil::isAlleviation, p -> CohortUtil.setAlleviation(p, false));
    }

    private interface PlayerCheck { boolean test(ServerPlayer player); }
    private interface PlayerAction { void run(ServerPlayer player); }

    // Looked up by UUID each run so the loop survives respawns and ends on logout
    private static void startUpkeep(ServerLevel level, UUID playerId, Map<UUID, AtomicBoolean> loops, int cost,
                                    PlayerCheck active, PlayerAction deactivate) {
        stopLoop(loops, playerId);
        AtomicBoolean done = new AtomicBoolean(false);
        loops.put(playerId, done);
        MinecraftServer server = level.getServer();
        ServerScheduler.scheduleUntil(level, () -> {
            ServerPlayer current = server.getPlayerList().getPlayer(playerId);
            if (current == null || !active.test(current)) {
                done.set(true);
                return;
            }
            if (!current.isAlive()) return;
            if (BeyonderData.getSpirituality(current) < cost) {
                deactivate.run(current);
                AbilityUtil.sendActionBar(current, Component.translatable("ability.lotmcraft.chain_of_command.exhausted").withStyle(ChatFormatting.RED));
                done.set(true);
                return;
            }
            BeyonderData.reduceSpirituality(current, cost);
        }, UPKEEP_INTERVAL, () -> loops.remove(playerId, done), done);
    }

    private static void stopLoop(Map<UUID, AtomicBoolean> loops, UUID playerId) {
        AtomicBoolean old = loops.remove(playerId);
        if (old != null) old.set(true);
    }

    private void manage(ServerPlayer player) {
        AbilityUtil.refund(player, this);
        CommandMenuService.open(player, CommandMenuData.TAB_COHORT);
    }

    private void fail(ServerPlayer player, Component message) {
        AbilityUtil.sendActionBar(player, message.copy().withColor(0xFFFF124D));
        AbilityUtil.refund(player, this);
    }

    private void refundWith(ServerPlayer player, Component message) {
        AbilityUtil.sendActionBar(player, message.copy().withStyle(ChatFormatting.RED));
        AbilityUtil.refund(player, this);
    }

    private static double alleviationRange(int seq) {
        return switch (seq) {
            case 0 -> 128.0;
            case 1 -> 96.0;
            case 2 -> 80.0;
            case 3 -> 64.0;
            default -> 48.0;
        };
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (sharingDamage || instance == null) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!CohortUtil.isAlleviation(player) || !instance.canUse(player)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (event.getAmount() <= 0) return;

        double range = alleviationRange(BeyonderData.getSequence(player));
        List<LivingEntity> sharers = new ArrayList<>();
        for (ServerPlayer member : CohortUtil.getOnlineMembers(player)) {
            if (member.level() == player.level() && member.isAlive() && !member.isCreative() && !member.isSpectator()
                    && member.distanceTo(player) <= range) {
                sharers.add(member);
            }
        }
        for (LivingEntity sub : SubordinateUtils.getLoadedSubordinates(player)) {
            if (sub.level() == player.level() && sub.isAlive() && sub.distanceTo(player) <= range) {
                sharers.add(sub);
            }
        }
        if (sharers.isEmpty()) return;

        float share = event.getAmount() / (sharers.size() + 1);
        event.setAmount(share);
        sharingDamage = true;
        try {
            for (LivingEntity sharer : sharers) {
                sharer.hurt(event.getSource(), share);
            }
        } finally {
            sharingDamage = false;
        }
    }

    @SubscribeEvent
    public static void onAttacking(LivingIncomingDamageEvent event) {
        if (sharingDamage || instance == null) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        TeamComponent team = TeamUtils.get(attacker);

        if (!team.isInTeam()) {
            if (team.isDamageFocus() && team.hasMembers() && instance.canUse(attacker)) {
                event.setAmount(event.getAmount() * 2.0f);
            }
            return;
        }

        ServerPlayer leader = TeamUtils.getOnlineLeader(attacker);
        if (leader == null || leader == attacker || !CohortUtil.isFocus(leader)) return;
        int count = Math.max(1, TeamUtils.get(leader).memberCount());
        event.setAmount(event.getAmount() * (1.0f - 0.5f / count));
    }

    public static void onLogin(ServerPlayer player) {
        stopLoop(FOCUS_LOOPS, player.getUUID());
        stopLoop(ALLEVIATION_LOOPS, player.getUUID());
        CohortUtil.resetToggles(player);
    }
}
