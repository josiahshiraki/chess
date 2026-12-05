package websocket;

import websocket.commands.UserGameCommand;

public class WebSocketTestMain {

    public static void main(String[] args) throws Exception {

        // the lamda "message" variable executes when notified
        var communicator = new WebSocketCommunicator(
                "http://localhost:8080",
                message -> System.out.println("Observer notified!")
        );
        var command = new UserGameCommand(
                UserGameCommand.CommandType.CONNECT,
                "ur mom",
                6767
        );
        communicator.send(command);
        Thread.sleep(5000);

        communicator.close();
    }
}