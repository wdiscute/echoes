package com.wdiscute.echoes;

import com.wdiscute.echoes.blocks.anvil.GleemslateAnvilScreen;
import com.wdiscute.echoes.builder.client.BuilderWispScreen;
import com.wdiscute.echoes.network.ECCBBarrierShatterPayload;
import com.wdiscute.echoes.network.ECCBPlaySoundPayload;
import com.wdiscute.echoes.network.ECCBTemperStrikePayload;
import com.wdiscute.echoes.network.ECCBWispFreedPayload;
import com.wdiscute.echoes.registry.ECItemProperties;
import com.wdiscute.echoes.registry.ECParticles;
import com.wdiscute.echoes.wisps.WispAPI;
import com.wdiscute.echoes.wisps.WispLanternBlockEntity;
import com.wdiscute.echoes.wisps.WispLanternRenderer;
import com.wdiscute.echoes.wisps.WispParticle;
import com.wdiscute.echoes.wisps.WispScreen;
import com.wdiscute.libtooltips.RGBEffect;
import com.wdiscute.libtooltips.Tooltips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.apache.commons.lang3.tuple.Triple;

@Mod(value = Echoes.MOD_ID, dist = Dist.CLIENT)
public class EchoesClient
{
    public EchoesClient(ModContainer modContainer)
    {
        Tooltips.registerProcessor("eccommon", (t, s, e) -> Component.literal(t));

        Tooltips.registerProcessor("ecuncommon",
                (t, s, e) -> ECTooltipGradient.process(t,
                        Triple.of(11, 185, 2),
                        Triple.of(2, 185, 69)
                ));

        Tooltips.registerProcessor("ecrare",
                (t, s, e) -> ECTooltipGradient.process(t,
                        Triple.of(20, 40, 120),
                        Triple.of(100, 180, 255)
                ));

        Tooltips.registerProcessor("ecepic",
                (t, s, e) -> ECTooltipGradient.process(t,
                        Triple.of(61, 0, 255),
                        Triple.of(255, 0, 224)
                ));

        Tooltips.registerProcessor("eclegendary", RGBEffect::process);
    }

    public static void temperStrike(ECCBTemperStrikePayload payload)
    {
        if (Minecraft.getInstance().screen instanceof GleemslateAnvilScreen screen)
            screen.onStrike(payload.percent(), payload.doubled(), payload.rankedUp());
    }

    public static void barrierShatter(ECCBBarrierShatterPayload payload)
    {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        RandomSource random = level.getRandom();

        for (ECCBBarrierShatterPayload.Shard shard : payload.shards())
        {
            Vec3 facing = switch (shard.facing())
            {
                case NORTH -> new Vec3(0, 0, -1);
                case SOUTH -> new Vec3(0, 0, 1);
                case EAST -> new Vec3(1, 0, 0);
                case WEST -> new Vec3(-1, 0, 0);
                case NORTHEAST -> new Vec3(1, 0, -1).normalize();
                case SOUTHEAST -> new Vec3(1, 0, 1).normalize();
                case SOUTHWEST -> new Vec3(-1, 0, 1).normalize();
                case NORTHWEST -> new Vec3(-1, 0, -1).normalize();
            };
            Vec3 side = new Vec3(-facing.z, 0, facing.x);

            for (int i = 0; i < 8; i++)
            {
                //spread across the pane, thin along the facing
                Vec3 pos = shard.pos().getCenter()
                        .add(side.scale(random.nextDouble() - 0.5))
                        .add(facing.scale((random.nextDouble() - 0.5) * 0.2))
                        .add(0, random.nextDouble() - 0.5, 0);

                //pushed out the way the pane faces with some spread
                Vec3 push = facing.scale(0.15 + random.nextDouble() * 0.2)
                        .add(random.nextGaussian() * 0.05, random.nextGaussian() * 0.05, random.nextGaussian() * 0.05);

                level.addParticle(ECParticles.BARRIER_SHARD.get(), true, pos.x, pos.y, pos.z, push.x, push.y, push.z);
            }
        }
    }

    public static void openWispScreen(WispLanternBlockEntity be)
    {
        Minecraft.getInstance().setScreen(new WispScreen(be));
    }

    public static void openWispIdScreen(WispLanternBlockEntity be)
    {
        Minecraft.getInstance().setScreen(new BuilderWispScreen(be));
    }

    public static void wispFreed(ECCBWispFreedPayload payload)
    {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;

        Entity player = level.getEntity(payload.player());
        if (player == null) return;

        if (!(level.getBlockEntity(payload.pos()) instanceof WispLanternBlockEntity be)) return;

        //stays lit if someone else frees it later
        if (player == Minecraft.getInstance().player || !WispAPI.has(Minecraft.getInstance().player, be.wisp))
            be.freedAt = level.getGameTime();

        boolean hanging = be.getBlockState().getValue(LanternBlock.HANGING);
        for (int i = 0; i < WispLanternRenderer.WISPS; i++)
            Minecraft.getInstance().particleEngine.add(new WispParticle(level, payload.pos(), hanging, player, i));
    }

    public static void realityCrumble()
    {
        RealityCrumbleLayer.start = System.currentTimeMillis();
        RealityCrumbleLayer.playedStage = 0;
    }

    public static void playSoundPayload(ECCBPlaySoundPayload ecdbPlaySoundPayload)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        SoundEvent sound = switch (ecdbPlaySoundPayload.sound())
        {
            case "shriek" -> SoundEvents.SCULK_SHRIEKER_SHRIEK;
            case "beacon_deactivate" -> SoundEvents.BEACON_DEACTIVATE;
            case "beacon_activate" -> SoundEvents.BEACON_ACTIVATE;
            default -> SoundEvents.TOTEM_USE;
        };

        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(sound, ecdbPlaySoundPayload.pitch(), ecdbPlaySoundPayload.volume())
        );
    }

    public static class ECTooltipGradient
    {
        public static MutableComponent process(String text, Triple<Integer, Integer, Integer> firstColor, Triple<Integer, Integer, Integer> secondColor)
        {
            boolean bold;

            if (text.startsWith("§l"))
            {
                bold = true;
                text = text.replaceFirst("§l", "");
            }
            else
                bold = false;


            MutableComponent component = Component.empty();

            double time = System.currentTimeMillis() * 0.0006d;

            for (int i = 0; i < text.length(); i++)
            {
                component.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(Style.EMPTY
                        .withColor((getColorForIndex(i, time, firstColor, secondColor)))
                        .withBold(bold)
                ));
            }

            return component;
        }

        public static int getColorForIndex(int seed, double time, Triple<Integer, Integer, Integer> firstColor, Triple<Integer, Integer, Integer> secondColor)
        {
            double wavelength = 50.0;
            double t = time + (seed / wavelength) * (2.0 * Math.PI);
            double blend = (Math.sin(t) + 1.0) / 2.0;

            // Dark blue
            int r1 = firstColor.getLeft();
            int g1 = firstColor.getMiddle();
            int b1 = firstColor.getRight();

            // Bright blue
            int r2 = secondColor.getLeft();
            int g2 = secondColor.getMiddle();
            int b2 = secondColor.getRight();

            //ThapPGT bit shifting bs
            int r = (int) (r1 + (r2 - r1) * blend);
            int g = (int) (g1 + (g2 - g1) * blend);
            int b = (int) (b1 + (b2 - b1) * blend);

            return (255 << 24) | (r << 16) | (g << 8) | b;
        }
    }
}
