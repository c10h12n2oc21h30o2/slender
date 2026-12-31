package dev.two.slender.map;

import java.util.List;
import java.util.Map;

public record Ambience(List<SoundZone> sounds, List<MapLight> lights, List<String> phrases) {
    public static final Ambience NONE = new Ambience(List.of(), List.of(), List.of());

    public Ambience(List<SoundZone> sounds, List<MapLight> lights, List<String> phrases) {
        sounds = List.copyOf(sounds);
        lights = List.copyOf(lights);
        phrases = List.copyOf(phrases);
        this.sounds = sounds;
        this.lights = lights;
        this.phrases = phrases;
    }

    public Ambience offset(int x, int y, int z) {
        return new Ambience(this.sounds.stream().map((soundZone) -> {
            return soundZone.offset(x, y, z);
        }).toList(), this.lights.stream().map((mapLight) -> {
            return mapLight.offset(x, y, z);
        }).toList(), this.phrases);
    }

    public List<String> phrasesOr(List<String> lines) {
        return this.phrases.isEmpty() ? lines : this.phrases;
    }

    public void writeTo(Map<String, Object> map) {
        if (!this.sounds.isEmpty()) {
            map.put("sounds", this.sounds.stream().map(SoundZone::serialize).toList());
        }

        if (!this.lights.isEmpty()) {
            map.put("lights", this.lights.stream().map(MapLight::serialize).toList());
        }

        if (!this.phrases.isEmpty()) {
            map.put("phrases", this.phrases);
        }

    }

    public static Ambience readFrom(Map<String, ?> map) {
        List<String> strings = strings(map.get("sounds"));
        List<String> lines = strings(map.get("lights"));
        List<String> phrases = strings(map.get("phrases"));
        return strings.isEmpty() && lines.isEmpty() && phrases.isEmpty() ? NONE : new Ambience(strings.stream().map(SoundZone::parse).toList(), lines.stream().map(MapLight::parse).toList(), phrases);
    }

    private static List<String> strings(Object o) {
        List out;
        if (o instanceof List list) {
            out = list.stream().map(Object::toString).toList();
        } else {
            out = List.of();
        }

        return out;
    }

    public List<SoundZone> sounds() {
        return this.sounds;
    }

    public List<MapLight> lights() {
        return this.lights;
    }

    public List<String> phrases() {
        return this.phrases;
    }
}
