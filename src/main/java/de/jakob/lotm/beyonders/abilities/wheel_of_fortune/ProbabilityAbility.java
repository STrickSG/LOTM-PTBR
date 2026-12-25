package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Calamity;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Earthquake;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Meteor;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.calamities.Tornado;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ProbabilityAbility extends SelectableAbility {
    public ProbabilityAbility(String id) {
        super(id, 6);
        canBeShared = false;
        canBeUsedByNPC = false;
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 0));
    }

    @Override
    public float getSpiritualityCost() {
        return 8000;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.probability.tornado",
                "ability.lotmcraft.probability.earthquake",
                "ability.lotmcraft.probability.meteor",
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
        return getAllAbilityNames();
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server)) return;
        if (BeyonderData.getSequence(entity) > 0 || selectedAbility < 0 || selectedAbility >= getAllAbilityNames().length) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 32, 2, true);
        if (target == null) target = entity;
        switch (selectedAbility) {
            case 0 -> strike(server, entity, target, new Tornado(), BeyonderData.isGriefingEnabled(entity));
            case 1 -> strike(server, entity, target, new Earthquake(), BeyonderData.isGriefingEnabled(entity));
            case 2 -> strike(server, entity, target, new Meteor(), BeyonderData.isGriefingEnabled(entity));
            default -> {
                int event = selectedAbility - 3;
                if (event < 0 || event >= MisfortuneGiftingAbility.EVENTS.length) return;
                MisfortuneGiftingAbility.castNow(server, target, MisfortuneGiftingAbility.EVENTS[event], entity.getUUID());
            }
        }
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.probability.chosen", target.getName()).withColor(0xFFc0f6fc));
    }

    private static void strike(ServerLevel level, LivingEntity caster, LivingEntity target, Calamity calamity, boolean grief) {
        calamity.spawnCalamity(level, target.position(), CalamityAttractionAbility.damageFor(0, calamity), grief, caster);
    }
}
