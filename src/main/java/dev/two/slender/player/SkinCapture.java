package dev.two.slender.player;

import com.destroystokyo.paper.profile.ProfileProperty;
import java.util.Collection;
import java.util.Optional;

public final class SkinCapture {
    private SkinCapture() {
    }

    public static Optional<ProfileProperty> signedTextures(Collection<ProfileProperty> profileProperties) {
        return profileProperties.stream().filter((profileProperty) -> {
            return "textures".equals(profileProperty.getName()) && profileProperty.isSigned();
        }).findFirst();
    }
}
