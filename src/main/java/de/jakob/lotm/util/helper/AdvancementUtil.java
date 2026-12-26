package de.jakob.lotm.util.helper;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.addons.rituals.RitualChecks;
import de.jakob.lotm.addons.rituals.RitualEffectHandlerEvent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.fool.marionettes.ControllingUtils;
import de.jakob.lotm.beyonders.abilities.hermit.high.IndoctrinationAbility;
import de.jakob.lotm.beyonders.corruption.CorruptionAdvancementPenalty;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.characteristic.PathwayConflicts;
import de.jakob.lotm.beyonders.corruption.characteristic.CorruptedCharacteristics;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.events.custom.StartAdvanceSequencePathwayEvent;
import de.jakob.lotm.gamerule.ModGameRules;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.AscensionVisualPacket;
import de.jakob.lotm.network.packets.toClient.ChangePlayerPerspectivePacket;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.beyonders.potions.PotionItemHandler;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static de.jakob.lotm.util.BeyonderData.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class AdvancementUtil {

    private static final HashMap<UUID, BeyonderPotion> activeAdvancements = new HashMap<>();
    private static final HashMap<UUID, ItemStack> drunkPotions = new HashMap<>();

    private static final Map<UUID, Long> environmentImmunity = new ConcurrentHashMap<>();
    private static final int IMMUNITY_GRACE_TICKS = 100;

    /** Está no meio de um avanço agora (bebeu a poção e a ascensão ainda não acabou) */
    public static boolean isAdvancing(UUID entity) {
        return activeAdvancements.containsKey(entity);
    }

    /** Os grupos de caminhos vizinhos (a Roda da Fortuna é um caminho solo) */
    private static final List<HashSet<String>> PATHWAY_DOMAINS = List.of(
            new HashSet<>(Set.of("fool", "error", "door")),
            new HashSet<>(Set.of("visionary", "sun", "tyrant", "white_tower", "hanged_man")),
            new HashSet<>(Set.of("darkness", "death", "twilight_giant")),
            new HashSet<>(Set.of("red_priest", "demoness")),
            new HashSet<>(Set.of("mother", "moon")),
            new HashSet<>(Set.of("abyss", "chained")),
            new HashSet<>(Set.of("black_emperor", "justiciar")),
            new HashSet<>(Set.of("hermit", "paragon"))
    );


    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        Long until = environmentImmunity.get(entity.getUUID());
        if (until == null) return;
        if (entity.level().getGameTime() > until) {
            environmentImmunity.remove(entity.getUUID());
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.FLY_INTO_WALL)) {
            event.setCanceled(true);
            if (source.is(DamageTypeTags.IS_FIRE)) entity.clearFire();
            if (source.is(DamageTypeTags.IS_DROWNING)) entity.setAirSupply(entity.getMaxAirSupply());
            if (source.is(DamageTypeTags.IS_FALL)) entity.resetFallDistance();
        }
    }

    private static void grantEnvironmentImmunity(LivingEntity entity, int duration) {
        environmentImmunity.put(entity.getUUID(), entity.level().getGameTime() + duration + IMMUNITY_GRACE_TICKS);
    }

    @SubscribeEvent
    public static void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!activeAdvancements.containsKey(player.getUUID())) return;

        BeyonderPotion potion = activeAdvancements.get(player.getUUID());
        sendAscension(player, potion.getPathway(), potion.getSequence(), 0, AscensionVisualPacket.CANCEL);
        ItemStack refund = takeDrunkPotion(player.getUUID(), potion);
        if (!player.getInventory().add(refund))
            player.drop(refund, false);
        activeAdvancements.remove(player.getUUID());

        int index = player.getInventory().findSlotMatchingItem(PotionItemHandler.EMPTY_BOTTLE.get().getDefaultInstance());
        if (index != -1) player.getInventory().removeItem(index, 1);
    }

    public static void advance(LivingEntity entity, String pathway, int sequence) {
        advance(entity, pathway, sequence, null);
    }

    public static void advance(LivingEntity entity, String pathway, int sequence, @Nullable ItemStack drunkStack) {
        if(playerMap == null) return;

        if (entity instanceof Player player && ControllingUtils.isControlling(player)) {
            entity.hurt(ModDamageTypes.source(entity.level(), ModDamageTypes.LOOSING_CONTROL), Float.MAX_VALUE);
            return;
        }

        if (entity instanceof Player player && player.isCreative()) {
            AdvancementUnlocks.Snapshot before = entity instanceof ServerPlayer sp ? AdvancementUnlocks.capture(sp) : null;
            setBeyonder(entity, pathway, sequence);
            if (before != null) AdvancementUnlocks.sendNew((ServerPlayer) entity, before);
            return;
        }

        // Checked before registering the advancement: a stale entry would hand the potion back on logout
        if (isWeakerPotionOfOwnPathway(entity, pathway, sequence)) return;

        // Corruption rules for potions, also before registering: a NON-adjacent potion never switches you, it is taken in
        // like a char of that Sequence (PathwayConflicts.onPotion). Digestion only affects the failure chance, as before.
        PathwayConflicts.Outcome potionOutcome = PathwayConflicts.Outcome.SAME_PATHWAY;

        if (entity instanceof ServerPlayer serverPlayer && isBeyonder(entity)) {
            potionOutcome = PathwayConflicts.onPotion(serverPlayer, pathway, sequence);
            if (potionOutcome == PathwayConflicts.Outcome.FATAL) return;
        }

        if (entity instanceof Player player) {
            activeAdvancements.put(player.getUUID(), PotionItemHandler.selectPotionOfPathwayAndSequence(null, pathway, sequence));
            // the stack actually drunk keeps its components (corruption stamp, story marker), which a default instance would lose
            if (drunkStack != null && !drunkStack.isEmpty()) drunkPotions.put(player.getUUID(), drunkStack.copyWithCount(1));
            else drunkPotions.remove(player.getUUID());
        }

        float sanity = entity.getData(ModAttachments.SANITY_COMPONENT).getSanity();

        if (!isBeyonder(entity)) {
            advanceFirstTime(entity, pathway, sequence, sanity);
            return;
        }

        String prevPathway = getPathway(entity);
        int prevSequence = getSequence(entity);

        if (!prevPathway.equals(pathway)) {
            advancePathwaySwitch(entity, pathway, sequence, prevPathway, prevSequence, potionOutcome);
            return;
        }

        float digestionProgress = entity instanceof Player p ? BeyonderData.getDigestionProgress(p) : 0f;
        int difference = Math.abs(prevSequence - sequence);
        double failureChance = difference >= 2? 1.0f : calculateFailureChance(difference, digestionProgress, sanity);
        if (BeyonderData.hasSwitchedPathway(entity)) failureChance = Math.min(1.0, failureChance + 0.1);
        if (failureChance < 1.0) {
            failureChance = Math.max(0.0, Math.min(1.0, failureChance + IndoctrinationAbility.advancementModifier(entity, pathway, sequence)));
        }

        if(prevSequence == sequence) {
            advanceSameSequence(entity, pathway, sequence, failureChance);
            return;
        }

        executeAdvancement(entity, pathway, sequence, failureChance, null);
    }

    /** The drunk potion stack of a running advancement, or a default instance when it is unknown. Removes the entry. */
    private static ItemStack takeDrunkPotion(UUID id, @Nullable BeyonderPotion potion) {
        ItemStack stack = drunkPotions.remove(id);
        if (stack != null) return stack;
        return potion == null ? ItemStack.EMPTY : potion.getDefaultInstance();
    }

    /** Takes in the corruption a brewed potion carries (stamped by BrewingCauldronBlockEntity) once the advancement succeeds. */
    private static void absorbPotionCorruption(LivingEntity entity, @Nullable BeyonderPotion potion) {
        ItemStack drunk = takeDrunkPotion(entity.getUUID(), potion);
        if (entity instanceof ServerPlayer serverPlayer && !drunk.isEmpty()) CorruptedCharacteristics.absorb(serverPlayer, drunk);
    }

    /** Corruption makes advancing harder: +5% failure per permanent tier level, added across all pathways. */
    private static double withCorruptionPenalty(LivingEntity entity, double failureChance) {
        if (failureChance >= 1.0) return failureChance;
        return Math.min(1.0, failureChance + CorruptionAdvancementPenalty.getTotalPenalty(entity));
    }

    /** Drinking such a potion does nothing (creative players can still use it to set their sequence directly) */
    public static boolean isWeakerPotionOfOwnPathway(LivingEntity entity, String pathway, int sequence) {
        if (entity instanceof Player player && player.isCreative()) return false;
        return isBeyonder(entity) && getPathway(entity).equals(pathway) && getSequence(entity) < sequence;
    }

    private static void advanceFirstTime(LivingEntity entity, String pathway, int sequence, float sanity) {
        double failureChance = calculateFailureChanceForFirstTime(sequence, sanity);
        executeAdvancement(entity, pathway, sequence, failureChance, null);
    }

    /**
     * A potion of another pathway that got past passesCorruptionRules, so it is of an ADJACENT pathway (or an NPC's potion).
     * One Sequence up from Sequence 5 or lower it switches you with no failure chance, and it may be repeated (Fool, Error, Door,
     * Fool ...): the old one-switch limit is gone, as your journey rules need several switches. Anything else is a failed switch.
     */
    private static void advancePathwaySwitch(
            LivingEntity entity,
            String pathway,
            int sequence,
            String prevPathway,
            int prevSequence,
            PathwayConflicts.Outcome potionOutcome
    ) {
        boolean nonAdjacentPotion =
                potionOutcome == PathwayConflicts.Outcome.FIRST_NON_ADJACENT
                        || potionOutcome == PathwayConflicts.Outcome.MORE_NON_ADJACENT;

        boolean secondNonAdjacent =
                potionOutcome == PathwayConflicts.Outcome.MORE_NON_ADJACENT;

        // troca de caminho: só para um vizinho, do 5 para o 4, do 4 para o 3 ou do 3 para o 2,
        // e no máximo duas vezes, com uma Sequência de intervalo (5→4 e depois 3→2)
        boolean adjacentSwitch = prevSequence >= 3 && prevSequence <= 5
                && sequence == prevSequence - 1
                && (PathwayConflicts.adjacent(prevPathway, pathway)
                || sameDomain(prevPathway, pathway))
                && canSwitchAgain(entity, prevSequence);

        double failureChance;

        if (nonAdjacentPotion) {
            // First non-adjacent potion at Seq 2 or above:
            // use the normal advancement failure calculation.
            //
            // Second non-adjacent potion or below Seq 2:
            // guaranteed failure.
            if (secondNonAdjacent || prevSequence > 2) {
                failureChance = 1.0;
            } else {
                float digestion = entity instanceof Player p
                        ? BeyonderData.getDigestionProgress(p) : 0f;

                float sanity = entity.getData(
                        ModAttachments.SANITY_COMPONENT
                ).getSanity();

                failureChance = calculateFailureChance(
                        Math.abs(prevSequence - sequence),
                        digestion,
                        sanity
                );
            }
        } else {
            failureChance = adjacentSwitch ? 0.0 : 1.0;
        }
        // uma troca proibida a Cogitação não salva
        if (failureChance >= 1.0) NO_RESCUE.add(entity.getUUID());

        Runnable onSuccess = adjacentSwitch
                ? () -> playerMap.recordPathwaySwitch(entity, prevSequence, prevPathway)
                : null;

        Runnable postSet = nonAdjacentPotion && entity instanceof ServerPlayer sp
                ? () -> {
            PathwayConflicts.applyOutcome(sp, potionOutcome, pathway, sequence);
            AbilityUtil.sendActionBar(sp, (potionOutcome == PathwayConflicts.Outcome.FIRST_NON_ADJACENT ? Component.translatableWithFallback("lotmcraft.msg.advancement_util.a_foreign_pathway_takes_root_in", "A foreign pathway takes root in you.") : Component.translatableWithFallback("lotmcraft.msg.advancement_util.the_foreign_pathway_deepens", "The foreign pathway deepens."))
                    .withColor(0xa3a3ff));
        }
                : null;

        executeAdvancement(entity, pathway, sequence, failureChance, onSuccess, postSet);
    }

    private static void advanceSameSequence(LivingEntity entity, String pathway, int sequence, double failureChance) {
        failureChance = withCorruptionPenalty(entity, failureChance);
        int duration = calculateAdvancementDuration(sequence);
        StartAdvanceSequencePathwayEvent event = postAdvancementEvent(entity, sequence, pathway, failureChance, duration);

        String finalPathway = event.getPathway();
        int finalSequence = event.getSequence();
        double finalFailureChance = event.getFailureChance();
        int finalDuration = event.getDuration();

        scheduleAdvancementEffects(entity, finalPathway, finalDuration, finalSequence);
        startCogitationCount(entity);

        Runnable success = () -> {
            COGITATION.remove(entity.getUUID());
            if (!activeAdvancements.containsKey(entity.getUUID())) return;
            BeyonderPotion potion = activeAdvancements.remove(entity.getUUID());
            if (entity.isDeadOrDying()) {
                drunkPotions.remove(entity.getUUID());
                return;
            }
            BeyonderData.addCharStack(entity, sequence);
            absorbPotionCorruption(entity, potion);
            sendAscension(entity, finalPathway, finalSequence, finalDuration, AscensionVisualPacket.SUCCESS);
            sendThirdPersonPacket(entity);
        };

        if (finalFailureChance >= 1.0 || Math.random() < finalFailureChance) {
            // uma falha certa (ritual que faltou, por exemplo) a Cogitação não salva
            scheduleFailure(entity, finalDuration, finalPathway, finalSequence, finalFailureChance >= 1.0 ? null : success);
            return;
        }

        ServerScheduler.scheduleDelayed(finalDuration, success);
    }

    // Fires the event, schedules effects, then schedules failure-death or success-setBeyonder.
    // onSuccessPreSet runs before setBeyonder if non-null.
    private static void executeAdvancement(LivingEntity entity, String pathway, int sequence,
                                           double failureChance, Runnable onSuccessPreSet, Runnable onSuccessPostSet) {
        if(entity instanceof ServerPlayer player) {
            if (hasRitual(pathway, sequence)) {
                var component = player.getData(ModAttachments.RITUALS.get());

                // sem o pergaminho do ritual ou a Carta da Blasfêmia na Sequência certa, o ritual não vale
                if (!RitualChecks.knowsRitual(player, pathway, sequence)) {
                    component.setCompleted(false);
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("lotmcraft.ritual.unknown").withColor(0xFF7A7A), false);
                }
                // rituais feitos na hora de beber a poção são conferidos agora
                else if (RitualChecks.completedWhileDrinking(player, pathway, sequence)) component.setCompleted(true);

                if(entity.level() instanceof ServerLevel level) {
                    if(level.getGameRules().getBoolean(ModGameRules.APPLY_RITUALS)) {
                        if (!component.isCompleted())
                            failureChance = 100.0;
                    }
                }

                RitualEffectHandlerEvent.removeRitual(player);
            }
        }

        failureChance = withCorruptionPenalty(entity, failureChance);

        int duration = calculateAdvancementDuration(sequence);
        StartAdvanceSequencePathwayEvent event = postAdvancementEvent(entity, sequence, pathway, failureChance, duration);

        String finalPathway = event.getPathway();
        int finalSequence = event.getSequence();
        double finalFailureChance = event.getFailureChance();
        int finalDuration = event.getDuration();

        scheduleAdvancementEffects(entity, finalPathway, finalDuration, finalSequence);
        startCogitationCount(entity);

        Runnable success = () -> {
            COGITATION.remove(entity.getUUID());
            if (!activeAdvancements.containsKey(entity.getUUID())) return;
            BeyonderPotion potion = activeAdvancements.remove(entity.getUUID());
            if (entity.isDeadOrDying()) { // died mid-advancement; don't apply the sequence-up
                drunkPotions.remove(entity.getUUID());
                return;
            }
            AdvancementUnlocks.Snapshot unlocksBefore = entity instanceof ServerPlayer sp ? AdvancementUnlocks.capture(sp) : null;
            if (onSuccessPreSet != null) onSuccessPreSet.run();

            setBeyonder(entity, finalPathway, finalSequence);

            if (entity instanceof ServerPlayer serverPlayer) {
                if (onSuccessPostSet != null) onSuccessPostSet.run();
                PathwayConflicts.updateNonAdjacentOrigin(serverPlayer);
            }
            absorbPotionCorruption(entity, potion);
            sendAscension(entity, finalPathway, finalSequence, finalDuration, AscensionVisualPacket.SUCCESS);
            sendThirdPersonPacket(entity);
            if (unlocksBefore != null) AdvancementUnlocks.sendNew((ServerPlayer) entity, unlocksBefore);

            entity.resetFallDistance();
            entity.fallDistance = 0;
        };

        if (finalFailureChance >= 1.0 || Math.random() < finalFailureChance) {
            // uma falha certa (ritual que faltou, por exemplo) a Cogitação não salva
            scheduleFailure(entity, finalDuration, finalPathway, finalSequence, finalFailureChance >= 1.0 ? null : success);
            return;
        }

        ServerScheduler.scheduleDelayed(finalDuration, success);
    }
    private static void executeAdvancement(LivingEntity entity, String pathway, int sequence,
                                           double failureChance, Runnable onSuccessPreSet) {
        executeAdvancement(entity, pathway, sequence, failureChance, onSuccessPreSet, null);
    }

    private static StartAdvanceSequencePathwayEvent postAdvancementEvent(LivingEntity entity, int sequence,
                                                                         String pathway, double failureChance, int duration) {
        StartAdvanceSequencePathwayEvent event = new StartAdvanceSequencePathwayEvent(entity, sequence, pathway, failureChance, duration);
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    private static void scheduleAdvancementEffects(LivingEntity entity, String pathway, int duration, int sequence) {
        sendAscension(entity, pathway, sequence, duration, AscensionVisualPacket.START);
        grantEnvironmentImmunity(entity, duration);
        // o jogador só levita na apoteose (avanço para a Sequência 0)
        if (sequence == 0 && getSequence(entity) > 0) scheduleFloating(entity, duration);
        scheduleThirdPerson(entity, duration);
        scheduleRandomDamage(entity, duration, sequence);
    }

    public static void sendAscension(LivingEntity entity, String pathway, int sequence, int duration, int phase) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        double radius = sequence >= 8 ? 64 : sequence >= 5 ? 128 : sequence >= 3 ? 256 : 512;
        PacketHandler.sendToNearbyPlayers(new AscensionVisualPacket(entity.getId(), pathway, sequence, duration, phase), level, entity.position(), radius);
    }

    /** Quantos ticks o Beyonder passou em Cogitação desde que a ascensão começou: [tick do começo, ticks cogitando] */
    private static final Map<UUID, int[]> COGITATION = new java.util.concurrent.ConcurrentHashMap<>();

    private static void startCogitationCount(LivingEntity entity) {
        if (entity.getServer() != null) COGITATION.put(entity.getUUID(), new int[]{entity.getServer().getTickCount(), 0});
    }

    /** Chamado pela Cogitação a cada tick dela; só conta durante uma ascensão */
    public static void noteCogitation(LivingEntity entity, int ticks) {
        int[] c = COGITATION.get(entity.getUUID());
        if (c != null) c[1] += ticks;
    }

    /**
     * Quem cogita durante a ascensão pode escapar de uma falha: cogitando ao menos 40% do tempo até ali, a chance de se
     * salvar é de 50%, subindo até 90% para quem cogitou o tempo todo.
     */
    private static boolean savedByCogitation(LivingEntity entity) {
        if (NO_RESCUE.remove(entity.getUUID())) return false;
        int[] c = COGITATION.get(entity.getUUID());
        if (c == null || entity.getServer() == null) return false;
        int elapsed = Math.max(1, entity.getServer().getTickCount() - c[0]);
        double fraction = Math.min(1.0, c[1] / (double) elapsed);
        if (fraction < 0.4) return false;
        double chance = Math.min(0.9, 0.5 + (fraction - 0.4) * (0.4 / 0.6));
        return Math.random() < chance;
    }

    private static void scheduleFailure(LivingEntity entity, int duration, String pathway, int sequence, Runnable success) {
        // the visuals shatter only once the channel is underway, so there is something to break
        int deathTime = (int) (duration * 0.25 + Math.random() * duration * 0.75);
        ServerScheduler.scheduleDelayed(deathTime, () -> {
            if (!activeAdvancements.containsKey(entity.getUUID())) return;
            if (success != null && !entity.isDeadOrDying() && savedByCogitation(entity)) {
                // a mente se manteve firme: a ascensão segue até o fim (no chat, porque a Cogitação ocupa a barra de ação)
                if (entity instanceof ServerPlayer player)
                    player.displayClientMessage(Component.translatable("lotm.advancement.saved_by_cogitation").withColor(0xB9E3FF), false);
                ServerScheduler.scheduleDelayed(Math.max(1, duration - deathTime), success);
                return;
            }
            COGITATION.remove(entity.getUUID());
            activeAdvancements.remove(entity.getUUID());
            drunkPotions.remove(entity.getUUID());
            sendAscension(entity, pathway, sequence, duration, AscensionVisualPacket.FAILURE);
            // o jogador perde o controle e vira a criatura mítica do Caminho até alguém o matar
            // (quem ainda não era Beyonder não tem Caminho, então morre como antes)
            if (entity instanceof ServerPlayer player && isBeyonder(player)) de.jakob.lotm.addons.corruption.LostToCorruption.lose(player, "lotmcraft.advancement.lost");
            else if (!entity.isDeadOrDying())
                entity.hurt(ModDamageTypes.source(entity.level(), ModDamageTypes.LOOSING_CONTROL), Float.MAX_VALUE);
        });
    }

    private static void sendThirdPersonPacket(LivingEntity entity) {
        if (entity instanceof ServerPlayer serverPlayer) {
            PacketHandler.sendToPlayer(serverPlayer, new ChangePlayerPerspectivePacket(
                    entity.getId(), ChangePlayerPerspectivePacket.PERSPECTIVE.THIRD.getValue()));
        }
    }

    /** Os caminhos vizinhos (do mesmo grupo), sem o próprio */
    public static Set<String> neighbors(String pathway) {
        for (HashSet<String> domain : PATHWAY_DOMAINS) {
            if (domain.contains(pathway)) {
                Set<String> out = new HashSet<>(domain);
                out.remove(pathway);
                return out;
            }
        }
        return Set.of();
    }

    /**
     * Até duas trocas de caminho, com uma Sequência de intervalo entre elas: quem trocou do 5 para o 4
     * só pode trocar de novo do 3 para o 2 (ex.: Caçador 5 → Demônia 4 … Demônia 3 → Caçador 2).
     */
    private static boolean canSwitchAgain(LivingEntity entity, int fromSequence) {
        String[] history = BeyonderData.getPathwayHistory(entity);
        String current = getPathway(entity);
        int switches = 0, lastFrom = Integer.MAX_VALUE;
        String below = current;                     // o caminho na Sequência logo abaixo da que está sendo olhada
        for (int i = Math.min(fromSequence, 9); i <= 9; i++) {
            String at = history != null && i < history.length && history[i] != null && !history[i].isEmpty() ? history[i] : (i == fromSequence ? current : null);
            if (at == null) continue;
            if (i > fromSequence && below != null && !at.equals(below)) {
                switches++;
                lastFrom = Math.min(lastFrom, i);   // trocou ao sair da Sequência i
            }
            below = at;
        }
        if (switches == 0) return true;
        return switches == 1 && fromSequence <= lastFrom - 2;
    }

    /** Ascensões que não podem dar certo: a Cogitação não salva */
    private static final Set<UUID> NO_RESCUE = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static boolean sameDomain(String pathway1, String pathway2) {
        for (HashSet<String> domain : PATHWAY_DOMAINS) {
            if (domain.contains(pathway1) && domain.contains(pathway2)) return true;
        }
        return false;
    }


    private static void scheduleRandomDamage(LivingEntity entity, int duration, int sequence) {
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;

        int baseDamageInterval = 15;
        int damageEventCount = duration / baseDamageInterval;

        for (int i = 0; i < damageEventCount; i++) {
            int randomOffset = (int) (Math.random() * (baseDamageInterval / 2));
            int damageTime = (i * baseDamageInterval) + randomOffset;

            ServerScheduler.scheduleDelayed(damageTime, () -> {
                if (entity.isDeadOrDying()) return;
                if (entity.getHealth() < 3) return;

                float baseDamage = 2.0f + (9 - sequence) * 0.5f;
                float damage = baseDamage + (float) (Math.random() * 2.0f);
                float safeMaxDamage = entity.getHealth() - 4.0f;

                if (safeMaxDamage > 0) {
                    DamageSource damageSource = new DamageSource(
                            entity.level().registryAccess()
                                    .registryOrThrow(Registries.DAMAGE_TYPE)
                                    .getHolderOrThrow(ModDamageTypes.LOOSING_CONTROL)
                    );
                    entity.hurt(damageSource, Math.min(damage, safeMaxDamage));
                }
            }, serverLevel);
        }
    }

    private static void scheduleThirdPerson(LivingEntity entity, int duration) {
        if (!(entity instanceof ServerPlayer serverPlayer)) return;

        ServerScheduler.scheduleForDuration(0, 2, duration, () -> {
            if (entity.isDeadOrDying()) return;
            PacketHandler.sendToPlayer(serverPlayer, new ChangePlayerPerspectivePacket(
                    entity.getId(), ChangePlayerPerspectivePacket.PERSPECTIVE.THIRD.getValue()));
        }, () -> {
            PacketHandler.sendToPlayer(serverPlayer, new ChangePlayerPerspectivePacket(
                    entity.getId(), ChangePlayerPerspectivePacket.PERSPECTIVE.FIRST.getValue()));
        }, serverPlayer.serverLevel());
    }

    private static void scheduleFloating(LivingEntity entity, int duration) {
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;

        Vec3 position = entity.position().add(0, 1.5, 0);
        ServerScheduler.scheduleForDuration(0, 1, duration, () -> {
            if (entity.isDeadOrDying()) return;
            entity.teleportTo(position.x, position.y, position.z);
            entity.resetFallDistance();
        }, serverLevel);
    }

    public static int calculateAdvancementDuration(int sequence) {
        int baseSeconds = 5 + (9 - sequence) * 3;
        return 20 * baseSeconds;
    }

    private static double calculateFailureChanceForFirstTime(int sequence, float sanity) {
        if (sanity < 0.2f) return 1.0;

        double baseChance = sequence >= 9 ? 0.0 : sequence >= 7 ? 0.85 : 1.0;
        double sanityPenalty = sanity < 0.8f ? (0.8f - sanity) * 0.4 : 0;

        return Math.min(1.0, Math.max(0.0, baseChance + sanityPenalty));
    }

    private static double calculateFailureChance(int sequenceDifference, float digestion, float sanity) {
        if (sanity < 0.2f || sequenceDifference > 2) return 1.0;

        double baseChance;
        if (sequenceDifference <= 1) {
            boolean goodDigestion = digestion >= 0.95f;
            boolean goodSanity    = sanity    >= 0.8f;
            if      (goodDigestion && goodSanity) baseChance = 0.0;
            else if (goodDigestion)               baseChance = 0.65;
            else if (goodSanity)                  baseChance = 0.6;
            else                                  baseChance = 0.3;
        } else {
            baseChance = 0.9;
        }

        double digestionPenalty = digestion < 0.95f ? Math.min(0.5, (0.95f - digestion) * 0.4) : 0;
        double sanityPenalty    = sanity    < 0.8f  ? (0.8f - sanity) * 0.5               : 0;

        return Math.min(1.0, Math.max(0.0, baseChance + digestionPenalty + sanityPenalty));
    }
}