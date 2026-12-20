package com.wdiscute.echoes.blocks.anvil;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.Rarity;
import com.wdiscute.echoes.network.ECCBTemperStrikePayload;
import com.wdiscute.echoes.registry.ECDataComponents;
import com.wdiscute.echoes.registry.ECMenus;
import com.wdiscute.echoes.registry.ECStats;
import com.wdiscute.echoes.registry.ECTriggers;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.utils.InventoryManagement;
import com.wdiscute.utils.MaybeStack;
import com.wdiscute.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

public class GleemslateAnvilMenu extends AbstractContainerMenu
{
    public final BlockPos pos;
    public final Player player;
    private final ContainerData data;

    public boolean temperTab = false;

    //blacksmith entry picked on the forge tab
    public @Nullable ResourceLocation selected = null;

    //inventory slot of the weapon picked on the temper tab
    public @Nullable Integer weaponSlot = null;

    public GleemslateAnvilMenu(int containerId, Inventory inv, RegistryFriendlyByteBuf buf)
    {
        this(containerId, inv, buf.readBlockPos());
    }

    public GleemslateAnvilMenu(int containerId, Inventory inv, BlockPos pos)
    {
        super(ECMenus.GLEEMSLATE_ANVIL.get(), containerId);
        this.pos = pos;
        this.player = inv.player;

        //hidden player inventory slots
        for (int i = 0; i < 41; i++)
            addSlot(new HiddenSlot(inv, i));

        //forge busy flag
        data = player.level().isClientSide ? new SimpleContainerData(1) : new ServerData();
        addDataSlots(data);
    }

    public boolean isForgeBusy()
    {
        return data.get(0) == 1;
    }

