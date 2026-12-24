package com.sanjiu.voxelhorizon.client;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;

import com.gtnewhorizons.angelica.glsm.backend.BackendManager;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.sanjiu.voxelhorizon.VoxelHorizon;
import com.sanjiu.voxelhorizon.core.LodMesh;
import com.sanjiu.voxelhorizon.core.LodMeshBuilder;
import com.sanjiu.voxelhorizon.core.LodSection;
import com.sanjiu.voxelhorizon.core.VoxelizedSection;
import com.sanjiu.voxelhorizon.integration.Lod1Sampler;
import com.sanjiu.voxelhorizon.integration.LodLevelSampler;
import com.sanjiu.voxelhorizon.integration.WorldLodSampler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Incrementally samples a grid of 32^3 LOD sections and swaps in the completed list. */
public final class ClientWorldProbe {

    private static final int RESAMPLE_COOLDOWN_TICKS = 20;
    private static final int SECTIONS_PER_TICK = 2;
    private static final int DEFAULT_GRID_SECTIONS = 5;
    private static final int TEST_256_GRID_SECTIONS = 8;
    private static final int LOD256_GRID_SECTIONS = 4;
    private static final int LOD_Y_LAYERS = 4;
    private static final double DEFAULT_RENDER_DISTANCE_BLOCKS = 80.0;
    private static final double TEST_256_RENDER_DISTANCE_BLOCKS = 256.0;

    private static List<LodSection> sampledSections = Collections.emptyList();
    private static List<LodSection> renderSections = Collections.emptyList();
    private static LodSection sampledCenter;
    private static boolean lod1024Active;
    private static boolean lod4096Active;

    private final boolean test256Mode = new File("voxelhorizon-256chunks").isFile();
    private final boolean lod1Mode = new File("voxelhorizon-lod1").isFile();
    private final boolean lod1RingMode = new File("voxelhorizon-lod1ring").isFile();
    private final boolean lod2Mode = new File("voxelhorizon-lod2").isFile();
    private final boolean lod3Mode = new File("voxelhorizon-lod3").isFile();
    private final boolean lod256Mode = new File("voxelhorizon-256lod").isFile();
    private final boolean lod4096Mode = new File("voxelhorizon-4096lod").isFile();
    private final boolean lod1024Mode = new File("voxelhorizon-1024lod").isFile()
        || (!new File("voxelhorizon-legacy").isFile() && !new File("voxelhorizon-256chunks").isFile()
            && !lod1Mode
            && !lod1RingMode
            && !lod2Mode
            && !lod3Mode
            && !lod256Mode
            && !lod4096Mode);

    private int ticksInWorld;
    private int cooldown;
    private int lastCenterX = Integer.MIN_VALUE;
    private int lastBaseY = Integer.MIN_VALUE;
    private int lastCenterZ = Integer.MIN_VALUE;
    private boolean autoWorldTried;
    private boolean autoMoveTried;
    private boolean autoMove2Tried;
    private boolean vistaTried;
    private boolean lodRenderDistanceCapped;
    private Job activeJob;
    private Lod256Job activeLod256Job;
    private int lastLod256CenterX = Integer.MIN_VALUE;
    private int lastLod256BaseY = Integer.MIN_VALUE;
    private int lastLod256CenterZ = Integer.MIN_VALUE;
    private final Map<String, VoxelizedSection> lodCache = new HashMap<String, VoxelizedSection>();

    public static List<LodSection> getSampledSections() {
        return sampledSections;
    }

    public static List<LodSection> getRenderSections() {
        return renderSections;
    }

    public static LodSection getSampledCenter() {
        return sampledCenter;
    }

    public static boolean isLod1024Active() {
        return lod1024Active;
    }

