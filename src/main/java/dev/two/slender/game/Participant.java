package dev.two.slender.game;

import java.util.UUID;

public final class Participant {
    public final UUID id;
    public final String name;
    public Role role;
    public SurvivorState state;

    public Participant(UUID id, String name) {
        this.role = Role.SURVIVOR;
        this.id = id;
        this.name = name;
    }
}
