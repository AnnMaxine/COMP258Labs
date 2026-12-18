package ServerFramework;

import java.io.*;
import java.util.ArrayList;
import java.nio.file.Files;

/**
 * This class overrides some of the methods defined in the abstract superclass
 * in order to give more functionality to the client.
 */

public class ChatClient extends AbstractClient
{
  //Instance variables **********************************************
  
  /**
   * The interface type variable.  It allows the implementation of 
   * the display method in the client.
   */
  ChatIF clientUI; 

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }
private String userName;


      
      
  //Constructors ****************************************************
  
  /**
   * Constructs an instance of the chat client.
   *
   * @param host The server to connect to.
   * @param port The port number to connect on.
   * @param clientUI The interface type variable.
   */
  
  public ChatClient(String host, int port, ChatIF clientUI) 
    throws IOException 
  {
    super(host, port); //Call the superclass constructor
    this.clientUI = clientUI;
    openConnection();
  }
  
public ChatClient(String host, int port, ChatIF clientUI, String userName) 
    throws IOException 
  {
    super(host, port); //Call the superclass constructor
    this.clientUI = clientUI;
    setUserName(userName);
    openConnection();
    
    Envelope env = new Envelope("login", userName, "");
    sendToServer (env);
  }
  
  //Instance methods ************************************************
    
  /**
   * This method handles all data that comes in from the server.
   *
   * @param msg The message from the server.
   */
  public void handleMessageFromServer(Object msg) 
  {
      if(msg instanceof Envelope){
          handleEnvelopeFromServer(msg);
      }else{
    clientUI.display(msg.toString());
  }
  }
 public void handleEnvelopeFromServer (Object msg){
     Envelope env = (Envelope)msg;
     if(env.getCommand().equals("who")){
         ArrayList<String> users = (ArrayList<String>)env.getArg2();
         System.out.println("count:"+users.size());
         for(int i=0; i<users.size(); i++){
             
             clientUI.display(users.get(i));
         }
     }else if (env.getCommand().equals("ftpUploadSuccess")){
         
         clientUI.display(
         "File uploaded successfully: " + env.getArg1()
         );
     }else if (env.getCommand().equals("ftpUploadError")){
         
         clientUI.display(
         "File upload failed: " + env.getArg1());
     }
     
else if (env.getCommand().equals("ftpList")) {

    ArrayList<String> fileNames =
            (ArrayList<String>) env.getArg2();

    if (clientUI instanceof GUIConsole) {

        ((GUIConsole) clientUI).updateFileList(fileNames);

    } else {

        clientUI.display("Files available on server:");

        for (String fileName : fileNames) {
            clientUI.display(fileName);
        }
    }

}
else if (env.getCommand().equals("ftpGetSuccess")) {

    try {

        String fileName = env.getArg1();

        Object data = env.getArg2();

        if (!(data instanceof byte[])) {
            throw new IOException("Invalid file data received.");
        }

        byte[] fileBytes = (byte[]) data;

        // Create downloads folder
        File downloadFolder = new File(
                System.getProperty("user.home")+ "/Desktop/downloads"
        );
          

        if (!downloadFolder.exists()) {
            downloadFolder.mkdirs();
        }

        // Save the downloaded file
        File destination = new File(downloadFolder, fileName);

        Files.write(destination.toPath(), fileBytes);

        clientUI.display(
            "File downloaded successfully: " + fileName
        );

        clientUI.display(
            "Saved to: " + destination.getAbsolutePath()
        );

    } catch (Exception e) {

        clientUI.display(
            "Download failed: " + e.getMessage()
        );
    }

}
else if (env.getCommand().equals("ftpGetError")) {

    clientUI.display(
        "Download failed: " + env.getArg1()
    );
}
     }
 

  /**
   * This method handles all data coming from the UI            
   *
   * @param message The message from the UI.    
   */
  public void handleMessageFromClientUI(String message)
  {
    
      if(message != null && !message.isEmpty() && message.charAt(0)=='#'){
      	
      	handleClientCommand(message);
      	
      }	
      else{
    try
    {		
      sendToServer(message);
    }
    catch(IOException e)
    {
      clientUI.display
        ("Could not send message to server.  Terminating client.......");
      quit();
    }
    }
  }
  
  /**
   * This method terminates the client.
   */
  public void quit()
  {
    try
    {
      closeConnection();
    }
    catch(IOException e) {}
    System.exit(0);
  }
  
  public void connectionClosed() {
  	
  		System.out.println("Connection closed");
  	
  	}		
  		
  		
  	public void handleClientCommand(String message){
  		
  		if(message.equals("#quit")){
      		clientUI.display("Shutting Down Client");
      		quit();
      		
      	}
      	
                else if(message.equals("#logoff")){
      		clientUI.display("Disconnecting from server");
      		try
    		{
      			closeConnection();
    		}
    		catch(IOException e) {};
      		
      	}
      	
                else if(message.indexOf("#setHost")>0){
      		
      		if(isConnected())
      			clientUI.display("Cannot change host while connected");
                else {
      			setHost( message.substring(8, message.length()) );
                }
      	}
      	
                else if(message.indexOf("#setPort")>0){
      		
      		if(isConnected()) {
      			clientUI.display("Cannot change port while connected");
                }else{
      			setPort( Integer.parseInt(message.substring(8, message.length())));
                                } 
      		
      	}
      	
                else if(message.equals("#login")){
      		
      		if(isConnected())
      			clientUI.display("already connected");
      		else{
      		
      			try{
      			
      				openConnection();
      			}
      			catch(IOException e)
    			{
      				clientUI.display
        			("failed to connect to server.");
    			}
    		}
      	}
                else{
                    Envelope env = null;
                    
                    if(message.indexOf("#join")==0){
                    String command = "join";
                    String arg = message.substring(message.indexOf(" "), message.length());
                    arg = arg.trim();
                 env = new Envelope (command, arg, "");
                }
                    else if(message.indexOf("#pm")==0){
                        String command = "pm";
                        String args[] = message.split("");
                        String arg1 = args[1];
                        String arg2 = args[2];
                        env = new Envelope();
                        env.setCommand(command);
                        env.setArg1(arg1);
                        
                        arg2 = message.substring(message.indexOf(arg1)+arg1.length(), message.length());
                        
                        env.setArg2(arg2);
                    }
                    else if(message.indexOf("#yell")==0){
                        String command = "yell";
                        String arg1 = message.substring(message.indexOf(" "), message.length());
                        arg1 = arg1.trim();
                        env = new Envelope(command, arg1);
                    }
                    else if(message.indexOf("#who")==0){
                        env = new Envelope();
                        env.setCommand("who");
                    }
                try{
                sendToServer(env);
                }catch (Exception e){
                    e.printStackTrace();
                }
                }
      	 	     	
  	}
        //Hook method implementations
        //These hooks are impemented from empty methods in the parent class
        @Override
        protected void connectionException(Exception exception) {
       System.out.println("The connection to the server ha been lost. Please try again");
}
        //FTP FILE UPLOAD METHOD
        public void uploadFile(File file) throws IOException {
            
            if (!isConnected()){
                throw new IOException("Not connected to the server.");
            }
            // Convert the file into a byte array
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            
            // Create an Envelope
            Envelope env = new Envelope(
            "#ftpUpload",
            file.getName(),
            fileBytes
            );
            
            // Send the file to the server
            sendToServer(env);
            
            System.out.println("Uploading: " + file.getName());
    
        }
        public void requestFileList() throws IOException{
            
            if(!isConnected()) {
                throw new IOException("Not connceted to the server.");
            }
            
            // Create the file list request
            Envelope env = new Envelope();
            
            env.setCommand("#ftplist");
            
            // Send request to server
           sendToServer(env);
           
            System.out.println("Requesting file list from server...");
        }
        
public void downloadFile(String fileName) throws IOException {

    if (!isConnected()) {
        throw new IOException("Not connected to the server.");
    }

    Envelope env = new Envelope(
        "#ftpget",
        fileName,
        null
    );

    sendToServer(env);

    System.out.println("Requesting download: " + fileName);
}

}

//End of ChatClient class

