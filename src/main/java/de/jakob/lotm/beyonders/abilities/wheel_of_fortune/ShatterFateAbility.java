package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.DisorderAuthorityPassiveAbility;
import de.jakob.lotm.beyonders.abilities.wheel_of_fortune.passives.FateKeeperPassiveAbility;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.Prophecy;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.actions.context.implementations.ActionStringContext;
import de.jakob.lotm.beyonders.abilities.visionary.prophecy.actions.implementations.CalamityAction;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ShatterFateAbility extends Ability {
    private static final String[] KINDS = {"meteor", "tornado", "earthquake", "plague"};

    public ShatterFateAbility(String id) {
        super(id, 12);
        optimalDistance = 12.0f;
        canBeShared = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(12000f, 8500f, 4800f, 2400f));
        hasDynamicCooldown = true;
        canBeImitated = false;
        dynamicCooldown = new LinkedList<>(List.of(8, 10, 12, 16));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 3));
    }

    @Override
    public float getSpiritualityCost() {
        return 2400;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server)) return;
        LivingEntity target = AbilityUtil.getTargetEntity(entity, 24, 2, true);
        if (!(target instanceof ServerPlayer player) || BeyonderData.playerMap.get(player).isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shatter_fate.none").withColor(0xFFc0f6fc));
            return;
        }
        if (FateKeeperPassiveAbility.resists(player, "shattered")) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.fate_keeper.held").withColor(0xFFc0f6fc));
            return;
        }
        if (DisorderAuthorityPassiveAbility.immune(entity, player)) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shatter_fate.immune").withColor(0xFFc0f6fc));
            return;
        }
        List<Prophecy> prophecies = List.copyOf(BeyonderData.playerMap.get(player).get().prophecies());
        if (prophecies.isEmpty()) {
            AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shatter_fate.none").withColor(0xFFc0f6fc));
            return;
        }
        BeyonderData.playerMap.setProphecies(player.getUUID(), new LinkedList<>());
        for (Prophecy prophecy : prophecies) activate(server, player, prophecy);
        FateKeeperAbility.notifyKind(player, "shattered");
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.shatter_fate.done", prophecies.size()).withColor(0xFFc0f6fc));
    }

    private void activate(ServerLevel level, ServerPlayer target, Prophecy prophecy) {
        String kind = KINDS[level.getRandom().nextInt(KINDS.length)];
        ActionStringContext context = new ActionStringContext(target.getUUID());
        context.string = kind;
        UUID caster = prophecy.casterId() == null ? target.getUUID() : prophecy.casterId();
        new CalamityAction(context).action(level, target, caster);
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.attack(entity, 24) && NPCAI.worthy(entity);
    }
}
