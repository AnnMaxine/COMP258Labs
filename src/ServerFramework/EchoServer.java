package ServerFramework;

import java.util.ArrayList;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class EchoServer extends AbstractServer {
    //Class variables *************************************************

    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port The port number to connect on.
     */
    public EchoServer(int port) {

        super(port);

        try {
            this.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    //Instance methods ************************************************
    /**
     * This method handles any messages received from the client.
     *
     * @param msg The message received from the client.
     * @param client The connection from which the message originated.
     */
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        System.out.println("Message received: " + msg + " from " + client);

        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);
        } else {
            this.sendToAllClientsInRoom(msg, client);

        }

    }

    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {
        if (env.getCommand().equals("login")) {
            String userName = env.getArg1();
            userName = userName.trim();
            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");
            this.sendToAllClients(userName + " has just joined.");
        }
        else if (env.getCommand().equals("join"))
        {
            client.setInfo("room", env.getArg1());
            this.sendDirectlyToClient ("You are now in" + env.getArg1(), client);
            
        }
         
        else if (env.getCommand().equals("pm"))
        {
           String user = env.getArg1();
           String msg = env.getArg2().toString();
           
           msg = "From: " + client.getInfo("userName") + ":" + msg;
            this.sendToAClient (msg, user);
        }
        else if(env.getCommand().equals("yell")){
            this.sendToAllClients(client.getInfo("userName") + "yelled: " + env.getArg1());
        }
        else if(env.getCommand().equals("who")){
            ArrayList<String> users = getUsers();
            env.setArg2(users);
            this.sendDirectlyToClient(env, client);
        
        }
        
       else if (env.getCommand().equals("#ftpUpload")) {

    try {
        String fileName = env.getArg1();

        // Get the file data from the Envelope
        Object fileData = env.getArg2();

        if (!(fileData instanceof byte[])) {
            throw new IOException("Invalid file data received.");
        }

        byte[] fileBytes = (byte[]) fileData;

        // Create uploads folder if it doesn't exist
        Path uploadFolder = Paths.get("uploads");

        Files.createDirectories(uploadFolder);

        // Prevent directory traversal using the filename
        String safeFileName = Paths.get(fileName)
                                  .getFileName()
                                  .toString();

        if (safeFileName.isEmpty()) {
            throw new IOException("Invalid filename.");
        }

        // Save the uploaded file
        Path destination = uploadFolder.resolve(safeFileName);

        Files.write(destination, fileBytes);

        System.out.println(
            "File uploaded successfully: " + safeFileName
        );

        // Send confirmation to the client
        Envelope response = new Envelope(
            "ftpUploadSuccess",
            safeFileName,
            null
        );

        sendDirectlyToClient(response, client);

    } catch (Exception e) {

        System.out.println("File upload failed: " + e.getMessage());

        Envelope response = new Envelope(
            "ftpUploadError",
            e.getMessage(),
            null
        );

        sendDirectlyToClient(response, client);
    }
}
       
        
        //FTP FILE LIST COMMAND
       else if (env.getCommand().equals("#ftplist")){
           
           try{
              ArrayList<String> fileNames = new ArrayList<>();

                File uploadFolder = new File("uploads");

                if (uploadFolder.exists() && uploadFolder.isDirectory()) {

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

                System.out.println("File list sent: " + fileNames);

            } catch (Exception e) {

                System.out.println(
                    "Could not retrieve file list: " + e.getMessage()
                );
            }
        }

        // FTP FILE DOWNLOAD COMMAND
        else if (env.getCommand().equals("#ftpget")) {

            try {

                String requestedFile = env.getArg1();

                String safeFileName = Paths.get(requestedFile)
                        .getFileName().toString();

                Path uploadFolder = Paths.get("uploads")
                        .toAbsolutePath().normalize();

                Path filePath = uploadFolder.resolve(safeFileName)
                        .normalize();

                // Ensure the requested file is inside uploads
                if (!filePath.startsWith(uploadFolder)) {
                    throw new IOException("Invalid filename.");
                }

                if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                    throw new IOException("File not found: " + safeFileName);
                }

                // Read the requested file into bytes
                byte[] fileBytes = Files.readAllBytes(filePath);

                // Package the file into an Envelope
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
     
    
    public ArrayList<String> getUsers(){
        ArrayList<String> users = new ArrayList<>();
        Thread[] clientThreadList = getClientConnections();
        
        for (int i = 0; i < clientThreadList.length; i++){
            
            ConnectionToClient c2c = (ConnectionToClient)clientThreadList[i];
            String user = c2c.getInfo("userName").toString();
            users.add(user);
        }
        System.out.println("count:" +users.size());
        return users;
        }
    
 public void sendDirectlyToClient(Object message, ConnectionToClient client) {
            try {
                client.sendToClient(message);
                
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
 
  public void sendToAClient(Object msg, String user) {
        Thread[] clientThreadList = getClientConnections();
      

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String thisUser = target.getInfo("userName").toString();
                if (thisUser.equals(user)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
    public void sendToAllClientsInRoom(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();
        String room = client.getInfo("room").toString();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String targetRoom = target.getInfo("room").toString();
                if (targetRoom.equals(room)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

        /**
         * This method overrides the one in the superclass. Called when the
         * server starts listening for connections.
         */
        @Override
        protected void serverStarted
        
            (){
    System.out.println("Server listening for connections on port " + getPort());
        }
        /**
         * This method overrides the one in the superclass. Called when the
         * server stops listening for connections.
         */
    protected void serverStopped() {
        System.out.println("Server has stopped listening for connections.");
    }

    //Class methods ***************************************************
    /**
     * This method is responsible for the creation of the server instance (there
     * is no UI in this phase).
     *
     * @param args[0] The port number to listen on. Defaults to 5555 if no
     * argument is entered.
     */
    public static void main(String[] args) {
        int port = 0; //Port to listen on

        port = DEFAULT_PORT; //Set port to 5555

        EchoServer sv = new EchoServer(port);

        try {
            sv.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    protected void clientConnected(ConnectionToClient client) {

        System.out.println("<Client Connected:" + client + ">");

    }

    protected void clientDisConnected(ConnectionToClient client) {

        System.out.println("<Client disconnected:" + client + ">");

    }

    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println("<Client dsicnonnected: " + client + "Was removed from session>");
    }
}
//End of EchoServer class
