package com.laialaodi.push2deposit;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.slf4j.Logger;

public class EventHandler {
  private static final Logger LOGGER = LogUtils.getLogger();

  @SubscribeEvent
  static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
    Level level = event.getLevel();
    if (level.isClientSide) { // 提前判断客户端返回
      return;
    }
    BlockPos blockPos = event.getPos();
    BlockState blockState = level.getBlockState(blockPos);

    if (blockState.getBlock() instanceof ChestBlock || blockState.getBlock() instanceof BarrelBlock) { // 检查是否为箱子
      BlockEntity blockEntity = level.getBlockEntity(blockPos);

      Container container;
      if (blockEntity instanceof ChestBlockEntity) {
        container = (ChestBlockEntity) blockEntity;
      } else {
        container = (BarrelBlockEntity) blockEntity;
      }
      ItemStack itemStack = event.getEntity().getMainHandItem();
      if (itemStack.isEmpty()) { // 为空则返回
        return;
      }

      event.setCanceled(true); // 阻止挖掘
      transferItemToChest(container, itemStack);
    }
  }

  private static void transferItemToChest(Container container, ItemStack itemStack) {
    ItemStack itemToTransfer = itemStack.copy();

    // 尝试将物品放入箱子
    for (int i = 0; i < container.getContainerSize(); i++) {
      ItemStack stackInSlot = container.getItem(i);

      // 如果槽位为空，直接放入
      if (stackInSlot.isEmpty()) {
        container.setItem(i, itemToTransfer);
        itemStack.setCount(0); // 清空玩家手中的物品
        return;
      }
      // 如果槽位中有相同类型的物品且可以堆叠
      else if (ItemStack.isSameItemSameComponents(stackInSlot, itemToTransfer) &&
               stackInSlot.getCount() < stackInSlot.getMaxStackSize()) {
        int transferAmount = Math.min(itemToTransfer.getCount(),
                                      stackInSlot.getMaxStackSize() - stackInSlot.getCount());

        stackInSlot.grow(transferAmount);
        itemToTransfer.shrink(transferAmount);
        container.setItem(i, stackInSlot);

        // 如果所有物品都已转移，退出循环
        if (itemToTransfer.isEmpty()) {
          itemStack.setCount(0);
          return;
        }
      }
    }

    // 更新玩家手中的物品数量
    itemStack.setCount(itemToTransfer.getCount());
  }
}
