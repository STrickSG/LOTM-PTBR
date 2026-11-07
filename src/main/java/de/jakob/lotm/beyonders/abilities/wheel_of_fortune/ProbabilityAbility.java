package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Calamity;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.events.LuckHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.OpenProbabilityMenuPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ProbabilityAbility extends SelectableAbility {
    private static final Map<UUID, Armed> armed = new HashMap<>();

    public ProbabilityAbility(String id) {
        super(id, 6);
        canBeShared = false;
        canBeUsedByNPC = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 0));
    }

    @Override
    public float getSpiritualityCost() {
        return 2800;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.probability.tornado",
                "ability.lotmcraft.probability.earthquake",
                "ability.lotmcraft.probability.meteor",
                "ability.lotmcraft.probability.gifts",
                "ability.lotmcraft.misfortune_gifting.deceit",
                "ability.lotmcraft.misfortune_gifting.lightning",
                "ability.lotmcraft.misfortune_gifting.disorder",
                "ability.lotmcraft.misfortune_gifting.prohibition",
                "ability.lotmcraft.misfortune_gifting.exile",
                "ability.lotmcraft.misfortune_gifting.purification",
                "ability.lotmcraft.misfortune_gifting.frenzy",
                "ability.lotmcraft.misfortune_gifting.theft"
        };
    }

    @Override
    public String[] getSequenceDependantAbilityNames(int sequence) {
        if (sequence > 0) return new String[0];
        return getAllAbilityNames();
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server)) return;
        if (BeyonderData.getSequence(entity) > 0 || selectedAbility < 0 || selectedAbility >= getAllAbilityNames().length) return;
        if (selectedAbility == 3) {
            if (!(entity instanceof ServerPlayer player)) return;
            armed.put(player.getUUID(), new Armed(server.getGameTime() + 20L * 30));
            PacketHandler.sendToPlayer(player, new OpenProbabilityMenuPacket(LuckHandler.GIFT_POUNDS));
            return;
        }
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 2, true);
        if (target == null) target = entity;
        switch (selectedAbility) {
            case 0 -> strike(server, entity, target, new Tornado(), BeyonderData.isGriefingEnabled(entity));
            case 1 -> strike(server, entity, target, new Earthquake(), BeyonderData.isGriefingEnabled(entity));
            case 2 -> strike(server, entity, target, new Meteor(), BeyonderData.isGriefingEnabled(entity));
            default -> {
                int event = selectedAbility - 4;
                if (event < 0 || event >= MisfortuneGiftingAbility.EVENTS.length) return;
                MisfortuneGiftingAbility.castNow(server, target, MisfortuneGiftingAbility.EVENTS[event], entity.getUUID());
            }
        }
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.probability.chosen", target.getName()).withColor(0xFFc0f6fc));
    }

    public void grant(ServerPlayer player, int kind, int amount, String pathway, int sequence) {
        Armed pending = armed.remove(player.getUUID());
        if (pending == null || player.serverLevel().getGameTime() > pending.until()) return;
        if (kind < LuckHandler.GIFT_POUNDS || kind > LuckHandler.GIFT_BEYONDER) return;
        ServerLevel server = player.serverLevel();
        LivingEntity target = AbilityUtil.getTargetEntity(player, 32, 2, true);
        if (target == null) target = player;
        LuckHandler.grantChosen(server, target, kind, amount, pathway, sequence);
        AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.probability.chosen", target.getName()).withColor(0xFFc0f6fc));
    }

    private static void strike(ServerLevel level, LivingEntity caster, LivingEntity target, Calamity calamity, boolean grief) {
        calamity.spawnCalamity(level, target.position(), CalamityAttractionAbility.damageFor(0, calamity), grief, caster);
    }

    private record Armed(long until) {}
}
