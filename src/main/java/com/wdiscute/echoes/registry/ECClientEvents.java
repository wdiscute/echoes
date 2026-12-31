package com.wdiscute.echoes.registry;

import com.wdiscute.echoes.ECConfig;
import com.wdiscute.echoes.Echoes;
import com.wdiscute.echoes.RealityCrumbleLayer;
import com.wdiscute.echoes.TimelessGUILayer;
import com.wdiscute.echoes.TimelessSky;
import com.wdiscute.echoes.blocks.crystal.ResonanceCrystalRenderer;
import com.wdiscute.echoes.blocks.anvil.GleemslateAnvilRenderer;
import com.wdiscute.echoes.blocks.anvil.GleemslateAnvilScreen;
import com.wdiscute.echoes.blocks.casket.CasketItemRenderer;
import com.wdiscute.echoes.blocks.floater.FloaterScreen;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerScreen;
import com.wdiscute.echoes.blocks.prismastorage.PrismaStorageItemRenderer;
import com.wdiscute.echoes.blocks.prismastorage.PrismaStorageRenderer;
import com.wdiscute.echoes.builder.client.BuilderButton;
import com.wdiscute.echoes.builder.client.BuilderClient;
import com.wdiscute.echoes.builder.client.BuilderOverlayLayer;
import com.wdiscute.echoes.damage.FesterRenderer;
import com.wdiscute.echoes.damage.LacerateRenderer;
import com.wdiscute.echoes.item.buildingstick.BuildingStickItem;
import com.wdiscute.echoes.item.buildingstick.BuildingStickLayer;
import com.wdiscute.echoes.item.buildingstick.BuildingStickPreview;
import com.wdiscute.echoes.item.buildingstick.BuildingStickScreen;
import com.wdiscute.echoes.entity.misc.requiembolt.RequiemBoltRenderer;
import com.wdiscute.echoes.item.requiem.RequiemItemRenderer;
import com.wdiscute.echoes.item.requiem.RequiemModel;
import com.wdiscute.echoes.entity.misc.rotdrawbolt.RotdrawBoltRenderer;
import com.wdiscute.echoes.item.rotdraw.RotdrawItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import com.wdiscute.echoes.blocks.casket.CasketModel;
import com.wdiscute.echoes.blocks.casket.CasketRenderer;
import com.wdiscute.echoes.blocks.floater.FloaterBlockRenderer;
import com.wdiscute.echoes.blocks.marker.TimelessMarkerRenderer;
import com.wdiscute.echoes.blocks.lantern.PrismaLanternRenderer;
import com.wdiscute.echoes.blocks.pane.PrismaPaneRenderer;
import com.wdiscute.echoes.blocks.prismablock.PrismaBlockRenderer;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderEntity;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderModel;
import com.wdiscute.echoes.entity.boss.sculkedtrader.SculkedTraderRenderer;
import com.wdiscute.echoes.entity.misc.aoe.AOEEntityRenderer;
import com.wdiscute.echoes.entity.misc.corpse.TimelessCorpseModel;
import com.wdiscute.echoes.entity.misc.corpse.TimelessCorpseModelSlim;
import com.wdiscute.echoes.entity.misc.corpse.TimelessCorpseRenderer;
import com.wdiscute.echoes.entity.misc.dummy.DummyRenderer;
import com.wdiscute.echoes.entity.enemy.hollowed.HollowedRenderer;
import com.wdiscute.echoes.entity.enemy.sculked.BabySculkedModel;
import com.wdiscute.echoes.entity.enemy.watcher.WatcherModel;
import com.wdiscute.echoes.entity.enemy.sculked.SculkedRenderer;
import com.wdiscute.echoes.entity.enemy.watcher.WatcherRenderer;
import com.wdiscute.echoes.entity.misc.heart.HeartCoreModel;
import com.wdiscute.echoes.entity.misc.heart.HeartModel;
import com.wdiscute.echoes.entity.misc.heart.SculkHeartRenderer;
import com.wdiscute.echoes.entity.misc.lantern.LanternModel;
import com.wdiscute.echoes.entity.misc.lantern.LanternRenderer;
import com.wdiscute.echoes.souls.LingeringSoulsRenderer;
import com.wdiscute.echoes.souls.SoulModel;
import com.wdiscute.echoes.souls.SoulParticle;
import com.wdiscute.echoes.entity.misc.totem.TotemRenderer;
import com.wdiscute.echoes.entity.misc.specter.SpecterModel;
import com.wdiscute.echoes.entity.misc.specter.SpecterRenderer;
import com.wdiscute.echoes.entity.npc.trader.SoulTraderModel;
import com.wdiscute.echoes.entity.npc.trader.SoulTraderRenderer;
import com.wdiscute.echoes.entity.misc.unleashedsoul.UnleashedSoulModel;
import com.wdiscute.echoes.entity.misc.unleashedsoul.UnleashedSoulRenderer;
import com.wdiscute.echoes.particles.BarrierShardParticle;
import com.wdiscute.echoes.particles.ForgeSparkParticle;
import com.wdiscute.echoes.particles.LacerateNeedleParticle;
import com.wdiscute.echoes.particles.SculkParticle;
import com.wdiscute.echoes.particles.SculkPullParticle;
import com.wdiscute.echoes.particles.SculkSoulParticle;
import com.wdiscute.echoes.particles.SculkStarParticle;
import com.wdiscute.echoes.perk.Perk;
import com.wdiscute.echoes.perk.PerkInstance;
import com.wdiscute.echoes.perk.Keyword;
import com.wdiscute.echoes.wisps.WispLanternRenderer;
import com.wdiscute.libtooltips.Tooltips;
import com.wdiscute.utils.ScreenUtils;
import net.minecraft.ChatFormatting;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderers;
import com.wdiscute.echoes.entity.misc.portal.TimelessPortalRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@EventBusSubscriber(modid = Echoes.MOD_ID, value = Dist.CLIENT)
public class ECClientEvents
{
    @SubscribeEvent
    public static void registerHUD(RegisterGuiLayersEvent event)
    {
        event.registerAboveAll(Echoes.rl("echoes_gui"), new TimelessGUILayer());
        event.registerAboveAll(Echoes.rl("building_stick"), new BuildingStickLayer());
        event.registerAboveAll(Echoes.rl("level_builder"), new BuilderOverlayLayer());
        event.registerAboveAll(Echoes.rl("reality_crumble"), new RealityCrumbleLayer());
    }

    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent event)
    {
        event.register(Echoes.rl("timeless"), new TimelessSky());
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException
    {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), Echoes.rl("timeless_sky"), DefaultVertexFormat.POSITION), o -> TimelessSky.shader = o);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event)
    {
        event.register(ECKeyMappings.EMOTE);
        event.register(ECKeyMappings.KEYWORDS);
        event.register(ECKeyMappings.BUILDING_WHEEL);
        event.register(ECKeyMappings.BUILDER_MENU);
        event.register(ECKeyMappings.BUILDER_SWITCH_SIDE);
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event)
    {
        BuilderClient.tick();
    }

    //the level builder overlay is moved from the chat
    @SubscribeEvent
    public static void overlayPressed(ScreenEvent.MouseButtonPressed.Pre event)
    {
        if (event.getScreen() instanceof ChatScreen && event.getButton() == 0 && BuilderOverlayLayer.startDrag(event.getMouseX(), event.getMouseY()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void overlayDragged(ScreenEvent.MouseDragged.Pre event)
    {
        if (BuilderOverlayLayer.drag(event.getMouseX(), event.getMouseY()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void overlayReleased(ScreenEvent.MouseButtonReleased.Pre event)
    {
        BuilderOverlayLayer.stopDrag();
    }

    @SubscribeEvent
    public static void overlayScreenClosed(ScreenEvent.Closing event)
    {
        BuilderOverlayLayer.stopDrag();
    }

    @SubscribeEvent
    public static void builderButtons(ScreenEvent.Init.Post event)
    {
        //main menu
        if (event.getScreen() instanceof TitleScreen)
        {
            BuilderClient.pending = null;

            if (ECConfig.SHOW_BUILDER_BUTTON.get())
                BuilderButton.addNextTo(event, "menu.singleplayer");
        }

        //escape menu
        if (event.getScreen() instanceof PauseScreen && BuilderClient.canOpen())
            BuilderButton.addNextTo(event, "menu.returnToGame");
    }

    @SubscribeEvent
    public static void effectTooltip(GatherEffectScreenTooltipsEvent event)
    {
        //perk lines of the current level
        for (PerkInstance instance : Perk.getEffectPerks(event.getEffectInstance()))
            for (MutableComponent line : instance.perk().getDescription(ItemStack.EMPTY, instance))
                event.getTooltip().add(line.withStyle(ChatFormatting.GRAY));
    }

    private static ScreenEvent.RenderInventoryMobEffects effectsLayout;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void effectsLayout(ScreenEvent.RenderInventoryMobEffects event)
    {
        effectsLayout = event;
    }

    @SubscribeEvent
    public static void wideEffectTooltip(ScreenEvent.Render.Post event)
    {
        ScreenEvent.RenderInventoryMobEffects layout = effectsLayout;
        effectsLayout = null;

        if (layout == null || layout.isCanceled() || layout.isCompact()) return;
        if (!(event.getScreen() instanceof EffectRenderingInventoryScreen<?> screen)) return;

        int left = layout.getHorizontalOffset();
        if (event.getMouseX() < left || event.getMouseX() > left + 120) return;

        Collection<MobEffectInstance> effects = Minecraft.getInstance().player.getActiveEffects();
        int height = effects.size() > 5 ? 132 / (effects.size() - 1) : 33;

        //same order and filter vanilla draws the panel with
        List<MobEffectInstance> shown = effects.stream().filter(ClientHooks::shouldRenderEffect).sorted().toList();

        int top = screen.getGuiTop();
        for (MobEffectInstance effect : shown)
        {
            if (event.getMouseY() >= top && event.getMouseY() <= top + height)
            {
                MutableComponent name = effect.getEffect().value().getDisplayName().copy();
                if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9)
                    name.append(" ").append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));

                List<Component> tooltip = ClientHooks.getEffectTooltip(screen, effect, new ArrayList<>(List.of(name)));

                //the name alone is already on the panel
                if (tooltip.size() > 1)
                    event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, tooltip, Optional.empty(), event.getMouseX(), event.getMouseY());

                return;
            }

            top += height;
        }
    }

    @SubscribeEvent
    public static void renderTooltip(ItemTooltipEvent event)
    {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        if (tooltip.isEmpty())
            return;

        List<Component> lines = new ArrayList<>();

        //rarity and timeless share one line under the name
        MutableComponent header = Component.empty();

        var tradeInfo = stack.get(ECDataComponents.BLACKSMITH_ENTRY);
        if (tradeInfo != null)
            header.append(Tooltips.resolveTagsToComponentFromTranslationKey(tradeInfo.first().toTranslationKeySimple()).withStyle(ChatFormatting.DARK_GRAY));

        if (stack.get(ECDataComponents.TIMELESS) != null)
        {
            if (tradeInfo != null)
                header.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));

            header.append(Tooltips.resolveTagsToComponentFromTranslationKey("echoes.timeless"));
        }

        if (!header.getSiblings().isEmpty())
            lines.add(header);

        //stats first, then abilities with their descriptions, keywords only while holding the keywords key
        boolean shift = InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), ECKeyMappings.KEYWORDS.getKey().getValue());
        List<Component> abilities = new ArrayList<>();
        Set<Keyword> keywords = new LinkedHashSet<>();

        //item perks, then perks of the potion's effects
        List<PerkInstance> perks = new ArrayList<>(stack.getOrDefault(ECDataComponents.PERKS, List.of()));
        for (MobEffectInstance effect : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects())
            perks.addAll(Perk.getEffectPerks(effect));

        for (PerkInstance perk : perks)
        {
            lines.addAll(perk.perk().getStatLines(stack, perk));
            abilities.addAll(perk.perk().getAbilityLines(stack, perk, true));
            keywords.addAll(perk.perk().getKeywords(stack, perk));
        }

        lines.addAll(abilities);

        //keywords explained under everything else while holding shift, each one only once
        if (shift && !keywords.isEmpty())
        {
            lines.add(Component.empty());
            for (Keyword keyword : keywords)
            {
                lines.add(keyword.name());
                lines.add(Component.literal("  ").append(keyword.description()).withStyle(ChatFormatting.GRAY));
            }
        }

        if (!keywords.isEmpty() && !shift)
            lines.add(Component.translatable("echoes.tooltip.keywords", ECKeyMappings.KEYWORDS.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));

        tooltip.addAll(1, lines);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event)
    {
        //misc
        EntityRenderers.register(ECEntities.SCULK_HEART.get(), SculkHeartRenderer::new);
        EntityRenderers.register(ECEntities.LANTERN.get(), LanternRenderer::new);
        EntityRenderers.register(ECEntities.TIMELESS_CORPSE.get(), TimelessCorpseRenderer::new);
        EntityRenderers.register(ECEntities.LINGERING_SOULS.get(), LingeringSoulsRenderer::new);
        EntityRenderers.register(ECEntities.SPECTER.get(), SpecterRenderer::new);
        EntityRenderers.register(ECEntities.UNLEASHED_SOUL.get(), UnleashedSoulRenderer::new);
        EntityRenderers.register(ECEntities.REQUIEM_BOLT.get(), RequiemBoltRenderer::new);
        EntityRenderers.register(ECEntities.ROTDRAW_BOLT.get(), RotdrawBoltRenderer::new);
        EntityRenderers.register(ECEntities.AOE.get(), AOEEntityRenderer::new);
        EntityRenderers.register(ECEntities.TOTEM.get(), TotemRenderer::new);
        EntityRenderers.register(ECEntities.TIMELESS_PORTAL.get(), TimelessPortalRenderer::new);
        EntityRenderers.register(ECEntities.DUMMY.get(), DummyRenderer::new);

        //npc
        EntityRenderers.register(ECEntities.SOUL_TRADER.get(), SoulTraderRenderer::new);


        //bosses
        EntityRenderers.register(ECEntities.SCULKED_TRADER.get(), SculkedTraderRenderer::new);


        //enemies
        EntityRenderers.register(ECEntities.HOLLOWED.get(), HollowedRenderer::new);
        EntityRenderers.register(ECEntities.SCULKED.get(), SculkedRenderer::new);
        EntityRenderers.register(ECEntities.WATCHER.get(), WatcherRenderer::new);



        ECItemProperties.addCustomItemProperties();
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event)
    {
        //boss
        event.registerLayerDefinition(SculkedTraderModel.LAYER_LOCATION, SculkedTraderModel::createBodyLayer);

        //enemy
        event.registerLayerDefinition(BabySculkedModel.LAYER_LOCATION, BabySculkedModel::createBodyLayer);
        event.registerLayerDefinition(WatcherModel.LAYER_LOCATION, WatcherModel::createBodyLayer);

        //npc
        event.registerLayerDefinition(SoulTraderModel.LAYER_LOCATION, SoulTraderModel::createBodyLayer);

        //misc
        event.registerLayerDefinition(SpecterModel.LAYER_LOCATION, SpecterModel::createBodyLayer);
        event.registerLayerDefinition(UnleashedSoulModel.LAYER_LOCATION, UnleashedSoulModel::createBodyLayer);
        event.registerLayerDefinition(TimelessCorpseModel.LAYER_LOCATION, TimelessCorpseModel::createBodyLayer);
        event.registerLayerDefinition(TimelessCorpseModelSlim.LAYER_LOCATION, TimelessCorpseModelSlim::createBodyLayer);
        event.registerLayerDefinition(HeartModel.LAYER_LOCATION, HeartModel::createBodyLayer);
        event.registerLayerDefinition(HeartCoreModel.LAYER_LOCATION, HeartCoreModel::createBodyLayer);
        event.registerLayerDefinition(LanternModel.LAYER_LOCATION, LanternModel::createBodyLayer);
        event.registerLayerDefinition(SoulModel.LAYER_LOCATION, SoulModel::createBodyLayer);

        //blocks
        event.registerLayerDefinition(CasketModel.LAYER_LOCATION, CasketModel::createBodyLayer);

        //items
        event.registerLayerDefinition(RequiemModel.LAYER_LOCATION, RequiemModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event)
    {
        //lacerate shards piercing the entity
        LacerateRenderer.render(event.getEntity(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource());

        //fester growths on the entity
        FesterRenderer.render(event.getEntity(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event)
    {
        CasketItemRenderer casketItemRenderer = new CasketItemRenderer();
        event.registerItem(new IClientItemExtensions()
        {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer()
            {
                return casketItemRenderer;
            }
        }, ECBlocks.CASKET.asItem());

        PrismaStorageItemRenderer prismaStorageItemRenderer = new PrismaStorageItemRenderer();
        event.registerItem(new IClientItemExtensions()
        {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer()
            {
                return prismaStorageItemRenderer;
            }
        }, ECBlocks.PRISMA_STORAGE.asItem());

        RequiemItemRenderer requiemItemRenderer = new RequiemItemRenderer();
        event.registerItem(new IClientItemExtensions()
        {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer()
            {
                return requiemItemRenderer;
            }
        }, ECItems.QUEENS_REQUIEM.get());

        RotdrawItemRenderer rotdrawItemRenderer = new RotdrawItemRenderer();
        event.registerItem(new IClientItemExtensions()
        {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer()
            {
                return rotdrawItemRenderer;
            }
        }, ECItems.ROTDRAW.get());
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event)
    {
        event.register(ECMenus.FLOATER.get(), FloaterScreen::new);
        event.register(ECMenus.TIMELESS_MARKER.get(), TimelessMarkerScreen::new);
        event.register(ECMenus.GLEEMSLATE_ANVIL.get(), GleemslateAnvilScreen::new);
        event.register(ECMenus.BUILDING_STICK.get(), BuildingStickScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(ECBlockEntities.FLOATER.get(), FloaterBlockRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.TIMELESS_MARKER.get(), TimelessMarkerRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.PRISMA_PANE.get(), PrismaPaneRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.PRISMA_BLOCK.get(), PrismaBlockRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.PRISMA_LANTERN.get(), PrismaLanternRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.CASKET.get(), CasketRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.GLEEMSLATE_ANVIL.get(), GleemslateAnvilRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.PRISMA_STORAGE.get(), PrismaStorageRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.RESONANCE_CRYSTAL.get(), ResonanceCrystalRenderer::new);
        event.registerBlockEntityRenderer(ECBlockEntities.WISP_LANTERN.get(), WispLanternRenderer::new);
    }

    @SubscribeEvent
    public static void buildingWheelClick(InputEvent.MouseButton.Pre event)
    {
        //clicks on the wheel only press its buttons
        if (!BuildingStickLayer.isWheelOpen) return;

        event.setCanceled(true);
        if (event.getAction() == GLFW.GLFW_PRESS && event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT)
            BuildingStickLayer.click();
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event)
    {
        //draw all prisma panes batched together
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
            PrismaPaneRenderer.flush();

        //building stick preview
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            BuildingStickPreview.render(event);
    }

    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles event)
    {
        RealityCrumbleLayer.shakeCamera(event);
    }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event)
    {
        event.registerSpriteSet(ECParticles.SCULK.get(), SculkParticle.Provider::new);
        event.registerSpriteSet(ECParticles.SCULK_PULL.get(), SculkPullParticle.Provider::new);
        event.registerSpriteSet(ECParticles.SCULK_STAR.get(), SculkStarParticle.Provider::new);
        event.registerSpriteSet(ECParticles.SCULK_SOUL.get(), SculkSoulParticle.Provider::new);
        event.registerSpriteSet(ECParticles.LACERATE_NEEDLE.get(), LacerateNeedleParticle.Provider::new);
        event.registerSpriteSet(ECParticles.FORGE_SPARK.get(), ForgeSparkParticle.Provider::new);
        event.registerSpriteSet(ECParticles.CONFETTI.get(), ForgeSparkParticle.ConfettiProvider::new);
        event.registerSpriteSet(ECParticles.BARRIER_SHARD.get(), BarrierShardParticle.Provider::new);
        event.registerSpecial(ECParticles.SOUL.get(), new SoulParticle.Provider());
    }

    public static final int[] RAINBOW = {0xaaFFAA00, 0xaaFF55FF, 0xaaFF55FF, 0xaa55cdff};

    @SubscribeEvent
    public static void onContainerScreenRenderForeground(ContainerScreenEvent.Render.Foreground event)
    {
        for (Slot slot : event.getContainerScreen().getMenu().slots)
        {
            ItemStack stack = slot.getItem();

            if (stack.has(ECDataComponents.TIMELESS.get()))
            {
                long time = System.currentTimeMillis();

                ScreenUtils.fillGradient(event.getGuiGraphics(), slot.x, slot.y, 16, 16,
                        ScreenUtils.gradient(time, 3000, RAINBOW),
                        ScreenUtils.gradient(time + 2000, 3000, RAINBOW)
                );
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event)
    {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null)
            return;

        if (mc.player.level().dimension().equals(Echoes.TIMELESS) && event.getName().equals(VanillaGuiLayers.FOOD_LEVEL))
            event.setCanceled(true);

        if (mc.player.level().dimension().equals(Echoes.TIMELESS) && event.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL))
            event.setCanceled(true);

        //no player list while holding the building stick
        if (mc.player.getMainHandItem().getItem() instanceof BuildingStickItem && event.getName().equals(VanillaGuiLayers.TAB_LIST))
            event.setCanceled(true);

        //empty hearts while reality crumbles
        if (event.getName().equals(VanillaGuiLayers.PLAYER_HEALTH))
            RealityCrumbleLayer.hideHealth(mc.player);
    }

    @SubscribeEvent
    public static void registerBlockColorHandlers(RegisterColorHandlersEvent.Block event)
    {
        event.register(
                (state, level, pos, tintIndex) ->
                        level != null && pos != null
                                ? BiomeColors.getAverageGrassColor(level, pos)
                                : GrassColor.get(0.5D, 1.0D),
                ECBlocks.GLEEMSLATE_GRASS.get(),
                ECBlocks.GLEEMSLATE_GRASS_SLAB.get()
        );
    }

    @SubscribeEvent
    public static void registerItemColorHandlers(RegisterColorHandlersEvent.Item event)
    {
        //same default grass color vanilla uses for the grass block item
        event.register(
                (stack, tintIndex) -> GrassColor.get(0.5D, 1.0D),
                ECBlocks.GLEEMSLATE_GRASS.get(),
                ECBlocks.GLEEMSLATE_GRASS_SLAB.get()
        );
    }
}
