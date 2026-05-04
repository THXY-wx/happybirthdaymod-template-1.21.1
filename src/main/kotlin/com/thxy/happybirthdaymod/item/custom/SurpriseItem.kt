package com.thxy.happybirthdaymod.item.custom

import it.unimi.dsi.fastutil.ints.IntList
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.projectile.FireworkRocketEntity
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.FireworkExplosion
import net.minecraft.world.item.component.Fireworks
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks

/**
 * 惊喜物品：右键点击蛋糕类方块时触发庆祝效果。
 * 效果包括：设置时间为夜晚、显示生日祝福标题、发射烟花以及掉落奖励物品。
 */
class SurpriseItem(properties: Properties) : Item(properties) {
    companion object {
        /**
         * 可触发惊喜效果的蛋糕类方块列表。
         * 包含基础蛋糕以及所有带有不同颜色蜡烛的蛋糕变体。
         */
        val CAKE_LIST = arrayListOf(
            Blocks.CAKE,
            Blocks.CANDLE_CAKE,
            Blocks.CYAN_CANDLE_CAKE,
            Blocks.RED_CANDLE_CAKE,
            Blocks.BLUE_CANDLE_CAKE,
            Blocks.BLACK_CANDLE_CAKE,
            Blocks.BROWN_CANDLE_CAKE,
            Blocks.GRAY_CANDLE_CAKE,
            Blocks.GREEN_CANDLE_CAKE,
            Blocks.LIGHT_BLUE_CANDLE_CAKE,
            Blocks.LIGHT_GRAY_CANDLE_CAKE,
            Blocks.LIME_CANDLE_CAKE,
            Blocks.MAGENTA_CANDLE_CAKE,
            Blocks.ORANGE_CANDLE_CAKE,
            Blocks.PINK_CANDLE_CAKE,
            Blocks.PURPLE_CANDLE_CAKE,
            Blocks.WHITE_CANDLE_CAKE,
            Blocks.YELLOW_CANDLE_CAKE
        )


        /**
         * 庆祝时掉落的奖励物品及其数量配置。
         * 列表中每个元素为 Pair<Item, Int>，分别代表物品类型和掉落堆叠数量。
         */
        val rewards = listOf(
            Items.NETHER_STAR to 64,          // 下界之星
            Items.DIAMOND to 5 * 64,          // 钻石
            Items.GOLD_INGOT to 10 * 64,      // 黄金
            Items.IRON_INGOT to 15 * 64,      // 铁
            Items.COPPER_INGOT to 20 * 64,    // 铜
            Items.NETHERITE_INGOT to 2 * 64,  // 下界合金
            Items.OBSIDIAN to 5 * 64          // 黑曜石
        )

    }

    /**
     * 当物品被用于方块上时的处理逻辑。
     *
     * @param context 使用上下文，包含玩家、世界、点击位置等信息。
     * @return 交互结果，表示操作是否成功。
     */
    override fun useOn(context: UseOnContext): InteractionResult {

        val level = context.level
        val blockStatic = level.getBlockState(context.clickedPos)
        val block = blockStatic.block
        val clickPos = context.clickedPos
        val serverPlayer = context.player as? ServerPlayer
        val spawnPos = clickPos.above(2)

        /*
         * 仅在服务端且目标方块为蛋糕类方块时执行庆祝逻辑：
         * 1. 将时间设置为午夜 (18000 tick)
         * 2. 向玩家发送生日祝福标题
         * 3. 生成烟花表演
         * 4. 掉落奖励物品
         * 5. 消耗当前物品
         */
        if (!context.level.isClientSide && block in CAKE_LIST) {
            if (level is ServerLevel) level.dayTime = 18000
            serverPlayer?.let { showTitle(it) }
            showFirework(level, clickPos)
            giveGift(level, spawnPos)
            context.itemInHand.shrink(1)
        }
        return super.useOn(context)
    }


