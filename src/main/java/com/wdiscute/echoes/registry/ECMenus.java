package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.floater.FloaterMenu;
import com.wdiscute.echoes.blocks.forge.PrismaForgeMenu;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerMenu;
import com.wdiscute.echoes.item.buildingstick.BuildingStickMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ECMenus
{
    DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Echoes.MOD_ID);

    Supplier<MenuType<FloaterMenu>> FLOATER = MENUS.register("floater",
            () -> IMenuTypeExtension.create(FloaterMenu::new));

    Supplier<MenuType<TimelessMarkerMenu>> TIMELESS_MARKER = MENUS.register("timeless_marker",
            () -> IMenuTypeExtension.create(TimelessMarkerMenu::new));

    Supplier<MenuType<PrismaForgeMenu>> PRISMA_FORGE = MENUS.register("prisma_forge",
            () -> IMenuTypeExtension.create(PrismaForgeMenu::new));

    Supplier<MenuType<BuildingStickMenu>> BUILDING_STICK = MENUS.register("building_stick",
            () -> IMenuTypeExtension.create(BuildingStickMenu::new));

    static void register(IEventBus eventBus)
    {
        MENUS.register(eventBus);
    }
}
