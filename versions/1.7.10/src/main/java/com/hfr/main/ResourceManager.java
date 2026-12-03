package com.hfr.main;

import com.hfr.lib.RefStrings;
import com.hfr.client.render.GpuModel;
import com.hfr.client.render.GpuModelManager;

import net.minecraft.util.ResourceLocation;

public class ResourceManager {

	public static final int id_palisade = 10002;
	public static final int id_wall = 10003;
	public static final int id_berliner = 10004;

	public static final int id_sandbags = 10006;

	public static final GpuModel devon = GpuModelManager.obj("models/truck_busted.obj");
	public static final ResourceLocation devon_tex = new ResourceLocation(RefStrings.MODID, "textures/models/truck_busted.png");

	public static final GpuModel net = GpuModelManager.obj("models/net.obj");
	public static final ResourceLocation net_tex = new ResourceLocation(RefStrings.MODID, "textures/models/net.png");
	public static final ResourceLocation net_jammed_tex = new ResourceLocation(RefStrings.MODID, "textures/models/net_jammed.png");

	public static final GpuModel uni = GpuModelManager.obj("models/uni.obj");
	public static final ResourceLocation uni_tex = new ResourceLocation(RefStrings.MODID, "textures/models/uni.png");

	public static final GpuModel temple = GpuModelManager.obj("models/props/temple.obj",true);
	public static final ResourceLocation temple_tex = new ResourceLocation(RefStrings.MODID, "textures/models/temple.png");

	public static final GpuModel factory = GpuModelManager.obj("models/factory.obj",true);
	public static final ResourceLocation factory_tex = new ResourceLocation(RefStrings.MODID, "textures/models/factory.png");

	public static final GpuModel flag = GpuModelManager.obj("models/flag.obj",true);
	public static final ResourceLocation flag_tex = new ResourceLocation(RefStrings.MODID, "textures/models/flag.png");
	public static final ResourceLocation flag_conq_tex = new ResourceLocation(RefStrings.MODID, "textures/models/flag_conq.png");

	public static final GpuModel cap = GpuModelManager.obj("models/cap.obj",true);
	public static final ResourceLocation cap_tex = new ResourceLocation(RefStrings.MODID, "textures/models/cap.png");
	public static final ResourceLocation cap_point_tex = new ResourceLocation(RefStrings.MODID, "textures/models/cap_point.png");

	public static final GpuModel flag_big = GpuModelManager.obj("models/flag_big.obj",true);

	public static final GpuModel statue = GpuModelManager.obj("models/ModelStatue.obj");
	public static final ResourceLocation statue_tex = new ResourceLocation(RefStrings.MODID, "textures/models/statue.png");

    public static final GpuModel mill = GpuModelManager.obj("models/grainmill.obj");
    public static final float MILL_ROTOR_Y = 4.73F;
    public static final float MILL_ROTOR_Z = -1.59F;
    public static final ResourceLocation mill_tex = new ResourceLocation(RefStrings.MODID, "textures/models/grainmill.png");
    public static final GpuModel hesco = GpuModelManager.obj("models/props/hesco.obj");
    public static final ResourceLocation hesco_tex = new ResourceLocation(RefStrings.MODID, "textures/models/hesco.png");
    public static final GpuModel tent = GpuModelManager.obj("models/props/warp_tent.obj");
    public static final ResourceLocation tent_tex = new ResourceLocation(RefStrings.MODID, "textures/models/warp_tent.png");

    public static void register() {
        GpuModelManager.register();
    }
}
