import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class CombinedClientServerApp extends Application {

    private TabPane tabPane;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Клиент-серверные приложения");

        tabPane = new TabPane();

        Tab calculatorTab = new Tab("Калькулятор");
        calculatorTab.setContent(createCalculatorTab());
        calculatorTab.setClosable(false);

        Tab progressTab = new Tab("ProgressBar");
        progressTab.setContent(createProgressTab());
        progressTab.setClosable(false);

        Tab matchGameTab = new Tab("Игра со спичками");
        matchGameTab.setContent(createMatchGameTab());
        matchGameTab.setClosable(false);

        tabPane.getTabs().addAll(calculatorTab, progressTab, matchGameTab);

        Scene scene = new Scene(tabPane, 800, 600);
        primaryStage.setScene(scene);
        primaryStage.show();

        startServer();
    }

    // ============== ЗАДАНИЕ 1: КАЛЬКУЛЯТОР ==============
    private VBox createCalculatorTab() {
        VBox calculatorLayout = new VBox(10);
        calculatorLayout.setPadding(new Insets(10));
        calculatorLayout.setAlignment(Pos.TOP_CENTER);

        Label titleLabel = new Label("Клиент калькулятора");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        TextField num1Field = new TextField();
        num1Field.setPromptText("Первое число");
        num1Field.setPrefWidth(200);

        TextField num2Field = new TextField();
        num2Field.setPromptText("Второе число");
        num2Field.setPrefWidth(200);

        ComboBox<String> operationCombo = new ComboBox<>();
        operationCombo.getItems().addAll("+", "-", "*", "/");
        operationCombo.setValue("+");
        operationCombo.setPrefWidth(100);

        Button calculateButton = new Button("Вычислить");
        calculateButton.setPrefWidth(200);

        TextArea resultArea = new TextArea();
        resultArea.setPrefHeight(150);
        resultArea.setEditable(false);
        resultArea.setWrapText(true);

        calculateButton.setOnAction(e -> {
            try {
                double num1 = Double.parseDouble(num1Field.getText());
                double num2 = Double.parseDouble(num2Field.getText());
                String operation = operationCombo.getValue();

                String request = "CALCULATE:" + num1 + ":" + operation + ":" + num2;
                String response = sendRequestToServer(request);

                resultArea.appendText(num1 + " " + operation + " " + num2 + " = " + response + "\n");
            } catch (NumberFormatException ex) {
                resultArea.appendText("Ошибка: Введите корректные числа\n");
            } catch (Exception ex) {
                resultArea.appendText("Ошибка соединения с сервером: " + ex.getMessage() + "\n");
            }
        });

        calculatorLayout.getChildren().addAll(
                titleLabel, num1Field, num2Field, operationCombo,
                calculateButton, resultArea
        );

        return calculatorLayout;
    }

    // ============== ЗАДАНИЕ 2: PROGRESSBAR ==============
    private VBox createProgressTab() {
        VBox progressLayout = new VBox(15);
        progressLayout.setPadding(new Insets(10));
        progressLayout.setAlignment(Pos.TOP_CENTER);

        Label titleLabel = new Label("Управление ProgressBar через сервер");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(400);
        progressBar.setPrefHeight(30);

        Label progressLabel = new Label("0%");
        progressLabel.setStyle("-fx-font-size: 14px;");

        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER);

        Button startButton = new Button("Старт");
        Button stopButton = new Button("Стоп");
        Button pauseButton = new Button("Пауза");

        startButton.setPrefWidth(100);
        stopButton.setPrefWidth(100);
        pauseButton.setPrefWidth(100);

        buttonBox.getChildren().addAll(startButton, pauseButton, stopButton);

        TextArea logArea = new TextArea();
        logArea.setPrefHeight(150);
        logArea.setEditable(false);
        logArea.setWrapText(true);

        startButton.setOnAction(e -> {
            try {
                sendRequestToServer("PROGRESS:START");
                logArea.appendText("Отправлена команда: Старт\n");
            } catch (Exception ex) {
                logArea.appendText("Ошибка: " + ex.getMessage() + "\n");
            }
        });

        pauseButton.setOnAction(e -> {
            try {
                sendRequestToServer("PROGRESS:PAUSE");
                logArea.appendText("Отправлена команда: Пауза\n");
            } catch (Exception ex) {
                logArea.appendText("Ошибка: " + ex.getMessage() + "\n");
            }
        });

        stopButton.setOnAction(e -> {
            try {
                sendRequestToServer("PROGRESS:STOP");
                logArea.appendText("Отправлена команда: Стоп\n");
            } catch (Exception ex) {
                logArea.appendText("Ошибка: " + ex.getMessage() + "\n");
            }
        });

        Thread progressUpdateThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(500);
                    String response = sendRequestToServer("PROGRESS:GET");

                    if (response.startsWith("PROGRESS:")) {
                        double progress = Double.parseDouble(response.split(":")[1]);

                        Platform.runLater(() -> {
                            progressBar.setProgress(progress / 100.0);
                            progressLabel.setText(String.format("%.1f%%", progress));
                        });
                    }
                } catch (Exception ex) {
                    // Игнорируем ошибки
                }
            }
        });
        progressUpdateThread.setDaemon(true);
        progressUpdateThread.start();

        progressLayout.getChildren().addAll(
                titleLabel, progressBar, progressLabel, buttonBox, logArea
        );

        return progressLayout;
    }

    // ============== ЗАДАНИЕ 3: ИГРА СО СПИЧКАМИ ==============
    private VBox createMatchGameTab() {
        VBox gameLayout = new VBox(15);
        gameLayout.setPadding(new Insets(10));
        gameLayout.setAlignment(Pos.TOP_CENTER);

        Label titleLabel = new Label("Игра 'Кто возьмёт последнюю спичку'");
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label statusLabel = new Label("Подключение к серверу...");
        statusLabel.setStyle("-fx-font-size: 14px;");

        Label matchesLabel = new Label("Спичек осталось: 37");
        matchesLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox matchesBox = new HBox(5);
        matchesBox.setAlignment(Pos.CENTER);

        for (int i = 0; i < 37; i++) {
            Label match = new Label("|");
            match.setStyle("-fx-font-size: 20px; -fx-text-fill: brown;");
            matchesBox.getChildren().add(match);
        }

        Label turnLabel = new Label("Ожидание хода...");
        turnLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: blue;");

        HBox controlsBox = new HBox(10);
        controlsBox.setAlignment(Pos.CENTER);

        Button take1Btn = new Button("Взять 1");
        Button take2Btn = new Button("Взять 2");
        Button take3Btn = new Button("Взять 3");
        Button take4Btn = new Button("Взять 4");
        Button take5Btn = new Button("Взять 5");

        take1Btn.setPrefWidth(80);
        take2Btn.setPrefWidth(80);
        take3Btn.setPrefWidth(80);
        take4Btn.setPrefWidth(80);
        take5Btn.setPrefWidth(80);

        controlsBox.getChildren().addAll(take1Btn, take2Btn, take3Btn, take4Btn, take5Btn);

        TextArea gameLogArea = new TextArea();
        gameLogArea.setPrefHeight(150);
        gameLogArea.setEditable(false);
        gameLogArea.setWrapText(true);

        take1Btn.setOnAction(e -> takeMatches(1, statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, take1Btn, take2Btn, take3Btn, take4Btn, take5Btn));
        take2Btn.setOnAction(e -> takeMatches(2, statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, take1Btn, take2Btn, take3Btn, take4Btn, take5Btn));
        take3Btn.setOnAction(e -> takeMatches(3, statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, take1Btn, take2Btn, take3Btn, take4Btn, take5Btn));
        take4Btn.setOnAction(e -> takeMatches(4, statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, take1Btn, take2Btn, take3Btn, take4Btn, take5Btn));
        take5Btn.setOnAction(e -> takeMatches(5, statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, take1Btn, take2Btn, take3Btn, take4Btn, take5Btn));

        Thread gameUpdateThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                    updateGameState(statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, take1Btn, take2Btn, take3Btn, take4Btn, take5Btn);
                } catch (Exception ex) {
                    // Игнорируем ошибки
                }
            }
        });
        gameUpdateThread.setDaemon(true);
        gameUpdateThread.start();

        gameLayout.getChildren().addAll(
                titleLabel, statusLabel, matchesLabel, matchesBox,
                turnLabel, controlsBox, gameLogArea
        );

        return gameLayout;
    }

    private void takeMatches(int count, Label statusLabel, Label matchesLabel, Label turnLabel,
                             HBox matchesBox, TextArea gameLogArea, Button... buttons) {
        try {
            String response = sendRequestToServer("GAME:TAKE:" + count);
            gameLogArea.appendText("Вы взяли " + count + " спичек. " + response + "\n");
            updateGameState(statusLabel, matchesLabel, turnLabel, matchesBox, gameLogArea, buttons);
        } catch (Exception ex) {
            gameLogArea.appendText("Ошибка: " + ex.getMessage() + "\n");
        }
    }

    private void updateGameState(Label statusLabel, Label matchesLabel, Label turnLabel,
                                 HBox matchesBox, TextArea gameLogArea, Button... buttons) {
        try {
            String response = sendRequestToServer("GAME:STATE");
            String[] parts = response.split(":");

            if (parts[0].equals("GAME_STATE")) {
                int remaining = Integer.parseInt(parts[1]);
                boolean myTurn = Boolean.parseBoolean(parts[2]);
                boolean gameActive = Boolean.parseBoolean(parts[3]);
                int playerNumber = Integer.parseInt(parts[4]);
                String gameStatus = parts[5];

                Platform.runLater(() -> {
                    statusLabel.setText("Игрок " + playerNumber + " | " + gameStatus);
                    matchesLabel.setText("Спичек осталось: " + remaining);

                    matchesBox.getChildren().clear();
                    for (int i = 0; i < remaining; i++) {
                        Label match = new Label("|");
                        match.setStyle("-fx-font-size: 20px; -fx-text-fill: brown;");
                        matchesBox.getChildren().add(match);
                    }

                    boolean buttonsEnabled = myTurn && gameActive;
                    for (Button btn : buttons) {
                        btn.setDisable(!buttonsEnabled);
                    }

                    if (!gameActive) {
                        turnLabel.setText("Игра завершена. " + gameStatus);
                    } else if (myTurn) {
                        turnLabel.setText("Ваш ход! Выберите сколько спичек взять (1-5)");
                        turnLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: green;");
                    } else {
                        turnLabel.setText("Ход противника. Ожидайте...");
                        turnLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: red;");
                    }
                });
            }
        } catch (Exception ex) {
            // Игнорируем ошибки
        }
    }

    // ============== СЕТЕВЫЕ ФУНКЦИИ ==============
    private String sendRequestToServer(String request) throws IOException {
        try (Socket socket = new Socket("localhost", 5555);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.println(request);
            return in.readLine();
        }
    }

    // ============== СЕРВЕР ==============
    private void startServer() {
        Thread serverThread = new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(5555)) {
                System.out.println("Сервер запущен на порту 5555");

                GameServer gameServer = new GameServer();

                while (true) {
                    Socket clientSocket = serverSocket.accept();
                    new ClientHandler(clientSocket, gameServer).start();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
    }

    // ============== ОБРАБОТЧИК КЛИЕНТОВ ==============
    private static class ClientHandler extends Thread {
        private Socket socket;
        private GameServer gameServer;
        private static int clientCounter = 0;
        private int clientId;

        public ClientHandler(Socket socket, GameServer gameServer) {
            this.socket = socket;
            this.gameServer = gameServer;
            this.clientId = ++clientCounter;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                String inputLine;
                while ((inputLine = in.readLine()) != null) {
                    String response = processRequest(inputLine, clientId);
                    out.println(response);
                }
            } catch (IOException e) {
                System.out.println("Клиент отключился: " + e.getMessage());
            }
        }

        private String processRequest(String request, int clientId) {
            String[] parts = request.split(":");

            switch (parts[0]) {
                case "CALCULATE":
                    return handleCalculatorRequest(parts);
                case "PROGRESS":
                    return handleProgressRequest(parts);
                case "GAME":
                    return handleGameRequest(parts, clientId);
                default:
                    return "ERROR:Неизвестная команда";
            }
        }

        private String handleCalculatorRequest(String[] parts) {
            try {
                double num1 = Double.parseDouble(parts[1]);
                String operation = parts[2];
                double num2 = Double.parseDouble(parts[3]);

                double result;
                switch (operation) {
                    case "+":
                        result = num1 + num2;
                        break;
                    case "-":
                        result = num1 - num2;
                        break;
                    case "*":
                        result = num1 * num2;
                        break;
                    case "/":
                        if (num2 == 0) {
                            return "ERROR:Деление на ноль невозможно";
                        }
                        result = num1 / num2;
                        break;
                    default:
                        return "ERROR:Неизвестная операция";
                }

                return String.valueOf(result);
            } catch (Exception e) {
                return "ERROR:" + e.getMessage();
            }
        }

        private String handleProgressRequest(String[] parts) {
            if (parts[1].equals("GET")) {
                return "PROGRESS:" + ProgressServer.getProgress();
            } else {
                ProgressServer.handleCommand(parts[1]);
                return "OK";
            }
        }

        private String handleGameRequest(String[] parts, int clientId) {
            if (parts[1].equals("STATE")) {
                return gameServer.getGameState(clientId);
            } else if (parts[1].equals("TAKE")) {
                int count = Integer.parseInt(parts[2]);
                return gameServer.takeMatches(count, clientId);
            }
            return "ERROR:Неизвестная команда игры";
        }
    }

    // ============== СЕРВЕР ДЛЯ ЗАДАЧИ 2: PROGRESS ==============
    private static class ProgressServer {
        private static volatile double progress = 0;
        private static volatile boolean running = false;
        private static volatile boolean paused = false;
        private static Thread progressThread;

        static {
            progressThread = new Thread(() -> {
                while (true) {
                    if (running && !paused) {
                        progress += 0.5;
                        if (progress > 100) {
                            progress = 0;
                        }
                        try {
                            Thread.sleep(50);
                        } catch (InterruptedException e) {
                            break;
                        }
                    } else {
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }
                }
            });
            progressThread.setDaemon(true);
            progressThread.start();
        }

        public static double getProgress() {
            return progress;
        }

        public static void handleCommand(String command) {
            switch (command) {
                case "START":
                    running = true;
                    paused = false;
                    break;
                case "PAUSE":
                    paused = !paused;
                    break;
                case "STOP":
                    running = false;
                    paused = false;
                    progress = 0;
                    break;
            }
        }
    }

    // ============== СЕРВЕР ДЛЯ ЗАДАЧИ 3: ИГРА ==============
    private static class GameServer {
        private int matches = 37;
        private boolean gameActive = true;
        private int currentPlayer = 1;
        private int player1Id = 0;
        private int player2Id = 0;

        public synchronized String getGameState(int clientId) {
            if (player1Id == 0) {
                player1Id = clientId;
            } else if (player2Id == 0 && player1Id != clientId) {
                player2Id = clientId;
            }

            boolean myTurn = false;
            int playerNumber = 0;

            if (clientId == player1Id) {
                playerNumber = 1;
                myTurn = (currentPlayer == 1);
            } else if (clientId == player2Id) {
                playerNumber = 2;
                myTurn = (currentPlayer == 2);
            }

            String status;
            if (!gameActive) {
                if (matches == 0) {
                    int winner = (currentPlayer == 1) ? 2 : 1;
                    status = "Победил игрок " + winner;
                } else {
                    status = "Игра в процессе";
                }
            } else {
                status = "Игра в процессе";
            }

            return String.format("GAME_STATE:%d:%b:%b:%d:%s",
                    matches, myTurn, gameActive, playerNumber, status);
        }

        public synchronized String takeMatches(int count, int clientId) {
            if (!gameActive) {
                return "Игра уже завершена";
            }

            int expectedPlayer = 0;
            if (clientId == player1Id) {
                expectedPlayer = 1;
            } else if (clientId == player2Id) {
                expectedPlayer = 2;
            }

            if (expectedPlayer == 0 || expectedPlayer != currentPlayer) {
                return "Сейчас не ваш ход";
            }

            if (count < 1 || count > 5) {
                return "Можно взять от 1 до 5 спичек";
            }

            if (count > matches) {
                return "Нельзя взять больше спичек, чем осталось";
            }

            matches -= count;

            if (matches <= 0) {
                gameActive = false;
                return "Вы взяли последнюю спичку! Вы победили!";
            }

            currentPlayer = (currentPlayer == 1) ? 2 : 1;

            return String.format("Вы взяли %d спичек. Осталось %d. Ход игрока %d",
                    count, matches, currentPlayer);
        }
    }
}