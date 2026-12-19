package org.polyfrost.oneconfig.api.event.v1.events;

public class SoundPlayedEvent implements Event {

    private final String name;
    private final Object category;
    private Object sound;

    public SoundPlayedEvent(String name, Object category, Object sound) {
        this.name = name;
        this.category = category;
        this.sound = sound;
    }

    public String getName() {
        return name;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getCategory() {
        return (T) category;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getSound() {
        return (T) sound;
    }

    public void setSound(Object sound) {
        this.sound = sound;
    }

}
