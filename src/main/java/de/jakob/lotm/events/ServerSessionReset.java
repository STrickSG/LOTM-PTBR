package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.*;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.ChaosHuntingAbility;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Static ability state outlives a singleplayer world: the integrated server shuts down but the JVM keeps
 * running, and the player's UUID is the same in every world. Without this, an Exile of Balance, an active
 * toggle or a Justiciar zone from one world kept applying after opening another.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class ServerSessionReset {

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ToggleAbility.clearServerState();
        de.jakob.lotm.beyonders.abilities.visionary.MindWorldAuthorityEnvisioningAbility.active.clear();

        ExileOfBalanceAbility.EXILED_ENTITIES.clear();
        IndividualBalanceAbility.INDIVIDUALLY_BALANCED.clear();
        PunishmentAbility.CASTER_TO_TARGET.clear();
        PunishmentAbility.TARGET_TO_CASTER.clear();
        PunishmentAbility.PUNISHMENT_EXPIRY.clear();
        JusticeLanguageAbility.FLOG_ACTIVE.clear();
        LawAbility.SOLACE_KILLED.clear();
        LawAbility.LAST_USED_ABILITY.clear();
        OrderProxyAbility.PERMANENT_PROHIBITION_ZONES.clear();
        OrderProxyAbility.PERMANENT_LAW_ZONES.clear();
        OrderProxyAbility.IMMUNE_ENTITIES.clear();
        OrderProxyAbility.NO_REVIVAL_ENTITIES.clear();
        ImprisonAbility.IMPRISONED.clear();
        ImprisonAbility.IMPRISON_DATA.clear();
        ProhibitionAbility.ACTIVE_ZONES.clear();
        ProhibitionAbility.FAIL_COUNT_BY_ENTITY.clear();
        JurisdictionAbility.ACTIVE_ZONES.clear();
        EyeOfOrderAbility.ACTIVE_ZONES.clear();
        ConfinementAbility.ACTIVE_ZONES.clear();
        BalancingAbility.ACTIVE_ZONES.clear();
        ChaosHuntingAbility.TRACKED.clear();
        WorldJudgmentHandler.JUDGED_BY_CASTER.clear();
        WorldJudgmentHandler.JUDGMENT_TIER.clear();
    }
}
