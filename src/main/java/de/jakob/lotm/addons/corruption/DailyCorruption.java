package de.jakob.lotm.addons.corruption;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.acting.method.PrincipleRegistry;
import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.beyonders.corruption.CorruptionSource;
import de.jakob.lotm.beyonders.corruption.CorruptionTarget;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A nossa corrupção do dia a dia, dentro do sistema de corrupção da 1.14.
 * <p>
 * A 1.14 guarda a corrupção por Caminho: uma barra de 0 a 100 pontos que, cheia, vira um nível permanente (Menor, Normal,
 * Maior, Completa). Aqui entram as regras do nosso mod como fontes e alívios dessa barra:
 * <ul>
 *   <li>Sobe com o tempo: a característica corrompe sozinha, mais rápido quanto mais alta a Sequência. O peso das
 *   características acumuladas já é somado pela 1.14 (bônus das pilhas e características comidas).</li>
 *   <li>A atuação segura: atuar enquanto a poção ainda é digerida baixa a barra. Atuar demais a faz subir (atuar com a
 *   digestão já cheia, ou muitas vezes em poucos minutos).</li>
 *   <li>As coisas mundanas seguram: dormir, comer, negociar, colher, criar animais e conversar com aldeões. Cada uma tem
 *   um tempo de espera e não conta se for atuação do Caminho do jogador (o Plantador colhe atuando).</li>
 * </ul>
 * Os alívios só tiram da parte temporária da barra: a parte que vem das características comidas continua lá.
 */
@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class DailyCorruption {
    private DailyCorruption() {}

    /** De quanto em quanto tempo a corrupção do tempo é somada (10 segundos) */
    private static final int TICK = 200;
    /** Um dia de jogo */
    private static final float DAY = 24000f;

    // ------------------------------------------------------------------ fontes e alívios

    /** Uma fonte simples: vai para o Caminho atual do jogador, sem escala por Sequência */
    private record OwnPathwaySource(float amount) implements CorruptionSource {
        @Override public float getBaseAmount() { return amount; }
        @Override public CorruptionTarget getTargetMode() { return CorruptionTarget.CURRENT_PATHWAY; }
    }

    /** Sobe a barra do Caminho atual (em pontos, de 0 a 100) */
    public static void raise(ServerPlayer player, float points) {
        if (points <= 0f || !BeyonderData.isBeyonder(player)) return;
        CorruptionManager.applyCorruption(player, new OwnPathwaySource(points), false);
    }

    /** Baixa a parte temporária da barra (em pontos, de 0 a 100) */
    public static void relieve(ServerPlayer player, float points) {
        if (points <= 0f || !BeyonderData.isBeyonder(player)) return;
        if (CorruptionManager.get(player).getRawTemporary().isEmpty()) return;
        // o piso (características sobressalentes) não deixa a barra descer abaixo do peso delas
        float room = CorruptionManager.get(player).getMeterValue() - Corruption.floor(player) * 100f;
        points = Math.min(points, room);
        if (points <= 0f) return;
        CorruptionManager.reduceTemporary(player, null, points);
    }

    /** Quantos pontos a corrupção sobe por dia de jogo (20 minutos): 1 na Sequência 9, até 4,6 na Sequência 0 */
    public static float dailyGrowth(int sequence) {
        int seq = Math.max(0, Math.min(9, sequence));
        return 1f + 0.4f * (9 - seq);
    }

    // ------------------------------------------------------------------ o tempo

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % TICK != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || player.isCreative() || !BeyonderData.isBeyonder(player)) continue;
            raise(player, dailyGrowth(BeyonderData.getSequence(player)) * TICK / DAY);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RECENT_ACTING.remove(event.getEntity().getUUID());
        COOLDOWNS.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ a atuação

    private static final Map<UUID, Deque<Integer>> RECENT_ACTING = new HashMap<>();

    /** Chamado quando uma atuação dá digestão. digestionBefore: a digestão antes dela (0 a 1). */
    public static void onActing(ServerPlayer player, float digestionBefore, float amount) {
        int now = player.server.getTickCount();
        Deque<Integer> recent = RECENT_ACTING.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        while (!recent.isEmpty() && now - recent.peekFirst() > 20 * 60 * 5) recent.pollFirst();
        recent.addLast(now);
        if (digestionBefore >= 0.999f) {
            raise(player, 1f);                                   // atuar o que já foi digerido: exagero
        } else {
            relieve(player, Math.min(3f, 0.5f + amount * 25f));
        }
        if (recent.size() > 15) raise(player, 0.5f);             // muitas vezes em poucos minutos
    }

    // ------------------------------------------------------------------ as coisas mundanas

    private static final Map<UUID, Map<String, Integer>> COOLDOWNS = new HashMap<>();

    /** Uma coisa mundana: baixa a corrupção, se não estiver em espera e se não for atuação do Caminho do jogador */
    private static void mundane(Player p, String activity, String actingId, float points, int cooldown) {
        if (!(p instanceof ServerPlayer player) || !BeyonderData.isBeyonder(player)) return;
        if (actingId != null && isActing(player, actingId)) return;
        int now = player.server.getTickCount();
        Map<String, Integer> map = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        Integer until = map.get(activity);
        if (until != null && now < until) return;
        map.put(activity, now + cooldown);
        relieve(player, points);
    }

    /** Se esta tarefa é atuação do Caminho e Sequência do jogador */
    private static boolean isActing(Player player, String taskId) {
        // 1.14.1: acting tasks became deeds of the principles (data/lotmcraft/acting), matched by "event:a|b" conditions
        for (PrincipleRegistry.Principle principle : PrincipleRegistry.principles(BeyonderData.getPathway(player), BeyonderData.getSequence(player))) {
            for (PrincipleRegistry.Deed deed : principle.allDeeds()) {
                if (!"event".equals(deed.trigger())) continue;
                for (String condition : deed.when()) {
                    if (!condition.startsWith("event:")) continue;
                    for (String option : condition.substring("event:".length()).split("\\|")) {
                        if (option.equals(taskId)) return true;
                    }
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.wakeImmediately()) return;
        mundane(event.getEntity(), "sleep", "sleep_in_bed", 3f, 20 * 60 * 10);
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getItem().get(DataComponents.FOOD) == null) return;
        String path = BuiltInRegistries.ITEM.getKey(event.getItem().getItem()).getPath();
        mundane(player, "eat", "eat_" + path, 0.5f, 20 * 60);
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        mundane(event.getEntity(), "trade", "trade_with_villager", 1f, 20 * 60 * 2);
    }

    @SubscribeEvent
    public static void onHarvest(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() instanceof CropBlock crop && crop.isMaxAge(event.getState()))
            mundane(event.getPlayer(), "harvest", "harvest_crop", 0.2f, 20 * 10);
    }

    @SubscribeEvent
    public static void onBreed(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() != null) mundane(event.getCausedByPlayer(), "breed", "breed_animals", 1f, 20 * 60 * 2);
    }

    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof AbstractVillager)
            mundane(event.getEntity(), "talk", "interact_with_villager", 0.5f, 20 * 60);
    }
}
