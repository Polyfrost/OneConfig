package org.polyfrost.oneconfig.api.event.v1.events;

public class PlayerInteractEvent extends Event.Cancellable {

    public enum Action {
        LEFT,
        RIGHT
    }

    public enum Type {
        BLOCK,
        ENTITY,
        AIR
    }

    private final Object player;
    private final Action action;
    private final Type type;

    public PlayerInteractEvent(Object player, Action action, Type type) {
        this.player = player;
        this.action = action;
        this.type = type;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getPlayer() {
        return (T) player;
    }

    public Action getAction() {
        return action;
    }

    public Type getType() {
        return type;
    }

}
