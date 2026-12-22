package com.sanjiu.voxelhorizon.client;

import java.io.File;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMesh;
import com.sanjiu.voxelhorizon.core.LodMeshBuilder;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;
import com.sanjiu.voxelhorizon.core.WorldEngine;
import com.sanjiu.voxelhorizon.integration.WorldLodSampler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Runs one real-world 32^3 sample after the client enters a world. */
public final class ClientWorldProbe {

    private static VoxelizedSection sampledSection;
    private static LodMesh sampledMesh;
    private static int baseX, baseY, baseZ;

    private int ticksInWorld;
    private boolean done;
    private boolean autoWorldTried;

    public static VoxelizedSection getSampledSection() {
        return sampledSection;
    }

    public static LodMesh getSampledMesh() {
        return sampledMesh;
    }

    public static int getBaseX() {
        return baseX;
    }

    public static int getBaseY() {
        return baseY;
    }

    public static int getBaseZ() {
        return baseZ;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            ticksInWorld = 0;
            done = false;
            sampledSection = null;
            sampledMesh = null;
            if (!autoWorldTried && mc.currentScreen instanceof GuiMainMenu
                && new File("voxelhorizon-autoworld").isFile()) {
                autoWorldTried = true;
                VoxelHorizon.LOG.info("VoxelHorizon autoworld: launching New World");
                mc.launchIntegratedServer("New World", "New World", null);
            }
            return;
        }
        if (autoWorldTried && mc.currentScreen instanceof GuiIngameMenu) {
            mc.displayGuiScreen(null);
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
            baseX = Math.floorDiv(px, 32) * 32;
            baseY = Math.max(0, Math.min(224, Math.floorDiv(py, 32) * 32));
            baseZ = Math.floorDiv(pz, 32) * 32;
            VoxelizedSection section = WorldLodSampler.sample(mc.theWorld, baseX, baseY, baseZ);
            LodMesh mesh = LodMeshBuilder.build(section);
            sampledSection = section;
            sampledMesh = mesh;
            WorldEngine engine = new WorldEngine();
            engine.insertLevel0(0, 0, 0, section);
            VoxelHorizon.LOG.info(
                "VoxelHorizon world probe: PASS base={},{},{} nonAir={} sections={} quads={} playerBlock={}",
                baseX,
                baseY,
                baseZ,
                section.nonAirCount(),
                engine.sectionCount(),
                mesh.count,
                section.getBlockId(px - baseX, py - baseY, pz - baseZ));
        } catch (Throwable t) {
            VoxelHorizon.LOG.error("VoxelHorizon world probe: FAIL", t);
        }
    }
}
