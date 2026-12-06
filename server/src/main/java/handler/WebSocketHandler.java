package handler;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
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
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.util.Objects;

public class WebSocketHandler {
    private AuthDAO authDao;
    private GameDAO gameDao;
    private ConnectionManager connectionManager;

    public WebSocketHandler(AuthDAO authDao, GameDAO gameDao){
        this.authDao = authDao;
        this.gameDao = gameDao;
        this.connectionManager = new ConnectionManager();
    }
    public void onConnect(WsConnectContext ctx){
        // sends message when web socket Conn success
        System.out.println("WebSocket connected!");
    }

    public void onMessage(WsMessageContext ctx){
        // opens and displays message from client

        System.out.println("WebSocket message received!");
        //convert back to JSON "Deserialization"
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        switch(command.getCommandType()){
            case CONNECT:
                connect(ctx, command);
                break;
            case MAKE_MOVE:
                makeMove(ctx, new Gson().fromJson(ctx.message(), MakeMoveCommand.class));
                break;
            case LEAVE:
                break;
            case RESIGN:
                break;
        }

    }

    private void makeMove(WsMessageContext ctx, MakeMoveCommand command){
        try {
            AuthData authData = authDao.getAuth(command.getAuthToken());
            GameData gameData = gameDao.getGame(command.getGameID());
            if (authData == null){
                ErrorMessage error = new ErrorMessage("Error: Unauthorized");
                String json = new Gson().toJson(error);
                ctx.send(json);
            }else if(gameData == null) {
                ErrorMessage error = new ErrorMessage("Error: Game not Found");
                String json = new Gson().toJson(error);
                ctx.send(json);
            }else{
                ChessGame game = gameData.game();
                ChessGame.TeamColor turn = game.getTeamTurn();
                ChessGame.TeamColor userColor;
                if(Objects.equals(gameData.whiteUsername(), authData.username())){
                    userColor = ChessGame.TeamColor.WHITE;
                }else if(Objects.equals(gameData.blackUsername(), authData.username())) {
                    userColor = ChessGame.TeamColor.BLACK;
                }else{
                    ErrorMessage error = new ErrorMessage("Error: you are an observer");
                    String json = new Gson().toJson(error);
                    ctx.send(json);
                    return;
                }
                if(turn == userColor) {
                    ChessMove move = command.getMove();
                    try {
                        //convert back to chess notation
                        NotificationMessage notice = new NotificationMessage(authData.username() +" moved somewhere ");
                        connectionManager.broadcast(command.getGameID(), notice, ctx.session);

                        if(!game.isGameOver()) {
                            game.makeMove(move);
                        }else{
                            ErrorMessage error = new ErrorMessage("Error: game is over");
                            String json = new Gson().toJson(error);
                            ctx.send(json);
                            return;
                        }

                        turn = game.getTeamTurn(); //opp color
                        String oppUserName = (turn == ChessGame.TeamColor.BLACK) ? gameData.blackUsername() : gameData.whiteUsername();

                        NotificationMessage checkOrStale = null;
                        if(game.isInCheckmate(turn)){
                            checkOrStale = new NotificationMessage(authData.username() +" HAS CHECKMATED " + oppUserName);
                            game.setGameOver(true);
                        }else if(game.isInStalemate(turn)){
                            checkOrStale = new NotificationMessage("STALEMATE: YALL BOTH SUCK xD");
                            game.setGameOver(true);
                        }else if(game.isInCheck(turn)) {
                            checkOrStale = new NotificationMessage(oppUserName + " IS IN CHECK! BETTER MOVE YOUR KINGS AHH!");
                        }
                        System.out.println("MOVE SUCCESS!");
                        GameData newGameData = new GameData(gameData.gameID(),
                                gameData.whiteUsername(), gameData.blackUsername(),
                                gameData.gameName(),
                                game
                        );
                        gameDao.updateGame(newGameData);
                        System.out.println("DATABASE UPDATE SUCCESS!");
                        LoadGameMessage loadGameMessage = new LoadGameMessage(game);
                        connectionManager.broadcast(gameData.gameID(),loadGameMessage,null);
                        if(checkOrStale != null){
                            connectionManager.broadcast(command.getGameID(), checkOrStale, null);
                        }


                    }catch(InvalidMoveException e){
                        ErrorMessage error = new ErrorMessage("Error: Invalid move");
                        String json = new Gson().toJson(error);
                        ctx.send(json);
                        return;
                    }
                }else{
                    ErrorMessage error = new ErrorMessage("Error not your turn");
                    String json = new Gson().toJson(error);
                    ctx.send(json);
                    return;
                }
            }
        }catch(DataAccessException e){
            ErrorMessage error = new ErrorMessage("Error: Database Failure");
            String json = new Gson().toJson(error);
            ctx.send(json);
        }
    }

    private void connect(WsMessageContext ctx, UserGameCommand command){
        try {
            AuthData authData = authDao.getAuth(command.getAuthToken());
            GameData gameData = gameDao.getGame(command.getGameID());
            if (authData == null){
                ErrorMessage error = new ErrorMessage("Error: Unauthorized");
                String json = new Gson().toJson(error);
                ctx.send(json);
            }else if(gameData == null){
                ErrorMessage error = new ErrorMessage("Error: Game not Found");
                String json = new Gson().toJson(error);
                ctx.send(json);
            }else{
                System.out.println("successfully connected!");
                ChessGame game = gameData.game();
                String json = new Gson().toJson(new LoadGameMessage(game));
                connectionManager.add(command.getGameID(), authData.username(),ctx.session);
                ctx.send(json);
                String role;
                if(Objects.equals(gameData.whiteUsername(), authData.username())){
                    role = "white.";
                }else if(Objects.equals(gameData.blackUsername(), authData.username())) {
                    role = "black.";
                }else{
                    role = "an observer.";
                }
                NotificationMessage notice = new NotificationMessage(authData.username() + " joins game " + command.getGameID() + " as " + role);
                connectionManager.broadcast(command.getGameID(), notice, ctx.session);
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
