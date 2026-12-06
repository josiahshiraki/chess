package websocket.messages;

public class ErrorMessage extends ServerMessage{
    private final String errorMessage;
    public ErrorMessage(String error) {
        super(ServerMessage.ServerMessageType.ERROR);
        this.errorMessage = error;
    }

    public String getError(){
        return this.errorMessage;
    }
}
