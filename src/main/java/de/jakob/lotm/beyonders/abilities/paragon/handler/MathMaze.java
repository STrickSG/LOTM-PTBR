package de.jakob.lotm.beyonders.abilities.paragon.handler;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.attachments.DreamMazeData;
import de.jakob.lotm.dimension.DreamMazeEventHandler;
import de.jakob.lotm.dimension.ModDimensions;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.MathMazePacket;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleUnaryOperator;

@EventBusSubscriber(modid = LOTMCraft.MOD_ID)
public final class MathMaze {
    private static final String KEY = "lotmcraft_math_maze";
    private static final String[] SUPERSCRIPTS = {"⁰", "¹", "²", "³", "⁴", "⁵"};

    private record Problem(String text, double answer) {
    }

    private static final Map<UUID, List<Problem>> PROBLEMS = new ConcurrentHashMap<>();

    private MathMaze() {
    }

    public static boolean trapped(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
    }

    private static void setTrapped(Player player, boolean trapped) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (trapped) persisted.putBoolean(KEY, true);
        else persisted.remove(KEY);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static boolean free(ServerPlayer player) {
        if (!trapped(player)) return false;
        PROBLEMS.remove(player.getUUID());
        setTrapped(player, false);
        PacketHandler.sendToPlayer(player, new MathMazePacket(List.of(), 0));
        return true;
    }

    public static void trap(ServerPlayer player) {
        setTrapped(player, true);
        send(player, -1);
    }

