package handler;

import chess.ChessGame;
import com.mysql.cj.x.protobuf.Mysqlx;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import exception.ResponseException;
import io.javalin.websocket.*;
import com.google.gson.Gson;
import model.AuthData;
import model.GameData;
import websocket.Connection;
import websocket.ConnectionManager;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

public class WebSocketHandler {
    private AuthDAO authDao;
    private GameDAO gameDao;
    private ConnectionManager connectionManager;

    public WebSocketHandler(AuthDAO authDao, GameDAO gameDao){
        this.authDao = authDao;
        this.gameDao = gameDao;
    }
    public void onConnect(WsConnectContext ctx){
        // sends message when web socket Conn success
        System.out.println("WebSocket connected!");
    }

    public void onMessage(WsMessageContext ctx){
        // opens and displays message from client

        //convert back to JSON "Deserialization"
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        switch(command.getCommandType()){
            case CONNECT:
                connect(ctx, command);
                break;
            case MAKE_MOVE:
                break;
            case LEAVE:
                break;
            case RESIGN:
                break;
        }

    }

    private void connect(WsMessageContext ctx, UserGameCommand command){
        try {
            AuthData authData = authDao.getAuth(command.getAuthToken());
            if (authData == null){
                ErrorMessage error = new ErrorMessage("Error: Unauthorized");
                String json = new Gson().toJson(error);
                ctx.send(json);
            }else if(gameDao.getGame(command.getGameID()) == null){
                ErrorMessage error = new ErrorMessage("Error: Game not Found");
                String json = new Gson().toJson(error);
                ctx.send(json);
            }else{
                System.out.println("successfully connected!");
                ChessGame game = gameDao.getGame(command.getGameID()).game();
                String json = new Gson().toJson(new LoadGameMessage(game));
                connectionManager.add(command.getGameID(), authData.username(),ctx.session);
                ctx.send(json);
            }
        }catch(DataAccessException e){
            ErrorMessage error = new ErrorMessage("Error: Database Failure");
            String json = new Gson().toJson(error);
            ctx.send(json);
        }
    }

    public void onClose(WsCloseContext ctx){
        System.out.println("WebSocket Disconnected");
    }

    public void onError(WsErrorContext ctx){
        System.out.println("WebSocket Error: " + ctx.error());
    }
}
