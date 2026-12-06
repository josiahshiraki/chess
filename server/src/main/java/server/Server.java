package server;


import com.google.gson.Gson;
import dataaccess.sql.SQLAuthDAO;
import dataaccess.sql.SQLGameDAO;
import dataaccess.sql.SQLUserDAO;
import handler.*;
import service.*;
import dataaccess.*;
import exception.*;


import io.javalin.*;

import java.util.Map;

public class Server {

    private final Javalin javalin;


    public Server(){

        javalin = Javalin.create(config -> config.staticFiles.add("web"));

        //ERROR HANDLING
        javalin.exception(AlreadyTakenException.class, (e, ctx) -> {
            ctx.status(403);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(
                    Map.of("message", e.getMessage())
            ));
        });

        javalin.exception(BadRequestException.class, (e, ctx) -> {
            ctx.status(400);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(
                    Map.of("message",e.getMessage())
            ));
        });

        javalin.exception(UnauthorizedException.class, (e, ctx) -> {
            ctx.status(401);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(
                    Map.of("message",e.getMessage())
            ));
        });

        javalin.exception(Exception.class, (e, ctx) -> {
            ctx.status(500);
            ctx.contentType("application/json");
            ctx.result(new Gson().toJson(
                    Map.of("message", "Error: " + e.getMessage())
            ));
        });

        SQLUserDAO userDAO;
        SQLGameDAO gameDAO;
        SQLAuthDAO authDAO;
        try {
            userDAO = new SQLUserDAO();
            gameDAO = new SQLGameDAO();
            authDAO = new SQLAuthDAO();
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to initialize database", e);
        }



        //service objects
        var clearService = new ClearService(userDAO, gameDAO, authDAO);
        var userService = new UserService(userDAO, authDAO);
        var gameService = new GameService(gameDAO, authDAO);

        //handler objects
        var userHandler = new UserHandler(userService);
        var clearHandler = new ClearHandler(clearService);
        var gameHandler = new GameHandler(gameService);
        var webSocketHandler = new WebSocketHandler(authDAO, gameDAO);


        //endpoints
        javalin.delete("/db", clearHandler::clear);
        javalin.post("/user", userHandler::register);
        javalin.post("/session", userHandler::login);
        javalin.delete("/session", userHandler::logout);
        javalin.get("/game", gameHandler::listGames);
        javalin.post("/game", gameHandler::createGame);
        javalin.put("/game", gameHandler::joinGame);

        //only establish ws Conn when joining or observing game
        javalin.ws("/ws", ws -> {
            ws.onConnect(webSocketHandler::onConnect);
            ws.onMessage(webSocketHandler::onMessage); //when we send through ws
            ws.onClose(webSocketHandler::onClose);
            ws.onError(webSocketHandler::onError);
        });
    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }
}
