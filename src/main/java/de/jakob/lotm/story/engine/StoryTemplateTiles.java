package de.jakob.lotm.story.engine;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class StoryTemplateTiles {

    static final int TILE = 24;

    record Tile(StructureTemplate template, BlockPos origin, StructurePlaceSettings settings, BoundingBox box) {}

    private StoryTemplateTiles() {}

    static boolean worthTiling(StructureTemplate template) {
        Vec3i size = template.getSize();
        return size.getX() * size.getZ() > 96 * 96;
    }

    @SuppressWarnings("unchecked")
    static List<Tile> split(StructureTemplate template, HolderGetter<Block> blocks, BlockPos origin, StructurePlaceSettings settings,
                            java.util.Set<String> excludeEntities) {
        List<StructureTemplate.Palette> palettes;
        List<StructureTemplate.StructureEntityInfo> entities;
        try {
            Field pf = ObfuscationReflectionHelper.findField(StructureTemplate.class, "palettes");
            Field ef = ObfuscationReflectionHelper.findField(StructureTemplate.class, "entityInfoList");
            palettes = (List<StructureTemplate.Palette>) pf.get(template);
            entities = (List<StructureTemplate.StructureEntityInfo>) ef.get(template);
        } catch (Exception e) {
            throw new IllegalStateException("cannot read the template", e);
        }
        if (palettes.size() != 1) throw new IllegalStateException("templates with several palettes are not tiled");
        Vec3i size = template.getSize();

        Map<Long, List<StructureTemplate.StructureBlockInfo>> blockTiles = new LinkedHashMap<>();
        for (StructureTemplate.StructureBlockInfo info : palettes.get(0).blocks()) {
            blockTiles.computeIfAbsent(key(info.pos().getX() / TILE, info.pos().getZ() / TILE), k -> new ArrayList<>()).add(info);
        }
        Map<Long, List<StructureTemplate.StructureEntityInfo>> entityTiles = new HashMap<>();
        for (StructureTemplate.StructureEntityInfo info : entities) {
            if (excludeEntities.contains(info.nbt.getString("id"))) continue;
            entityTiles.computeIfAbsent(key(info.blockPos.getX() / TILE, info.blockPos.getZ() / TILE), k -> new ArrayList<>()).add(info);
        }

        BlockPos pivot = settings.getRotationPivot();
        List<Tile> out = new ArrayList<>();
        for (var e : blockTiles.entrySet()) {
            int tx = (int) (e.getKey() >> 32), tz = (int) (long) e.getKey().intValue();
            int ox = tx * TILE, oz = tz * TILE;
            int w = Math.min(TILE, size.getX() - ox), d = Math.min(TILE, size.getZ() - oz);
            CompoundTag tag = new CompoundTag();
            ListTag palette = new ListTag();
            Map<BlockState, Integer> index = new HashMap<>();
            ListTag blockList = new ListTag();
            for (StructureTemplate.StructureBlockInfo info : e.getValue()) {
                int i = index.computeIfAbsent(info.state(), st -> {
                    palette.add(NbtUtils.writeBlockState(st));
                    return palette.size() - 1;
                });
                CompoundTag b = new CompoundTag();
                b.put("pos", ints(info.pos().getX() - ox, info.pos().getY(), info.pos().getZ() - oz));
                b.putInt("state", i);
                if (info.nbt() != null) b.put("nbt", info.nbt().copy());
                blockList.add(b);
            }
            ListTag entityList = new ListTag();
            for (StructureTemplate.StructureEntityInfo info : entityTiles.getOrDefault(e.getKey(), List.of())) {
                CompoundTag en = new CompoundTag();
                ListTag pos = new ListTag();
                pos.add(DoubleTag.valueOf(info.pos.x - ox));
                pos.add(DoubleTag.valueOf(info.pos.y));
                pos.add(DoubleTag.valueOf(info.pos.z - oz));
                en.put("pos", pos);
                en.put("blockPos", ints(info.blockPos.getX() - ox, info.blockPos.getY(), info.blockPos.getZ() - oz));
                en.put("nbt", info.nbt.copy());
                entityList.add(en);
            }
            tag.put("palette", palette);
            tag.put("blocks", blockList);
            tag.put("entities", entityList);
            tag.put("size", ints(w, size.getY(), d));
            tag.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
            StructureTemplate tile = new StructureTemplate();
            tile.load(blocks, tag);
            // Same transform as the whole template: rotate around the same world point, offset by the tile's corner.
            StructurePlaceSettings ts = settings.copy().setRotationPivot(new BlockPos(pivot.getX() - ox, pivot.getY(), pivot.getZ() - oz));
            BlockPos to = origin.offset(ox, 0, oz);
            out.add(new Tile(tile, to, ts, tile.getBoundingBox(ts, to)));
        }
        return out;
    }

    private static long key(int tx, int tz) {
        return ((long) tx << 32) | (tz & 0xFFFFFFFFL);
    }

    private static ListTag ints(int... v) {
        ListTag l = new ListTag();
        for (int i : v) l.add(IntTag.valueOf(i));
        return l;
    }
}
