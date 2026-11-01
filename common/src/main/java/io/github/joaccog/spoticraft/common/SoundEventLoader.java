package io.github.joaccog.spoticraft.common;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import io.github.joaccog.spoticraft.core.catalog.Placements.SoundEntry;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundEventRegistration;
import net.minecraft.client.resources.sounds.SoundEventRegistrationSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the sound events of every resource pack the way the game's sound manager does: the {@code sounds.json} of
 * each namespace, from the lowest pack to the highest, with the game's own deserializer.
 */
final class SoundEventLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(SoundEventLoader.class);
    private static final String SOUNDS = "sounds.json";
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(SoundEventRegistration.class, new SoundEventRegistrationSerializer())
            .create();
    private static final TypeToken<Map<String, SoundEventRegistration>> EVENTS = new TypeToken<>() {};

    @Inject
    SoundEventLoader() {}

    /** Where the game plays each sound file. A file that cannot be read is skipped, as the game skips it. */
    Placements load(ResourceManager resources) {
        Placements.Builder placements = Placements.builder();
        for (String namespace : resources.getNamespaces()) {
            for (Resource file : resources.getResourceStack(Identifier.fromNamespaceAndPath(namespace, SOUNDS))) {
                read(namespace, file, placements);
            }
        }
        return placements.build();
    }

    private static void read(String namespace, Resource file, Placements.Builder placements) {
        try (Reader reader = file.openAsReader()) {
            Map<String, SoundEventRegistration> events = GSON.fromJson(reader, EVENTS);
            for (Map.Entry<String, SoundEventRegistration> event : events.entrySet()) {
                Identifier id = Identifier.fromNamespaceAndPath(namespace, event.getKey());
                SoundEventRegistration registration = event.getValue();
                placements.event(id.toString(), registration.isReplace(), entries(registration.getSounds()));
            }
        } catch (IOException | RuntimeException e) {
            // The game already logs a warning for this file, so a debug line is enough here.
            LOGGER.debug("Skipped {} of {}", SOUNDS, file.sourcePackId(), e);
        }
    }

    private static List<SoundEntry> entries(List<Sound> sounds) {
        return sounds.stream()
                .map(sound -> switch (sound.getType()) {
                    case FILE ->
                        (SoundEntry) new SoundEntry.File(sound.getLocation().toString());
                    case SOUND_EVENT -> new SoundEntry.Event(sound.getLocation().toString());
                })
                .toList();
    }
}
