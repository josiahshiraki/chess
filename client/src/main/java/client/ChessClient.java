package client;

import chess.*;
import exception.ResponseException;
import model.*;
import server.ServerFacade;
import ui.RenderBoard;
import websocket.ServerMessageObserver;
import websocket.messages.*;
import websocket.commands.UserGameCommand;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static chess.ChessGame.TeamColor.BLACK;
import static chess.ChessGame.TeamColor.WHITE;
import static client.State.*;

public class ChessClient implements ServerMessageObserver {
    private final ServerFacade server;
    private State state = State.SIGNED_OUT;
    private String authToken;
    private ChessGame game;
    ChessGame.TeamColor perspective;
    int currentGameID;

    public ChessClient(String serverUrl){
        server = new ServerFacade(serverUrl, this);
    }

    @Override
    public void notify(ServerMessage message) {
        //this function constantly listens for server messages
        // React to incoming messages
        switch(message.getServerMessageType()){
            case NOTIFICATION :
                System.out.println(((NotificationMessage) message).getMessage());
                break;
            case ERROR:
                System.out.println(((ErrorMessage) message).getError());
                break;
            case LOAD_GAME: //when load_game transmission received, render board
                this.game = ((LoadGameMessage) message).getGame();
                RenderBoard board = new RenderBoard(this.game.getBoard());
                System.out.println("\n"+board.drawBoard(perspective,null) + "\n" +"["+this.getState()+"] " + ">>> ");
        }
    }

    public State getState(){
        return this.state;
    }

    public String eval(String userIn){
        //enforce SIGNED_IN and SIGNED_OUT checks, throw error is mismatch execution
        //default should be -> enter valid command, case help
        try{
            //[toExecute, arg1, arg2, ...]
            String[] tokens = userIn.split(" ");
            String execute = tokens[0].toLowerCase();
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            //determines which method to execute
            return switch (execute) {
                case "register" -> register(params);
                case "login" -> login(params);
                case "quit" -> "quit";
                case "create" -> createGame(params);
                case "list" -> list();
                case "join" -> join(params);
                case "observe" -> observe(params);
                case "logout" -> logout();
                case "leave" -> leave();
                case "move" -> makeMove(params);
                case "resign" -> resign();
                case "redraw" -> redrawBoard();
                case "legal" -> showLegalMoves(params);
                default -> printHelp();
            };
        }catch (ResponseException e){
            return e.getMessage();
        }
    }

    private String showLegalMoves(String[] params) throws ResponseException{
        if(params.length == 1){
            try{
                ChessPosition identify = parsePosition(params[0]);
                ChessPiece piece = this.game.getBoard().getPiece(identify);
                if(piece != null){
                    Collection<ChessMove> valid = this.game.validMoves(identify);
                    valid.add(new ChessMove(identify,identify, null));
                    RenderBoard board = new RenderBoard(this.game.getBoard());
                    return board.drawBoard(perspective,valid);

                }else{
                    return "no piece on selected square";
                }
            }catch(ResponseException e){
                //TODO check the error code to see if position str itself is bad
                return "expected one input <position> example: e2";
            }
        }
        return null;
    }

    private String redrawBoard() {
        RenderBoard board = new RenderBoard(this.game.getBoard());
        return board.drawBoard(perspective,null);
    }

    private String register(String [] params) throws ResponseException{
        assertSignedOut();
        if(params.length == 3){
            try {
                RegisterResult registered = server.register(new UserData(params[0], params[1], params[2]));
                this.authToken = registered.authToken();
                state = State.SIGNED_IN;
                return "CHESSへよこそう！ currently logged in as " + registered.username();
            }catch(ResponseException e){
                if(e.getStatusCode()==403){
                    return "Username is already taken. Please choose another username.";
                }
            }
        }
        throw new ResponseException("expected three inputs <USERNAME> <PASSWORD> <EMAIL>", 400);
    }

    private String login(String [] params) throws ResponseException{
        assertSignedOut();
        if(params.length == 2){
            try {
                RegisterResult loggedIn = server.login(new LoginRequest(params[0], params[1]));
                this.authToken = loggedIn.authToken();
                state = State.SIGNED_IN;
                return "CHESSへよこそう！ currently logged in as " + loggedIn.username();
            }catch(ResponseException e){
                if(e.getStatusCode()==401){
                    return "Incorrect Username or Password";
                }
            }

        }
        throw new ResponseException("expected two inputs <USERNAME> <PASSWORD>", 400);
    }

    private String logout() throws ResponseException{
        assertSignedIn();
        server.logout(authToken);
        this.authToken = "";
        state = State.SIGNED_OUT;
        return "Logout successful バイバイ！";
    }

    private String resign() {
        assertInGame();
        server.resign(authToken, currentGameID);
        return "you have resigned";
    }

    private String leave() throws ResponseException{
        assertInGame();
        state = SIGNED_IN;
        server.leaveGame(authToken, currentGameID);
        currentGameID = 0;
        perspective = null;
        return "left game";
    }

    private String makeMove(String [] params) throws ResponseException{
        assertInGame();
        if(params.length == 2){
            //creates the chess position obj
            ChessPosition start = parsePosition(params[0]);
            ChessPosition end = parsePosition(params[1]);
            server.makeMove(authToken, currentGameID, new ChessMove(start,end, null));
            return "move submitted";
        }else{
            throw new ResponseException("expected two inputs <start> <end>", 400);
        }
    }

