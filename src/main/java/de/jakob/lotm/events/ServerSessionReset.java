package de.jakob.lotm.events;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.black_emperor.AutocratAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.BlackEmperorEloquenceAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.BribeAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.CorrosionAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.DefinitionAuthorityIndividualAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.DefinitionAuthorityTerrainAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.DefinitionWorldAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.DistortionAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.DistortionAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.DistortionSpaceAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.EntropyAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.ExploitMindAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.GigantificationAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.MajesticAuraAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.SealAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.WorldDistortionAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.AuthorityHandler;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DefinitionRules;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.Definitions;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.DistortVisionLag;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.FalseLawHeaven;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.IntentDistortion;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.SealRegistry;
import de.jakob.lotm.beyonders.abilities.black_emperor.handlers.SealUtil;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.EndlessDefinitionAbility;
import de.jakob.lotm.beyonders.abilities.black_emperor.passives.StrataAbility;
import de.jakob.lotm.beyonders.abilities.core.ToggleAbility;
import de.jakob.lotm.beyonders.abilities.justiciar.*;
import de.jakob.lotm.beyonders.abilities.justiciar.passives.ChaosHuntingAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.BasicTwilightAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.CombatAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.DevastationAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.GiantificationAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.HolinessAuthorityAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.LastStandAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.LightConcealmentAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.MercuryLiquefactionAbility;
import de.jakob.lotm.beyonders.abilities.twilight_giant.SilverRapierAbility;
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
        BasicTwilightAuthorityAbility.clearServerState();
        HolinessAuthorityAbility.clearServerState();
        CombatAuthorityAbility.clearServerState();
        DevastationAuthorityAbility.clearServerState();
        GiantificationAbility.clearServerState();
        LastStandAbility.clearServerState();
        LightConcealmentAbility.clearServerState();
        MercuryLiquefactionAbility.clearServerState();
        SilverRapierAbility.clearServerState();
        DefinitionAuthorityIndividualAbility.clearServerState();
        Definitions.clearServerState();
        DefinitionAuthorityTerrainAbility.clearServerState();
        DefinitionWorldAbility.clearServerState();
        AutocratAuthorityAbility.clearServerState();
        WorldDistortionAuthorityAbility.clearServerState();
        ExploitMindAbility.clearServerState();
        DistortionSpaceAbility.clearServerState();
        DistortionAbility.clearServerState();
        DefinitionRules.clearServerState();
        DistortVisionLag.clearServerState();
        CorrosionAbility.clearServerState();
        BlackEmperorEloquenceAbility.clearServerState();
        BribeAbility.clearServerState();
        GigantificationAbility.clearServerState();
        StrataAbility.clearServerState();
        EndlessDefinitionAbility.clearServerState();
        SealAbility.clearServerState();
        SealRegistry.clear();
        SealUtil.clear();
        FalseLawHeaven.clearServerState();
        EntropyAbility.clearServerState();
        DistortionAuthorityAbility.clearServerState();
        MajesticAuraAbility.clearServerState();
        AuthorityHandler.clearServerState();
        IntentDistortion.clear();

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
