package com.wdiscute.echoes.timeless;

import com.mojang.datafixers.util.Either;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.blocks.casket.CasketBlock;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerBlock;
import com.wdiscute.echoes.blocks.portal.PortalBlock;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.entity.misc.corpse.TimelessCorpseEntity;
import com.wdiscute.echoes.entity.misc.dummy.DummyEntity;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartEntity;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalEntity;
import com.wdiscute.echoes.registry.*;
import com.wdiscute.echoes.upgrades.BlacksmithEntry;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import com.wdiscute.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

//todo rework this into a proper registry stop being lazy
public class TimelessProcessor
{
    public static final List<Utils.Duo<Either<Holder<Block>, Block>, Processor>> PROCESSORS = new ArrayList<>();

    public static void addDefaultProcessors()
    {
        //remove structure blocks
        add(Blocks.STRUCTURE_BLOCK, (t, sl, state, bp, b, player) ->
        {
            //remove structure block
            if (state.is(Blocks.STRUCTURE_BLOCK))
                sl.setBlock(bp, Blocks.AIR.defaultBlockState(), TimelessInstance.FLAGS);

        });

        //timeless marker processor
        add(ECBlocks.TIMELESS_MARKER, (instance, sl, state, bp, b, player) ->
        {
            sl.setBlock(bp, Blocks.AIR.defaultBlockState(), TimelessInstance.FLAGS);

            TimelessMarkerBlock.Type type = state.getValue(TimelessMarkerBlock.TYPE);

            //set spawnpoint
            if (type.equals(TimelessMarkerBlock.Type.SPAWN_POINT))
            {
                instance.spawnPoint = bp;
                instance.direction = switch (state.getOptionalValue(PortalBlock.FACING).orElse(Direction.NORTH))
                {
                    case WEST -> 3;
                    case SOUTH -> 2;
                    case EAST -> 1;
                    default -> 0;
                };
            }

            //spawn timeless corpse
            if (type.equals(TimelessMarkerBlock.Type.TIMELESS_CORPSE))
            {
                TimelessCorpseEntity corpse = ECEntities.TIMELESS_CORPSE.get().create(sl);
                corpse.moveTo(bp.getCenter().x, bp.getCenter().y - 0.7, bp.getCenter().z);
                corpse.setYRot(getYRot(state));

                Optional<BlacksmithEntry> optional = sl.registryAccess().registryOrThrow(Echoes.BLACKSMITH_ENTRY_KEY).getOptional(ECDataEntries.STARTER_ITEM.get());
                optional.ifPresent(entry -> corpse.setStack(BlacksmithEntry.makeStack(entry.getBase(), ECDataEntries.STARTER_ITEM.get())));
                sl.addFreshEntityWithPassengers(corpse);
            }

            //spawn heart entity
            if (type.equals(TimelessMarkerBlock.Type.HEART))
            {
                SculkHeartEntity heart = ECEntities.SCULK_HEART.get().create(sl);
                heart.setPersistenceRequired();
                heart.setYRot(getYRot(state));
                heart.moveTo(bp.getCenter().x, bp.getCenter().y, bp.getCenter().z);
                sl.addFreshEntityWithPassengers(heart);
            }

            //spawn lanterns
            if (type.equals(TimelessMarkerBlock.Type.LANTERN))
            {
                Entity entity = ECEntities.LANTERN.get().spawn(sl, bp, MobSpawnType.SPAWNER);
                entity.moveTo(bp.getCenter().x, bp.getCenter().y, bp.getCenter().z);
            }

            //spawn ground melee enemy
            if (type.equals(TimelessMarkerBlock.Type.GROUND_MELEE_ENEMY))
                spawnEnemy(sl, bp, instance, player, ECDataEntries.GROUND_MELEE_ENEMIES.get(), MobSpawnType.SPAWNER);

            //spawn ground ranged enemy
            if (type.equals(TimelessMarkerBlock.Type.GROUND_RANGED_ENEMY))
                spawnEnemy(sl, bp, instance, player, ECDataEntries.GROUND_RANGED_ENEMIES.get(), MobSpawnType.STRUCTURE);

            //spawn flying enemy
            if (type.equals(TimelessMarkerBlock.Type.FLYING_ENEMY))
                spawnEnemy(sl, bp, instance, player, ECDataEntries.FLYING_ENEMIES.get(), MobSpawnType.SPAWNER);

            //spawn gleemslate anvil
            if (type.equals(TimelessMarkerBlock.Type.BLACKSMITH_UPGRADER))
            {
                sl.setBlockAndUpdate(bp, ECBlocks.GLEEMSLATE_ANVIL.get().defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, state.getOptionalValue(HorizontalDirectionalBlock.FACING).orElse(Direction.NORTH))
                );
            }

            //spawn portal
            if (type.equals(TimelessMarkerBlock.Type.PORTAL))
            {
                sl.getChunkSource().addRegionTicket(TicketType.PLAYER, new ChunkPos(bp), 1, new ChunkPos(bp));

                //same convention as portal blocks, portal faces the marker's direction
                TimelessPortalEntity.spawn(sl, bp.below(), state.getValue(TimelessMarkerBlock.FACING).toYRot());
            }

            //spawn casket
            if (type.equals(TimelessMarkerBlock.Type.CHEST))
            {
                sl.getChunkSource().addRegionTicket(TicketType.PLAYER, new ChunkPos(bp), 1, new ChunkPos(bp));
                BlockState blockState = ECBlocks.CASKET.get().defaultBlockState()
                        .setValue(CasketBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(sl.getRandom()));
                sl.setBlockAndUpdate(bp, blockState);
            }

            //store anomaly spot, one is picked after the structure is placed
            if (type.equals(TimelessMarkerBlock.Type.ANOMALY))
                instance.anomalyMarkers.add(new Utils.Duo<>(bp, state.getValue(TimelessMarkerBlock.FACING)));

            //spawn boss
            if (type.equals(TimelessMarkerBlock.Type.BOSS))
            {
                SculkedTraderEntity boss = ECEntities.SCULKED_TRADER.get().spawn(sl, bp, MobSpawnType.STRUCTURE);
                float yRot = state.getValue(TimelessMarkerBlock.FACING).toYRot();
                boss.setPersistenceRequired();
                boss.setYRot(yRot);
                boss.setYHeadRot(yRot);
                boss.setYBodyRot(yRot);
            }

            //spawn dummy
            if (type.equals(TimelessMarkerBlock.Type.DUMMY))
            {
                DummyEntity dummy = ECEntities.DUMMY.get().spawn(sl, bp, MobSpawnType.STRUCTURE);
                float yRot = state.getValue(TimelessMarkerBlock.FACING).toYRot();
                dummy.setYRot(yRot);
                dummy.setYHeadRot(yRot);
                dummy.setYBodyRot(yRot);
            }

        });

