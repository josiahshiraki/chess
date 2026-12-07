package client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import model.*;


import static ui.EscapeSequences.*;

public class Repl {

    private final ChessClient chessClient;

    public Repl(String serverUrl) {
        this.chessClient = new ChessClient(serverUrl);
    }

    boolean printBoardF = true;

    public void run() {
        System.out.println(BLACK_KING + "Welcome to 240 chess! Type Help to get started." + WHITE_KING);
        Scanner scanner = new Scanner(System.in);
        var result = "";

        ArrayList<String> dontP = new ArrayList<>(List.of("redraw", "move","legal","resign"));
        while (!result.equals("quit")) {
            printPrompt();
            String userIn = scanner.nextLine().strip();
            try {
                if(userIn.strip().equals("resign")){
                    System.out.print("are you sure [Y|N] >>> ");
                    String check = scanner.nextLine();
                    if(check.equalsIgnoreCase("n")){
                        System.out.print("[" + chessClient.getState() + "] " + ">>> ");
                        continue;
                    }
                }
                result = chessClient.eval(userIn);
                if(dontP.contains(userIn.strip())) { // checks if in game, prompt diff
                    System.out.print(result);
                }else{
                    System.out.println(result);
                }
            } catch (Throwable e) {
                var msg = e.toString();
                System.out.println(msg);
            }
        }
    }

    private void printPrompt() {
        if (printBoardF) {
            if (chessClient.getState() != State.INGAME) {
                System.out.print("[" + chessClient.getState() + "] " + ">>> ");
            }
        }
    }

}
