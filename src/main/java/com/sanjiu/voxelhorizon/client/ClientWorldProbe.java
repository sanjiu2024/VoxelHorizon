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

/** Samples a 3x3 grid of 32^3 LOD sections after the client enters a world. */
public final class ClientWorldProbe {

    private static List<LodSection> sampledSections = Collections.emptyList();
    private static LodSection sampledCenter;

    private int ticksInWorld;
    private boolean done;
    private boolean autoWorldTried;
    private boolean daySet;

    public static List<LodSection> getSampledSections() {
        return sampledSections;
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
            done = false;
            sampledSections = Collections.emptyList();
            if (!autoWorldTried && mc.currentScreen instanceof GuiMainMenu
                && new File("voxelhorizon-autoworld").isFile()) {
                autoWorldTried = true;
                VoxelHorizon.LOG.info("VoxelHorizon autoworld: launching New World");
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
            if (!daySet) {
                daySet = true;
                mc.theWorld.setWorldTime(6000L);
            }
        }
        if (done) return;
        if (++ticksInWorld < 40) return;
        int px = (int) Math.floor(mc.thePlayer.posX);
        if (!mc.theWorld.blockExists(px, (int) Math.floor(mc.thePlayer.posY), (int) Math.floor(mc.thePlayer.posZ))) {
            return;
        }
        done = true;
        try {
            int py = (int) Math.floor(mc.thePlayer.posY);
            int pz = (int) Math.floor(mc.thePlayer.posZ);
            int centerX = Math.floorDiv(px, 32);
            int centerZ = Math.floorDiv(pz, 32);
            int baseY = Math.max(0, Math.min(224, Math.floorDiv(py, 32) * 32));
            List<LodSection> sections = new ArrayList<LodSection>();
            LodSection center = null;
            int nonEmpty = 0;
            int nonAirTotal = 0;
            int quadsTotal = 0;
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int bx = (centerX + dx) * 32;
                    int bz = (centerZ + dz) * 32;
                    VoxelizedSection section = WorldLodSampler.sample(mc.theWorld, bx, baseY, bz);
                    int nonAir = section.nonAirCount();
                    nonAirTotal += nonAir;
                    if (nonAir == 0) continue;
                    LodMesh mesh = LodMeshBuilder.build(section);
                    if (mesh.count == 0) continue;
                    LodSection lodSection = new LodSection(bx, baseY, bz, mesh);
                    sections.add(lodSection);
                    if (dx == 0 && dz == 0) center = lodSection;
                    nonEmpty++;
                    quadsTotal += mesh.count;
                }
            }
            sampledSections = sections;
            sampledCenter = center;
            VoxelHorizon.LOG.info(
                "VoxelHorizon world probe: PASS center={},{},{} sampled=9 nonEmpty={} nonAir={} quads={} playerBlock={}",
                centerX * 32,
                baseY,
                centerZ * 32,
                nonEmpty,
                nonAirTotal,
                quadsTotal,
                sectionAt(mc, px, py, pz, centerX * 32, baseY, centerZ * 32));
        } catch (Throwable t) {
            VoxelHorizon.LOG.error("VoxelHorizon world probe: FAIL", t);
        }
    }

    private static int sectionAt(Minecraft mc, int px, int py, int pz, int baseX, int baseY, int baseZ) {
        return mc.theWorld.getBlock(px, py, pz) == null ? 0
            : net.minecraft.block.Block.getIdFromBlock(mc.theWorld.getBlock(px, py, pz));
    }
}