        //store wisp lanterns of both sides
        add(ECBlocks.WISP_LANTERN, (instance, sl, state, bp, isSculk, player) ->
        {
            if (!(sl.getBlockEntity(bp) instanceof WispLanternBlockEntity be)) return;
            if (be.wisp == null) return;

            Utils.Duo<BlockPos, ResourceLocation> wisp = new Utils.Duo<>(bp, be.wisp);
            if (!instance.wisps.contains(wisp))
                instance.wisps.add(wisp);
        });

        //sculk structure processor
        add((instance, sl, state, bp, isSculk, player) ->
        {
            //only run for sculk
            if (!isSculk) return;

            instance.aura.storeSculk(sl, bp, state);
        });
    }

    public static float getYRot(BlockState state)
    {
        return switch (state.getValue(TimelessMarkerBlock.FACING))
        {
            case WEST -> 90;
            case SOUTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
    }

    private static void spawnEnemy(ServerLevel sl, BlockPos bp, TimelessInstance instance, Player player, List<TimelessEnemyEntry> pool, MobSpawnType spawnType)
    {
        TimelessEnemyEntry randomEnemy = TimelessEnemyEntry.getRandomEnemy(sl, pool, instance, player);
        if (randomEnemy == null) return;

        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(randomEnemy.id()).orElse(null);

        //skip enemies from missing mods
        if (type == null)
        {
            Echoes.LOGGER.error("Enemy {} is not a registered entity type, skipping it", randomEnemy.id());
            return;
        }

        Entity entity = type.spawn(sl, bp, spawnType);

        if (entity instanceof Mob mob)
        {
            randomEnemy.applyNbt(mob);
            mob.setPersistenceRequired();
            mob.setData(ECDataAttachments.LOOT_COUNT, randomEnemy.lootRolls());
            addPercentToAttrib(mob, Attributes.MAX_HEALTH, randomEnemy.healthIncrease() * instance.type.getDepth());
            addPercentToAttrib(mob, Attributes.ATTACK_DAMAGE, randomEnemy.damageIncrease() * instance.type.getDepth());
            mob.heal(mob.getMaxHealth());
        }
    }

    //percent is out of 100, so 10 is +10% of the base value
    public static void addPercentToAttrib(Mob entity, Holder<Attribute> attrib, float percent)
    {
        if (entity.getAttributes().hasAttribute(attrib))
        {
            entity.getAttributes().getInstance(attrib)
                    .addPermanentModifier(
                            new AttributeModifier(attrib.getKey().location(), percent / 100f, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    public static void add(Block block, Processor processor)
    {
        PROCESSORS.add(new Utils.Duo<>(Either.right(block), processor));
    }

    public static void add(Holder<Block> block, Processor processor)
    {
        PROCESSORS.add(new Utils.Duo<>(Either.left(block), processor));
    }

    //should not be used if the processor only targets one specific block
    public static void add(Processor processor)
    {
        PROCESSORS.add(new Utils.Duo<>(null, processor));
    }

    public static void process(TimelessInstance instance, ServerLevel sl, BlockState state, BlockPos bp, boolean isSculk, Player player)
    {
        for (Utils.Duo<Either<Holder<Block>, Block>, Processor> p : PROCESSORS)
        {
            Block block = p.first() == null ? null : p.first().map(Holder::value, o -> o);
            //process if processor's block is null, or block matches requested block
            if (block == null)
                p.second().process(instance, sl, state, bp, isSculk, player);
            else if (state.is(block))
                p.second().process(instance, sl, state, bp, isSculk, player);
        }
    }

    public interface Processor
    {
        void process(TimelessInstance instance, ServerLevel sl, BlockState state, BlockPos bp, boolean isSculk, Player player);
    }
}
