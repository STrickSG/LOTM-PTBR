package de.jakob.lotm.beyonders.abilities.sun.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.sun.SunPurity;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class HorrorImmunityAbility extends PassiveAbility {

    private static HorrorImmunityAbility instance;
    private static final float GENERAL_SANITY_FACTOR = 0.8f;
    private static final float EVIL_SANITY_FACTOR = 0.6f;
    private static final double EVIL_ASSAULT_RADIUS = 48;
    private static final int EVIL_ASSAULT_TICKS = 40;
    private static final Map<UUID, Long> EVIL_ASSAULT = new HashMap<>();

    public HorrorImmunityAbility(String id) {
        super(id);
        instance = this;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("sun", 7));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || entity.tickCount % 20 != 0) return;
        SunPurity.grantMorale(entity, 40, 1);
    }

    public static boolean has(LivingEntity entity) {
        return instance != null && BeyonderData.isBeyonder(entity) && instance.shouldApplyTo(entity);
    }

    public static boolean resists(LivingEntity target, int casterSeq) {
        return has(target) && BeyonderData.getSequence(target) - 1 <= casterSeq;
    }

    public static boolean blocks(LivingEntity caster, LivingEntity target, int casterSeq) {
        if (!resists(target, casterSeq)) return false;
        de.jakob.lotm.util.helper.AbilityUtil.sendActionBar(caster,
                net.minecraft.network.chat.Component.translatable("ability.lotmcraft.horror_immunity.resisted").withColor(0xffd04f));
        return true;
    }

    public static float sanityFactor(LivingEntity entity) {
        if (!has(entity)) return 1f;
        Long until = EVIL_ASSAULT.get(entity.getUUID());
        return until != null && until >= entity.level().getGameTime() ? EVIL_SANITY_FACTOR : GENERAL_SANITY_FACTOR;
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        LivingEntity user = event.getEntity();
        if (user == null || !(user.level() instanceof ServerLevel level) || !SunPurity.isEvil(user)) return;
        long until = level.getGameTime() + EVIL_ASSAULT_TICKS;
        if (EVIL_ASSAULT.size() > 256) EVIL_ASSAULT.values().removeIf(t -> t < level.getGameTime());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(EVIL_ASSAULT_RADIUS))) {
            if (e != user && !AllyUtil.areAllies(user, e) && has(e)) EVIL_ASSAULT.put(e.getUUID(), until);
        }
    }
}