    public static boolean isLod4096Active() {
        return lod4096Active;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            ticksInWorld = 0;
            cooldown = 0;
            activeJob = null;
            lastCenterX = Integer.MIN_VALUE;
            lastBaseY = Integer.MIN_VALUE;
            lastCenterZ = Integer.MIN_VALUE;
            sampledSections = Collections.emptyList();
            renderSections = Collections.emptyList();
            sampledCenter = null;
            activeLod256Job = null;
            lastLod256CenterX = Integer.MIN_VALUE;
            lastLod256BaseY = Integer.MIN_VALUE;
            lastLod256CenterZ = Integer.MIN_VALUE;
            lodCache.clear();
            autoMoveTried = false;
            autoMove2Tried = false;
            vistaTried = false;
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
            maybeVista(mc);
        }
        if (new File("voxelhorizon-clearweather").isFile() && mc.theWorld != null) {
            mc.theWorld.setRainStrength(0.0F);
            if (mc.theWorld.getWorldInfo() != null) mc.theWorld.getWorldInfo().setRaining(false);
        }
        if ((lod1024Mode || lod4096Mode) && !lodRenderDistanceCapped) {
            lodRenderDistanceCapped = true;
            int current = mc.gameSettings.renderDistanceChunks;
            if (current > 8) {
                mc.gameSettings.renderDistanceChunks = 8;
                VoxelHorizon.LOG.info("VoxelHorizon LOD: vanilla render distance {} -> 8 chunks", current);
            }
        }
        if (++ticksInWorld < 40) return;
        if (lod256Mode || lod1024Mode || lod4096Mode) {
            tickLod256(mc);
            return;
        }
        if (activeJob != null) {
            processJob(mc);
            return;
        }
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
        startJob(centerX, baseY, centerZ, px, py, pz);
        processJob(mc);
    }

    private void tickLod256(Minecraft mc) {
        if (activeLod256Job != null) {
            processLod256(mc);
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        int px = (int) Math.floor(mc.thePlayer.posX);
        int py = (int) Math.floor(mc.thePlayer.posY);
        int pz = (int) Math.floor(mc.thePlayer.posZ);
        if (!mc.theWorld.blockExists(px, py, pz)) return;
        int centerX = Math.floorDiv(px, 64);
        int baseY = Math.max(0, Math.min(192, Math.floorDiv(py, 64) * 64));
        int centerZ = Math.floorDiv(pz, 64);
        if (centerX == lastLod256CenterX && baseY == lastLod256BaseY && centerZ == lastLod256CenterZ) return;
        int grid = lod4096Mode ? 16 : (lod1024Mode ? 8 : 4);
        int yLayers = LOD_Y_LAYERS;
        activeLod256Job = new Lod256Job(centerX, baseY, centerZ, px, py, pz, grid, yLayers);
        processLod256(mc);
    }

    private void processLod256(Minecraft mc) {
        Lod256Job job = activeLod256Job;
        int dx = job.nextDx;
        int dz = job.nextDz;
        int dy = job.nextY;
        job.nextDx++;
        if (job.nextDx > job.grid / 2 - 1) {
            job.nextDx = -job.grid / 2;
            job.nextDz++;
        }
        if (job.nextDz > job.grid / 2 - 1) {
            job.nextDz = -job.grid / 2;
            job.nextY++;
        }
        int bx = (job.centerX + dx) * 64;
        int bz = (job.centerZ + dz) * 64;
        String ck = key(bx, dy * 64, bz);
        VoxelizedSection cached = lodCache.get(ck);
        LodSection section;
        if (cached != null) {
            section = new LodSection(bx, dy * 64, bz, new LodMesh(new long[0], 0), 2, cached);
        } else {
            long sampleStart = System.nanoTime();
            section = Lod1Sampler.sampleNoMesh(mc.theWorld, bx, dy * 64, bz, BackendManager.RENDER_BACKEND);
            job.sampleNanos += System.nanoTime() - sampleStart;
            if (section.coarse != null) {
                if (lodCache.size() > 4096) lodCache.clear();
                lodCache.put(ck, section.coarse);
            }
        }
        job.sectionsSampled++;
        job.ticks++;
        job.all.add(section);
        if (job.nextY >= job.yLayers) {
            commitLod256(job);
            activeLod256Job = null;
        }
    }

    private void commitLod256(Lod256Job job) {
        List<LodSection> rebuilt = new ArrayList<LodSection>();
        Map<String, LodSection> byPos = new HashMap<String, LodSection>();
        for (LodSection s : job.all) byPos.put(key(s.baseX, s.baseY, s.baseZ), s);
        int nonEmpty = 0;
        int quads = 0;
        for (LodSection s : job.all) {
            if (s.coarse == null) continue;
            VoxelizedSection[] neighbors = new VoxelizedSection[6];
            neighbors[0] = coarseAt(byPos, s.baseX + 64, s.baseY, s.baseZ);
            neighbors[1] = coarseAt(byPos, s.baseX - 64, s.baseY, s.baseZ);
            neighbors[2] = coarseAt(byPos, s.baseX, s.baseY + 64, s.baseZ);
            neighbors[3] = coarseAt(byPos, s.baseX, s.baseY - 64, s.baseZ);
            neighbors[4] = coarseAt(byPos, s.baseX, s.baseY, s.baseZ + 64);
            neighbors[5] = coarseAt(byPos, s.baseX, s.baseY, s.baseZ - 64);
            if (s.coarse.nonAirCount() == 0) continue;
            byte[] boundary = boundarySolid(neighbors);
            rebuilt.add(new LodSection(s.baseX, s.baseY, s.baseZ, s.mesh, s.scale, s.coarse, boundary));
            nonEmpty++;
        }
        job.nonEmpty = nonEmpty;
        job.quadsTotal = quads;
        sampledSections = rebuilt;
        renderSections = rebuilt;
        sampledCenter = null;
        lastLod256CenterX = job.centerX;
        lastLod256BaseY = job.baseY;
        lastLod256CenterZ = job.centerZ;
        cooldown = RESAMPLE_COOLDOWN_TICKS;
        lod1024Active = job.grid == 8;
        lod4096Active = job.grid == 16;
        String label = job.grid == 16 ? "lod4096 probe" : (job.grid == 8 ? "lod1024 probe" : "lod256 probe");
        VoxelHorizon.LOG.info(
            "VoxelHorizon " + label
                + ": PASS grid={}x{}x{} chunks={} sampled={} nonEmpty={} quads={} sampleMs={} jobTicks={}",
            job.grid,
            job.grid,
            job.yLayers,
            job.grid * job.grid * 16,
            job.sectionsSampled,
            job.nonEmpty,
            job.quadsTotal,
            job.sampleNanos / 1_000_000.0,
            job.ticks);
    }

    private static byte[] boundarySolid(VoxelizedSection[] neighbors) {
        byte[] out = new byte[6 * 1024];
        for (int face = 0; face < 6; face++) {
            VoxelizedSection n = neighbors[face];
            if (n == null) continue;
            for (int a = 0; a < 32; a++) {
                for (int b = 0; b < 32; b++) {
                    int x, y, z;
                    if (face == 0) { x = 0; y = a; z = b; }
                    else if (face == 1) { x = 31; y = a; z = b; }
                    else if (face == 2) { x = b; y = 0; z = a; }
                    else if (face == 3) { x = b; y = 31; z = a; }
                    else if (face == 4) { x = b; y = a; z = 0; }
                    else { x = b; y = a; z = 31; }
                    if (n.getStateId(x, y, z) != 0) out[face * 1024 + a * 32 + b] = 1;
                }
            }
        }
        return out;
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    private static VoxelizedSection coarseAt(Map<String, LodSection> map, int x, int y, int z) {
        LodSection s = map.get(key(x, y, z));
        return s == null ? null : s.coarse;
    }

    private void maybeVista(Minecraft mc) {
        if (vistaTried || !new File("voxelhorizon-vista").isFile() || ticksInWorld < 80) return;
        vistaTried = true;
        mc.thePlayer.setPosition(mc.thePlayer.posX, 96.0, mc.thePlayer.posZ);
        mc.thePlayer.rotationPitch = 12.0F;
        mc.thePlayer.rotationYaw = 90.0F;
        VoxelHorizon.LOG.info("VoxelHorizon vista: moved to y=96 pitch=12");
    }

    private void maybeAutoMove(Minecraft mc) {
        if (!new File("voxelhorizon-automove").isFile()) return;
        if (!autoMoveTried && ticksInWorld >= 160) {
            autoMoveTried = true;
            mc.thePlayer.setPosition(mc.thePlayer.posX + 32.0, mc.thePlayer.posY, mc.thePlayer.posZ);
            VoxelHorizon.LOG.info("VoxelHorizon automove: moved +32 X");
        }
        if (!autoMove2Tried && ticksInWorld >= 520) {
            autoMove2Tried = true;
            mc.thePlayer.setPosition(mc.thePlayer.posX + 32.0, mc.thePlayer.posY, mc.thePlayer.posZ);
            VoxelHorizon.LOG.info("VoxelHorizon automove2: moved +32 X");
        }
    }

    private void startJob(int centerX, int baseY, int centerZ, int px, int py, int pz) {
        int grid = test256Mode ? TEST_256_GRID_SECTIONS : DEFAULT_GRID_SECTIONS;
        double renderDistance = test256Mode ? TEST_256_RENDER_DISTANCE_BLOCKS : DEFAULT_RENDER_DISTANCE_BLOCKS;
        int gridStart = -(grid / 2);
        int gridEnd = gridStart + grid - 1;
        activeJob = new Job(centerX, baseY, centerZ, px, py, pz, grid, renderDistance, gridStart, gridEnd);
    }

    private void processJob(Minecraft mc) {
        Job job = activeJob;
        for (int i = 0; i < SECTIONS_PER_TICK && job.nextDz <= job.gridEnd; i++) {
            int dx = job.nextDx;
            int dz = job.nextDz;
            job.nextDx++;
            if (job.nextDx > job.gridEnd) {
                job.nextDx = job.gridStart;
                job.nextDz++;
            }
            job.candidates++;
            int bx = (job.centerX + dx) * 32;
            int bz = (job.centerZ + dz) * 32;
            double ddx = bx + 16.0 - job.px;
            double ddy = job.baseY + 16.0 - job.py;
            double ddz = bz + 16.0 - job.pz;
            if (ddx * ddx + ddy * ddy + ddz * ddz > job.renderDistance * job.renderDistance) continue;

            long sampleStart = System.nanoTime();
            VoxelizedSection section = WorldLodSampler.sample(mc.theWorld, bx, job.baseY, bz);
            job.sampleNanos += System.nanoTime() - sampleStart;
            job.sampled++;
            int nonAir = section.nonAirCount();
            job.nonAirTotal += nonAir;
            if (nonAir == 0) continue;

            long meshStart = System.nanoTime();
            LodMesh mesh = LodMeshBuilder.build(section, true);
            job.meshNanos += System.nanoTime() - meshStart;
            if (mesh.count == 0) continue;

            LodSection lodSection = new LodSection(bx, job.baseY, bz, mesh);
            job.sections.add(lodSection);
            job.visible.add(lodSection);
            if (dx == 0 && dz == 0) job.center = lodSection;
            job.nonEmpty++;
            job.quadsTotal += mesh.count;
        }
        job.ticks++;
        if (job.nextDz > job.gridEnd) {
            commit(job);
            activeJob = null;
        }
    }

    private void commit(Job job) {
        sampledSections = job.sections;
        List<LodSection> render = new ArrayList<LodSection>();
        if (lod1RingMode) {
            for (LodSection s : job.visible) {
                int dx = Math.abs((s.baseX - job.centerX * 32) / 32);
                int dz = Math.abs((s.baseZ - job.centerZ * 32) / 32);
                if (dx <= 1 && dz <= 1) render.add(s);
            }
            int c64x = Math.floorDiv(job.centerX * 32 + 16, 64) * 64;
            int c64z = Math.floorDiv(job.centerZ * 32 + 16, 64) * 64;
            int l1y = Math.max(0, Math.min(192, Math.floorDiv(job.baseY + 16, 64) * 64));
            int[] xs = { c64x - 128, c64x + 64 };
            int[] zs = { c64z - 128, c64z + 64 };
            int groups = 0;
            int ringQuads = 0;
            for (int x : xs) {
                for (int z : zs) {
                    LodSection l1 = Lod1Sampler.sample(Minecraft.getMinecraft().theWorld, x, l1y, z);
                    render.add(l1);
                    groups++;
                    ringQuads += l1.mesh.count;
                }
            }
            VoxelHorizon.LOG
                .info("VoxelHorizon lod1 ring probe: PASS groups={} baseY={} quads={} scale=2", groups, l1y, ringQuads);
        } else if (lod1Mode) {
            render.addAll(job.visible);
            int l1x = Math.floorDiv(job.centerX * 32, 64) * 64;
            int l1z = Math.floorDiv(job.centerZ * 32, 64) * 64;
            int l1y = Math.max(0, Math.min(192, Math.floorDiv(job.baseY, 64) * 64));
            LodSection lod1 = Lod1Sampler.sample(Minecraft.getMinecraft().theWorld, l1x, l1y, l1z);
            render.add(lod1);
            VoxelHorizon.LOG.info(
                "VoxelHorizon lod1 probe: PASS base={},{},{} quads={} scale={}",
                l1x,
                l1y,
                l1z,
                lod1.mesh.count,
                lod1.scale);
        } else {
            render.addAll(job.visible);
        }
        if (lod3Mode) {
            int l3x = Math.floorDiv(job.centerX * 32 + 16, 256) * 256;
            int l3z = Math.floorDiv(job.centerZ * 32 + 16, 256) * 256;
            int l3y = Math.max(0, Math.min(256, Math.floorDiv(job.baseY + 16, 256) * 256));
            LodSection lod3 = LodLevelSampler.sample(Minecraft.getMinecraft().theWorld, 3, l3x, l3y, l3z);
            render.add(lod3);
            VoxelHorizon.LOG.info(
                "VoxelHorizon lod3 probe: PASS base={},{},{} quads={} scale={}",
                l3x,
                l3y,
                l3z,
                lod3.mesh.count,
                lod3.scale);
        }
        if (lod2Mode) {
            int l2x = Math.floorDiv(job.centerX * 32 + 16, 128) * 128;
            int l2z = Math.floorDiv(job.centerZ * 32 + 16, 128) * 128;
            int l2y = Math.max(0, Math.min(128, Math.floorDiv(job.baseY + 16, 128) * 128));
            LodSection lod2 = LodLevelSampler.sample(Minecraft.getMinecraft().theWorld, 2, l2x, l2y, l2z);
            render.add(lod2);
            VoxelHorizon.LOG.info(
                "VoxelHorizon lod2 probe: PASS base={},{},{} quads={} scale={}",
                l2x,
                l2y,
                l2z,
                lod2.mesh.count,
                lod2.scale);
        }
        renderSections = render;
        sampledCenter = job.center;
        lastCenterX = job.centerX;
        lastBaseY = job.baseY;
        lastCenterZ = job.centerZ;
        cooldown = RESAMPLE_COOLDOWN_TICKS;
        VoxelHorizon.LOG.info(
            "VoxelHorizon world probe: PASS center={},{},{} grid={}x{} chunks={} candidates={} sampled={} visible={} nonEmpty={} nonAir={} quads={} sampleMs={} meshMs={} jobTicks={} playerBlock={}",
            job.centerX * 32,
            job.baseY,
            job.centerZ * 32,
            job.grid,
            job.grid,
            job.grid * job.grid * 4,
            job.candidates,
            job.sampled,
            job.visible.size(),
            job.nonEmpty,
            job.nonAirTotal,
            job.quadsTotal,
            job.sampleNanos / 1_000_000.0,
            job.meshNanos / 1_000_000.0,
            job.ticks,
            sectionAt(job));
    }

    private static int sectionAt(Job job) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.theWorld.getBlock(job.px, job.py, job.pz) == null ? 0
            : net.minecraft.block.Block.getIdFromBlock(mc.theWorld.getBlock(job.px, job.py, job.pz));
    }

    private static final class Lod256Job {

        final int centerX;
        final int baseY;
        final int centerZ;
        final int px;
        final int py;
        final int pz;
        final int grid;
        final int yLayers;
        final List<LodSection> visible = new ArrayList<LodSection>();
        final List<LodSection> all = new ArrayList<LodSection>();
        int nextDx;
        int nextDz;
        int nextY;
        int sectionsSampled;
        int nonEmpty;
        int quadsTotal;
        long sampleNanos;
        int ticks;

        Lod256Job(int centerX, int baseY, int centerZ, int px, int py, int pz, int grid, int yLayers) {
            this.centerX = centerX;
            this.baseY = baseY;
            this.centerZ = centerZ;
            this.px = px;
            this.py = py;
            this.pz = pz;
            this.grid = grid;
            this.yLayers = yLayers;
            this.nextDx = -grid / 2;
            this.nextDz = -grid / 2;
            this.nextY = 0;
        }
    }

    private static final class Job {

        final int centerX;
        final int baseY;
        final int centerZ;
        final int px;
        final int py;
        final int pz;
        final int grid;
        final double renderDistance;
        final int gridStart;
        final int gridEnd;
        final List<LodSection> sections = new ArrayList<LodSection>();
        final List<LodSection> visible = new ArrayList<LodSection>();
        int nextDx;
        int nextDz;
        int candidates;
        int sampled;
        int nonEmpty;
        int nonAirTotal;
        int quadsTotal;
        long sampleNanos;
        long meshNanos;
        int ticks;
        LodSection center;

        Job(int centerX, int baseY, int centerZ, int px, int py, int pz, int grid, double renderDistance, int gridStart,
            int gridEnd) {
            this.centerX = centerX;
            this.baseY = baseY;
            this.centerZ = centerZ;
            this.px = px;
            this.py = py;
            this.pz = pz;
            this.grid = grid;
            this.renderDistance = renderDistance;
            this.gridStart = gridStart;
            this.gridEnd = gridEnd;
            this.nextDx = gridStart;
            this.nextDz = gridStart;
        }
    }
}
