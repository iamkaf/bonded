package com.iamkaf.bonded.block;

import com.iamkaf.amber.api.functions.v1.ItemFunctions;
import com.iamkaf.amber.api.functions.v1.PlayerFunctions;
import com.iamkaf.bonded.Bonded;
import com.iamkaf.bonded.advancement.BondedAdvancements;
import com.iamkaf.bonded.api.event.BondEvent;
import com.iamkaf.bonded.component.ItemLevelContainer;
import com.iamkaf.bonded.loot.ScrapDrops;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

public class ToolBenchBlock extends Block {
    public ToolBenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=1.21.2
    protected @NotNull InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
    //? if <1.21.2
    /*protected @NotNull net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,*/
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide() && hand.equals(InteractionHand.MAIN_HAND) && !Bonded.CONFIG.enableUpgrading.get()) {
            PlayerFunctions.sendActionBarMessage(
                    player,
                    Component.translatable("bonded.tool_bench.disabled").withStyle(ChatFormatting.RED)
            );
            return BenchInteraction.handledByServer();
        }

        if (!shouldHandle(level, player, hand)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        ItemStack handItem = Bonded.GEAR.initComponent(player.getMainHandItem());

        var leveler = Bonded.GEAR.getLeveler(handItem);
        if (leveler == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        if (!Bonded.GEAR.hasEnoughLevelsToUpgrade(handItem)) {
            errorFeedback(
                    level,
                    player,
                    Component.translatable("bonded.tool_bench.item_not_max_level")
                            .withStyle(ChatFormatting.RED)
            );
            return BenchInteraction.handledByServer();
        }

        Ingredient upgradeMaterial = leveler.getUpgradeMaterial(handItem, level);

        if (upgradeMaterial == null || !leveler.isUpgradable(handItem)) {
            errorFeedback(level, player, Component.translatable("bonded.tool_bench.no_upgrade_path"));
            return BenchInteraction.handledByServer();
        }

        boolean hasIngredient = ItemFunctions.has(player.getInventory(), upgradeMaterial)
                || AdjacentBenchStorage.has(level, pos, upgradeMaterial::test);
        if (!hasIngredient) {
            errorFeedback(
                    level,
                    player,
                    Component.translatable("bonded.tool_bench.missing_ingredient")
                            .withStyle(ChatFormatting.RED)
            );
            return BenchInteraction.handledByServer();
        }

        ItemStack oldGear = handItem.copy();
        ItemLevelContainer component = handItem.get(com.iamkaf.bonded.registry.DataComponents.ITEM_LEVEL_CONTAINER.get());
        var upgraded = leveler.transmuteUpgrade(handItem);

        if (upgraded == null || upgraded.isEmpty()) {
            return BenchInteraction.handledByServer();
        }

        Optional<AdjacentBenchStorage.ConsumedStorageItem> consumedStorageItem = Optional.empty();
        Optional<ItemStack> consumedIngredient = consumeUpgradeIngredient(player, upgradeMaterial);
        if (consumedIngredient.isEmpty()) {
            consumedStorageItem = AdjacentBenchStorage.consume(level, pos, upgradeMaterial::test);
            consumedIngredient = consumedStorageItem.map(AdjacentBenchStorage.ConsumedStorageItem::stack);
            if (consumedStorageItem.isEmpty()) {
                errorFeedback(
                        level,
                        player,
                        Component.translatable("bonded.tool_bench.missing_ingredient")
                                .withStyle(ChatFormatting.RED)
                );
                return BenchInteraction.handledByServer();
            }
        }

        handItem.shrink(1);
        player.setItemSlot(EquipmentSlot.MAINHAND, upgraded);
        BondEvent.ITEM_UPGRADED.invoker().upgrade(oldGear, upgraded, player, component, consumedIngredient.get());
        if (player instanceof ServerPlayer serverPlayer) {
            BondedAdvancements.grant(serverPlayer, BondedAdvancements.UPGRADE);
            BlockPos storagePos = consumedStorageItem
                    .map(AdjacentBenchStorage.ConsumedStorageItem::storagePos)
                    .orElse(null);
            BenchEffects.play(serverPlayer, pos, consumedIngredient.get(), storagePos);
        }
        ScrapDrops.dropFromUpgrade(level, player);
        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                // 26.4 groups block sounds into sets.
                //? if >=26.4 {
                /*SoundEvents.ANVIL.placeSound().orElseThrow().value(),
                *///?} else {
                SoundEvents.ANVIL_PLACE,
                //?}
                SoundSource.BLOCKS
        );
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.CLOUD,
                    pos.getX() + 0.5d,
                    pos.getY() + 1,
                    pos.getZ() + 0.5d,
                    12,
                    0.01d,
                    0.5d,
                    0.01d,
                    0.05d
            );
        }
        return BenchInteraction.succeeded();
    }

    private boolean shouldHandle(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()|| !hand.equals(InteractionHand.MAIN_HAND)) {
            return false;
        }

        if (!Bonded.CONFIG.enableUpgrading.get()) {
            return false;
        }

        var handItem = player.getMainHandItem();

        if (!Bonded.GEAR.isGear(handItem)) {
            return false;
        }

        return true;
    }

    private Optional<ItemStack> consumeUpgradeIngredient(Player player, Ingredient upgradeMaterial) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (upgradeMaterial.test(stack)) {
                ItemStack consumed = stack.copyWithCount(1);
                stack.shrink(1);
                return Optional.of(consumed);
            }
        }

        return Optional.empty();
    }

    private void errorFeedback(Level level, Player player, Component message) {
        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.CRAFTER_FAIL,
                SoundSource.PLAYERS
        );
        PlayerFunctions.sendActionBarMessage(player, message);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!Bonded.CONFIG.enableUpgrading.get()) {
            PlayerFunctions.sendActionBarMessage(
                    player,
                    Component.translatable("bonded.tool_bench.disabled").withStyle(ChatFormatting.RED)
            );
        }

        return InteractionResult.CONSUME;
    }
}
