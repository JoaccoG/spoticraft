package io.github.joaccog.spoticraft.common;

import jakarta.inject.Inject;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;

/** The client's resources, as the latest reload left them. */
final class ClientResources implements ResourceProvider {
    @Inject
    ClientResources() {}

    @Override
    public Optional<Resource> getResource(Identifier location) {
        return Minecraft.getInstance().getResourceManager().getResource(location);
    }
}
