package de.jakob.lotm.beyonders.abilities.demoness.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.beyonders.abilities.demoness.mirror.MirrorClones;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class RulerOfMirrorWorldAbility extends PassiveAbility {
    public static final String ID = "ruler_of_mirror_world_ability";
    private static final Map<UUID, Long> SHATTERED = new ConcurrentHashMap<>();

    public RulerOfMirrorWorldAbility(String id) {
        super(id);
        canBeImitated = false;
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of("demoness", 0));
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
    }

    private static boolean rules(LivingEntity entity) {
        return PassiveAbilityHandler.getById(ID) instanceof RulerOfMirrorWorldAbility ruler && ruler.shouldApplyTo(entity);
    }

    private static boolean shattered(LivingEntity entity) {
        Long until = SHATTERED.get(entity.getUUID());
        return until != null && until > entity.level().getGameTime();
    }

    public static void shatter(ServerLevel level, Vec3 center, double radius) {
        for (LivingEntity ruler : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, radius * 2, radius * 2, radius * 2),
                e -> e.position().distanceTo(center) <= radius && rules(e))) {
            SHATTERED.put(ruler.getUUID(), level.getGameTime() + 20 * 10);
            DemonessUtil.msg(ruler, "ability.lotmcraft.ruler_of_mirror_world.shattered");
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !rules(entity) || shattered(entity)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        event.setCanceled(true);
        entity.setHealth(1f);
        MirrorClones.shatter(level, entity.position().add(0, 1, 0), 1.2f);
        level.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 1.4f);
        DemonessUtil.msg(entity, "ability.lotmcraft.ruler_of_mirror_world.saved");
    }
}
