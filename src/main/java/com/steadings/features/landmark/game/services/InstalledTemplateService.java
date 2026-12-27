package com.steadings.features.landmark.game.services;

import static com.steadings.core.constants.Constants.Landmark.AIR;

import com.steadings.features.landmark.domain.entities.LoadedLandmarkEntity;
import com.steadings.features.landmark.domain.entities.TemplateCheckEntity;
import com.steadings.features.landmark.domain.entities.TemplateReportEntity;
import com.steadings.features.landmark.domain.entities.VariantEntity;
import com.steadings.features.landmark.game.parsers.TemplateParser;
import com.steadings.shared.domain.entities.PointEntity;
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
public final class InstalledTemplateService {
    /** Only static methods. */
    private InstalledTemplateService() {}

    /** Reads every installed template a landmark names and checks its positions against it. */
    public static TemplateReportEntity check(MinecraftServer server, LoadedLandmarkEntity loaded) {
        String where = "Landmark '" + loaded.landmark().id() + "': ";
        List<String> fatal = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<String, Set<String>> containers = new HashMap<>();
        for (VariantEntity variant : loaded.landmark().variants()) {
            if (!variant.installed()) continue;
            String template = variant.template();
            Optional<StructureTemplate> found =
                    server.getStructureManager().get(ResourceLocation.parse(template));
            if (found.isEmpty()) {
                fatal.add(
                        where + "there is no template '" + template + "' (is its mod installed?)");
                continue;
            }
            TemplateCheckEntity check = TemplateParser.inspect(found.get().save(new CompoundTag()));
            check.problem()
                    .or(() -> variant.at().problem(check.size(), check.blocks().keySet()))
                    .or(() -> check.keepProblem(loaded.landmark().anchor(), variant.at().anchor()))
                    .ifPresent(problem ->
                            fatal.add(where + "template '" + template + "': " + problem));
            check.warning()
                    .ifPresent(warning ->
                            warnings.add(where + "template '" + template + "': " + warning));
            variant.at()
                    .loot()
                    .forEach((name, points) -> {
                        for (PointEntity point : points)
                            containers
                                    .computeIfAbsent(name, key -> new HashSet<>())
                                    .add(check.blocks().getOrDefault(point, AIR));
                    });
        }
        return new TemplateReportEntity(fatal, warnings, containers);
    }
}
