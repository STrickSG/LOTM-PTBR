package de.jakob.lotm.addons.corruption;

import de.jakob.lotm.beyonders.corruption.CorruptionManager;
import de.jakob.lotm.util.BeyonderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Ponte da nossa corrupção antiga (0 a 1) para a barra de corrupção da 1.14 (0 a 100 por Caminho).
 * <p>
 * O valor agora mora na barra da 1.14: {@link #get} lê a barra e {@link #set} sobe ou baixa a parte temporária dela.
 * O tempo, a atuação e as coisas mundanas ficam em {@link DailyCorruption}. Daqui saem só as regras que são nossas:
 * <ul>
 *   <li>o piso: características sobressalentes e as dos vizinhos não deixam a barra descer abaixo do peso delas, e as
 *   âncoras (os fiéis) aliviam esse piso (100 fiéis zeram);</li>
 *   <li>a sobrecarga (o conjunto inteiro de características dos vizinhos) leva direto a perder o controle
 *   ({@link LostToCorruption}).</li>
 * </ul>
 */
public final class Corruption {
    private Corruption() {}

    /** A barra (0 a 1) */
    public static float get(Player player) {
        return CorruptionManager.get(player).getMeterValue() / 100f;
    }

    /** Leva a barra até {@code value} (0 a 1), respeitando o piso; acima de 1 é perder o controle */
    public static void set(ServerPlayer player, float value) {
        if (!BeyonderData.isBeyonder(player)) return;
        float target = Math.max(floor(player), Math.min(1f, value));
        float diff = (target - get(player)) * 100f;
        if (diff > 0.0001f) DailyCorruption.raise(player, diff);
        else if (diff < -0.0001f) DailyCorruption.relieve(player, -diff);
        if (value >= 1f && de.jakob.lotm.addons.characteristics.NeighborCharacteristics.isOverloaded(player))
            LostToCorruption.lose(player);
    }

    public static void add(ServerPlayer player, float amount) {
        set(player, get(player) + amount);
    }

    /**
     * O piso da barra: com características sobressalentes no corpo ela não desce abaixo do peso delas. Só volta ao
     * normal tirando as sobressalentes ou com âncoras (os fiéis): 100 fiéis zeram o piso.
     */
    public static float floor(ServerPlayer player) {
        if (!BeyonderData.isBeyonder(player)) return 0f;
        if (de.jakob.lotm.addons.characteristics.NeighborCharacteristics.isOverloaded(player)) return 0.99f;
        float weight = Math.min(1f, stackWeight(BeyonderData.getCharStacks(player))
                + de.jakob.lotm.addons.characteristics.NeighborCharacteristics.weight(player));
        if (weight <= 0f) return 0f;
        int anchors = de.jakob.lotm.addons.rituals.Believers.count(player);
        float relief = Math.min(1f, anchors / 100f);
        // o peso sozinho não enche a barra: chegar lá é o crescimento com o tempo (ou a sobrecarga)
        return Math.min(0.9f, weight * (1f - relief));
    }

    /** Quanto as características acumuladas pesam: cada cópia extra, mais quanto mais alta a Sequência dela */
    public static float stackWeight(int[] stacks) {
        if (stacks == null) return 0f;
        float total = 0f;
        for (int seq = 0; seq < stacks.length; seq++) if (stacks[seq] > 0) total += stacks[seq] * (0.04f + 0.02f * (9 - Math.min(9, seq)));
        return total;
    }

    /** Quanto a barra sobe por dia de jogo (0 a 1), pelo tempo */
    public static float dailyGrowth(LivingEntity entity) {
        return dailyGrowth(BeyonderData.getSequence(entity), BeyonderData.getCharStacks(entity));
    }

    public static float dailyGrowth(int seq, int[] stacks) {
        return DailyCorruption.dailyGrowth(seq) / 100f;
    }
}
