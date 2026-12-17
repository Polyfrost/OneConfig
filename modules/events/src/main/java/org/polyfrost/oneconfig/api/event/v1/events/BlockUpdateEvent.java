package org.polyfrost.oneconfig.api.event.v1.events;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Experimental
public class BlockUpdateEvent implements Event {
    private final Object pos;
    private final Object state;

    public BlockUpdateEvent(Object pos, Object state) {
        this.pos = pos;
        this.state = state;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getPos() {
        return (T) pos;
    }

    // the event is shared by every Minecraft version, so the caller names the type
    @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
    public <T> T getState() {
        return (T) state;
    }
}
