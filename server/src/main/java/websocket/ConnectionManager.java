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

    public void broadcast(int gameID, ServerMessage message, Session excludeSession){
        Map<Session, Connection> innerMap = connections.get(gameID);
        if(innerMap == null){
            return;
        }
        String json = new Gson().toJson(message);

        for (Connection connection : innerMap.values()) {
            if(connection.getSession() != excludeSession){
                if(connection.getSession().isOpen()){
                    try{
                        connection.getSession().getRemote().sendString(json);
                    }catch(IOException e){
                        continue;
                    }
                }
            }
        }
    }
}

