package de.jakob.lotm.beyonders.characteristic_passing;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.ModAttachments;
import de.jakob.lotm.beyonders.permanentWounds.Wounds;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItem;
import de.jakob.lotm.beyonders.potions.BeyonderCharacteristicItemHandler;
import de.jakob.lotm.beyonders.sefirah.SefirahHandler;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.CharacteristicPassingPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.Config;
import de.jakob.lotm.util.PlayableMythicalCreatures;
import de.jakob.lotm.util.helper.AbilityUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class CharacteristicPassing {
    private static final String CHARGE = "lotmcraft_passing_charge";
    private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};

    private record Request(UUID from, int until) {
    }

    private static final class Duel {
        final UUID[] players;
        final long seed;
        final float[] rhythm = {-1f, -1f};
        final int[] snake = {-1, -1};
        final float[] memory = {0f, 0f};
        final float[] puzzle = {0f, 0f};
        final float[] maze = {0f, 0f};
        final int[] progress = new int[2];
        final int[] phaseStart = new int[2];
        final int[] board = new int[9];
        final float[] points = new float[2];
        int stage = 0;
        int turn = 0;
        int tictactoe = -2;
        int winner = -1;
        int deadline;

        Duel(UUID first, UUID second, long seed, int deadline) {
            this.players = new UUID[]{first, second};
            this.seed = seed;
            this.deadline = deadline;
        }

        int index(UUID id) {
            return players[0].equals(id) ? 0 : 1;
        }
    }

    private static final Map<UUID, Request> REQUESTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Duel> DUELS = new ConcurrentHashMap<>();

    private CharacteristicPassing() {
    }

    private static int now(MinecraftServer server) {
        return server.getTickCount();
    }

    private static ServerPlayer player(MinecraftServer server, UUID id) {
        return server.getPlayerList().getPlayer(id);
    }

    private static void send(ServerPlayer player, CompoundTag tag) {
        if (player != null) PacketHandler.sendToPlayer(player, new CharacteristicPassingPacket(tag));
    }

    private static CompoundTag kind(String kind) {
        CompoundTag tag = new CompoundTag();
        tag.putString("kind", kind);
        return tag;
    }

    public static Component request(ServerPlayer player) {
        if (!Config.ENABLE_CHARACTERISTIC_PASSING.get()) return Component.translatable("lotmcraft.characteristic_passing.disabled");
        if (DUELS.containsKey(player.getUUID())) return Component.translatable("lotmcraft.characteristic_passing.already");
        LivingEntity looked = AbilityUtil.getTargetEntity(player, 6, 1.5f);
        if (!(looked instanceof ServerPlayer target) || target == player) return Component.translatable("lotmcraft.characteristic_passing.no_target");
        if (DUELS.containsKey(target.getUUID())) return Component.translatable("lotmcraft.characteristic_passing.busy", target.getDisplayName());
        int now = now(player.server);
        Request pending = REQUESTS.get(player.getUUID());
        if (pending != null && pending.from().equals(target.getUUID()) && pending.until() >= now) {
            REQUESTS.remove(player.getUUID());
            start(target, player);
            return null;
        }
        REQUESTS.put(target.getUUID(), new Request(player.getUUID(), now + 600));
        target.sendSystemMessage(Component.translatable("lotmcraft.characteristic_passing.invite", player.getDisplayName()).withStyle(ChatFormatting.GOLD));
        AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.characteristic_passing.invited", target.getDisplayName()).withStyle(ChatFormatting.GRAY));
        return null;
    }

    private static void start(ServerPlayer first, ServerPlayer second) {
        Duel duel = new Duel(first.getUUID(), second.getUUID(), first.getRandom().nextLong(), now(first.server) + 20 * 240);
        DUELS.put(first.getUUID(), duel);
        DUELS.put(second.getUUID(), duel);
        Arrays.fill(duel.phaseStart, now(first.server));
        for (ServerPlayer player : new ServerPlayer[]{first, second}) {
            player.closeContainer();
            CompoundTag tag = kind("start");
            tag.putLong("seed", duel.seed);
            tag.putString("opponent", (player == first ? second : first).getGameProfile().getName());
            send(player, tag);
        }
    }

    public static void onAction(ServerPlayer player, CompoundTag tag) {
        String kind = tag.getString("kind");
        if (kind.equals("rebirth")) {
            acceptRebirth(player, tag);
            return;
        }
        Duel duel = DUELS.get(player.getUUID());
        if (duel == null) return;
        int index = duel.index(player.getUUID());
        switch (kind) {
            case "game" -> {
                int phase = duel.progress[index];
                if (duel.stage != 0 || phase >= 5 || tag.getInt("phase") != phase) return;
                int at = now(player.server);
                long elapsed = (at - duel.phaseStart[index]) * 50L;
                duel.phaseStart[index] = at;
                duel.progress[index] = phase + 1;
                long[] seeds = DuelGames.seeds(duel.seed);
                switch (phase) {
                    case 0 -> duel.rhythm[index] = DuelGames.rhythm(tag.getLongArray("inputs"), elapsed);
                    case 1 -> duel.snake[index] = DuelGames.snake(seeds[0], tag.getIntArray("inputs"), tag.getInt("steps"), elapsed);
                    case 2 -> duel.memory[index] = DuelGames.memory(seeds[1], tag.getIntArray("inputs"), elapsed);
                    case 3 -> duel.puzzle[index] = DuelGames.puzzle(seeds[2], tag.getIntArray("inputs"), elapsed);
                    default -> duel.maze[index] = DuelGames.maze(seeds[3], tag.getIntArray("inputs"), elapsed);
                }
                if (phase < 4) return;
                if (duel.progress[1 - index] >= 5) beginBoard(player.server, duel);
                else send(player, kind("waiting"));
            }
            case "move" -> {
                int cell = tag.getInt("cell");
                if (duel.stage != 1 || duel.turn != index || cell < 0 || cell > 8 || duel.board[cell] != 0) return;
                place(player.server, duel, index, cell);
            }
            case "choose" -> {
                if (duel.stage != 2 || duel.winner != index) return;
                choose(player.server, duel, tag.getInt("outcome"), tag.getInt("giver"), tag.getInt("type"));
            }
            case "forfeit" -> forfeit(player.server, duel, index);
            default -> {
            }
        }
    }

    private static void beginBoard(MinecraftServer server, Duel duel) {
        for (int i = 0; i < 2; i++) {
            if (duel.rhythm[i] < 0f) duel.rhythm[i] = 0f;
            if (duel.snake[i] < 0) duel.snake[i] = 0;
        }
        duel.stage = 1;
        duel.turn = new Random(duel.seed).nextInt(2);
        duel.deadline = now(server) + 400;
        sendBoard(server, duel);
    }

    private static void sendBoard(MinecraftServer server, Duel duel) {
        for (int i = 0; i < 2; i++) {
            CompoundTag tag = kind("board");
            tag.putIntArray("board", duel.board);
            tag.putInt("mark", i + 1);
            tag.putBoolean("turn", duel.stage == 1 && duel.turn == i);
            send(player(server, duel.players[i]), tag);
        }
    }

    private static int lineWinner(int[] board) {
        for (int[] line : LINES) {
            if (board[line[0]] != 0 && board[line[0]] == board[line[1]] && board[line[1]] == board[line[2]]) return board[line[0]] - 1;
        }
        for (int value : board) if (value == 0) return -2;
        return -1;
    }

    private static void place(MinecraftServer server, Duel duel, int index, int cell) {
        duel.board[cell] = index + 1;
        int result = lineWinner(duel.board);
        if (result == -2) {
            duel.turn = 1 - index;
            duel.deadline = now(server) + 400;
            sendBoard(server, duel);
            return;
        }
        duel.tictactoe = result;
        duel.stage = 2;
        sendBoard(server, duel);
        for (int i = 0; i < 2; i++) {
            duel.points[i] = (duel.rhythm[i] + duel.memory[i] + duel.puzzle[i] + duel.maze[i]) * 100f + duel.snake[i] * 10f + (result == i ? 100f : result == -1 ? 50f : 0f)
                    + demonessBonus(player(server, duel.players[i]));
        }
        if (duel.points[0] == duel.points[1]) duel.winner = new Random(duel.seed ^ cell).nextInt(2);
        else duel.winner = duel.points[0] > duel.points[1] ? 0 : 1;
        sendResult(server, duel, false);
    }

    private static float demonessBonus(ServerPlayer player) {
        if (player == null || !"demoness".equals(BeyonderData.getPathway(player))) return 0f;
        int sequence = BeyonderData.getSequence(player);
        return sequence > 6 ? 0f : 100f + 150f * (6 - sequence);
    }

    private static boolean eligible(ServerPlayer player) {
        return player != null && BeyonderData.isBeyonder(player) && !SefirahHandler.hasBorrowedForm(player) && BeyonderData.getSequence(player) <= 2;
    }

    private static boolean hasStack(ServerPlayer player, int sequence) {
        return sequence >= 1 && sequence <= 9 && BeyonderData.getCharStack(player, sequence) > 0;
    }

    private static int[] mythicalOptions(ServerPlayer player) {
        if (!eligible(player)) return new int[0];
        int[] candidates = switch (BeyonderData.getSequence(player)) {
            case 2 -> new int[]{4};
            case 1 -> new int[]{3};
            case 0 -> new int[]{1, 2, 3, 4};
            default -> new int[0];
        };
        return Arrays.stream(candidates).filter(sequence -> hasStack(player, sequence)).toArray();
    }

    private static boolean itemAvailable(ServerPlayer player) {
        return eligible(player) && hasStack(player, BeyonderData.getSequence(player))
                && BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(BeyonderData.getPathway(player), BeyonderData.getSequence(player)) != null;
    }

    private static boolean canGive(ServerPlayer player, int type) {
        return type < 0 ? itemAvailable(player) : contains(mythicalOptions(player), type);
    }

    private static CompoundTag giverOptions(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        boolean item = itemAvailable(player);
        int[] mythical = mythicalOptions(player);
        tag.putBoolean("can", item || mythical.length > 0);
        tag.putBoolean("item", item);
        tag.putIntArray("mythical", mythical);
        return tag;
    }

    private static void sendResult(MinecraftServer server, Duel duel, boolean forfeited) {
        duel.stage = 2;
        duel.deadline = now(server) + 20 * 120;
        for (int i = 0; i < 2; i++) {
            ServerPlayer player = player(server, duel.players[i]);
            CompoundTag tag = kind("result");
            tag.putBoolean("winner", duel.winner == i);
            tag.putBoolean("forfeited", forfeited);
            tag.putFloat("myPoints", duel.points[i]);
            tag.putFloat("theirPoints", duel.points[1 - i]);
            tag.putFloat("myRhythm", Math.max(0f, duel.rhythm[i]));
            tag.putFloat("theirRhythm", Math.max(0f, duel.rhythm[1 - i]));
            tag.putInt("mySnake", Math.max(0, duel.snake[i]));
            tag.putInt("theirSnake", Math.max(0, duel.snake[1 - i]));
            tag.putFloat("myMemory", duel.memory[i]);
            tag.putFloat("theirMemory", duel.memory[1 - i]);
            tag.putFloat("myPuzzle", duel.puzzle[i]);
            tag.putFloat("theirPuzzle", duel.puzzle[1 - i]);
            tag.putFloat("myMaze", duel.maze[i]);
            tag.putFloat("theirMaze", duel.maze[1 - i]);
            tag.putInt("tictactoe", duel.tictactoe == -2 ? -2 : duel.tictactoe == -1 ? -1 : duel.tictactoe == i ? 1 : 0);
            if (duel.winner == i) {
                tag.put("self", giverOptions(player));
                tag.putBoolean("canKill", canKill(player, player(server, duel.players[1 - i])));
                ServerPlayer loser = player(server, duel.players[1 - i]);
                tag.put("opponent", weaker(loser, player) ? new CompoundTag() : giverOptions(loser));
            }
            send(player, tag);
        }
    }

    private static void reward(ServerPlayer player, int outcome) {
        if (player == null) return;
        switch (outcome) {
            case 0 -> player.setHealth(player.getMaxHealth());
            case 1 -> {
                player.getData(ModAttachments.SANITY_COMPONENT).setSanityAndSync(1f, player);
                if (Wounds.enabled(player.level())) Wounds.update(player, data -> data.setMentalHealth(1f));
            }
            case 2 -> BeyonderData.setSpirituality(player, BeyonderData.getMaxSpirituality(player));
            default -> {
            }
        }
    }

    private static boolean weaker(ServerPlayer loser, ServerPlayer winner) {
        return loser == null || winner == null || BeyonderData.getSequence(loser) > BeyonderData.getSequence(winner);
    }

    private static boolean canKill(ServerPlayer killer, ServerPlayer target) {
        if (killer == null || target == null || !target.isAlive() || !"demoness".equals(BeyonderData.getPathway(killer))) return false;
        return BeyonderData.getSequence(target) > BeyonderData.getSequence(killer);
    }

    private static void choose(MinecraftServer server, Duel duel, int outcome, int giver, int type) {
        if (outcome < 0 || outcome > 3) return;
        ServerPlayer winner = player(server, duel.players[duel.winner]);
        ServerPlayer loser = player(server, duel.players[1 - duel.winner]);
        if (outcome == 3 && (giver == 1 || !canKill(winner, loser))) return;
        if (giver == 1 && weaker(loser, winner)) return;
        ServerPlayer giving = giver == 0 ? winner : giver == 1 ? loser : null;
        if (giving != null && !canGive(giving, type)) return;
        if (outcome == 3) {
            loser.hurt(winner.damageSources().playerAttack(winner), Float.MAX_VALUE);
            if (loser.isAlive()) loser.kill();
        }
        else {
            reward(winner, outcome);
            reward(loser, outcome);
        }
        if (giving != null) setCharge(giving, type);
        end(server, duel, giving == null ? "lotmcraft.characteristic_passing.end" : "lotmcraft.characteristic_passing.end_charge");
    }

    private static boolean contains(int[] values, int value) {
        for (int candidate : values) if (candidate == value) return true;
        return false;
    }

    private static void end(MinecraftServer server, Duel duel, String message) {
        for (UUID id : duel.players) {
            DUELS.remove(id, duel);
            CompoundTag tag = kind("end");
            tag.putString("message", message);
            send(player(server, id), tag);
        }
    }

    private static void forfeit(MinecraftServer server, Duel duel, int index) {
        if (duel.stage == 2) {
            if (duel.winner == index) end(server, duel, "lotmcraft.characteristic_passing.cancelled");
            return;
        }
        duel.winner = 1 - index;
        duel.tictactoe = -2;
        ServerPlayer leaving = player(server, duel.players[index]);
        CompoundTag tag = kind("end");
        tag.putString("message", "lotmcraft.characteristic_passing.forfeit_self");
        send(leaving, tag);
        sendResult(server, duel, true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        REQUESTS.remove(event.getEntity().getUUID());
        Duel duel = DUELS.get(event.getEntity().getUUID());
        if (duel == null || event.getEntity().getServer() == null) return;
        int index = duel.index(event.getEntity().getUUID());
        if (duel.stage == 2 && duel.winner != index) return;
        if (duel.stage == 2) {
            end(event.getEntity().getServer(), duel, "lotmcraft.characteristic_passing.cancelled");
            return;
        }
        forfeit(event.getEntity().getServer(), duel, index);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (DUELS.isEmpty()) return;
        int now = now(server);
        Set<Duel> duels = new HashSet<>(DUELS.values());
        for (Duel duel : duels) {
            if (duel.deadline > now) continue;
            switch (duel.stage) {
                case 0 -> beginBoard(server, duel);
                case 1 -> {
                    List<Integer> empty = new ArrayList<>();
                    for (int i = 0; i < 9; i++) if (duel.board[i] == 0) empty.add(i);
                    place(server, duel, duel.turn, empty.get(new Random(duel.seed ^ now).nextInt(empty.size())));
                }
                default -> end(server, duel, "lotmcraft.characteristic_passing.timeout");
            }
        }
    }

    private static CompoundTag charge(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return persisted.contains(CHARGE) ? persisted.getCompound(CHARGE) : null;
    }

    private static void clearCharge(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.remove(CHARGE);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static void setCharge(ServerPlayer player, int type) {
        CompoundTag charge = new CompoundTag();
        charge.putString("pathway", BeyonderData.getPathway(player));
        charge.putInt("sequence", BeyonderData.getSequence(player));
        charge.putInt("type", type);
        charge.putLong("until", player.server.overworld().getGameTime() + 3600);
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(CHARGE, charge);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        AbilityUtil.sendActionBar(player, Component.translatable(type < 0 ? "lotmcraft.characteristic_passing.charged_item" : "lotmcraft.characteristic_passing.charged_mythical", type)
                .withStyle(ChatFormatting.GOLD));
    }

    private static boolean validCharge(ServerPlayer giver, CompoundTag charge) {
        return charge.getLong("until") >= giver.server.overworld().getGameTime() && canGive(giver, charge.getInt("type")) && charge.getString("pathway").equals(BeyonderData.getPathway(giver)) && charge.getInt("sequence") == BeyonderData.getSequence(giver);
    }

    private static void consume(ServerPlayer giver, int type) {
        int sequence = type < 0 ? BeyonderData.getSequence(giver) : type;
        if (hasStack(giver, sequence)) BeyonderData.setCharStack(giver, BeyonderData.getCharStack(giver, sequence) - 1, sequence, true);
        clearCharge(giver);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        CompoundTag charge = charge(player);
        if (charge == null || charge.getLong("until") >= player.server.overworld().getGameTime()) return;
        clearCharge(player);
        AbilityUtil.sendActionBar(player, Component.translatable("lotmcraft.characteristic_passing.charge_expired").withColor(0xFF8C8672));
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof ServerPlayer giver) || !(event.getEntity() instanceof ServerPlayer receiver)) return;
        CompoundTag charge = charge(giver);
        if (charge == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!validCharge(giver, charge)) {
            clearCharge(giver);
            AbilityUtil.sendActionBar(receiver, Component.translatable("lotmcraft.characteristic_passing.charge_lost").withColor(0xFF5555));
            return;
        }
        int type = charge.getInt("type");
        if (type < 0) {
            BeyonderCharacteristicItem item = BeyonderCharacteristicItemHandler.selectCharacteristicOfPathwayAndSequence(charge.getString("pathway"), charge.getInt("sequence"));
            if (item == null) return;
            ItemStack stack = new ItemStack(item.asItem());
            consume(giver, -1);
            if (!receiver.getInventory().add(stack)) receiver.drop(stack, false);
            AbilityUtil.sendActionBar(receiver, Component.translatable("lotmcraft.characteristic_passing.received_item", giver.getDisplayName()).withColor(0xFFD9A94F));
            AbilityUtil.sendActionBar(giver, Component.translatable("lotmcraft.characteristic_passing.given", receiver.getDisplayName()).withColor(0xFFD9A94F));
            return;
        }
        CompoundTag tag = kind("rebirth");
        tag.putUUID("giver", giver.getUUID());
        tag.putString("giverName", giver.getGameProfile().getName());
        tag.putString("pathway", charge.getString("pathway"));
        tag.putInt("sequence", type);
        send(receiver, tag);
    }

    private static void acceptRebirth(ServerPlayer receiver, CompoundTag tag) {
        if (!tag.hasUUID("giver")) return;
        ServerPlayer giver = player(receiver.server, tag.getUUID("giver"));
        if (giver == null || giver == receiver || giver.level() != receiver.level() || giver.distanceTo(receiver) > 8) return;
        CompoundTag charge = charge(giver);
        if (charge == null || charge.getInt("type") < 0 || !validCharge(giver, charge)) {
            AbilityUtil.sendActionBar(receiver, Component.translatable("lotmcraft.characteristic_passing.charge_lost").withColor(0xFF5555));
            return;
        }
        if (!PlayableMythicalCreatures.rebirth(receiver, charge.getString("pathway"), charge.getInt("type"))) {
            AbilityUtil.sendActionBar(receiver, Component.translatable("lotmcraft.mythical_creature.failed").withColor(0xFF5555));
            return;
        }
        consume(giver, charge.getInt("type"));
        AbilityUtil.sendActionBar(giver, Component.translatable("lotmcraft.characteristic_passing.given", receiver.getDisplayName()).withColor(0xFFD9A94F));
    }
}
