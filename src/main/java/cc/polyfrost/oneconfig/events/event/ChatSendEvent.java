package cc.polyfrost.oneconfig.events.event;

public class ChatSendEvent extends CancellableEvent {
    public String message;

    public ChatSendEvent(String message) {
        this.message = message;
    }
}
