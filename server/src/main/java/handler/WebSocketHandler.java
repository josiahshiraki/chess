package handler;

import io.javalin.websocket.*;

public class WebSocketHandler {
    public void onConnect(WsConnectContext ctx){
        System.out.println("WebSocket connected!");
        ctx.send("Welcome to the chess server!");
    }

    public void onMessage(WsMessageContext ctx){
        System.out.println("Received: " + ctx.message());
        ctx.send("Hello from the server!");
    }

    public void onClose(WsCloseContext ctx){
        System.out.println("WebSocket Disconnected");
    }

    public void onError(WsErrorContext ctx){
        System.out.println("WebSocket Error: " + ctx.error());
    }
}
