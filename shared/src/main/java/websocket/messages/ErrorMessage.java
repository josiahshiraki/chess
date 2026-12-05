package websocket.messages;

public class ErrorMessage extends ServerMessage{
    private final String error;
    public ErrorMessage(String error) {
        super(ServerMessage.ServerMessageType.ERROR);
        this.error = error;
    }

    public String getError(){
        return this.error;
    }
}
