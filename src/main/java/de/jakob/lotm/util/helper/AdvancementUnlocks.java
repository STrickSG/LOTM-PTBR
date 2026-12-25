package de.jakob.lotm.util.helper;

import de.jakob.lotm.LOTMCraft;
import de.jakob.lotm.beyonders.abilities.core.Ability;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbility;
import de.jakob.lotm.beyonders.abilities.core.PassiveAbilityHandler;
import de.jakob.lotm.beyonders.abilities.core.SelectableAbility;
import de.jakob.lotm.network.PacketHandler;
import de.jakob.lotm.network.packets.toClient.AdvancementUnlocksPacket;
import de.jakob.lotm.util.BeyonderData;
import de.jakob.lotm.util.scheduling.ServerScheduler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.server.level.ServerPlayer;

public final class AdvancementUnlocks {
   private static final int POPUP_DELAY_TICKS = 40;

   private AdvancementUnlocks() {
   }

   public static AdvancementUnlocks.Snapshot capture(ServerPlayer player) {
      int sequence = BeyonderData.getSequence(player);
      Set<String> abilities = new LinkedHashSet<>();
      Map<String, Set<String>> subAbilities = new HashMap<>();

      for (Ability ability : LOTMCraft.abilityHandler.getAllAbilitiesOrdered()) {
         if (!ability.getShouldBeHidden() && ability.hasAbility(player, true)) {
            abilities.add(ability.getId());
            if (ability instanceof SelectableAbility selectable) {
               subAbilities.put(ability.getId(), new LinkedHashSet<>(Arrays.asList(selectable.getSequenceDependantAbilityNames(player, sequence))));
            }
         }
      }

      Set<String> passives = new TreeSet<>();

      for (PassiveAbility passive : PassiveAbilityHandler.passiveAbilities) {
         passive.invalidateCache(player);
         if (passive.shouldApplyTo(player)) {
            passives.add(passive.getId());
         }
      }

      return new AdvancementUnlocks.Snapshot(abilities, passives, subAbilities);
   }

   public static void sendNew(ServerPlayer player, AdvancementUnlocks.Snapshot before) {
      AdvancementUnlocks.Snapshot after = capture(player);
      List<String> abilities = after.abilities().stream().filter(idx -> !before.abilities().contains(idx)).toList();
      List<String> passives = after.passives().stream().filter(idx -> !before.passives().contains(idx)).toList();
      List<String> subAbilities = new ArrayList<>();

      for (String id : after.abilities()) {
         Set<String> names = after.subAbilities().get(id);
         if (names != null) {
            Set<String> old = before.subAbilities().getOrDefault(id, Set.of());

            for (String name : names) {
               if (!old.contains(name)) {
                  subAbilities.add(id + "|" + name);
               }
            }
         }
      }

      if (!abilities.isEmpty() || !passives.isEmpty() || !subAbilities.isEmpty()) {
         AdvancementUnlocksPacket packet = new AdvancementUnlocksPacket(
            BeyonderData.getPathway(player), BeyonderData.getSequence(player), abilities, passives, subAbilities
         );
         ServerScheduler.scheduleDelayed(40, () -> {
            if (!player.hasDisconnected()) {
               PacketHandler.sendToPlayer(player, packet);
            }
         });
      }
   }

   public record Snapshot(Set<String> abilities, Set<String> passives, Map<String, Set<String>> subAbilities) {
   }
}
