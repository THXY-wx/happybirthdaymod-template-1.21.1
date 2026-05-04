package com.thxy.happybirthdaymod.item

import com.thxy.happybirthdaymod.HappyBirthdayMod
import com.thxy.happybirthdaymod.item.custom.SurpriseItem
import net.minecraft.world.item.Item
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredItem
import net.neoforged.neoforge.registries.DeferredRegister

class ModItems {
    companion object {
        val ITEMS: DeferredRegister.Items =
            DeferredRegister.createItems(HappyBirthdayMod.MOD_ID)

        val THIS_IS_A_ITEM: DeferredItem<Item?> =
            ITEMS.registerItem("this_is_a_item") { Item(Item.Properties()) }
        val SURPRISE: DeferredItem<Item?> =
            ITEMS.registerItem("surprise") { SurpriseItem(Item.Properties()) }

        fun register(eventBus: IEventBus){
            ITEMS.register(eventBus)
        }
    }
}