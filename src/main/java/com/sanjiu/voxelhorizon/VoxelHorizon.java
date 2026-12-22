package com.sanjiu.voxelhorizon;

import net.minecraftforge.common.MinecraftForge;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.sanjiu.voxelhorizon.client.ClientLodBackendRenderer;
import com.sanjiu.voxelhorizon.client.ClientWorldProbe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(
    modid = VoxelHorizon.MODID,
    name = VoxelHorizon.NAME,
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]")
public final class VoxelHorizon {

    public static final String MODID = "voxelhorizon";
    public static final String NAME = "VoxelHorizon";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOG.info("VoxelHorizon {} loaded (dev client)", Tags.VERSION);
        LOG.info("VoxelHorizon dev self-test: {}", DevSelfTest.run());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (FMLCommonHandler.instance()
            .getSide()
            .isClient()) {
            FMLCommonHandler.instance()
                .bus()
                .register(new ClientWorldProbe());
            MinecraftForge.EVENT_BUS.register(new ClientLodBackendRenderer());
        }
    }
}
