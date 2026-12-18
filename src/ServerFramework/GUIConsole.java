/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ServerFramework;

import javax.swing.*;
import java.awt.event.*;
import java.awt.*;
import java.io.IOException;
import java.io.File;
import java.util.ArrayList;

/**
 *
 * @author ANNAMARIE
 */
public class GUIConsole extends JFrame implements ChatIF {

    ChatClient client;

    private JButton closeB = new JButton("Close");
    private JButton openB = new JButton("Open");
    private JButton sendB = new JButton("Send");
    private JButton quitB = new JButton("Quit");
    private JButton browseB = new JButton("Browse");
    private JButton saveB = new JButton("Save");
    private JButton fileListB = new JButton("File List");
    private JButton downloadB = new JButton("Download");

    private JComboBox<String> fileListCombo = new JComboBox<>();

    private JFileChooser fileChooser = new JFileChooser();

    private File selectedFile = null;

    private JTextField portTxF = new JTextField("5555");
    private JTextField hostTxF = new JTextField("127.0.0.1");
    private JTextField userTxF = new JTextField("guest");
    private JTextField messageTxF = new JTextField("");

    private JLabel portLB = new JLabel("Port: ", JLabel.RIGHT);
    private JLabel hostLB = new JLabel("Host: ", JLabel.RIGHT);
    private JLabel userLB = new JLabel("User: ", JLabel.RIGHT);
    private JLabel messageLB = new JLabel("Message: ", JLabel.RIGHT);

    private JTextArea messageList = new JTextArea();

    public GUIConsole(String host, int port) {

        super("Simple Chat GUI");

        setSize(400, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(5, 5));

        JPanel bottom = new JPanel();

        add("Center", new JScrollPane(messageList));
        add("South", bottom);

        bottom.setLayout(new GridLayout(9, 2, 5, 5));

        bottom.add(hostLB);
        bottom.add(hostTxF);

        bottom.add(portLB);
        bottom.add(portTxF);

        bottom.add(userLB);
        bottom.add(userTxF);

        bottom.add(messageLB);
        bottom.add(messageTxF);

        bottom.add(openB);
        bottom.add(closeB);

        bottom.add(sendB);
        bottom.add(quitB);

        bottom.add(browseB);
        bottom.add(saveB);

        bottom.add(fileListB);
        bottom.add(fileListCombo);

        bottom.add(downloadB);
        bottom.add(new JLabel(""));

        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));

        // OPEN BUTTON
        openB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                if (client != null && client.isConnected()) {
                    display("You are already connected.");
                } else {
                    try {
                        String serverHost = hostTxF.getText();
                        int serverPort = Integer.parseInt(portTxF.getText());
                        String userName = userTxF.getText();

                        client = new ChatClient(
                                serverHost,
                                serverPort,
                                GUIConsole.this,
                                userName
                        );

                        display("Connected to server.");

                    } catch (Exception ex) {
                        display("Could not connect: " + ex.getMessage());
                    }
                }
            }
        });

        // SEND BUTTON
        sendB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                if (client != null && client.isConnected()) {
                    String message = messageTxF.getText();

                    if (!message.trim().isEmpty()) {
                        client.handleMessageFromClientUI(message);
                        display("You: " + message);
                        messageTxF.setText("");
                    }

                } else {
                    display("Please connect to the server first.");
                }
            }
        });
        // BROWSE BUTTON
        browseB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                int result = fileChooser.showOpenDialog(GUIConsole.this);

                if (result == JFileChooser.APPROVE_OPTION) {

                    selectedFile = fileChooser.getSelectedFile();

                    display("Selected file: " + selectedFile.getName());
                }
            }
        });

        //SAVE BUTTON
        saveB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                if (selectedFile == null) {

                    display("Please select a file first.");

                } else if (client == null || !client.isConnected()) {

                    display("Please connect to the server first.");

                } else {

                    try {
                        client.uploadFile(selectedFile);

                        display("File sent: " + selectedFile.getName());

                    } catch (IOException ex) {

                        display("Upload failed: " + ex.getMessage());

                    }
                }
            }
        });

        //FILELIST BUTTON
        fileListB.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {

                if (client == null || !client.isConnected()) {

                    display("Please connect to the server first.");

                } else {

                    try {

                        fileListCombo.removeAllItems();

                        client.requestFileList();

                        display("Requesting file list...");

                    } catch (IOException ex) {

                        display("Could not retrieve files: "
                                + ex.getMessage());
                    }
                }
            }
        });

        downloadB.addActionListener(new ActionListener() {

            public void actionPerformed(ActionEvent e) {

                if (client == null || !client.isConnected()) {

                    display("Please connect to the server first.");

                    return;
                }

                String selectedFileName
                        = (String) fileListCombo.getSelectedItem();

                if (selectedFileName == null) {

                    display("Please select a file to download.");

                    return;
                }

                try {

                    client.downloadFile(selectedFileName);

                    display("Downloading: " + selectedFileName);

                } catch (IOException ex) {

                    display("Download failed: " + ex.getMessage());
                }
            }
        });

        // CLOSE BUTTON
        closeB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                if (client != null && client.isConnected()) {
                    try {
                        client.closeConnection();
                        display("Disconnected from server.");
                    } catch (IOException ex) {
                        display("Error closing connection.");
                    }
                }
            }
        });

        // QUIT BUTTON
        quitB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                System.exit(0);
            }
        });

        setVisible(true);
    }

    public void display(String message) {
        messageList.append(message + "\n");
    }

    public void updateFileList(ArrayList<String> fileNames) {

        SwingUtilities.invokeLater(() -> {

            fileListCombo.removeAllItems();

            for (String fileName : fileNames) {

                fileListCombo.addItem(fileName);
            }

            if (fileNames.isEmpty()) {

                display("No files available on server.");

            } else {

                display(fileNames.size() + " file(s) found on server.");
            }
        });
    }

    //Main method to launch the GUI
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            new GUIConsole("127.0.0.1", 5555);
        });
    }
}
