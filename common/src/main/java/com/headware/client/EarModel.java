package com.headware.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;

/** Parsed voxel model: resolution, palette and occupied cells. */
public final class EarModel {
    private final int resolution;
    private final int[] palette;
    private final Map<Long, Integer> voxels;
    private final float unit;

    private EarModel(int resolution, int[] palette, Map<Long, Integer> voxels) {
        this.resolution = resolution;
        this.palette = palette;
        this.voxels = voxels;
        this.unit = 1.0F / resolution;
    }

    public static EarModel parse(String text) {
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        int resolution = root.get("resolution").getAsInt();
        if (resolution < 4 || resolution > 64) {
            throw new IllegalArgumentException("Unsupported resolution");
        }
        JsonArray paletteArray = root.getAsJsonArray("palette");
        int[] palette = new int[paletteArray.size()];
        for (int index = 0; index < palette.length; index++) {
            String value = paletteArray.get(index).getAsString();
            palette[index] = Integer.parseInt(value.startsWith("#") ? value.substring(1) : value, 16);
        }
        Map<Long, Integer> voxels = new HashMap<>();
        for (JsonElement element : root.getAsJsonArray("voxels")) {
            JsonArray voxel = element.getAsJsonArray();
            int color = voxel.get(3).getAsInt();
            if (color < 0 || color >= palette.length) {
                continue;
            }
            voxels.put(pack(voxel.get(0).getAsInt(), voxel.get(1).getAsInt(),
                    voxel.get(2).getAsInt()), color);
        }
        return new EarModel(resolution, palette, voxels);
    }

    public static long pack(int x, int y, int z) {
        return (long) (x + 32768) << 32 | (long) (y + 32768) << 16 | (z + 32768);
    }

    public Map<Long, Integer> voxels() {
        return voxels;
    }

    public int[] palette() {
        return palette;
    }

    public float unit() {
        return unit;
    }
}
