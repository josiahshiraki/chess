package websocket;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

public class ConnectionManager {
    private final Map<Integer, Map<Session, Connection>> connections = new ConcurrentHashMap<>();

    public void add(int gameID, String username, Session session){
        connections.computeIfAbsent(gameID, key -> new ConcurrentHashMap<>());
        connections.get(gameID).put(session, new Connection(username, session));
        System.out.println("Game ID: " + gameID);
        System.out.println("Username: " + username);
        System.out.println("Connections: " + connections.get(gameID).size());
    }

    public void remove(int gameID, Session session){
        Map<Session, Connection> innerMap = connections.get(gameID);
        if(innerMap != null){
            innerMap.remove(session);
        }
    }

    //server message could be the parent OR child class
    public void broadcast(int gameID, ServerMessage message, Session excludeSession){
        //Server to client via websocket

        //gets all connections for given ID
        Map<Session, Connection> innerMap = connections.get(gameID);

        //if you cannot find, go back
        if(innerMap == null){
            return;
        }

        //convert to a json obj
        String json = new Gson().toJson(message);

        //notify all participants, except exclusion, of message
        for (Connection connection : innerMap.values()) {
            if(connection.getSession() != excludeSession){
                if(connection.getSession().isOpen()){
                    try{
                        //sent to be picked up by the WebSocketCommunicator
                        connection.getSession().getRemote().sendString(json);
                    }catch(IOException e){
                        continue;
                    }
                }
            }
        }
    }
}