    private static void send(ServerPlayer player, int correct) {
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < 5; i++) problems.add(generate(player.getRandom()));
        PROBLEMS.put(player.getUUID(), problems);
        PacketHandler.sendToPlayer(player, new MathMazePacket(problems.stream().map(Problem::text).toList(), correct));
    }

    public static void answer(ServerPlayer player, List<String> answers) {
        List<Problem> problems = PROBLEMS.get(player.getUUID());
        if (problems == null || !trapped(player) || answers.size() != problems.size()) return;
        int correct = 0;
        for (int i = 0; i < problems.size(); i++) {
            String answer = answers.get(i);
            if (answer.length() > 64) continue;
            Double value = evaluate(answer);
            double expected = problems.get(i).answer();
            if (value != null && Math.abs(value - expected) <= 0.01 * Math.max(1, Math.abs(expected))) correct++;
        }
        if (correct < problems.size()) {
            send(player, correct);
            return;
        }
        PROBLEMS.remove(player.getUUID());
        setTrapped(player, false);
        PacketHandler.sendToPlayer(player, new MathMazePacket(List.of(), problems.size()));
        DreamMazeData data = DreamMazeData.get(player.server);
        if (data.isOccupant(player.getUUID())) DreamMazeEventHandler.ejectPlayer(player, player.server, data);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !trapped(player)) return;
        ServerScheduler.scheduleDelayed(40, () -> {
            if (!player.hasDisconnected() && trapped(player)) send(player, -1);
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PROBLEMS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !trapped(player)) return;
        if (player.level().dimension().equals(ModDimensions.DREAM_MAZE_DIMENSION_KEY) && DreamMazeData.get(player.server).isOccupant(player.getUUID())) return;
        setTrapped(player, false);
        PROBLEMS.remove(player.getUUID());
        PacketHandler.sendToPlayer(player, new MathMazePacket(List.of(), 0));
    }

    private static double integrate(DoubleUnaryOperator f, double a, double b) {
        int n = 4000;
        double h = (b - a) / n;
        double sum = f.applyAsDouble(a) + f.applyAsDouble(b);
        for (int i = 1; i < n; i++) sum += f.applyAsDouble(a + i * h) * (i % 2 == 0 ? 2 : 4);
        return sum * h / 3;
    }

    private static String power(String base, int exponent) {
        return exponent == 1 ? base : base + SUPERSCRIPTS[exponent];
    }

    private static String coefficient(int value) {
        return value == 1 ? "" : String.valueOf(value);
    }

    private static double derive(DoubleUnaryOperator f, double x) {
        double h = 1e-5;
        return (f.applyAsDouble(x + h) - f.applyAsDouble(x - h)) / (2 * h);
    }

    private static Problem derivative(String function, String point, DoubleUnaryOperator f, double x) {
        return new Problem("d/dx [ " + function + " ] at x = " + point, derive(f, x));
    }

    private static Problem generate(RandomSource random) {
        return random.nextBoolean() ? generateIntegral(random) : generateDerivative(random);
    }

    private static Problem generateDerivative(RandomSource random) {
        switch (random.nextInt(19)) {
            case 0 -> {
                int n = 2 + random.nextInt(2);
                int k = 1 + random.nextInt(2);
                return derivative(power("x", n) + " · eˣ", String.valueOf(k), x -> Math.pow(x, n) * Math.exp(x), k);
            }
            case 1 -> {
                int m = 1 + random.nextInt(3);
                return derivative("x² · sin(" + coefficient(m) + "x)", "π", x -> x * x * Math.sin(m * x), Math.PI);
            }
            case 2 -> {
                int n = 1 + random.nextInt(4);
                int m = 1 + random.nextInt(4);
                return derivative(power("sin", n) + "(x) · " + power("cos", m) + "(x)", "π/6",
                        x -> Math.pow(Math.sin(x), n) * Math.pow(Math.cos(x), m), Math.PI / 6);
            }
            case 3 -> {
                int n = 1 + random.nextInt(3);
                int a = 2 + random.nextInt(3);
                return derivative(power("x", n) + " · ln(x)", String.valueOf(a), x -> Math.pow(x, n) * Math.log(x), a);
            }
            case 4 -> {
                int a = 1 + random.nextInt(4);
                int b = 1 + random.nextInt(5);
                return derivative("x / (x² + " + b + ")", String.valueOf(a), x -> x / (x * x + b), a);
            }
            case 5 -> {
                int b = 1 + random.nextInt(3);
                int c = 1 + random.nextInt(3);
                return derivative("e^(" + coefficient(b) + "x) · cos(" + coefficient(c) + "x)", "π/2", x -> Math.exp(b * x) * Math.cos(c * x), Math.PI / 2);
            }
            case 6 -> {
                int a = 1 + random.nextInt(3);
                int c = a + 2 + random.nextInt(4);
                return derivative("ln((x − " + a + ") / (x + " + a + "))", String.valueOf(c), x -> Math.log((x - a) / (x + a)), c);
            }
            case 7 -> {
                int a = 1 + random.nextInt(4);
                int b = 1 + random.nextInt(5);
                return derivative("x · √(x² + " + b + ")", String.valueOf(a), x -> x * Math.sqrt(x * x + b), a);
            }
            case 8 -> {
                int m = 1 + random.nextInt(3);
                return derivative("x · sin²(" + coefficient(m) + "x)", "π/3", x -> x * Math.pow(Math.sin(m * x), 2), Math.PI / 3);
            }
            case 9 -> {
                int b = 1 + random.nextInt(4);
                int a = 1 + random.nextInt(5);
                return derivative("arctan(x / " + b + ")", String.valueOf(a), x -> Math.atan(x / b), a);
            }
            case 10 -> {
                int n = 1 + random.nextInt(4);
                return derivative(power("x", n) + " · √(1 − x²)", "1/2", x -> Math.pow(x, n) * Math.sqrt(1 - x * x), 0.5);
            }
            case 11 -> {
                int n = 2 + random.nextInt(3);
                return derivative(power("ln", n) + "(x)", "e", x -> Math.pow(Math.log(x), n), Math.E);
            }
            case 12 -> {
                int c = 1 + random.nextInt(3);
                return derivative("eˣ · sin(" + coefficient(c) + "x)", "π/4", x -> Math.exp(x) * Math.sin(c * x), Math.PI / 4);
            }
            case 13 -> {
                int a = 1 + random.nextInt(3);
                return derivative("x³ · e^(−x²)", String.valueOf(a), x -> x * x * x * Math.exp(-x * x), a);
            }
            case 14 -> {
                int n = 1 + random.nextInt(3);
                return derivative(power("x", n) + " · arctan(x)", "1", x -> Math.pow(x, n) * Math.atan(x), 1);
            }
            case 15 -> {
                int n = 2 + random.nextInt(3);
                return derivative(power("tan", n) + "(x)", "π/4", x -> Math.pow(Math.tan(x), n), Math.PI / 4);
            }
            case 16 -> {
                int a = 3 + random.nextInt(6);
                return derivative("ln(ln(x))", String.valueOf(a), x -> Math.log(Math.log(x)), a);
            }
            case 17 -> {
                int a = 1 + random.nextInt(4);
                int b = 1 + random.nextInt(3);
                return derivative("(x² + " + b + ") / (x + 1)", String.valueOf(a), x -> (x * x + b) / (x + 1), a);
            }
            default -> {
                int n = 1 + random.nextInt(3);
                int a = 1 + random.nextInt(3);
                return derivative(power("x", n) + " · e^(−x)", String.valueOf(a), x -> Math.pow(x, n) * Math.exp(-x), a);
            }
        }
    }

    private static Problem generateIntegral(RandomSource random) {
        switch (random.nextInt(19)) {
            case 0 -> {
                int n = 2 + random.nextInt(2);
                int k = 1 + random.nextInt(2);
                return new Problem("∫[0, " + k + "] " + power("x", n) + " · eˣ dx", integrate(x -> Math.pow(x, n) * Math.exp(x), 0, k));
            }
            case 1 -> {
                int m = 1 + random.nextInt(3);
                return new Problem("∫[0, π] x² · sin(" + coefficient(m) + "x) dx", integrate(x -> x * x * Math.sin(m * x), 0, Math.PI));
            }
            case 2 -> {
                int n = 1 + random.nextInt(4);
                int m = 1 + random.nextInt(4);
                return new Problem("∫[0, π/2] " + power("sin", n) + "(x) · " + power("cos", m) + "(x) dx",
                        integrate(x -> Math.pow(Math.sin(x), n) * Math.pow(Math.cos(x), m), 0, Math.PI / 2));
            }
            case 3 -> {
                int n = 1 + random.nextInt(3);
                int a = 2 + random.nextInt(3);
                return new Problem("∫[1, " + a + "] " + power("x", n) + " · ln(x) dx", integrate(x -> Math.pow(x, n) * Math.log(x), 1, a));
            }
            case 4 -> {
                int a = 1 + random.nextInt(4);
                int b = 1 + random.nextInt(5);
                return new Problem("∫[0, " + a + "] x / (x² + " + b + ") dx", integrate(x -> x / (x * x + b), 0, a));
            }
            case 5 -> {
                int b = 1 + random.nextInt(3);
                int c = 1 + random.nextInt(3);
                return new Problem("∫[0, π] e^(" + coefficient(b) + "x) · cos(" + coefficient(c) + "x) dx", integrate(x -> Math.exp(b * x) * Math.cos(c * x), 0, Math.PI));
            }
            case 6 -> {
                int a = 1 + random.nextInt(3);
                int c = a + 2 + random.nextInt(4);
                return new Problem("∫[" + (a + 1) + ", " + c + "] 1 / ((x − " + a + ")(x + " + a + ")) dx", integrate(x -> 1 / ((x - a) * (x + a)), a + 1, c));
            }
            case 7 -> {
                int a = 1 + random.nextInt(4);
                int b = 1 + random.nextInt(5);
                return new Problem("∫[0, " + a + "] x · √(x² + " + b + ") dx", integrate(x -> x * Math.sqrt(x * x + b), 0, a));
            }
            case 8 -> {
                int m = 1 + random.nextInt(3);
                return new Problem("∫[0, π] x · sin²(" + coefficient(m) + "x) dx", integrate(x -> x * Math.pow(Math.sin(m * x), 2), 0, Math.PI));
            }
            case 9 -> {
                int b = 1 + random.nextInt(4);
                int a = 1 + random.nextInt(5);
                return new Problem("∫[0, " + a + "] 1 / (x² + " + b * b + ") dx", integrate(x -> 1 / (x * x + b * b), 0, a));
            }
            case 10 -> {
                int n = 1 + random.nextInt(4);
                return new Problem("∫[0, 1] " + power("x", n) + " · √(1 − x²) dx", integrate(x -> Math.pow(x, n) * Math.sqrt(Math.max(0, 1 - x * x)), 0, 1));
            }
            case 11 -> {
                int n = 2 + random.nextInt(3);
                return new Problem("∫[1, e] " + power("ln", n) + "(x) dx", integrate(x -> Math.pow(Math.log(x), n), 1, Math.E));
            }
            case 12 -> {
                int c = 1 + random.nextInt(3);
                return new Problem("∫[0, π/2] eˣ · sin(" + coefficient(c) + "x) dx", integrate(x -> Math.exp(x) * Math.sin(c * x), 0, Math.PI / 2));
            }
            case 13 -> {
                int a = 1 + random.nextInt(3);
                return new Problem("∫[0, " + a + "] x³ · e^(−x²) dx", integrate(x -> x * x * x * Math.exp(-x * x), 0, a));
            }
            case 14 -> {
                int n = random.nextInt(3);
                String factor = n == 0 ? "" : power("x", n) + " · ";
                return new Problem("∫[0, 1] " + factor + "arctan(x) dx", integrate(x -> Math.pow(x, n) * Math.atan(x), 0, 1));
            }
            case 15 -> {
                int n = 2 + random.nextInt(3);
                return new Problem("∫[0, π/4] " + power("tan", n) + "(x) dx", integrate(x -> Math.pow(Math.tan(x), n), 0, Math.PI / 4));
            }
            case 16 -> {
                int a = 3 + random.nextInt(6);
                return new Problem("∫[2, " + a + "] 1 / (x · ln(x)) dx", integrate(x -> 1 / (x * Math.log(x)), 2, a));
            }
            case 17 -> {
                int a = 1 + random.nextInt(4);
                int b = 1 + random.nextInt(3);
                return new Problem("∫[0, " + a + "] (x² + " + b + ") / (x + 1) dx", integrate(x -> (x * x + b) / (x + 1), 0, a));
            }
            default -> {
                int n = 1 + random.nextInt(3);
                int a = 1 + random.nextInt(3);
                return new Problem("∫[0, " + a + "] " + power("x", n) + " · e^(−x) dx", integrate(x -> Math.pow(x, n) * Math.exp(-x), 0, a));
            }
        }
    }

    public static Double evaluate(String input) {
        try {
            Parser parser = new Parser(input.toLowerCase(Locale.ROOT).replace(" ", "").replace(",", ".").replace("π", "pi").replace("−", "-").replace("√", "sqrt").replace("·", "*").replace("×", "*"));
            double value = parser.expression();
            if (parser.position != parser.text.length() || Double.isNaN(value) || Double.isInfinite(value)) return null;
            return value;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static final class Parser {
        private final String text;
        private int position = 0;

        private Parser(String text) {
            this.text = text;
        }

        private static boolean startsPrimary(char character) {
            return Character.isDigit(character) || character == '.' || character == '(' || Character.isLetter(character);
        }

        private boolean eat(char character) {
            if (position < text.length() && text.charAt(position) == character) {
                position++;
                return true;
            }
            return false;
        }

        private double expression() {
            double value = term();
            while (true) {
                if (eat('+')) value += term();
                else if (eat('-')) value -= term();
                else return value;
            }
        }

        private double term() {
            double value = factor();
            while (true) {
                if (eat('*')) value *= factor();
                else if (eat('/')) value /= factor();
                else if (position < text.length() && startsPrimary(text.charAt(position))) value *= factor();
                else return value;
            }
        }

        private double factor() {
            if (eat('+')) return factor();
            if (eat('-')) return -factor();
            double value = primary();
            if (eat('^')) value = Math.pow(value, factor());
            return value;
        }

        private double primary() {
            if (eat('(')) {
                double value = expression();
                if (!eat(')')) throw new IllegalArgumentException();
                return value;
            }
            int start = position;
            if (position < text.length() && (Character.isDigit(text.charAt(position)) || text.charAt(position) == '.')) {
                while (position < text.length() && (Character.isDigit(text.charAt(position)) || text.charAt(position) == '.')) position++;
                return Double.parseDouble(text.substring(start, position));
            }
            while (position < text.length() && Character.isLetter(text.charAt(position))) position++;
            String name = text.substring(start, position);
            return switch (name) {
                case "pi" -> Math.PI;
                case "e" -> Math.E;
                case "ln" -> Math.log(primary());
                case "sqrt" -> Math.sqrt(primary());
                case "sin" -> Math.sin(primary());
                case "cos" -> Math.cos(primary());
                case "tan" -> Math.tan(primary());
                case "atan", "arctan" -> Math.atan(primary());
                case "exp" -> Math.exp(primary());
                default -> throw new IllegalArgumentException();
            };
        }
    }
}
