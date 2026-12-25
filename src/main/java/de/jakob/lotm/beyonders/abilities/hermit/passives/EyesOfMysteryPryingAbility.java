package de.jakob.lotm.beyonders.abilities.hermit.passives;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.HermitComponent;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.attachments.SanityComponent;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.AbilityUsedEvent;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.hermit.HermitUtil;
import de.jakob.lotm.beyonders.abilities.hermit.high.HermitHigh;
import de.jakob.lotm.beyonders.abilities.hermit.spells.HermitSpell;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.source.HermitPryingSource;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderPotion;
import de.jakob.lotm.effect.ModEffects;
import de.jakob.lotm.item.PotionIngredient;
import de.jakob.lotm.item.custom.CharmItem;
import de.jakob.lotm.item.custom.hermit.SpellScrollItem;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.hermit.HermitHighPacket;
import de.jakob.lotm.network.packets.toClient.hermit.HermitPryPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public class EyesOfMysteryPryingAbility extends PassiveAbility {

    public static final byte CALM = 0, WARY = 1, HOSTILE = 2, AFRAID = 3;
    private static final int STUDY_TICKS = 100;

    private static final Map<UUID, Integer> STUDY = new ConcurrentHashMap<>();
    private static final Map<String, Long> WITNESSED = new ConcurrentHashMap<>();

    public EyesOfMysteryPryingAbility(String id) {
        super(id);
    }

    @Override
    public Map<String, Integer> getRequirements() {
        return new HashMap<>(Map.of(HermitUtil.PATHWAY, 9));
    }

    public static int range(int sequence) {
        return sequence <= 3 ? 64 : sequence <= 5 ? 40 : sequence <= 7 ? 24 : 16;
    }

    @Override
    public void tick(Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) return;
        int seq = BeyonderData.getSequence(player);
        HermitComponent data = HermitUtil.data(player);
        if (seq <= 4 && data.flag(HermitComponent.FLAG_EYES_CLOSED)) return;
        boolean myopia = HermitUtil.hasMyopia(player);

        LivingEntity target = AbilityUtil.getTargetEntity(player, myopia ? range(seq) / 2 : range(seq), 1f, true, true);
        if (target != null && HermitHigh.hiddenFromSight(player, target)) target = null;
        if (target != null) pry(player, target, seq, data, myopia);
        if (seq <= 7) study(player, data);
        if (seq <= 5) stargaze(player);
    }

    private static final Map<UUID, Integer> GAZING = new ConcurrentHashMap<>();

    private static void stargaze(ServerPlayer player) {
        boolean gazing = player.isScoping() && player.level().isNight() && player.getXRot() < -40
                && player.level().canSeeSky(player.blockPosition().above());
        if (!gazing) {
            GAZING.remove(player.getUUID());
            return;
        }
        int ticks = GAZING.merge(player.getUUID(), 5, Integer::sum);
        if (ticks >= 200) {
            GAZING.remove(player.getUUID());
            HermitUtil.act(player, "stargaze");
            HermitUtil.addKnowledge(player, 2);
            HermitUtil.message(player, "lotm.hermit.stargaze");
        }
    }

    private static void pry(ServerPlayer player, LivingEntity target, int seq, HermitComponent data, boolean myopia) {
        boolean beyonder = BeyonderData.isBeyonder(target);
        int targetSeq = beyonder ? BeyonderData.getSequence(target) : 10;
        int gap = seq - targetSeq;
        byte flags = 0;
        if (carriesSpirituality(target)) flags |= 1;
        if (target.isInvisible() || target.hasEffect(ModEffects.CONCEALMENT)) flags |= 2;
        if (gap >= 2) flags |= 4;
        int aura = beyonder ? 0xFF000000 | BeyonderData.pathwayInfos.getOrDefault(BeyonderData.getPathway(target),
                BeyonderData.pathwayInfos.get(HermitUtil.PATHWAY)).color() : 0;
        if (player.tickCount % 10 < 5) {
            PacketHandler.sendToPlayer(player, new HermitPryPacket(target.getId(), emotion(target, player), aura, flags));
        }
        if (seq <= 1 && player.tickCount % 20 < 5) {
            PacketHandler.sendToPlayer(player, new HermitHighPacket(HermitHighPacket.READOUT, target.getId(), 30, 0f, 0, 0, 0, readout(target)));
        }

        String type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        if (data.markPried(type)) {
            HermitUtil.addKnowledge(player, 3);
            HermitUtil.act(player, "pry_new_entity");
        }
        if (beyonder && data.markPried("pathway:" + BeyonderData.getPathway(target))) {
            HermitUtil.addKnowledge(player, 15);
            HermitUtil.act(player, "pry_new_pathway");
        }

        if (gap >= 2 && player.tickCount % 20 < 5) {
            float scale = myopia ? 0.5f : 1f;
            SanityComponent sanity = player.getData(ModAttachments.SANITY_COMPONENT);
            sanity.decreaseSanityAndSync(0.0025f * Math.min(gap, 6) * scale, player);
            CorruptionManager.applyCorruption(player, new HermitPryingSource(BeyonderData.getPathway(target), targetSeq, 1.5f * scale), false);
            if (gap >= 4 && !myopia) player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false));
        }
    }

    public static String readout(LivingEntity target) {
        HolderLookup.Provider reg = target.registryAccess();
        List<Component> lines = new ArrayList<>();
        lines.add(target.getName().copy());
        if (BeyonderData.isBeyonder(target)) {
            lines.add(Component.translatable("lotm.pathway." + BeyonderData.getPathway(target))
                    .append(" - ").append(Component.translatable("lotm.hermit.readout.sequence", BeyonderData.getSequence(target))));
            MutableComponent names = Component.empty();
            int n = 0;
            for (Ability a : LOTMCraft.abilityHandler.getAllAbilitiesForEntity(target)) {
                if (n > 0) names.append(", ");
                names.append(a.getName());
                if (++n >= 12) break;
            }
            if (n > 0) lines.add(names);
        }
        MutableComponent effects = Component.empty();
        int k = 0;
        for (MobEffectInstance e : target.getActiveEffects()) {
            if (k++ > 0) effects.append(", ");
            effects.append(e.getEffect().value().getDisplayName());
        }
        if (k > 0) lines.add(effects);
        lines.add(Component.literal(String.format("%.0f / %.0f", target.getHealth(), target.getMaxHealth())));
        StringBuilder sb = new StringBuilder();
        for (Component c : lines) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(Component.Serializer.toJson(c, reg));
        }
        return sb.toString();
    }

    private static byte emotion(LivingEntity target, Player viewer) {
        if (target instanceof Mob mob) {
            if (mob.getTarget() == viewer) return HOSTILE;
            if (mob.getTarget() != null) return WARY;
            if (mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 200) return AFRAID;
            return CALM;
        }
        if (target.getLastHurtMob() == viewer && target.tickCount - target.getLastHurtMobTimestamp() < 200) return HOSTILE;
        if (target.getHealth() < target.getMaxHealth() * 0.3f) return AFRAID;
        if (target.getLastHurtByMob() != null && target.tickCount - target.getLastHurtByMobTimestamp() < 200) return WARY;
        return CALM;
    }

    public static boolean hasSpirituality(ItemStack stack) {
        return stack.getItem() instanceof BeyonderCharacteristicItem || stack.getItem() instanceof PotionIngredient
                || stack.getItem() instanceof BeyonderPotion || stack.getItem() instanceof CharmItem
                || stack.getItem() instanceof SpellScrollItem;
    }

    private static boolean carriesSpirituality(LivingEntity target) {
        if (hasSpirituality(target.getMainHandItem()) || hasSpirituality(target.getOffhandItem())) return true;
        if (target instanceof Player p) {
            for (ItemStack stack : p.getInventory().items) if (hasSpirituality(stack)) return true;
        }
        return false;
    }

    private static String normalise(String pathway) {
        return switch (pathway.trim()) {
            case "wheel" -> "wheel_of_fortune";
            default -> pathway.trim();
        };
    }

    private static void study(ServerPlayer player, HermitComponent data) {
        ItemStack held = player.getOffhandItem();
        String[] pathways = null;
        if (held.getItem() instanceof PotionIngredient ingredient) pathways = String.join(",", ingredient.getPathways()).split(",");
        else if (held.getItem() instanceof BeyonderCharacteristicItem characteristic) pathways = new String[]{characteristic.getPathway()};
        if (pathways == null) {
            STUDY.remove(player.getUUID());
            return;
        }
        String key = "item:" + BuiltInRegistries.ITEM.getKey(held.getItem());
        if (data.hasPried(key)) return;
        int ticks = STUDY.merge(player.getUUID(), 5, Integer::sum);
        if (ticks < STUDY_TICKS) {
            if (ticks == 5) HermitUtil.message(player, "lotm.hermit.studying", held.getHoverName());
            return;
        }
        STUDY.remove(player.getUUID());
        data.markPried(key);
        int amount = held.getItem() instanceof BeyonderCharacteristicItem ? 6 : 3;
        for (String p : pathways) {
            String pathway = normalise(p);
            if (pathway.isEmpty() || pathway.equals(HermitUtil.PATHWAY)) continue;
            gainSymbols(player, pathway, amount);
        }
        HermitUtil.addKnowledge(player, 2);
    }

    public static void gainSymbols(ServerPlayer player, String pathway, int amount) {
        HermitComponent data = HermitUtil.data(player);
        int before = data.symbols(pathway);
        data.addSymbols(pathway, amount);
        int after = data.symbols(pathway);
        HermitUtil.sync(player);
        HermitUtil.act(player, "learn_spell_symbol");
        Component name = Component.translatable("lotm.pathway." + pathway);
        List<HermitSpell> unlocks = HermitSpell.researchedBy(pathway);
        if (before < HermitUtil.SYMBOLS_NEEDED && after >= HermitUtil.SYMBOLS_NEEDED && !unlocks.isEmpty()) {
            for (HermitSpell spell : unlocks) {
                AbilityUtil.sendActionBar(player, Component.translatable("lotm.hermit.spell_researched", Component.translatable(spell.key()))
                        .withColor(HermitUtil.GOLD));
            }
        } else if (!unlocks.isEmpty() && after < HermitUtil.SYMBOLS_NEEDED) {
            HermitUtil.message(player, "lotm.hermit.symbols", name, after, HermitUtil.SYMBOLS_NEEDED);
        } else {
            HermitUtil.message(player, "lotm.hermit.symbols_plain", name, after);
        }
        int seq = BeyonderData.getSequence(player);
        CorruptionManager.applyCorruption(player, new HermitPryingSource(pathway, seq, 0.2f), true);
    }

    @SubscribeEvent
    public static void onAbilityUsed(AbilityUsedEvent event) {
        ServerLevel level = event.getLevel();
        if (level == null || event.getEntity() == null) return;
        LivingEntity user = event.getEntity();
        if (!BeyonderData.isBeyonder(user)) return;
        String pathway = BeyonderData.getPathway(user);
        if (pathway == null || pathway.equals(HermitUtil.PATHWAY)) return;
        for (ServerPlayer player : level.players()) {
            if (player == user || !HermitUtil.atLeast(player, 7) || player.distanceToSqr(event.getPosition()) > 24 * 24) continue;
            String key = player.getUUID() + "|" + pathway;
            long now = level.getGameTime();
            if (now - WITNESSED.getOrDefault(key, -1000L) < 200) continue;
            WITNESSED.put(key, now);
            gainSymbols(player, pathway, 1);
        }
    }
}
