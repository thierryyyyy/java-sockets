package server;

import common.ClientRecord;
import common.Protocol;
import java.io.*;
import java.net.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class JavaServer {
    private static final int PORT = 12345;
    
    // Configuration par défaut (peut être surchargée par server_config.properties)
    private static String DB_URL = "jdbc:sqlite:projet_java.db";
    private static String DB_USER = "root";
    private static String DB_PASS = "";

    public static void main(String[] args) {
        loadConfig();
        initDatabase();
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("SERVEUR JAVA DÉMARRÉ SUR LE PORT " + PORT);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(new ClientHandler(clientSocket)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void loadConfig() {
        File configFile = new File("server_config.properties");
        if (configFile.exists()) {
            try (InputStream input = new FileInputStream(configFile)) {
                Properties prop = new Properties();
                prop.load(input);
                DB_URL = prop.getProperty("db.url", DB_URL);
                DB_USER = prop.getProperty("db.user", DB_USER);
                DB_PASS = prop.getProperty("db.pass", DB_PASS);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private static void initDatabase() {
        try {
            if (DB_URL.startsWith("jdbc:sqlite:")) {
                Class.forName("org.sqlite.JDBC");
            }
        } catch (ClassNotFoundException e) {
            System.err.println("Pilote SQLite non trouvé.");
        }
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement()) {
            String sql = "CREATE TABLE IF NOT EXISTS CLIENT (" +
                         "numClient VARCHAR(50) PRIMARY KEY, " +
                         "nom VARCHAR(100), " +
                         "adresse VARCHAR(255), " +
                         "solde DOUBLE)";
            stmt.execute(sql);
            System.out.println("Base de données initialisée (Table CLIENT prête).");
        } catch (SQLException e) {
            System.err.println("Avertissement : Impossible d'initialiser la BDD (Vérifiez vos paramètres dans server_config.properties)");
        }
    }

    private static class ClientHandler implements Runnable {
        private Socket socket;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                 ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {

                while (true) {
                    Object obj = in.readObject();
                    if (obj instanceof Protocol.Request) {
                        Protocol.Request request = (Protocol.Request) obj;
                        Protocol.Response response = handleRequest(request);
                        out.writeObject(response);
                        out.flush();
                    }
                }
            } catch (EOFException e) {
                // Client déconnecté normalement
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                try { socket.close(); } catch (IOException e) {}
            }
        }

        private Protocol.Response handleRequest(Protocol.Request request) {
            switch (request.getAction()) {
                case ADD: return addClient(request.getClient());
                case UPDATE: return updateClient(request.getClient());
                case DELETE: return deleteClient(request.getClient().getNumClient());
                case GET_ALL: return getAllClients();
                default: return new Protocol.Response(false, "Opération échouée");
            }
        }

        private Connection getConnection() throws SQLException {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        }

        private Protocol.Response addClient(ClientRecord client) {
            // Vérifier si le client existe déjà pour décider s'il faut faire un INSERT ou UPDATE (Idempotence pour la synchro XML)
            String checkSql = "SELECT COUNT(*) FROM CLIENT WHERE numClient = ?";
            try (Connection conn = getConnection();
                 PreparedStatement checkPstmt = conn.prepareStatement(checkSql)) {
                checkPstmt.setString(1, client.getNumClient());
                ResultSet rs = checkPstmt.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    return updateClient(client);
                }
            } catch (SQLException e) { e.printStackTrace(); }

            String sql = "INSERT INTO CLIENT(numClient, nom, adresse, solde) VALUES(?,?,?,?)";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, client.getNumClient());
                pstmt.setString(2, client.getNom());
                pstmt.setString(3, client.getAdresse());
                pstmt.setDouble(4, client.getSolde());
                pstmt.executeUpdate();
                return new Protocol.Response(true, "Enregistrement ajouté");
            } catch (SQLException e) {
                return new Protocol.Response(false, "Erreur lors de l'ajout : " + e.getMessage());
            }
        }

        private Protocol.Response updateClient(ClientRecord client) {
            String sql = "UPDATE CLIENT SET nom = ?, adresse = ?, solde = ? WHERE numClient = ?";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, client.getNom());
                pstmt.setString(2, client.getAdresse());
                pstmt.setDouble(3, client.getSolde());
                pstmt.setString(4, client.getNumClient());
                int rows = pstmt.executeUpdate();
                if (rows > 0) return new Protocol.Response(true, "Enregistrement modifié");
                else return new Protocol.Response(false, "Opération échouée");
            } catch (SQLException e) {
                return new Protocol.Response(false, "Opération échouée");
            }
        }

        private Protocol.Response deleteClient(String numClient) {
            String sql = "DELETE FROM CLIENT WHERE numClient = ?";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, numClient);
                int rows = pstmt.executeUpdate();
                if (rows > 0) return new Protocol.Response(true, "Enregistrement supprimé");
                else return new Protocol.Response(false, "Opération échouée");
            } catch (SQLException e) {
                return new Protocol.Response(false, "Opération échouée");
            }
        }

        private Protocol.Response getAllClients() {
            String sql = "SELECT * FROM CLIENT";
            List<ClientRecord> clients = new ArrayList<>();
            try (Connection conn = getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    clients.add(new ClientRecord(
                        rs.getString("numClient"),
                        rs.getString("nom"),
                        rs.getString("adresse"),
                        rs.getDouble("solde")
                    ));
                }
                return new Protocol.Response(true, "Succès", clients);
            } catch (SQLException e) {
                return new Protocol.Response(false, "Opération échouée");
            }
        }
    }
}
