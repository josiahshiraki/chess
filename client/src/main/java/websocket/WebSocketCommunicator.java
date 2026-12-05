package websocket;

import websocket.messages.ServerMessage;

import jakarta.websocket.*;
import java.net.URI;

public class WebSocketCommunicator extends Endpoint{

    private final ServerMessageObserver observer;
    private Session session;

    public WebSocketCommunicator(ServerMessageObserver observer){
        this.observer = observer;
    }

    public void connect(String serverUrl) throws Exception{
        URI uri = new URI(serverUrl);
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        this.session = container.connectToServer(this, uri);
    }

    @Override
    public void onOpen(Session session, EndpointConfig config){
        System.out.println("Connected to WebSocket server!");
        session.addMessageHandler((MessageHandler.Whole<String>) message ->
        {
            System.out.println("Server says: " + message);
        });
    }
}
