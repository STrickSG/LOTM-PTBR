package de.jakob.lotm.beyonders.abilities.wheel_of_fortune;

import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.entity.custom.ability_entities.wheel_of_fortune_pathway.MisfortuneWordsEntity;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.AllyUtil;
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

public class WordsOfMisfortuneAbility extends SelectableAbility {
    private static final Map<UUID, Long> digestUntil = new HashMap<>();

    public WordsOfMisfortuneAbility(String id) {
        super(id, 4);
        canBeUsedByNPC = false;
        canBeShared = false;
        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(20000f, 10000f, 7000f));
        baseDamage = 2f;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("wheel_of_fortune", 2));
    }

    @Override
    public float getSpiritualityCost() {
        return 1000;
    }

    public static void near(ServerPlayer player) {
        digestUntil.put(player.getUUID(), player.serverLevel().getGameTime() + 40);
    }

    public static float digestion(ServerPlayer player) {
        Long until = digestUntil.get(player.getUUID());
        if (until == null) return 1f;
        if (player.serverLevel().getGameTime() > until) {
            digestUntil.remove(player.getUUID());
            return 1f;
        }
        return 1.3f;
    }

    @Override
    protected String[] getAllAbilityNames() {
        return new String[]{
                "ability.lotmcraft.words_of_misfortune.words",
                "ability.lotmcraft.words_of_misfortune.fortune"
        };
    }

    @Override
    protected void castSelectedAbility(Level level, LivingEntity entity, int selectedAbility) {
        if (!(level instanceof ServerLevel server)) return;
        if (selectedAbility == 1) fortune(server, entity);
        else words(server, entity);
    }

    private void words(ServerLevel level, LivingEntity entity) {
        MisfortuneWordsEntity previous = AbilityUtil.getAllNearbyEntities(entity, level, entity.position(), 15)
                .stream()
                .filter(e -> e instanceof MisfortuneWordsEntity)
                .map(e -> (MisfortuneWordsEntity) e).findFirst().orElse(null);
        if (previous != null) {
            previous.discard();
            return;
        }
        MisfortuneWordsEntity wordsEntity = new MisfortuneWordsEntity(level, entity.position().add(0, 1, 0), baseDamage);
        wordsEntity.setCasterUUID(entity.getUUID());
        level.addFreshEntity(wordsEntity);
    }

    private void fortune(ServerLevel level, LivingEntity entity) {
        List<LivingEntity> nearby = AbilityUtil.getNearbyEntities(entity, level, entity.position(), 16);
        int siphoned = 0;
        for (LivingEntity other : nearby) {
            if (AllyUtil.areAllies(entity, other)) continue;
            int luck = other.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
            int take = Math.max(100, Math.abs(luck) / 5);
            AbilityUtil.addTargetLuckWithMin(entity, other, -take, -20000);
            siphoned += take;
        }
        long until = level.getGameTime() + 20 * 60;
        bless(level, entity, entity, siphoned, until);
        for (LivingEntity other : nearby) {
            if (AllyUtil.areAllies(entity, other)) bless(level, entity, other, siphoned, until);
        }
        AbilityUtil.sendActionBar(entity, Component.translatable("ability.lotmcraft.words_of_misfortune.fortune_done", siphoned).withColor(0xFFc0f6fc));
    }

    private void bless(ServerLevel level, LivingEntity source, LivingEntity target, int siphoned, long until) {
        int luck = target.getData(ModAttachments.LUCK_COMPONENT.get()).getLuck();
        if (luck < 0) AbilityUtil.setTargetLuck(source, target, 0);
        if (siphoned > 0) AbilityUtil.addTargetLuck(source, target, Math.max(1, siphoned / 4));
        if (target instanceof ServerPlayer player) digestUntil.put(player.getUUID(), until);
    }
}