    /**
     * 向指定玩家屏幕中央发送生日祝福标题和副标题。
     *
     * @param serverPlayer 接收标题消息的服务端玩家对象。
     */
    private fun showTitle(serverPlayer: ServerPlayer) = serverPlayer.let {
        val title = net.minecraft.network.chat.Component.literal("§6§l祝小颖生日快乐！")
        val subtitle = net.minecraft.network.chat.Component.literal("§b🎂🎉 天天开心 🎉🎂")

        /*
         * 配置标题动画参数：淡入时间、停留时间、淡出时间（单位：tick）。
         */
        val setTimePacket =
            net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(
                20,
                40,
                20
            )
        it.connection.send(setTimePacket)
        it.connection.send(
            net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(subtitle)
        )
        it.connection.send(
            net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(title)
        )
    }


    /**
     * 在指定位置生成并掉落配置好的奖励物品。
     *
     * @param level 当前世界实例。
     * @param spawnPos 物品生成的坐标位置。
     */
    private fun giveGift(level: Level, spawnPos: BlockPos) =
        rewards.forEach { (item, count) ->
            val itemStack = ItemStack(item, count)
            val itemEntity = ItemEntity(
                level,
                spawnPos.x + 0.5,
                spawnPos.y + 0.5,
                spawnPos.z + 0.5,
                itemStack
            )

            /*
             * 设置物品的初始运动矢量，使其向上并随机向四周散开。
             */
            itemEntity.setDeltaMovement(
                (Math.random() - 0.5) * 0.2,
                0.2,
                (Math.random() - 0.5) * 0.2
            )
            level.addFreshEntity(itemEntity)
        }


    /**
     * 在指定位置触发多轮烟花表演。
     *
     * @param level 当前世界实例。
     * @param clickPos 烟花生成的基准坐标。
     */
    private fun showFirework(level: Level, clickPos: BlockPos) {
        /*
         * 执行 4 轮每轮飞行时长不同的烟花发射，每轮生成 20 个具有不同飞行时长的烟花实体。
         */
        for (i in 0..3)
            repeat(20) {
                level.addFreshEntity(
                    createFireworkRocketEntity(
                        level,
                        clickPos,
                        i
                    )
                )
            }
    }


    /**
     * 创建具有特定爆炸效果和飞行时间的烟花实体。
     *
     * @param level 当前世界实例。
     * @param pos 烟花实体的生成坐标。
     * @param flightDuration 烟花火箭的飞行持续时间等级。
     * @return 配置完成的 [FireworkRocketEntity] 实例。
     */
    private fun createFireworkRocketEntity(
        level: Level,
        pos: BlockPos,
        flightDuration: Int
    ): FireworkRocketEntity {
        val explosionShape = FireworkExplosion.Shape.STAR

        /*
         * 定义烟花爆炸的颜色组合：粉色、浅蓝色和白色。
         */
        val explosionColors = IntList.of(
            DyeColor.PINK.textColor,
            DyeColor.LIGHT_BLUE.textColor,
            DyeColor.WHITE.textColor
        )
        val fireworkRocket = ItemStack(Items.FIREWORK_ROCKET)

        /*
         * 配置单个烟花爆炸的属性，包括形状、颜色、闪烁及拖尾效果。
         */
        val fireworkExplosion =
            FireworkExplosion(
                explosionShape,
                explosionColors,
                explosionColors,
                true,
                true
            )
        val fireworkExplosions = arrayListOf(fireworkExplosion)

        /*
         * 将爆炸效果组装到烟花数据组件中，并设置飞行时长。
         */
        val fireworks = Fireworks(
            flightDuration,
            fireworkExplosions
        )
        fireworkRocket.set(DataComponents.FIREWORKS, fireworks)
        return FireworkRocketEntity(
            level,
            pos.x + 0.5,
            pos.y + 0.5,
            pos.z + 0.5,
            fireworkRocket
        )
    }


}
