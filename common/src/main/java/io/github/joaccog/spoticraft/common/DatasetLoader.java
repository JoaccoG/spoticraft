package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Dataset;
import io.github.joaccog.spoticraft.core.catalog.DatasetParser;
import io.github.joaccog.spoticraft.core.catalog.InvalidDatasetException;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Reads the curated dataset from the client's resources. The mod ships it in {@code assets/spoticraft/dataset/}, and
 * resource packs and mods extend it there: their composers and tags add to the ones below them, and an album file
 * replaces the album with the same name.
 */
final class DatasetLoader {
    private static final Identifier COMPOSERS =
            Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "dataset/composers.json");
    private static final Identifier TAGS = Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "dataset/tags.json");
    private static final FileToIdConverter ALBUMS = FileToIdConverter.json("dataset/albums");

    private final DatasetParser parser;

    @Inject
    DatasetLoader(DatasetParser parser) {
        this.parser = parser;
    }

    /** Combines the dataset of every resource pack. A file that cannot be read is skipped and becomes a problem. */
    Loaded load(ResourceManager resources) {
        Dataset.Builder builder = Dataset.builder();
        List<String> problems = new ArrayList<>();
        for (Resource file : resources.getResourceStack(COMPOSERS)) {
            read(file, COMPOSERS, parser::composers, problems).ifPresent(builder::composers);
        }
        for (Resource file : resources.getResourceStack(TAGS)) {
            read(file, TAGS, parser::tags, problems).ifPresent(builder::tags);
        }
        for (Map.Entry<Identifier, Resource> file :
                ALBUMS.listMatchingResources(resources).entrySet()) {
            if (file.getKey().getNamespace().equals(Spoticraft.MOD_ID)) {
                read(file.getValue(), file.getKey(), parser::album, problems).ifPresent(builder::album);
            }
        }
        Dataset dataset = builder.build();
        problems.addAll(builder.problems());
        return new Loaded(dataset, problems);
    }

    private static <T> Optional<T> read(Resource file, Identifier location, Reading<T> reading, List<String> problems) {
        try (Reader reader = file.openAsReader()) {
            return Optional.of(reading.read(reader));
        } catch (InvalidDatasetException | IOException e) {
            problems.add("%s in %s: %s".formatted(location, file.sourcePackId(), e.getMessage()));
            return Optional.empty();
        }
    }

    /**
     * The dataset and what had to be left out of it.
     *
     * @param problems one line per skipped file or reference, naming the file and the pack it came from
     */
    record Loaded(Dataset dataset, List<String> problems) {
        Loaded {
            problems = List.copyOf(problems);
        }
    }

    @FunctionalInterface
    private interface Reading<T> {
        T read(Reader file) throws InvalidDatasetException;
    }
}