    public Registry<BlacksmithEntry> getRegistry()
    {
        return player.level().registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY);
    }

    public @Nullable BlacksmithEntry getSelectedEntry()
    {
        return selected == null ? null : getRegistry().get(selected);
    }

    public List<MaybeStack> getForgeCost()
    {
        BlacksmithEntry entry = getSelectedEntry();
        return entry == null ? List.of() : entry.forgeCost();
    }

    //picked weapon, empty if none or it has left its slot
    public ItemStack getWeapon()
    {
        if (weaponSlot == null) return ItemStack.EMPTY;

        ItemStack stack = player.getInventory().getItem(weaponSlot);
        return stack.has(ECDataComponents.BLACKSMITH_ENTRY.get()) ? stack : ItemStack.EMPTY;
    }

    public @Nullable BlacksmithEntry getWeaponEntry()
    {
        Utils.Duo<Rarity, ResourceLocation> info = getWeapon().get(ECDataComponents.BLACKSMITH_ENTRY.get());
        return info == null ? null : getRegistry().get(info.second());
    }

    //next tier, null when maxed
    public @Nullable BlacksmithEntry.Tier getNextTier()
    {
        Utils.Duo<Rarity, ResourceLocation> info = getWeapon().get(ECDataComponents.BLACKSMITH_ENTRY.get());
        BlacksmithEntry entry = getWeaponEntry();
        return info == null || entry == null ? null : entry.getNext(info.first());
    }

    public List<MaybeStack> getTapCost()
    {
        BlacksmithEntry.Tier next = getNextTier();
        return next == null ? List.of() : next.tapCost();
    }

    @Override
    public boolean clickMenuButton(Player player, int id)
    {
        //tabs
        if (id == 0 || id == 1)
        {
            temperTab = id == 1;
            return true;
        }

        if (!(player instanceof ServerPlayer sp)) return false;
        GleemslateAnvilBlockEntity forge = getForge();
        if (forge == null) return false;

        //forge button
        if (id == 2)
            forge(sp, forge);

        //strike button
        if (id == 3)
            strike(sp);

        //picking a weapon, by inventory slot
        if (id >= 1000 && id < 1041)
            weaponSlot = id - 1000;

        //selecting a blacksmith entry, by registry id
        if (id >= 100 && id < 1000)
            selected = getRegistry().getKey(getRegistry().byId(id - 100));

        return true;
    }

    private void forge(ServerPlayer player, GleemslateAnvilBlockEntity forge)
    {
        BlacksmithEntry entry = getSelectedEntry();
        if (entry == null) return;
        if (selected == null) return;
        if (forge.forgeTicks > 0) return;
        if (!BlacksmithEntry.isUnlocked(player, selected)) return;
        //free in creative
        if (!player.hasInfiniteMaterials())
        {
            if (!InventoryManagement.hasEnoughItems(entry.forgeCost(), player.getInventory())) return;
            InventoryManagement.payItems(entry.forgeCost(), player.getInventory());
        }
        forge.startForging(player, BlacksmithEntry.makeStack(entry.getBase(), selected), entry.forgeCost());

        player.awardStat(ECStats.ITEMS_FORGED.get());
        ECTriggers.ITEM_FORGED.get().trigger(player);

        //close menu
        player.closeContainer();
    }

    //one strike of the hammer on the picked weapon
    private void strike(ServerPlayer player)
    {
        ItemStack stack = getWeapon();
        Utils.Duo<Rarity, ResourceLocation> info = stack.get(ECDataComponents.BLACKSMITH_ENTRY.get());
        BlacksmithEntry.Tier next = getNextTier();
        if (info == null) return;
        if (next == null) return;
        if (weaponSlot == null) return;
        GleemslateAnvilBlockEntity forge = getForge();
        if (forge == null) return;
        if (forge.forgeTicks > 0) return;

        //free in creative
        if (!player.hasInfiniteMaterials())
        {
            if (!InventoryManagement.hasEnoughItems(next.tapCost(), player.getInventory())) return;
            InventoryManagement.payItems(next.tapCost(), player.getInventory());
        }

        //10 to 30 score, with a chance to double
        int score = 10 + player.getRandom().nextInt(21);
        boolean doubled = player.getRandom().nextFloat() < ECConfig.TEMPER_DOUBLE_CHANCE.get();
        if (doubled)
            score *= 2;

        int scoreNeeded = Math.max(1, next.scoreNeeded());
        int percent = Math.round(score * 100f / scoreNeeded);
        int total = stack.getOrDefault(ECDataComponents.TEMPER_SCORE.get(), 0) + score;
        boolean rankedUp = total >= scoreNeeded;

        PacketDistributor.sendToPlayer(player, new ECCBTemperStrikePayload(percent, doubled, rankedUp));

        //rank up, trader forges the next tier
        if (rankedUp)
        {
            player.getInventory().setItem(weaponSlot, ItemStack.EMPTY);
            weaponSlot = null;
            forge.startTempering(player, BlacksmithEntry.makeStack(next, info.second()));

            player.awardStat(ECStats.ITEMS_TEMPERED.get());
            ECTriggers.ITEM_TEMPERED.get().trigger(player);

            player.closeContainer();
        }
        else
        {
            stack.set(ECDataComponents.TEMPER_SCORE.get(), total);
            forge.tap();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index)
    {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player)
    {
        return player.level().getBlockEntity(pos) instanceof GleemslateAnvilBlockEntity && player.distanceToSqr(pos.getCenter()) <= 64;
    }

    //null on the client
    private @Nullable GleemslateAnvilBlockEntity getForge()
    {
        if (player.level().isClientSide) return null;
        return player.level().getBlockEntity(pos) instanceof GleemslateAnvilBlockEntity forge ? forge : null;
    }

    private class ServerData implements ContainerData
    {
        @Override
        public int get(int index)
        {
            GleemslateAnvilBlockEntity forge = getForge();
            return forge != null && forge.forgeTicks > 0 ? 1 : 0;
        }

        @Override
        public void set(int index, int value)
        {
        }

        @Override
        public int getCount()
        {
            return 1;
        }
    }

    private static class HiddenSlot extends Slot
    {
        public HiddenSlot(Container container, int index)
        {
            super(container, index, 0, 0);
        }

        @Override
        public boolean isActive()
        {
            return false;
        }

        @Override
        public boolean mayPickup(Player player)
        {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack)
        {
            return false;
        }
    }
}
