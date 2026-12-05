package handler;

import io.javalin.websocket.*;
import com.google.gson.Gson;
import websocket.commands.UserGameCommand;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

public class WebSocketHandler {
    public void onConnect(WsConnectContext ctx){
        // sends message when web socket Conn success
        System.out.println("WebSocket connected!");
    }

    public void onMessage(WsMessageContext ctx){
        // opens and displays message from client

        //convert back to JSON "Deserialization"
        UserGameCommand command = new Gson().fromJson(
                ctx.message(), UserGameCommand.class
        );

        NotificationMessage notification = new NotificationMessage("Potatoes taste better fried");

        System.out.println("Command: " + command.getCommandType());
        System.out.println("Auth Token: " + command.getAuthToken());
        System.out.println("Game ID: " + command.getGameID());

        String json = new Gson().toJson(notification);
        ctx.send(json);

    }

    public void onClose(WsCloseContext ctx){
        System.out.println("WebSocket Disconnected");
    }

    public void onError(WsErrorContext ctx){
        System.out.println("WebSocket Error: " + ctx.error());
    }
}
