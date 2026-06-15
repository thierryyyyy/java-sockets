package client;

import common.ClientRecord;
import common.Protocol;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.HashSet;
import java.util.Set;

public class JavaClient extends JFrame {
    // Couleurs du design
    private static final Color COLOR_BG = new Color(248, 250, 252);
    private static final Color COLOR_PRIMARY = new Color(16, 185, 129); // Vert
    private static final Color COLOR_PRIMARY_HOVER = new Color(5, 150, 105);
    private static final Color COLOR_TEXT_DARK = new Color(30, 41, 59);
    private static final Color COLOR_TEXT_LIGHT = new Color(100, 116, 139);
    private static final Color COLOR_BORDER = new Color(226, 232, 240);
    private static final Color COLOR_CARD_BG = Color.WHITE;
    private static final Color COLOR_DANGER = new Color(239, 68, 68);
    private static final Color COLOR_INFO = new Color(59, 130, 246);

    private String serverHost = "localhost";
    private static final int SERVER_PORT = 12345;
    private static final String XML_DIR = "pending_xml/";

    private DefaultTableModel tableModel;
    private JTable table;
    private JTextField txtNum, txtNom, txtAdresse, txtSolde;
    private JLabel lblNetworkStatus, lblServerIP, lblClientCount, lblPendingCount;
    private JButton btnAdd, btnReset;
    
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private Socket socket;
    private boolean isConnected = false;

    public JavaClient() {
        loadConfig();
        setupUI();
        new File(XML_DIR).mkdirs();
        new Thread(this::networkMonitorThread).start();
    }

    private void loadConfig() {
        File configFile = new File("client_config.properties");
        if (configFile.exists()) {
            try (InputStream input = new FileInputStream(configFile)) {
                Properties prop = new Properties();
                prop.load(input);
                serverHost = prop.getProperty("server.host", "localhost");
            } catch (IOException ex) { ex.printStackTrace(); }
        }
    }

    private void setupUI() {
        setTitle("Gestion Clients - Système de synchronisation distant");
        setSize(1200, 800);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_BG);
        setLayout(new BorderLayout(0, 0));

        // --- HEADER ---
        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBackground(Color.WHITE);
        pnlHeader.setPreferredSize(new Dimension(0, 80));
        pnlHeader.setBorder(new MatteBorder(0, 0, 1, 0, COLOR_BORDER));
        pnlHeader.setBorder(BorderFactory.createCompoundBorder(pnlHeader.getBorder(), BorderFactory.createEmptyBorder(0, 30, 0, 30)));

