package de.jakob.lotm.beyonders.abilities.sun;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.entity.goals.NPCAI;
import de.jakob.lotm.util.helper.AbilityUtil;
import de.jakob.lotm.util.helper.FxHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.*;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class CleaveOfPurificationAbility extends Ability {

    public static final String CHARGES = "lotm_cleave_charges";
    public static final String PERMANENT = "lotm_cleave_permanent";
    private static final int HITS = 5;
    private static final int PERMANENT_SEQUENCE = 2;
    private static final int COLOR = 0xffd04f;

    private static final Map<UUID, Integer> NPC_CHARGES = new HashMap<>();

    public CleaveOfPurificationAbility(String id) {
        super(id, 3f, "purification", "light_weak");
        hasOptimalDistance = true;
        optimalDistance = 2.0f;

        hasDynamicSpirituality = true;
        dynamicSpirituality = new LinkedList<>(List.of(2000f, 1000f, 670f, 380f, 325f, 237f, 170f, 150f));
    }

    @Override
    public Map<String, Integer> getRequirements() {
        Map<String, Integer> reqs = new HashMap<>();
        reqs.put("sun", 7);
        return reqs;
    }

    @Override
    protected float getSpiritualityCost() {
        return 20;
    }

    @Override
    public void onAbilityUse(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        boolean permanent = AbilityUtil.getSeqWithArt(entity, this) <= PERMANENT_SEQUENCE;
        ItemStack weapon = entity.getMainHandItem();
        if (entity instanceof ServerPlayer player) {
            if (weapon.isEmpty()) {
                AbilityUtil.sendActionBar(player, Component.translatable("ability.lotmcraft.cleave_of_purification.no_weapon").withColor(COLOR));
                return;
            }
            imbue(weapon, permanent);
        } else {
            NPC_CHARGES.put(entity.getUUID(), HITS);
        }

        FxHandler.playOnBody(serverLevel, "cleave_imbue", entity);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.6f);
        serverLevel.playSound(null, entity.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 1.2f);
    }

    private static void imbue(ItemStack weapon, boolean permanent) {
        CompoundTag tag = weapon.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (permanent) {
            tag.putBoolean(PERMANENT, true);
            tag.remove(CHARGES);
        } else if (!tag.getBoolean(PERMANENT)) {
            tag.putInt(CHARGES, HITS);
        }
        weapon.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        weapon.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        refreshLore(weapon, tag);
    }

    private static void refreshLore(ItemStack weapon, CompoundTag tag) {
        List<Component> lines = new ArrayList<>(weapon.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        lines.removeIf(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().startsWith("ability.lotmcraft.cleave_of_purification.lore"));
        if (tag.getBoolean(PERMANENT)) {
            lines.add(0, Component.translatable("ability.lotmcraft.cleave_of_purification.lore_permanent").withColor(COLOR));
        } else if (tag.getInt(CHARGES) > 0) {
            lines.add(0, Component.translatable("ability.lotmcraft.cleave_of_purification.lore", tag.getInt(CHARGES)).withColor(COLOR));
        }
        weapon.set(DataComponents.LORE, new ItemLore(lines));
    }

    private static float consume(LivingEntity attacker) {
        if (!(attacker instanceof ServerPlayer)) {
            Integer charges = NPC_CHARGES.get(attacker.getUUID());
            if (charges == null) return 1f;
            if (charges <= 1) NPC_CHARGES.remove(attacker.getUUID()); else NPC_CHARGES.put(attacker.getUUID(), charges - 1);
            return 2f;
        }
        ItemStack weapon = attacker.getMainHandItem();
        CustomData data = weapon.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 1f;
        CompoundTag tag = data.copyTag();
        if (tag.getBoolean(PERMANENT)) return 3f;
        int charges = tag.getInt(CHARGES);
        if (charges <= 0) return 1f;
        if (charges == 1) {
            tag.remove(CHARGES);
            weapon.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        } else {
            tag.putInt(CHARGES, charges - 1);
        }
        weapon.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        refreshLore(weapon, tag);
        return 2f;
    }

    @SubscribeEvent
    public static void onMeleeHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) return;
        if (!event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)) return;

        float mult = consume(attacker);
        if (mult <= 1f) return;
        LivingEntity target = event.getEntity();
        if (SunPurity.isEvil(target) && !de.jakob.lotm.util.helper.AllyUtil.areAllies(attacker, target)) {
            event.setAmount(event.getAmount() * mult);
            SunPurity.purify(target, attacker, 40);
            FxHandler.playOnBody(level, "cleave_imbued_hit", target);
            level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2f, 1.4f);
        }
    }

    @Override
    public boolean shouldUseAbility(LivingEntity entity) {
        return NPCAI.within(entity, 3.5) && !NPC_CHARGES.containsKey(entity.getUUID());
    }
}
