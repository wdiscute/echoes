package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.floater.FloaterBlockItem;
import com.wdiscute.echoes.item.*;
import com.wdiscute.echoes.item.buildingstick.BuildingStickItem;
import com.wdiscute.utils.item.BasicEquipableItem;
import com.wdiscute.utils.item.BasicItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public interface ECItems
{

    DeferredRegister.Items ITEMS = DeferredRegister.createItems(Echoes.MOD_ID);

    DeferredItem<Item> SOUL_HEART_CONTAINER = ITEMS.registerItem("soul_heart_container", SoulHeartContainer::new);
    DeferredItem<Item> SOUL = ITEMS.registerItem("soul", BasicItem::new);
    DeferredItem<Item> BLUEPRINT = ITEMS.registerItem("blueprint", BlueprintItem::new);
    DeferredItem<Item> FLOATER = ITEMS.registerItem("floater", (p) -> new FloaterBlockItem(ECBlocks.FLOATER.get(), p));
    DeferredItem<Item> BUILDING_STICK = ITEMS.registerItem("building_stick", BuildingStickItem::new);


    //
    //,--.   ,--.  ,---.   ,--,--.  ,---.   ,---.  ,--,--,   ,---.
    //|  |.'.|  | | .-. : ' ,-.  | | .-. | | .-. | |      \ (  .-'
    //|   .'.   | \   --. \ '-'  | | '-' ' ' '-' ' |  ||  | .-'  `)
    //'--'   '--'  `----'  `--`--' |  |-'   `---'  `--''--' `----'
    //                             `--'

    DeferredItem<Item> ECHO_BLADE = ITEMS.registerItem("echo_blade", (p) -> new EchoBladeItem(p, -2.4f));

    //sculk
    DeferredItem<Item> RAMATTRA = ITEMS.registerItem("ramattra", RamattraItem::new);
    DeferredItem<Item> REAPER = ITEMS.registerItem("reaper", (p) -> new TimelessWeaponItem(p, -2.4f));
    DeferredItem<Item> GLOOMBRINGER = ITEMS.registerItem("gloombringer", (p) -> new TimelessWeaponItem(p, -3.4F));

    //prisma
    DeferredItem<Item> LUCENT_WILL = ITEMS.registerItem("lucent_will", (p) -> new TimelessWeaponItem(p, -2.4f));
    DeferredItem<Item> TIME_KEEPER = ITEMS.registerItem("time_keeper", (p) -> new TimelessWeaponItem(p, -2.4f));
    DeferredItem<Item> QUEENS_REQUIEM = ITEMS.registerItem("queens_requiem", QueensRequiemItem::new);
    DeferredItem<Item> QUEENS_FINALE = ITEMS.registerItem("queens_finale", (p) -> new TimelessWeaponItem(p, -2.4f));
    DeferredItem<Item> ROTDRAW = ITEMS.registerItem("rotdraw", RotdrawItem::new);

    //
    //  ,--.           ,--.          ,--.               ,--.
    //,-'  '-. ,--.--. `--' ,--,--,  |  |,-.   ,---.  ,-'  '-.  ,---.
    //'-.  .-' |  .--' ,--. |      \ |     /  | .-. : '-.  .-' (  .-'
    //  |  |   |  |    |  | |  ||  | |  \  \  \   --.   |  |   .-'  `)
    //  `--'   `--'    `--' `--''--' `--'`--'  `----'   `--'   `----'
    //


    DeferredItem<Item> RECOVERY_TOTEM_ITEM = ITEMS.registerItem("recovery_totem_item", TotemItem::new);
    DeferredItem<Item> HAUNTING_TOTEM_ITEM = ITEMS.registerItem("haunting_totem_item", TotemItem::new);


    //                      ,--.                   ,--.          ,--.
    //,--,--,--.  ,--,--. ,-'  '-.  ,---.  ,--.--. `--'  ,--,--. |  |  ,---.
    //|        | ' ,-.  | '-.  .-' | .-. : |  .--' ,--. ' ,-.  | |  | (  .-'
    //|  |  |  | \ '-'  |   |  |   \   --. |  |    |  | \ '-'  | |  | .-'  `)
    //`--`--`--'  `--`--'   `--'    `----' `--'    `--'  `--`--' `--' `----'
    //

    //sculk
    DeferredItem<Item> SCULK_SPAWN = ITEMS.registerItem("sculk_spawn", BasicItem::new);
    DeferredItem<Item> HOLLOWED_SPINE = ITEMS.registerItem("hollowed_spine", BasicItem::new);
    DeferredItem<Item> SCULKED_TEETH = ITEMS.registerItem("sculked_teeth", BasicItem::new);
    //it's a block so cant be here -> DeferredItem<Item> SCULKED_TENDRIL
    DeferredItem<Item> ECHOING_MARROW = ITEMS.registerItem("echoing_marrow", BasicItem::new);
    DeferredItem<Item> ROT_BRAIN = ITEMS.registerItem("rot_brain", BasicItem::new); // rare drop from sculked

    //prisma
    DeferredItem<Item> PRISMA_SHARD = ITEMS.registerItem("prisma_shard", BasicItem::new);
    DeferredItem<Item> LATTICE = ITEMS.registerItem("lattice", BasicItem::new);
    DeferredItem<Item> LUCENT_SHARD = ITEMS.registerItem("lucent_shard", BasicItem::new);
    DeferredItem<Item> CRYSTAL_CORE = ITEMS.registerItem("crystal_core", BasicItem::new);
    DeferredItem<Item> LUCENT_DIE = ITEMS.registerItem("lucent_die", BasicItem::new);

    //
    //
    // ,--,--. ,--.--. ,--,--,--.  ,---.  ,--.--.
    //' ,-.  | |  .--' |        | | .-. | |  .--'
    //\ '-'  | |  |    |  |  |  | ' '-' ' |  |
    // `--`--' `--'    `--`--`--'  `---'  `--'
    //

    DeferredItem<Item> TIMELOST_HELMET = ITEMS.registerItem("timelost_helmet",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.TIMELOST_MATERIAL, ArmorItem.Type.HELMET, EquipmentSlot.HEAD));

    DeferredItem<Item> TIMELOST_CHESTPLATE = ITEMS.registerItem("timelost_chestplate",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.TIMELOST_MATERIAL, ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST));

    DeferredItem<Item> TIMELOST_LEGGINGS = ITEMS.registerItem("timelost_leggings",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.TIMELOST_MATERIAL, ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS));

    DeferredItem<Item> TIMELOST_BOOTS = ITEMS.registerItem("timelost_boots",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.TIMELOST_MATERIAL, ArmorItem.Type.BOOTS, EquipmentSlot.FEET));

    DeferredItem<Item> FORSAKEN_HELMET = ITEMS.registerItem("forsaken_helmet",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.FORSAKEN_MATERIAL, ArmorItem.Type.HELMET, EquipmentSlot.HEAD));

    DeferredItem<Item> FORSAKEN_CHESTPLATE = ITEMS.registerItem("forsaken_chestplate",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.FORSAKEN_MATERIAL, ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST));

    DeferredItem<Item> FORSAKEN_LEGGINGS = ITEMS.registerItem("forsaken_leggings",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.FORSAKEN_MATERIAL, ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS));

    DeferredItem<Item> FORSAKEN_BOOTS = ITEMS.registerItem("forsaken_boots",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.FORSAKEN_MATERIAL, ArmorItem.Type.BOOTS, EquipmentSlot.FEET));

    DeferredItem<Item> QUEENS_CIRCLET = ITEMS.registerItem("queens_circlet",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.QUEEN_MATERIAL, ArmorItem.Type.HELMET, EquipmentSlot.HEAD));

    DeferredItem<Item> QUEENS_KIRTLE = ITEMS.registerItem("queens_kirtle",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.QUEEN_MATERIAL, ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST));

    DeferredItem<Item> QUEENS_DRAPES = ITEMS.registerItem("queens_drapes",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.QUEEN_MATERIAL, ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS));

    DeferredItem<Item> QUEENS_HEELS = ITEMS.registerItem("queens_heels",
            (p) -> new BasicEquipableItem(p, ECArmorMaterials.QUEEN_MATERIAL, ArmorItem.Type.BOOTS, EquipmentSlot.FEET));

    //
    //spawn eggs
    //

    //sculk
    DeferredItem<Item> SCULKED_SPAWN_EGG = ITEMS.registerItem("sculked_spawn_egg",
            (p) -> new DeferredSpawnEggItem(ECEntities.SCULKED, 0x0B3B3F, 0x29DFEB, p));
    DeferredItem<Item> HOLLOWED_SPAWN_EGG = ITEMS.registerItem("hollowed_spawn_egg",
            (p) -> new DeferredSpawnEggItem(ECEntities.HOLLOWED, 0x0B3B3F, 0x8FF3F7, p));
    DeferredItem<Item> SCULKED_TRADER_SPAWN_EGG = ITEMS.registerItem("sculked_trader_spawn_egg",
            (p) -> new DeferredSpawnEggItem(ECEntities.SCULKED_TRADER, 0x051F22, 0x29DFEB, p));
    DeferredItem<Item> DUMMY_SPAWN_EGG = ITEMS.registerItem("dummy_spawn_egg",
            (p) -> new DeferredSpawnEggItem(ECEntities.DUMMY, 0x0B3B3F, 0xE0E0E0, p));

    //prisma
    DeferredItem<Item> WATCHER_SPAWN_EGG = ITEMS.registerItem("watcher_spawn_egg",
            (p) -> new DeferredSpawnEggItem(ECEntities.WATCHER, 0x6A3DB8, 0xFF7BEF, p));

    static void register(IEventBus modEventBus)
    {
        ITEMS.register(modEventBus);
    }
}
