package websocket;

import com.google.gson.Gson;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import websocket.commands.UserGameCommand;

import jakarta.websocket.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.io.IOException;

public class WebSocketCommunicator extends Endpoint{

    private final ServerMessageObserver observer;
    private final Session session;

    public WebSocketCommunicator(String url, ServerMessageObserver observer)
            throws DeploymentException, IOException, URISyntaxException {

        //socketURI:  http://localhost:8080 -> ws://localhost:8080/ws
        this.observer = observer;
        url = url.replace("http", "ws");
        URI socketURI = new URI(url + "/ws");
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();

        this.session = container.connectToServer(this, socketURI);
    }

    @Override
    public void onOpen(Session session, EndpointConfig config){
        //opens and displays message received from server
        session.setMaxIdleTimeout(3600000);
        System.out.println("Connected to WebSocket server!");


        session.addMessageHandler(String.class, message -> {
                ServerMessage response = new Gson().fromJson(message, ServerMessage.class);
                switch(response.getServerMessageType()){
                    case ServerMessage.ServerMessageType.NOTIFICATION -> response = new Gson().fromJson(message, NotificationMessage.class); //prints error
                    case ServerMessage.ServerMessageType.ERROR -> response = new Gson().fromJson(message, ErrorMessage.class); //prints notification
                    case ServerMessage.ServerMessageType.LOAD_GAME -> response = new Gson().fromJson(message, LoadGameMessage.class); //redraws the board
                }
                observer.notify(response);
        });
    }


    public void send(UserGameCommand command) throws IOException {
        //converts to json <String> sends text via JSON through ws
        String json = new Gson().toJson(command);
        session.getBasicRemote().sendText(json);
    }

    public void close() throws IOException{
        if(session != null && session.isOpen()){
            session.close();
        }
    }
}
