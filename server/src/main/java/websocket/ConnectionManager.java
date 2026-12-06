package websocket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.eclipse.jetty.websocket.api.Session;

public class ConnectionManager {
    private final Map<Integer, Map<Session, Connection>> connections = new ConcurrentHashMap<>();

}