    private String createGame (String [] params) throws ResponseException{
        assertSignedIn();
        if(params.length == 1){
            CreateGameResult res = server.createGame(authToken, new NewGame(params[0]));
            return "Successfully created game!";
        }
        throw new ResponseException("Expected one input <NAME>", 400);
    }

    private String list() throws ResponseException{
        //Collection<ListGameData> games
        //ListGameData = {int gameID, String whiteUsername, String blackUsername, String gameName}
        assertSignedIn();
        ListGamesResult result =  server.listGames(authToken);
        StringBuilder retString = new StringBuilder();
        int i = 1;
        //print empty not null
        for(ListGameData game : result.games()){
            String usernameW = game.whiteUsername();
            String usernameB = game.blackUsername();
            if(game.whiteUsername() == null){
                usernameW = "[EMPTY]";
            }
            if(game.blackUsername() == null){
                usernameB = "[EMPTY]";
            }
            retString.append(String.format("%d - Game Name: %s, White Username: %s, BlackUsername: %s\n",
                    i,
                    game.gameName(),
                    usernameW,
                    usernameB));
            i++;
        }
        return retString.toString();
    }

    private int findGame(String [] params){
        int index;
        try {
            index = Integer.parseInt(params[0]) - 1;
        }catch(NumberFormatException e){
            throw new ResponseException("must be a number", 400);
        }
        try {
            var listG = server.listGames(authToken).games();
            ListGameData[] newList = new ListGameData[listG.size()];
            int i = 0;
            for (ListGameData game : listG) {
                newList[i] = game;
                i++;
            }
            return newList[index].gameID();
        }catch(ArrayIndexOutOfBoundsException e){
            throw new ResponseException("Game not be found",400);
        }
    }

    private String join(String [] params) throws ResponseException{
        assertSignedIn();
        if(params.length == 2){
            checkNumber(params[0]);
            checkColor(params[1]);
            int gameID = findGame(params);
            server.joinGame(authToken, new JoinGameData(params[1].toUpperCase(), gameID));

             //67
            if(params[1].equalsIgnoreCase("WHITE")){
                perspective = WHITE;
            }else{
                perspective = BLACK;
            }
            server.connectToGame(authToken, gameID);
            state = INGAME;
            currentGameID = gameID;
            return "Successfully joined game!";
        }
        throw new ResponseException("Expected two inputs <ID> [WHITE|BLACK]", 400);
    }

    private String observe(String [] params) throws ResponseException{
        //join on the list param index
        assertSignedIn();
        if(params.length == 1){
            try{
                int gameID = findGame(params);
                perspective = WHITE;
                server.connectToGame(authToken, gameID);
                state = State.OBSERVER;
                currentGameID = gameID;
                return "Observing";
            }catch(ArrayIndexOutOfBoundsException e){
                throw new ResponseException("Game could not be found", 400);
            }
        }
        throw new ResponseException("Expected one input <ID>", 400);
    }

    private ChessPosition parsePosition(String position) throws ResponseException{
        List<Character> validCol = List.of('a','b','c','d','e','f','g','h');
        List<Integer> validRow = List.of(1,2,3,4,5,6,7,8);

        if (position.length() == 2){
            char c = position.charAt(0);
            int r = position.charAt(1) - '0';

            if (!validCol.contains(c) || !validRow.contains(r)){
                throw new ResponseException("Please enter valid position", 400);
            }

            return new ChessPosition(r, c - 'a' + 1);
        }else{
            throw new ResponseException("Please enter valid position", 400);
        }
    }

    private String printHelp() {
        if (state == SIGNED_OUT) {
            return """
                    register <USERNAME> <PASSWORD> <EMAIL> - to create an account
                    login <USERNAME> <PASSWORD>
                    quit - playing chess
                    help - display possible commands
                    """;
        }else if(state == INGAME){
            return """
                    move <start> <end> - make a move
                    leave - leave current game
                    redraw - redraw the board
                    legal - highlight legal moves for selected piece
                    """;

        }else if(state == OBSERVER){
            return """
                    move <start> <end> - make a move
                    leave - leave current game
                    legal - highlight legal moves for selected piece
                    """;

        } else {
            return """
                    create <NAME> - a game
                    list - games
                    join <ID> [WHITE|BLACK] - a game
                    observe <ID> - a game
                    logout - when you are done
                    quit - playing chess
                    help - display possible commands
                    """;
        }
    }


    private void checkColor(String color){
        if(!color.equalsIgnoreCase("WHITE") && !color.equalsIgnoreCase("BLACK")){
            throw new ResponseException("Color must be WHITE or BLACK", 400);
        }
    }

    private int checkNumber(String toCheck){
        int gameNumber;
        try {
            gameNumber = Integer.parseInt(toCheck);
            return gameNumber;
        } catch (NumberFormatException e) {
            throw new ResponseException("Game number must be an number", 400);
        }
    }

    private void assertSignedIn() throws ResponseException{
        if (state == SIGNED_OUT){
            throw new ResponseException("You must be signed in", 400);
        }
    }

    private void assertInGame() throws ResponseException{
        if (state != INGAME && state != OBSERVER){
            throw new ResponseException("You must in game", 400);
        }
    }
    private void assertSignedOut() throws ResponseException{
        if (state == SIGNED_IN){
            throw new ResponseException("You must be signed out", 400);
        }
    }
}
