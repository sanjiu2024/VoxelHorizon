package com.sanjiu.voxelhorizon.client;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMesh;
import com.sanjiu.voxelhorizon.core.LodMeshBuilder;
import com.sanjiu.voxelhorizon.core.LodSection;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;
import com.sanjiu.voxelhorizon.integration.WorldLodSampler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Continuously samples a 3x3 grid of 32^3 LOD sections as the player moves. */
public final class ClientWorldProbe {

    private static final int RESAMPLE_COOLDOWN_TICKS = 20;
    private static final int DEFAULT_GRID_SECTIONS = 5;
    private static final int TEST_256_GRID_SECTIONS = 8;
    private static final double DEFAULT_RENDER_DISTANCE_BLOCKS = 80.0;
    private static final double TEST_256_RENDER_DISTANCE_BLOCKS = 256.0;

    private static List<LodSection> sampledSections = Collections.emptyList();
    private static List<LodSection> renderSections = Collections.emptyList();

    private final boolean test256Mode = new File("voxelhorizon-256chunks").isFile();
    private static LodSection sampledCenter;

    private int ticksInWorld;
    private int cooldown;
    private int lastCenterX = Integer.MIN_VALUE;
    private int lastBaseY = Integer.MIN_VALUE;
    private int lastCenterZ = Integer.MIN_VALUE;
    private boolean autoWorldTried;
    private boolean autoMoveTried;

    public static List<LodSection> getSampledSections() {
        return sampledSections;
    }

    public static List<LodSection> getRenderSections() {
        return renderSections;
    }

    public static LodSection getSampledCenter() {
        return sampledCenter;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            ticksInWorld = 0;
            cooldown = 0;
            lastCenterX = Integer.MIN_VALUE;
            lastBaseY = Integer.MIN_VALUE;
            lastCenterZ = Integer.MIN_VALUE;
            sampledSections = Collections.emptyList();
            renderSections = Collections.emptyList();
            sampledCenter = null;
            autoMoveTried = false;
            if (!autoWorldTried && mc.currentScreen instanceof GuiMainMenu
                && new File("voxelhorizon-autoworld").isFile()) {
                autoWorldTried = true;
                VoxelHorizon.LOG.info("VoxelHorizon autoworld: launching VHTest");
                mc.launchIntegratedServer(
                    "VHTest",
                    "VHTest",
                    new WorldSettings(0L, WorldSettings.GameType.SURVIVAL, true, false, WorldType.DEFAULT));
            }
            return;
        }
        if (autoWorldTried) {
            mc.thePlayer.capabilities.disableDamage = true;
            mc.thePlayer.fallDistance = 0.0F;
            if (mc.thePlayer.motionY < 0.0D) mc.thePlayer.motionY = 0.0D;
            if (mc.currentScreen instanceof GuiIngameMenu) mc.displayGuiScreen(null);
            mc.theWorld.setWorldTime(6000L);
            maybeAutoMove(mc);
        }
        if (++ticksInWorld < 40) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        int px = (int) Math.floor(mc.thePlayer.posX);
        int py = (int) Math.floor(mc.thePlayer.posY);
        int pz = (int) Math.floor(mc.thePlayer.posZ);
        if (!mc.theWorld.blockExists(px, py, pz)) return;
        int centerX = Math.floorDiv(px, 32);
        int baseY = Math.max(0, Math.min(224, Math.floorDiv(py, 32) * 32));
        int centerZ = Math.floorDiv(pz, 32);
        if (centerX == lastCenterX && baseY == lastBaseY && centerZ == lastCenterZ) return;
        sample(mc, px, py, pz, centerX, baseY, centerZ);
    }

    private void maybeAutoMove(Minecraft mc) {
        if (autoMoveTried || !new File("voxelhorizon-automove").isFile() || ticksInWorld < 160) return;
        autoMoveTried = true;
        mc.thePlayer.setPosition(mc.thePlayer.posX + 32.0, mc.thePlayer.posY, mc.thePlayer.posZ);
        VoxelHorizon.LOG.info("VoxelHorizon automove: moved +32 X");
    }

    private void sample(Minecraft mc, int px, int py, int pz, int centerX, int baseY, int centerZ) {
        try {
            List<LodSection> sections = new ArrayList<LodSection>();
            List<LodSection> visible = new ArrayList<LodSection>();
            LodSection center = null;
            int candidates = 0;
            int sampled = 0;
            int nonEmpty = 0;
            int nonAirTotal = 0;
            int quadsTotal = 0;
            long sampleNanos = 0L;
            long meshNanos = 0L;
            int grid = test256Mode ? TEST_256_GRID_SECTIONS : DEFAULT_GRID_SECTIONS;
            double renderDistance = test256Mode ? TEST_256_RENDER_DISTANCE_BLOCKS : DEFAULT_RENDER_DISTANCE_BLOCKS;
            int gridStart = -(grid / 2);
            int gridEnd = gridStart + grid - 1;
            for (int dz = gridStart; dz <= gridEnd; dz++) {
                for (int dx = gridStart; dx <= gridEnd; dx++) {
                    candidates++;
                    int bx = (centerX + dx) * 32;
                    int bz = (centerZ + dz) * 32;
                    double ddx = bx + 16.0 - px;
                    double ddy = baseY + 16.0 - py;
                    double ddz = bz + 16.0 - pz;
                    if (ddx * ddx + ddy * ddy + ddz * ddz > renderDistance * renderDistance) continue;
                    long sampleStart = System.nanoTime();
                    VoxelizedSection section = WorldLodSampler.sample(mc.theWorld, bx, baseY, bz);
                    sampleNanos += System.nanoTime() - sampleStart;
                    sampled++;
                    int nonAir = section.nonAirCount();
                    nonAirTotal += nonAir;
                    if (nonAir == 0) continue;
                    long meshStart = System.nanoTime();
                    LodMesh mesh = LodMeshBuilder.build(section);
                    meshNanos += System.nanoTime() - meshStart;
                    if (mesh.count == 0) continue;
                    LodSection lodSection = new LodSection(bx, baseY, bz, mesh);
                    sections.add(lodSection);
                    visible.add(lodSection);
                    if (dx == 0 && dz == 0) center = lodSection;
                    nonEmpty++;
                    quadsTotal += mesh.count;
                }
            }
            sampledSections = sections;
            renderSections = visible;
            sampledCenter = center;
            lastCenterX = centerX;
            lastBaseY = baseY;
            lastCenterZ = centerZ;
            cooldown = RESAMPLE_COOLDOWN_TICKS;
            VoxelHorizon.LOG.info(
                "VoxelHorizon world probe: PASS center={},{},{} grid={}x{} chunks={} candidates={} sampled={} visible={} nonEmpty={} nonAir={} quads={} sampleMs={} meshMs={} playerBlock={}",
                centerX * 32,
                baseY,
                centerZ * 32,
                grid,
                grid,
                grid * grid * 4,
                candidates,
                sampled,
                visible.size(),
                nonEmpty,
                nonAirTotal,
                quadsTotal,
                sampleNanos / 1_000_000.0,
                meshNanos / 1_000_000.0,
                sectionAt(mc, px, py, pz));
        } catch (Throwable t) {
            VoxelHorizon.LOG.error("VoxelHorizon world probe: FAIL", t);
        }
    }

    private static int sectionAt(Minecraft mc, int px, int py, int pz) {
        return mc.theWorld.getBlock(px, py, pz) == null ? 0
            : net.minecraft.block.Block.getIdFromBlock(mc.theWorld.getBlock(px, py, pz));
    }
}
