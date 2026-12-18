package ServerFramework;

import java.util.ArrayList;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;

public class EchoServer extends AbstractServer {

    // DEFAULT PORT
    final public static int DEFAULT_PORT = 5555;

    // Store all created room names
    // Room names are case-insensitive
    private final Set<String> rooms = new HashSet<>();

    // CONSTRUCTOR
    public EchoServer(int port) {

        super(port);

        // Create the default lobby
        rooms.add("lobby");

        try {
            this.listen();
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
            ex.printStackTrace();
        }
    }

    // HANDLE MESSAGES FROM CLIENTS
    public void handleMessageFromClient(
            Object msg, ConnectionToClient client) {

        System.out.println("Message received: " + msg + " from " + client);

        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);

        } else {

            String userName = (String) client.getInfo("userName");

            String formattedMessage = userName + ": " + msg;

            // Send message only to members of the same room
            sendToAllClientsInRoom(formattedMessage, client);
        }
    }

    // HANDLE ENVELOPE COMMANDS
    public void handleEnvelopeCommand(
            Envelope env, ConnectionToClient client) {

        String command = env.getCommand();

        // LOGIN
        if (command.equals("login")) {

            String userName = env.getArg1().trim();

            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");

            sendToAllClientsInRoom(
                    userName + " has joined the lobby.",
                    client
            );
        } // CREATE A NEW ROOM
        else if (command.equals("create")) {

            String roomName = env.getArg1() == null
                    ? "" : env.getArg1().trim();

            if (roomName.isEmpty()) {

                sendDirectlyToClient(
                        "Room name cannot be empty.",
                        client
                );

            } else if (!createRoom(roomName)) {

                sendDirectlyToClient(
                        "A room with that name already exists.",
                        client
                );

            } else {

                // Place creator inside the new room
                client.setInfo("room", roomName);

                sendDirectlyToClient(
                        "You created room: " + roomName,
                        client
                );

                System.out.println(
                        client.getInfo("userName")
                        + " created room: " + roomName
                );
            }
        } // JOIN OR CREATE A ROOM
        else if (command.equals("join")) {

            String roomName = env.getArg1() == null
                    ? "" : env.getArg1().trim();

            if (roomName.isEmpty()) {

                sendDirectlyToClient(
                        "Please enter a room name.",
                        client
                );

            } else {

                // Create the room if it does not exist
                boolean created = createRoom(roomName);

                // Add the client to the requested room
                client.setInfo("room", roomName);

                String userName
                        = (String) client.getInfo("userName");

                if (created) {

                    sendDirectlyToClient(
                            "Room created successfully: " + roomName,
                            client
                    );

                    System.out.println(
                            userName + " created room: " + roomName
                    );

                } else {

                    sendToAllClientsInRoom(
                            userName + " joined the room.",
                            client
                    );

                    System.out.println(
                            userName + " joined room: " + roomName
                    );
                }

            }

        } // PRIVATE MESSAGE
        else if (command.equals("pm")) {

            String user = env.getArg1();
            String msg = String.valueOf(env.getArg2());

            msg = "From: "
                    + client.getInfo("userName")
                    + ": " + msg;

            sendToAClient(msg, user);
        } // YELL TO ALL CONNECTED CLIENTS
        else if (command.equals("yell")) {

            sendToAllClients(
                    client.getInfo("userName")
                    + " yelled: " + env.getArg1()
            );
        } // LIST CONNECTED USERS
        else if (command.equals("who")) {

            ArrayList<String> users = getUsersInRoom(client);

            env.setArg2(users);

            sendDirectlyToClient(env, client);

        }// FTP FILE UPLOAD
        else if (command.equals("#ftpUpload")) {

            try {

                String fileName = env.getArg1();

                Object fileData = env.getArg2();

                if (!(fileData instanceof byte[])) {
                    throw new IOException("Invalid file data received.");
                }

                byte[] fileBytes = (byte[]) fileData;

                // Create uploads folder
                Path uploadFolder = Paths.get("uploads");

                Files.createDirectories(uploadFolder);

                // Get safe filename
                String safeFileName = Paths.get(fileName)
                        .getFileName()
                        .toString();

                if (safeFileName.isEmpty()) {
                    throw new IOException("Invalid filename.");
                }

                // Save uploaded file
                Path destination
                        = uploadFolder.resolve(safeFileName);

                Files.write(destination, fileBytes);

                System.out.println(
                        "File uploaded successfully: " + safeFileName
                );

                // Send success response
                Envelope response = new Envelope(
                        "ftpUploadSuccess",
                        safeFileName,
                        null
                );

                sendDirectlyToClient(response, client);

            } catch (Exception e) {

                System.out.println(
                        "File upload failed: " + e.getMessage()
                );

                Envelope response = new Envelope(
                        "ftpUploadError",
                        e.getMessage(),
                        null
                );

                sendDirectlyToClient(response, client);
            }
        } // FTP FILE LIST
        else if (command.equals("#ftplist")) {

            try {

                ArrayList<String> fileNames = new ArrayList<>();

                File uploadFolder = new File("uploads");

                if (uploadFolder.exists()
                        && uploadFolder.isDirectory()) {

                    File[] files = uploadFolder.listFiles();

                    if (files != null) {

                        for (File file : files) {

                            if (file.isFile()) {
                                fileNames.add(file.getName());
                            }
                        }
                    }
                }

                Envelope response = new Envelope(
                        "ftpList",
                        "",
                        fileNames
                );

                sendDirectlyToClient(response, client);

                System.out.println(
                        "File list sent: " + fileNames
                );

            } catch (Exception e) {

                System.out.println(
                        "Could not retrieve file list: "
                        + e.getMessage()
                );
            }
        } // FTP FILE DOWNLOAD
        else if (command.equals("#ftpget")) {

            try {

                String requestedFile = env.getArg1();

                String safeFileName = Paths.get(requestedFile)
                        .getFileName()
                        .toString();

                Path uploadFolder = Paths.get("uploads")
                        .toAbsolutePath()
                        .normalize();

                Path filePath = uploadFolder
                        .resolve(safeFileName)
                        .normalize();

                // Ensure requested file is inside uploads
                if (!filePath.startsWith(uploadFolder)) {
                    throw new IOException("Invalid filename.");
                }

                if (!Files.exists(filePath)
                        || !Files.isRegularFile(filePath)) {

                    throw new IOException(
                            "File not found: " + safeFileName
                    );
                }

                // Read file into byte array
                byte[] fileBytes = Files.readAllBytes(filePath);

                // Package file into Envelope
                Envelope response = new Envelope(
                        "ftpGetSuccess",
                        safeFileName,
                        fileBytes
                );

                sendDirectlyToClient(response, client);

                System.out.println(
                        "File downloaded by client: " + safeFileName
                );

            } catch (Exception e) {

                Envelope response = new Envelope(
                        "ftpGetError",
                        e.getMessage(),
                        null
                );

                sendDirectlyToClient(response, client);

                System.out.println(
                        "Download failed: " + e.getMessage()
                );
            }
        }

    }

    // CREATE ROOM
    // Returns false if the room already exists
    public synchronized boolean createRoom(String roomName) {

        return rooms.add(
                roomName.toLowerCase(Locale.ROOT)
        );
    }

    // CHECK IF ROOM EXISTS
    public synchronized boolean roomExists(String roomName) {

        return rooms.contains(
                roomName.toLowerCase(Locale.ROOT)
        );
    }

    // GET CONNECTED USERS
    public ArrayList<String> getUsersInRoom(
            ConnectionToClient requestingClient) {

        ArrayList<String> users = new ArrayList<>();

        Object currentRoom = requestingClient.getInfo("room");

        if (currentRoom == null) {
            return users;
        }

        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {

            ConnectionToClient c2c
                    = (ConnectionToClient) clientThreadList[i];

            Object clientRoom = c2c.getInfo("room");
            Object userName = c2c.getInfo("userName");

            if (clientRoom != null
                    && clientRoom.toString().equalsIgnoreCase(
                            currentRoom.toString())
                    && userName != null) {

                users.add(userName.toString());
            }
        }

        return users;
    }

    // SEND MESSAGE DIRECTLY TO ONE CLIENT
    public void sendDirectlyToClient(
            Object message, ConnectionToClient client) {

        try {

            client.sendToClient(message);

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    // SEND PRIVATE MESSAGE TO A USER
    public void sendToAClient(Object msg, String user) {

        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {

            try {

                ConnectionToClient target
                        = (ConnectionToClient) clientThreadList[i];

                Object userInfo = target.getInfo("userName");

                if (userInfo != null
                        && userInfo.toString().equalsIgnoreCase(user)) {

                    target.sendToClient(msg);
                }

            } catch (Exception ex) {

                ex.printStackTrace();
            }
        }
    }

    // SEND MESSAGE TO EVERYONE IN THE SAME ROOM
    public void sendToAllClientsInRoom(
            Object msg, ConnectionToClient client) {

        Thread[] clientThreadList = getClientConnections();

        Object roomInfo = client.getInfo("room");

        if (roomInfo == null) {
            return;
        }

        String room = roomInfo.toString();

        for (int i = 0; i < clientThreadList.length; i++) {

            try {

                ConnectionToClient target
                        = (ConnectionToClient) clientThreadList[i];

                Object targetRoom = target.getInfo("room");

                if (targetRoom != null
                        && targetRoom.toString().equalsIgnoreCase(room)) {

                    target.sendToClient(msg);
                }

            } catch (Exception ex) {

                ex.printStackTrace();
            }
        }
    }

    // SERVER STARTED
    @Override
    protected void serverStarted() {

        System.out.println(
                "Server listening for connections on port " + getPort()
        );
    }

    // SERVER STOPPED
    protected void serverStopped() {

        System.out.println(
                "Server has stopped listening for connections."
        );
    }

    // MAIN METHOD
    public static void main(String[] args) {

        int port = DEFAULT_PORT;

        // Constructor starts the server listener
        new EchoServer(port);
    }

    // CLIENT CONNECTED
    protected void clientConnected(ConnectionToClient client) {

        System.out.println(
                "<Client Connected: " + client + ">"
        );
    }

    // CLIENT DISCONNECTED
    @Override
    protected void clientDisconnected(ConnectionToClient client) {
        System.out.println(
                "<Client disconnected: " + client + ">"
        );
    }

    // CLIENT EXCEPTION
    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println(
                "<Client disconnected: " + client
                + " was removed from session>"
        );
    }

}
// END OF ECHOSERVER CLASS
