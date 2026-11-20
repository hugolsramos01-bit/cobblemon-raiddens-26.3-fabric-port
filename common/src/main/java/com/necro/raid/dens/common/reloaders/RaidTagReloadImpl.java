package com.necro.raid.dens.common.reloaders;

import  com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.mixins.tags.TagEntryMixin;
import net.minecraft.resources.Identifier;
import com.necro.raid.dens.common.registry.CustomRaidRegistries;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.util.*;

public class RaidTagReloadImpl extends AbstractReloadImpl {
    private final Map<Identifier, TagFile> files;

    public RaidTagReloadImpl() {
        super("tags/raid/boss", DataType.JSON);
        this.files = new HashMap<>();
    }

    @Override
    public void load(@NotNull ResourceManager manager) {
        this.preLoad();

        manager.listResources(this.path, path -> path.toString().endsWith(this.suffix())).forEach((id, resource) -> {
            List<Resource> resources = manager.getResourceStack(id);
            for (Resource res : resources) {
                try (InputStream input = res.open()) {
                    Identifier key = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath().replace(this.idRemove, "").replace(this.suffix(), ""));
                    this.loadJson(input, key);
                } catch (Exception e) {
                    this.onError(id, e);
                }
            }
        });

        this.postLoad();
    }

    @Override
    protected void preLoad() {
        this.files.clear();
    }

    @Override
    protected void onLoad(Identifier key, JsonObject object) {
        TagFile tag = TagFile.CODEC.decode(JsonOps.INSTANCE, object).getOrThrow().getFirst();
        TagFile existing = this.files.get(key);
        if (existing == null || tag.replace()) this.files.put(key, tag);
        else this.files.put(key, this.mergeTags(existing, tag));
    }

    @Override
    protected void onError(Identifier id, Exception e) {
        CobblemonRaidDens.LOGGER.error("Failed to load boss tag {}", id, e);
    }

    @Override
    protected void postLoad() {
        CustomRaidRegistries.RAID_REGISTRY.setTags(this.resolve(this.files));
    }

    private TagFile mergeTags(TagFile base, TagFile additional) {
        List<TagEntry> combined = new ArrayList<>(base.entries());
        combined.addAll(additional.entries());
        return new TagFile(combined, false);
    }

    private Map<Identifier, Set<Identifier>> resolve(Map<Identifier, TagFile> files) {
        Map<Identifier, Set<Identifier>> resolved = new HashMap<>();

        for (var entry : files.entrySet()) {
            resolveTag(entry.getKey(), files, resolved, new HashSet<>());
        }

        return resolved;
    }

    private Set<Identifier> resolveTag(Identifier id, Map<Identifier, TagFile> all,
                                             Map<Identifier, Set<Identifier>> cache, Set<Identifier> visited) {
        if (cache.containsKey(id)) return cache.get(id);
        if (!visited.add(id)) throw new IllegalStateException("Circular tag reference in " + id);

        TagFile file = all.get(id);
        if (file == null) return Set.of();

        Set<Identifier> elements = new HashSet<>();
        for (TagEntry tag : file.entries()) {
            if (((TagEntryMixin) tag).isTag()) elements.addAll(this.resolveTag(((TagEntryMixin) tag).getId(), all, cache, visited));
            else elements.add(((TagEntryMixin) tag).getId());
        }

        cache.put(id, elements);
        return elements;
    }
}
