package de.jakob.lotm.beyonders.characteristic_passing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class DuelGames {
   public static final int RHYTHM_CIRCLES = 14;
   public static final long RHYTHM_INTRO = 1500L;
   public static final long RHYTHM_INTERVAL = 700L;
   public static final long RHYTHM_LATE = 250L;
   public static final long MISSED = Long.MAX_VALUE;
   public static final int SNAKE_COLUMNS = 24;
   public static final int SNAKE_ROWS = 15;
   public static final long SNAKE_INTRO = 1500L;
   public static final long SNAKE_STEP = 120L;
   public static final long SNAKE_DURATION = 30000L;
   public static final int MEMORY_SIZE = 4;
   public static final long MEMORY_INTRO = 1000L;
   public static final long MEMORY_LIMIT = 45000L;
   public static final long MEMORY_REVEAL = 700L;
   public static final int PUZZLE_SIZE = 3;
   public static final long PUZZLE_INTRO = 1000L;
   public static final long PUZZLE_LIMIT = 60000L;
   public static final int MAZE_COLUMNS = 17;
   public static final int MAZE_ROWS = 11;
   public static final long MAZE_INTRO = 1000L;
   public static final long MAZE_LIMIT = 45000L;
   public static final int[][] DIRECTIONS = new int[][]{{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
   private static final long END_DELAY = 800L;
   private static final long SLACK = 1500L;
   private static final long LATE_INPUT = 100L;
   private static final int MAX_INPUTS = 4000;

   private DuelGames() {
   }

   public static long[] seeds(long seed) {
      Random random = new Random(seed);

      for (int i = 0; i < 28; i++) {
         random.nextFloat();
      }

      return new long[]{random.nextLong(), random.nextLong(), random.nextLong(), random.nextLong()};
   }

   public static float hitScore(long delta) {
      long abs = Math.abs(delta);
      return abs <= 80L ? 1.0F : (abs <= 160L ? 0.66F : (abs <= 250L ? 0.33F : 0.0F));
   }

   public static float rhythm(long[] deltas, long phaseMs) {
      if (deltas.length != 14) {
         return 0.0F;
      } else if (phaseMs < 9750L) {
         return 0.0F;
      } else {
         float total = 0.0F;

         for (long delta : deltas) {
            if (delta != Long.MAX_VALUE && delta >= -400L) {
               total += hitScore(delta);
            }
         }

         return total / 14.0F;
      }
   }

   public static int direction(int dx, int dy) {
      for (int d = 0; d < 4; d++) {
         if (DIRECTIONS[d][0] == dx && DIRECTIONS[d][1] == dy) {
            return d;
         }
      }

      return -1;
   }

   private static boolean occupied(Deque<int[]> body, int x, int y) {
      for (int[] part : body) {
         if (part[0] == x && part[1] == y) {
            return true;
         }
      }

      return false;
   }

   public static int[] placeApple(Random random, Deque<int[]> body) {
      int x;
      int y;
      do {
         x = random.nextInt(24);
         y = random.nextInt(15);
      } while (occupied(body, x, y));

      return new int[]{x, y};
   }

   public static int snake(long seed, int[] turns, int steps, long phaseMs) {
      if (steps < 0 || steps > 250L || turns.length > 4000) {
         return 0;
      } else if (phaseMs < 1500L + steps * 120L + 800L - 1500L) {
         return 0;
      } else {
         Random random = new Random(seed);
         Deque<int[]> body = new ArrayDeque<>();

         for (int i = 0; i < 3; i++) {
            body.addFirst(new int[]{4 + i, 7});
         }

         int[] apple = placeApple(random, body);
         int dir = 1;
         int apples = 0;
         int turn = 0;

         for (int step = 0; step < steps; step++) {
            while (turn + 1 < turns.length && turns[turn] < step) {
               turn += 2;
            }

            if (turn + 1 < turns.length && turns[turn] == step) {
               int next = turns[turn + 1];
               if (next >= 0 && next < 4 && next != (dir + 2) % 4) {
                  dir = next;
               }

               turn += 2;
            }

            int[] head = body.peekFirst();
            int x = head[0] + DIRECTIONS[dir][0];
            int y = head[1] + DIRECTIONS[dir][1];
            boolean eating = x == apple[0] && y == apple[1];
            if (!eating) {
               body.pollLast();
            }

            if (x < 0 || y < 0 || x >= 24 || y >= 15 || occupied(body, x, y)) {
               break;
            }

            body.addFirst(new int[]{x, y});
            if (eating) {
               apples++;
               if (body.size() >= 360) {
                  break;
               }

               apple = placeApple(random, body);
            }
         }

         return apples;
      }
   }

   public static int[] memoryDeck(Random random) {
      List<Integer> deck = new ArrayList<>();

      for (int i = 0; i < 8; i++) {
         deck.add(i);
         deck.add(i);
      }

      Collections.shuffle(deck, random);
      int[] cards = new int[deck.size()];

      for (int i = 0; i < cards.length; i++) {
         cards[i] = deck.get(i);
      }

      return cards;
   }

   public static float memory(long seed, int[] clicks, long phaseMs) {
      if (clicks.length > 4000) {
         return 0.0F;
      } else {
         int[] cards = memoryDeck(new Random(seed));
         boolean[] matched = new boolean[cards.length];
         long latest = phaseMs - 1000L + 1500L;
         int first = -1;
         long mismatchAt = -1L;
         int pairs = 0;
         long last = 0L;

         for (int i = 0; i + 1 < clicks.length && pairs < cards.length / 2; i += 2) {
            int index = clicks[i];
            long at = clicks[i + 1];
            if (index >= 0 && index < cards.length && at >= last && at <= 45100L && at <= latest) {
               if (mismatchAt >= 0L) {
                  if (at - mismatchAt < 700L) {
                     continue;
                  }

                  first = -1;
                  mismatchAt = -1L;
               }

               if (!matched[index] && index != first) {
                  last = at;
                  if (first < 0) {
                     first = index;
                  } else if (cards[first] == cards[index]) {
                     matched[first] = true;
                     matched[index] = true;
                     pairs++;
                     first = -1;
                  } else {
                     mismatchAt = at;
                  }
               }
            }
         }

         return (float)pairs / (cards.length / 2);
      }
   }

   public static List<Integer> puzzleNeighbours(int index) {
      List<Integer> result = new ArrayList<>();
      int row = index / 3;
      int column = index % 3;
      if (row > 0) {
         result.add(index - 3);
      }

      if (row < 2) {
         result.add(index + 3);
      }

      if (column > 0) {
         result.add(index - 1);
      }

      if (column < 2) {
         result.add(index + 1);
      }

      return result;
   }

   public static boolean puzzleSolved(int[] tiles) {
      for (int i = 0; i < tiles.length - 1; i++) {
         if (tiles[i] != i + 1) {
            return false;
         }
      }

      return true;
   }

   private static int emptyIndex(int[] tiles) {
      for (int i = 0; i < tiles.length; i++) {
         if (tiles[i] == 0) {
            return i;
         }
      }

      return -1;
   }

   public static int[] puzzleTiles(Random random) {
      int[] tiles = new int[9];

      for (int i = 0; i < tiles.length; i++) {
         tiles[i] = (i + 1) % tiles.length;
      }

      int empty = tiles.length - 1;
      int previous = -1;

      for (int step = 0; step < 80 || puzzleSolved(tiles); step++) {
         List<Integer> options = new ArrayList<>();

         for (int neighbour : puzzleNeighbours(empty)) {
            if (neighbour != previous) {
               options.add(neighbour);
            }
         }

         int next = options.get(random.nextInt(options.size()));
         tiles[empty] = tiles[next];
         tiles[next] = 0;
         previous = empty;
         empty = next;
      }

      return tiles;
   }

   private static float timedScore(long solvedIn, long limit) {
      return 0.5F + 0.5F * Math.max(0.0F, 1.0F - (float)solvedIn / (float)limit);
   }

   public static float puzzle(long seed, int[] moves, long phaseMs) {
      if (moves.length > 4000) {
         return 0.0F;
      } else {
         int[] tiles = puzzleTiles(new Random(seed));
         long latest = phaseMs - 1000L + 1500L;
         long last = 0L;

         for (int i = 0; i + 1 < moves.length; i += 2) {
            int index = moves[i];
            long at = moves[i + 1];
            if (index >= 0 && index < tiles.length && at >= last && at <= 60100L && at <= latest) {
               int empty = emptyIndex(tiles);
               if (puzzleNeighbours(empty).contains(index)) {
                  last = at;
                  tiles[empty] = tiles[index];
                  tiles[index] = 0;
                  if (puzzleSolved(tiles)) {
                     return timedScore(Math.max(at, phaseMs - 1000L - 800L - 1500L), 60000L);
                  }
               }
            }
         }

         int correct = 0;

         for (int ix = 0; ix < tiles.length - 1; ix++) {
            if (tiles[ix] == ix + 1) {
               correct++;
            }
         }

         return 0.4F * correct / (tiles.length - 1);
      }
   }

   public static boolean[][] mazeWalls(Random random) {
      boolean[][] walls = new boolean[187][4];

      for (boolean[] cell : walls) {
         Arrays.fill(cell, true);
      }

      boolean[] visited = new boolean[187];
      Deque<Integer> stack = new ArrayDeque<>();
      stack.push(0);
      visited[0] = true;

      while (!stack.isEmpty()) {
         int current = stack.peek();
         List<Integer> options = new ArrayList<>();

         for (int d = 0; d < 4; d++) {
            int nx = current % 17 + DIRECTIONS[d][0];
            int ny = current / 17 + DIRECTIONS[d][1];
            if (nx >= 0 && ny >= 0 && nx < 17 && ny < 11 && !visited[ny * 17 + nx]) {
               options.add(d);
            }
         }

         if (options.isEmpty()) {
            stack.pop();
         } else {
            Collections.shuffle(options, random);
            int dx = options.get(0);
            int next = (current / 17 + DIRECTIONS[dx][1]) * 17 + current % 17 + DIRECTIONS[dx][0];
            walls[current][dx] = false;
            walls[next][(dx + 2) % 4] = false;
            visited[next] = true;
            stack.push(next);
         }
      }

      return walls;
   }

   public static int[] mazeDistance(boolean[][] walls) {
      int[] distance = new int[187];
      Arrays.fill(distance, -1);
      Deque<Integer> queue = new ArrayDeque<>();
      int exit = 186;
      distance[exit] = 0;
      queue.add(exit);

      while (!queue.isEmpty()) {
         int current = queue.poll();

         for (int d = 0; d < 4; d++) {
            if (!walls[current][d]) {
               int next = (current / 17 + DIRECTIONS[d][1]) * 17 + current % 17 + DIRECTIONS[d][0];
               if (distance[next] < 0) {
                  distance[next] = distance[current] + 1;
                  queue.add(next);
               }
            }
         }
      }

      return distance;
   }

   public static float maze(long seed, int[] moves, long phaseMs) {
      if (moves.length > 4000) {
         return 0.0F;
      } else {
         boolean[][] walls = mazeWalls(new Random(seed));
         int[] distance = mazeDistance(walls);
         long latest = phaseMs - 1000L + 1500L;
         int x = 0;
         int y = 0;
         long last = 0L;

         for (int i = 0; i + 1 < moves.length; i += 2) {
            int d = moves[i];
            long at = moves[i + 1];
            if (d >= 0 && d <= 3 && at >= last && at <= 45100L && at <= latest && !walls[y * 17 + x][d]) {
               last = at;
               x += DIRECTIONS[d][0];
               y += DIRECTIONS[d][1];
               if (x == 16 && y == 10) {
                  return timedScore(Math.max(at, phaseMs - 1000L - 800L - 1500L), 45000L);
               }
            }
         }

         int total = distance[0];
         return total <= 0 ? 0.0F : 0.4F * (1.0F - (float)distance[y * 17 + x] / total);
      }
   }
}