        JPanel pnlTitle = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 25));
        pnlTitle.setOpaque(false);
        JLabel lblTitle = new JLabel("Gestion Clients");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblTitle.setForeground(COLOR_TEXT_DARK);
        JLabel lblSubTitle = new JLabel("Système de synchronisation distant");
        lblSubTitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblSubTitle.setForeground(COLOR_TEXT_LIGHT);
        pnlTitle.add(lblTitle);
        pnlTitle.add(lblSubTitle);

        JPanel pnlStatus = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 25));
        pnlStatus.setOpaque(false);
        lblNetworkStatus = new JLabel("En ligne ●");
        lblNetworkStatus.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblNetworkStatus.setForeground(COLOR_PRIMARY);
        lblServerIP = new JLabel("Serveur : " + serverHost);
        lblServerIP.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblServerIP.setForeground(COLOR_TEXT_LIGHT);
        pnlStatus.add(lblNetworkStatus);
        pnlStatus.add(lblServerIP);

        pnlHeader.add(pnlTitle, BorderLayout.WEST);
        pnlHeader.add(pnlStatus, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // --- MAIN CONTENT ---
        JPanel pnlMain = new JPanel(new BorderLayout(30, 0));
        pnlMain.setOpaque(false);
        pnlMain.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // 1. Table Section (Left)
        JPanel pnlLeft = new JPanel(new BorderLayout(0, 20));
        pnlLeft.setOpaque(false);
        
        // Stats Card
        JPanel pnlStats = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlStats.setOpaque(false);
        lblClientCount = new JLabel("0 client(s)");
        lblClientCount.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblClientCount.setForeground(COLOR_TEXT_DARK);
        lblPendingCount = new JLabel(" • 0 en attente de synchronisation");
        lblPendingCount.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblPendingCount.setForeground(COLOR_TEXT_LIGHT);
        pnlStats.add(lblClientCount);
        pnlStats.add(lblPendingCount);
        
        JPanel pnlTableContainer = new JPanel(new BorderLayout());
        pnlTableContainer.setBackground(COLOR_CARD_BG);
        pnlTableContainer.setBorder(new LineBorder(COLOR_BORDER, 1, true));

        String[] columns = {"N° CLIENT", "NOM", "ADRESSE", "SOLDE", "STATUT", "ACTIONS"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        setupTableStyle();

        pnlTableContainer.add(new JScrollPane(table), BorderLayout.CENTER);
        
        pnlLeft.add(pnlStats, BorderLayout.NORTH);
        pnlLeft.add(pnlTableContainer, BorderLayout.CENTER);

        // 2. Sidebar (Right)
        JPanel pnlRight = new JPanel(new BorderLayout());
        pnlRight.setPreferredSize(new Dimension(350, 0));
        pnlRight.setOpaque(false);

        JPanel pnlFormCard = new JPanel();
        pnlFormCard.setLayout(new BoxLayout(pnlFormCard, BoxLayout.Y_AXIS));
        pnlFormCard.setBackground(COLOR_CARD_BG);
        pnlFormCard.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(COLOR_BORDER, 1, true),
            BorderFactory.createEmptyBorder(25, 25, 25, 25)
        ));

        JLabel lblFormTitle = new JLabel("Nouveau Client");
        lblFormTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblFormTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblFormSub = new JLabel("Ajoutez un nouveau client");
        lblFormSub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        lblFormSub.setForeground(COLOR_TEXT_LIGHT);
        lblFormSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlFormCard.add(lblFormTitle);
        pnlFormCard.add(Box.createVerticalStrut(5));
        pnlFormCard.add(lblFormSub);
        pnlFormCard.add(Box.createVerticalStrut(30));

        txtNum = createStyledField("N° Client", "CLT001");
        txtNom = createStyledField("Nom complet", "Jean Dupont");
        txtAdresse = createStyledField("Adresse", "15 Rue de la Paix, Paris");
        txtSolde = createStyledField("Solde (€)", "1250.50");

        pnlFormCard.add(createFieldPanel("N° Client", txtNum));
        pnlFormCard.add(Box.createVerticalStrut(15));
        pnlFormCard.add(createFieldPanel("Nom complet", txtNom));
        pnlFormCard.add(Box.createVerticalStrut(15));
        pnlFormCard.add(createFieldPanel("Adresse", txtAdresse));
        pnlFormCard.add(Box.createVerticalStrut(15));
        pnlFormCard.add(createFieldPanel("Solde (€)", txtSolde));
        pnlFormCard.add(Box.createVerticalGlue());

        JPanel pnlButtons = new JPanel(new GridLayout(1, 2, 10, 0));
        pnlButtons.setOpaque(false);
        pnlButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        
        btnAdd = new RoundedButton("+ Ajouter", COLOR_PRIMARY);
        btnReset = new RoundedButton("🔄 Réinitialiser", new Color(241, 245, 249));
        btnReset.setForeground(COLOR_TEXT_DARK);
        
        btnAdd.addActionListener(e -> handleAction(Protocol.Action.ADD));
        btnReset.addActionListener(e -> clearForm());

        pnlButtons.add(btnAdd);
        pnlButtons.add(btnReset);
        pnlFormCard.add(pnlButtons);

        pnlRight.add(pnlFormCard, BorderLayout.NORTH);

        pnlMain.add(pnlLeft, BorderLayout.CENTER);
        pnlMain.add(pnlRight, BorderLayout.EAST);
        add(pnlMain, BorderLayout.CENTER);
    }

    private void setupTableStyle() {
        table.setRowHeight(60);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setMinWidth(100);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(241, 245, 249));
        table.setSelectionForeground(COLOR_TEXT_DARK);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        
        JTableHeader header = table.getTableHeader();
        header.setBackground(COLOR_CARD_BG);
        header.setForeground(COLOR_TEXT_LIGHT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(0, 50));
        header.setBorder(new MatteBorder(0, 0, 1, 0, COLOR_BORDER));

        // Custom Renderers
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new ActionRenderer());
        
        // Gestion des clics pour Edit et Delete
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0) return;
                
                if (col == 5) { // Colonne Actions
                    Rectangle rect = table.getCellRect(row, col, true);
                    int x = e.getX() - rect.x;
                    if (x > 0 && x < rect.width / 2) {
                        editClient(row);
                    } else if (x >= rect.width / 2 && x < rect.width) {
                        deleteClientAction(row);
                    }
                }
            }
        });
    }

    private JTextField createStyledField(String label, String placeholder) {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(COLOR_BORDER, 1, true),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        return field;
    }

    private JPanel createFieldPanel(String labelText, JTextField field) {
        JPanel pnl = new JPanel(new BorderLayout(0, 8));
        pnl.setOpaque(false);
        pnl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(COLOR_TEXT_DARK);
        pnl.add(lbl, BorderLayout.NORTH);
        pnl.add(field, BorderLayout.CENTER);
        return pnl;
    }

    private void networkMonitorThread() {
        while (true) {
            try {
                if (!isConnected) tryConnect();
                else socket.sendUrgentData(0xFF);
            } catch (Exception e) { setConnected(false); }
            try { Thread.sleep(3000); } catch (InterruptedException e) {}
        }
    }

    private synchronized void tryConnect() {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(serverHost, SERVER_PORT), 2000);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            setConnected(true);
            processPendingXMLFiles();
            refreshTable();
        } catch (IOException e) {
            setConnected(false);
            refreshTable();
        }
    }

    private void setConnected(boolean connected) {
        this.isConnected = connected;
        SwingUtilities.invokeLater(() -> {
            lblNetworkStatus.setText(connected ? "En ligne ●" : "Hors ligne ○");
            lblNetworkStatus.setForeground(connected ? COLOR_PRIMARY : COLOR_DANGER);
        });
    }

    private void handleAction(Protocol.Action action) {
        Protocol.Action finalAction = btnAdd.getText().equals("Modifier") ? Protocol.Action.UPDATE : action;
        String num = txtNum.getText().trim();
        if (num.isEmpty()) return;

        try {
            double solde = Double.parseDouble(txtSolde.getText().replace(" €", ""));
            ClientRecord client = new ClientRecord(num, txtNom.getText(), txtAdresse.getText(), solde);
            Protocol.Request request = new Protocol.Request(finalAction, client);
            
            if (isConnected) executeRemoteRequest(request);
            else {
                saveToXML(request);
                refreshTable();
                clearForm();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erreur de saisie.");
        }
    }

    private void executeRemoteRequest(Protocol.Request request) {
        try {
            out.writeObject(request);
            out.flush();
            Protocol.Response response = (Protocol.Response) in.readObject();
            refreshTable();
            if (response.isSuccess()) {
                JOptionPane.showMessageDialog(this, response.getMessage());
                clearForm();
            } else {
                JOptionPane.showMessageDialog(this, response.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            setConnected(false);
            saveToXML(request);
            refreshTable();
        }
    }

    private void refreshTable() {
        List<Object[]> rows = new ArrayList<>();
        Set<String> deletedInPending = new HashSet<>();
        List<Protocol.Request> pendingRequests = new ArrayList<>();
        
        // 1. Charger les requêtes en attente
        File dir = new File(XML_DIR);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".xml"));
        if (files != null) {
            for (File f : files) {
                try {
                    Protocol.Request req = parseXML(f);
                    pendingRequests.add(req);
                    if (req.getAction() == Protocol.Action.DELETE) {
                        deletedInPending.add(req.getClient().getNumClient());
                    }
                } catch (Exception e) {}
            }
        }

        // 2. Charger les données du serveur
        if (isConnected) {
            try {
                out.writeObject(new Protocol.Request(Protocol.Action.GET_ALL, null));
                out.flush();
                Protocol.Response response = (Protocol.Response) in.readObject();
                if (response.isSuccess()) {
                    List<ClientRecord> clients = (List<ClientRecord>) response.getData();
                    for (ClientRecord c : clients) {
                        // Ne pas afficher si une suppression est en attente pour ce client
                        if (!deletedInPending.contains(c.getNumClient())) {
                            rows.add(new Object[]{c.getNumClient(), c.getNom(), c.getAdresse(), c.getSolde() + " €", "Synchronisé", ""});
                        }
                    }
                }
            } catch (Exception e) { setConnected(false); }
        }

        // 3. Ajouter les nouveaux clients en attente (ADD ou UPDATE)
        for (Protocol.Request req : pendingRequests) {
            if (req.getAction() != Protocol.Action.DELETE) {
                ClientRecord c = req.getClient();
                // Vérifier si déjà ajouté par le serveur (pour éviter les doublons)
                boolean alreadyIn = false;
                for (Object[] row : rows) {
                    if (row[0].equals(c.getNumClient())) {
                        row[1] = c.getNom();
                        row[2] = c.getAdresse();
                        row[3] = c.getSolde() + " €";
                        row[4] = "En attente";
                        alreadyIn = true;
                        break;
                    }
                }
                if (!alreadyIn) {
                    rows.add(new Object[]{c.getNumClient(), c.getNom(), c.getAdresse(), c.getSolde() + " €", "En attente", ""});
                }
            }
        }

        final int pCount = pendingRequests.size();
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            for (Object[] row : rows) tableModel.addRow(row);
            lblClientCount.setText(rows.size() + " client(s)");
            lblPendingCount.setText(" • " + pCount + " en attente de synchronisation");
        });
    }

    private void editClient(int row) {
        txtNum.setText(table.getValueAt(row, 0).toString());
        txtNom.setText(table.getValueAt(row, 1).toString());
        txtAdresse.setText(table.getValueAt(row, 2).toString());
        txtSolde.setText(table.getValueAt(row, 3).toString().replace(" €", ""));
        txtNum.setEditable(false);
        btnAdd.setText("Modifier");
    }

    private void deleteClientAction(int row) {
        String num = table.getValueAt(row, 0).toString();
        int confirm = JOptionPane.showConfirmDialog(this, "Supprimer le client " + num + " ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            ClientRecord client = new ClientRecord(num, "", "", 0);
            Protocol.Request request = new Protocol.Request(Protocol.Action.DELETE, client);
            if (isConnected) executeRemoteRequest(request);
            else {
                saveToXML(request);
                refreshTable();
            }
        }
    }

    private void clearForm() {
        txtNum.setText("");
        txtNom.setText("");
        txtAdresse.setText("");
        txtSolde.setText("");
        txtNum.setEditable(true);
        btnAdd.setText("+ Ajouter");
        table.clearSelection();
    }

    private void saveToXML(Protocol.Request request) {
        String filename = XML_DIR + "req_" + System.currentTimeMillis() + ".xml";
        try (PrintWriter pw = new PrintWriter(new FileOutputStream(filename))) {
            ClientRecord c = request.getClient();
            pw.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
            pw.println("<request action=\"" + request.getAction() + "\">");
            pw.println("  <client><num>"+c.getNumClient()+"</num><nom>"+c.getNom()+"</nom><adresse>"+c.getAdresse()+"</adresse><solde>"+c.getSolde()+"</solde></client>");
            pw.println("</request>");
        } catch (Exception e) {}
    }

    private void processPendingXMLFiles() {
        File dir = new File(XML_DIR);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".xml"));
        if (files == null) return;
        for (File f : files) {
            try {
                Protocol.Request req = parseXML(f);
                out.writeObject(req); out.flush();
                Protocol.Response res = (Protocol.Response) in.readObject();
                if (res.isSuccess()) f.delete();
            } catch (Exception e) { break; }
        }
    }

    private Protocol.Request parseXML(File f) throws Exception {
        BufferedReader br = new BufferedReader(new FileReader(f));
        String line, action = "", num = "", nom = "", adresse = "", solde = "0";
        while ((line = br.readLine()) != null) {
            if (line.contains("<request action=")) action = line.split("\"")[1];
            if (line.contains("<num>")) num = extractTag(line, "num");
            if (line.contains("<nom>")) nom = extractTag(line, "nom");
            if (line.contains("<adresse>")) adresse = extractTag(line, "adresse");
            if (line.contains("<solde>")) solde = extractTag(line, "solde");
        }
        br.close();
        return new Protocol.Request(Protocol.Action.valueOf(action), new ClientRecord(num, nom, adresse, Double.parseDouble(solde)));
    }

    private String extractTag(String line, String tag) {
        int start = line.indexOf("<"+tag+">");
        int end = line.indexOf("</"+tag+">");
        if (start == -1 || end == -1) return "";
        return line.substring(start + tag.length() + 2, end);
    }

    class RoundedButton extends JButton {
        private Color bgColor;
        public RoundedButton(String text, Color bg) {
            super(text);
            this.bgColor = bg;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            setForeground(Color.WHITE);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
            super.paintComponent(g2);
            g2.dispose();
        }
    }

    class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 15));
            pnl.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            String status = value.toString();
            JLabel lbl = new JLabel(" " + status + " ");
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lbl.setOpaque(true);
            if (status.equals("Synchronisé")) {
                lbl.setForeground(COLOR_PRIMARY);
                lbl.setBackground(new Color(209, 250, 229));
            } else {
                lbl.setForeground(new Color(245, 158, 11));
                lbl.setBackground(new Color(254, 243, 199));
            }
            lbl.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            pnl.add(lbl);
            return pnl;
        }
    }

    class ActionRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            JPanel pnl = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
            pnl.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
            JLabel lblEdit = new JLabel("✏️");
            lblEdit.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            JLabel lblDel = new JLabel("🗑️");
            lblDel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
            lblDel.setForeground(COLOR_DANGER);
            pnl.add(lblEdit);
            pnl.add(lblDel);
            return pnl;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JavaClient().setVisible(true));
    }
}
