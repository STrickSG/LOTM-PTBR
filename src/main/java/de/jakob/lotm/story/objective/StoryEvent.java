package de.jakob.lotm.story.objective;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public interface StoryEvent {

    ServerPlayer player();

    record Kill(ServerPlayer player, LivingEntity victim) implements StoryEvent {}

    record Interact(ServerPlayer player, Entity target) implements StoryEvent {}

    record Craft(ServerPlayer player, ItemStack result) implements StoryEvent {}

    record Mine(ServerPlayer player, BlockState state) implements StoryEvent {}

    record UseItem(ServerPlayer player, ItemStack stack) implements StoryEvent {}

    record Trigger(ServerPlayer player, String id, int amount) implements StoryEvent {}

    record Advancement(ServerPlayer player, ResourceLocation id) implements StoryEvent {}

    record UseAbility(ServerPlayer player, String abilityId) implements StoryEvent {}

    record InspectBlock(ServerPlayer player, net.minecraft.core.BlockPos pos, BlockState state) implements StoryEvent {}
}
