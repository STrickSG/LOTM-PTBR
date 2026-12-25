package de.jakob.lotm.beyonders.abilities.demoness.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUseEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.demoness.common.DemonessUtil;
import de.jakob.lotm.damage.ModDamageTypes;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AllyUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class SovereignOfDarkMagicAbility extends PassiveAbility {

    public static final String ID = "sovereign_of_dark_magic_ability";
    private static final double REACH = 48;
    private static final Set<String> DARK_FLAGS = Set.of("darkness", "curse", "corruption", "unluck");
    private static final List<String> DARK_WORDS = List.of("curse", "depravity", "malice", "defil", "profane", "evil", "dark", "horror", "fear", "nightmare", "misfortune");
    private static final Map<UUID, WeakenedSpell> WEAKENED = new ConcurrentHashMap<>();

    private record WeakenedSpell(UUID sovereign, long until) {
    }

    public SovereignOfDarkMagicAbility(String id) {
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

    public static boolean isDarkMagic(Ability ability) {
        if (ability.getRequirements().containsKey("hanged_man")) return false;
        for (String flag : ability.getInteractionFlags()) if (DARK_FLAGS.contains(flag)) return true;
        String id = ability.getId();
        for (String word : DARK_WORDS) if (id.contains(word)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onAbilityUse(AbilityUseEvent event) {
        LivingEntity caster = event.getEntity();
        if (!(caster.level() instanceof ServerLevel level) || !isDarkMagic(event.getAbility())) return;
        PassiveAbility passive = PassiveAbilityHandler.getById(ID);
        if (passive == null) return;
        ServerPlayer sovereign = null;
        for (ServerPlayer player : level.players()) {
            if (player == caster || player.distanceTo(caster) > REACH || !passive.shouldApplyTo(player) || AllyUtil.areAllies(player, caster)) continue;
            if (sovereign == null || player.distanceTo(caster) < sovereign.distanceTo(caster)) sovereign = player;
        }
        if (sovereign == null) return;
        int gap = DemonessUtil.sequenceOf(caster) - BeyonderData.getSequence(sovereign);
        if (gap >= 2) {
            event.setCanceled(true);
            level.sendParticles(ParticleTypes.SMOKE, caster.getX(), caster.getEyeY(), caster.getZ(), 15, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1f, 0.5f);
            DemonessUtil.msg(caster, "ability.lotmcraft.sovereign_of_dark_magic.dissolved");
        } else if (gap == 1) {
            event.setCanceled(true);
            caster.hurt(ModDamageTypes.source(level, ModDamageTypes.CURSE, sovereign), caster.getMaxHealth() * 0.15f);
            caster.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            level.sendParticles(ParticleTypes.SQUID_INK, caster.getX(), caster.getEyeY(), caster.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
            level.playSound(null, caster.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.6f, 0.8f);
            DemonessUtil.msg(caster, "ability.lotmcraft.sovereign_of_dark_magic.misfired");
        } else {
            WEAKENED.put(caster.getUUID(), new WeakenedSpell(sovereign.getUUID(), level.getGameTime() + 60));
            DemonessUtil.msg(caster, "ability.lotmcraft.sovereign_of_dark_magic.weakened");
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        WeakenedSpell spell = WEAKENED.get(attacker.getUUID());
        if (spell == null) return;
        if (spell.until < attacker.level().getGameTime()) {
            WEAKENED.remove(attacker.getUUID());
            return;
        }
        if (event.getEntity().getUUID().equals(spell.sovereign)) event.setAmount(event.getAmount() * 0.5f);
    }
}
