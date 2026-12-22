package com.sanjiu.voxelhorizon.client;

import net.minecraft.client.Minecraft;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;
import com.sanjiu.voxelhorizon.core.WorldEngine;
import com.sanjiu.voxelhorizon.integration.WorldLodSampler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Runs one real-world 32^3 sample after the client enters a world. */
public final class ClientWorldProbe {

    private int ticksInWorld;
    private boolean done;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            ticksInWorld = 0;
            done = false;
            return;
        }
        if (done) return;
        if (++ticksInWorld < 40) return;
        done = true;
        try {
            int px = (int) Math.floor(mc.thePlayer.posX);
            int py = (int) Math.floor(mc.thePlayer.posY);
            int pz = (int) Math.floor(mc.thePlayer.posZ);
            int bx = Math.floorDiv(px, 32) * 32;
            int by = Math.max(0, Math.min(224, Math.floorDiv(py, 32) * 32));
            int bz = Math.floorDiv(pz, 32) * 32;
            VoxelizedSection section = WorldLodSampler.sample(mc.theWorld, bx, by, bz);
            WorldEngine engine = new WorldEngine();
            engine.insertLevel0(0, 0, 0, section);
            VoxelHorizon.LOG.info(
                "VoxelHorizon world probe: PASS base={},{},{} nonAir={} sections={} playerBlock={}",
                bx,
                by,
                bz,
                section.nonAirCount(),
                engine.sectionCount(),
                section.getBlockId(px - bx, py - by, pz - bz));
        } catch (Throwable t) {
            VoxelHorizon.LOG.error("VoxelHorizon world probe: FAIL", t);
        }
    }
}
