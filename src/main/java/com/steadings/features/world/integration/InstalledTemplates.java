package com.steadings.features.world.integration;

import com.steadings.features.landmark.domain.LoadedLandmark;
import com.steadings.features.landmark.domain.TemplateCheck;
import com.steadings.features.landmark.domain.TemplateReport;
import com.steadings.features.landmark.domain.Variant;
import com.steadings.features.landmark.integration.TemplateInspector;
import com.steadings.shared.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Checks the templates a landmark takes from installed mods and datapacks. Only a running server
 * has them, so this does for them what the loader does for files.
 */
public final class InstalledTemplates {
    /** Only static methods. */
    private InstalledTemplates() {}

    /** Reads every installed template a landmark names and checks its positions against it. */
    public static TemplateReport check(MinecraftServer server, LoadedLandmark loaded) {
        String where = "Landmark '" + loaded.landmark().id() + "': ";
        List<String> fatal = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<String, Set<String>> containers = new HashMap<>();
        for (Variant variant : loaded.landmark().variants()) {
            if (!variant.installed()) continue;
            String template = variant.template();
            Optional<StructureTemplate> found =
                    server.getStructureManager().get(ResourceLocation.parse(template));
            if (found.isEmpty()) {
                fatal.add(
                        where + "there is no template '" + template + "' (is its mod installed?)");
                continue;
            }
            TemplateCheck check = TemplateInspector.inspect(found.get().save(new CompoundTag()));
            check.problem()
                    .or(() -> variant.at().problem(check.size(), check.blocks().keySet()))
                    .ifPresent(problem ->
                            fatal.add(where + "template '" + template + "': " + problem));
            check.warning()
                    .ifPresent(warning ->
                            warnings.add(where + "template '" + template + "': " + warning));
            warnings.addAll(
                    check.leftovers().stream()
                            .map(left -> where + "template '" + template + "' " + left)
                            .toList());
            variant.at()
                    .loot()
                    .forEach((name, points) -> {
                        for (Point point : points)
                            containers
                                    .computeIfAbsent(name, key -> new HashSet<>())
                                    .add(check.blocks().getOrDefault(point, "minecraft:air"));
                    });
        }
        return new TemplateReport(fatal, warnings, containers);
    }
}
