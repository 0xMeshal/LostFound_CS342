import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

public class LostFoundApp extends JFrame implements ActionListener{

    private DatabaseManager db;
    private Student user;                       // who is logged in
    private ArrayList<Item> items = new ArrayList<>();

    // ----- Report / edit form -----
    private JComboBox<String> typeBox = new JComboBox<>(new String[]{"Lost", "Found"});
    private JComboBox<String> categoryBox = new JComboBox<>();
    private JTextField titleTxt = new JTextField(20);
    private JTextField locationTxt = new JTextField(20);
    private JTextField dateTxt = new JTextField(LocalDate.now().toString(), 20);
    private JTextArea descArea = new JTextArea(3, 40);
    private JTextArea privateArea = new JTextArea(3, 40);
    private JPanel itemForm;

    // ----- Search and filters -----
    private JTextField searchTxt = new JTextField(18);
    private JTextField fromTxt = new JTextField(9);
    private JComboBox<String> categoryFilter = new JComboBox<>();
    private JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All", "Lost", "Found"});
    private JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All", "Open", "Returned"});

    private DefaultTableModel itemModel = createModel(
            "ID", "Type", "Title", "Category", "Location", "Date", "Status");
    private JTable itemTable = new JTable(itemModel);
    private JTextArea detailsArea = new JTextArea(5, 40);

    private JButton searchBtn = new JButton("Search");
    private JButton showAllBtn = new JButton("Show All");
    private JButton logoutBtn = new JButton("Logout");
    // Student buttons
    private JButton submitBtn = new JButton("Submit Report");
    private JButton clearBtn = new JButton("Clear");
    private JButton claimBtn = new JButton("Claim Selected Item");
    private JButton myClaimsBtn = new JButton("My Claims");
    // Admin buttons
    private JButton editBtn = new JButton("Edit Report");
    private JButton deleteBtn = new JButton("Delete Report");
    private JButton reviewBtn = new JButton("Review Claims");

    public LostFoundApp(DatabaseManager db, Student user) throws SQLException{
        this.db = db;
        this.user = user;

        setTitle("Campus Lost and Found");
        setSize(900, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        categoryFilter.addItem("All");
        for(String name : db.getCategories()){
            categoryBox.addItem(name);
            categoryFilter.addItem(name);
        }
        itemForm = createItemForm();

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 10, 0, 10));
        header.add(new JLabel("Logged in: " + user.getName() + " (" + user.getRole() + ")"),
                BorderLayout.WEST);
        header.add(logoutBtn, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Role based screens: students get two tabs, admin only manages
        if(user.isAdmin()){
            add(createSearchPage(), BorderLayout.CENTER);
        }
        else{
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Search Items", createSearchPage());
            tabs.addTab("Report Item", createReportPage());
            add(tabs, BorderLayout.CENTER);
        }

        JButton[] buttons = {searchBtn, showAllBtn, logoutBtn, submitBtn, clearBtn,
                claimBtn, myClaimsBtn, editBtn, deleteBtn, reviewBtn};
        for(JButton b : buttons){
            b.addActionListener(this);
        }
        // Enter key and filter changes also search
        searchTxt.addActionListener(this);
        fromTxt.addActionListener(this);
        categoryFilter.addActionListener(this);
        typeFilter.addActionListener(this);
        statusFilter.addActionListener(this);

        itemTable.getSelectionModel().addListSelectionListener(e -> showDetails());
        loadItems();
    }

    // ================= Screens =================

    private JPanel createSearchPage(){
        JPanel page = new JPanel(new BorderLayout(8, 8));
        page.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row1.add(new JLabel("Title or location:"));
        row1.add(searchTxt);
        row1.add(new JLabel("From date (YYYY-MM-DD):"));
        row1.add(fromTxt);
        row1.add(searchBtn);
        row1.add(showAllBtn);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row2.add(new JLabel("Category:"));
        row2.add(categoryFilter);
        row2.add(new JLabel("Type:"));
        row2.add(typeFilter);
        row2.add(new JLabel("Status:"));
        row2.add(statusFilter);
        JPanel filters = new JPanel(new GridLayout(2, 1));
        filters.add(row1);
        filters.add(row2);
        page.add(filters, BorderLayout.NORTH);

        itemTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        page.add(new JScrollPane(itemTable), BorderLayout.CENTER);

        detailsArea.setEditable(false);
        JPanel btnPane = new JPanel();
        if(user.isAdmin()){
            btnPane.add(editBtn);
            btnPane.add(deleteBtn);
            btnPane.add(reviewBtn);
        }
        else{
            btnPane.add(claimBtn);
            btnPane.add(myClaimsBtn);
        }
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(titledArea(detailsArea, "Selected Item"), BorderLayout.CENTER);
        bottom.add(btnPane, BorderLayout.SOUTH);
        page.add(bottom, BorderLayout.SOUTH);
        return page;
    }

    // Used by the student report tab and the admin edit window
    private JPanel createItemForm(){
        JPanel fields = new JPanel(new GridLayout(5, 2, 8, 8));
        fields.add(new JLabel("Type:"));
        fields.add(typeBox);
        fields.add(new JLabel("Category:"));
        fields.add(categoryBox);
        fields.add(new JLabel("Title:"));
        fields.add(titleTxt);
        fields.add(new JLabel("Location:"));
        fields.add(locationTxt);
        fields.add(new JLabel("Date (YYYY-MM-DD):"));
        fields.add(dateTxt);

        JPanel areas = new JPanel(new GridLayout(2, 1, 5, 5));
        areas.add(titledArea(descArea, "Description (everyone can see this)"));
        areas.add(titledArea(privateArea,
                "Private details (admin only): marks, contents, serial number"));

        JPanel form = new JPanel(new BorderLayout(8, 8));
        form.add(fields, BorderLayout.NORTH);
        form.add(areas, BorderLayout.CENTER);
        return form;
    }

    private JPanel createReportPage(){
        JPanel page = new JPanel(new BorderLayout(8, 8));
        page.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        page.add(itemForm, BorderLayout.CENTER);
        JPanel btnPane = new JPanel();
        btnPane.add(submitBtn);
        btnPane.add(clearBtn);
        page.add(btnPane, BorderLayout.SOUTH);
        return page;
    }

    private static JScrollPane titledArea(JTextArea area, String title){
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JScrollPane pane = new JScrollPane(area);
        pane.setBorder(BorderFactory.createTitledBorder(title));
        return pane;
    }

    // Table the user cannot type into
    private static DefaultTableModel createModel(String... columns){
        return new DefaultTableModel(columns, 0){
            public boolean isCellEditable(int row, int column){
                return false;
            }
        };
    }

    // ================= Events =================

    // One place to handle problems from all buttons
    public void actionPerformed(ActionEvent e){
        Object source = e.getSource();
        try{
            if(source == submitBtn)        submitReport();
            else if(source == clearBtn)    clearForm();
            else if(source == claimBtn)    claimItem();
            else if(source == myClaimsBtn) openClaimsWindow();
            else if(source == reviewBtn)   openClaimsWindow();
            else if(source == editBtn)     editReport();
            else if(source == deleteBtn)   deleteReport();
            else if(source == showAllBtn)  showAll();
            else if(source == logoutBtn)   logout();
            else loadItems();              // search button, Enter key or filter
        }
        catch(IllegalStateException ex){
            showWarning(this, ex.getMessage());
        }
        catch(SecurityException ex){
            showError(this, ex.getMessage());
        }
        catch(SQLException ex){
            databaseError(this, ex);
        }
    }

    // ================= Items =================

    private void loadItems() throws SQLException{
        String from = fromTxt.getText().trim();
        if(!from.isEmpty() && parseDate(from) == null){
            showError(this, "From date must be a real date as YYYY-MM-DD.");
            return;
        }
        items = db.searchItems(searchTxt.getText().trim(), (String) typeFilter.getSelectedItem(),
                (String) categoryFilter.getSelectedItem(), (String) statusFilter.getSelectedItem(), from);
        itemModel.setRowCount(0);
        for(Item i : items){
            itemModel.addRow(new Object[]{i.getId(), i.getType(), i.getTitle(),
                    i.getCategory(), i.getLocation(), i.getDate(), i.getStatus()});
        }
        detailsArea.setText("");
    }

    private void showAll() throws SQLException{
        searchTxt.setText("");
        fromTxt.setText("");
        categoryFilter.setSelectedIndex(0);
        typeFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        loadItems();
    }

    // Students see the public description, the admin also sees private information
    private void showDetails(){
        int row = itemTable.getSelectedRow();
        if(row == -1 || row >= items.size()){
            detailsArea.setText("");
            return;
        }
        Item item = items.get(row);
        String text = "Description: " + item.getDescription();
        try{
            if(user.isAdmin()){
                text += "\nPrivate details: " + db.getPrivateDetails(user, item.getId())
                        + "\nReported by: " + db.getReporter(user, item.getId());
            }
            detailsArea.setText(text);
            detailsArea.setCaretPosition(0);
        }
        catch(SQLException ex){
            databaseError(this, ex);
        }
    }

    // Gives the selected item, or shows a warning and gives null
    private Item selectedItem(){
        int row = itemTable.getSelectedRow();
        if(row == -1){
            showWarning(this, "Please select an item first.");
            return null;
        }
        return items.get(row);
    }

    private void submitReport() throws SQLException{
        if(!formValid()){
            return;
        }
        db.addItem(user, readForm(0, "Open"), privateArea.getText().trim());
        clearForm();
        loadItems();
        showInfo(this, "Report submitted.");
    }

    private void editReport() throws SQLException{
        Item item = selectedItem();
        if(item == null){
            return;
        }
        if(item.getStatus().equals("Returned")){
            showWarning(this, "This item is already returned and cannot be changed.");
            return;
        }
        typeBox.setSelectedItem(item.getType());
        categoryBox.setSelectedItem(item.getCategory());
        titleTxt.setText(item.getTitle());
        locationTxt.setText(item.getLocation());
        dateTxt.setText(item.getDate());
        descArea.setText(item.getDescription());
        privateArea.setText(db.getPrivateDetails(user, item.getId()));

        // Window opens again if the input is not valid
        while(JOptionPane.showConfirmDialog(this, itemForm, "Edit Report " + item,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION){
            if(formValid()){
                db.updateItem(user, readForm(item.getId(), item.getStatus()),
                        privateArea.getText().trim());
                loadItems();
                return;
            }
        }
    }

    private void deleteReport() throws SQLException{
        Item item = selectedItem();
        if(item != null && confirm("Delete report " + item + "?")){
            db.deleteItem(user, item.getId());
            loadItems();
        }
    }

    private Item readForm(int id, String status){
        return new Item(id, (String) typeBox.getSelectedItem(), titleTxt.getText().trim(),
                (String) categoryBox.getSelectedItem(), locationTxt.getText().trim(),
                dateTxt.getText().trim(), descArea.getText().trim(), status);
    }

    private boolean formValid(){
        if(titleTxt.getText().trim().isEmpty() || locationTxt.getText().trim().isEmpty()
                || categoryBox.getSelectedItem() == null){
            showError(this, "Title, Category and Location are required.");
            return false;
        }
        LocalDate date = parseDate(dateTxt.getText().trim());
        if(date == null){
            showError(this, "Enter a real date as YYYY-MM-DD.");
            return false;
        }
        if(date.isAfter(LocalDate.now())){
            showError(this, "The date cannot be in the future.");
            return false;
        }
        return true;
    }

    // Gives null if the text is not a real date
    private LocalDate parseDate(String text){
        try{
            return LocalDate.parse(text);
        }
        catch(DateTimeParseException ex){
            return null;
        }
    }

    private void clearForm(){
        typeBox.setSelectedIndex(0);
        categoryBox.setSelectedIndex(0);
        titleTxt.setText("");
        locationTxt.setText("");
        dateTxt.setText(LocalDate.now().toString());
        descArea.setText("");
        privateArea.setText("");
    }

    // ================= Claims =================

    // Claim form window (student)
    private void claimItem() throws SQLException{
        Item item = selectedItem();
        if(item == null){
            return;
        }
        db.checkCanClaim(user, item.getId());   // warns before the form opens

        JTextField itemTxt = new JTextField(item.toString());
        itemTxt.setEditable(false);
        JTextArea proofArea = new JTextArea(6, 40);
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(itemTxt, BorderLayout.NORTH);
        panel.add(titledArea(proofArea, "Proof of ownership (details only the owner knows)"),
                BorderLayout.CENTER);

        String[] options = {"Submit Claim", "Cancel"};
        while(JOptionPane.showOptionDialog(this, panel, "New Claim", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, options, options[0]) == 0){
            if(proofArea.getText().trim().isEmpty()){
                showError(this, "Proof of ownership is required.");
                continue;
            }
            db.addClaim(user, item.getId(), proofArea.getText().trim());
            showInfo(this, "Claim submitted. Track it in My Claims.");
            return;
        }
    }

    // Admin: claim review window. Student: claim status window
    private void openClaimsWindow() throws SQLException{
        DefaultTableModel model = createModel(
                "Claim ID", "Item", "Claimant", "Student ID", "Date", "Status");
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane tablePane = new JScrollPane(table);
        tablePane.setPreferredSize(new Dimension(680, 220));
        JTextArea info = new JTextArea(6, 50);
        info.setEditable(false);
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(tablePane, BorderLayout.CENTER);
        panel.add(titledArea(info, "Claim Details"), BorderLayout.SOUTH);

        ArrayList<Claim> claims = new ArrayList<>();
        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if(row == -1 || row >= claims.size()){
                info.setText("");
                return;
            }
            Claim c = claims.get(row);
            String text = "Proof: " + c.getProof();
            try{
                if(user.isAdmin()){
                    text += "\nItem private details: " + db.getPrivateDetails(user, c.getItemId())
                            + "\nClaimant phone: " + db.getClaimantPhone(user, c.getId());
                }
                info.setText(text);
                info.setCaretPosition(0);
            }
            catch(SQLException ex){
                databaseError(this, ex);
            }
        });

        String title = user.isAdmin() ? "Claim Review" : "My Claims";
        String[] options = user.isAdmin()
                ? new String[]{"Approve", "Reject", "Close"} : new String[]{"Close"};

        while(true){
            claims.clear();
            claims.addAll(db.getClaims(user));
            model.setRowCount(0);
            for(Claim c : claims){
                model.addRow(new Object[]{c.getId(), c.getItemTitle(), c.getClaimant(),
                        c.getStudentNumber(), c.getDate(), c.getStatus()});
            }
            // Close is the default, so Enter never approves by mistake
            int choice = JOptionPane.showOptionDialog(this, panel, title, JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, options, options[options.length - 1]);
            if(!user.isAdmin() || (choice != 0 && choice != 1)){
                break;
            }
            int row = table.getSelectedRow();
            if(row == -1){
                showWarning(this, "Please select a claim first.");
                continue;
            }
            int claimId = claims.get(row).getId();
            try{
                if(choice == 0 && confirm("Approve this claim? The item will be marked Returned.")){
                    db.approveClaim(user, claimId);
                }
                else if(choice == 1 && confirm("Reject this claim?")){
                    db.rejectClaim(user, claimId);
                }
            }
            catch(IllegalStateException ex){
                showWarning(this, ex.getMessage());
            }
        }
        loadItems();
    }

    // ================= Login =================

    private void logout(){
        dispose();
        showLogin(db);
    }

    // Login window, repeats until login works or Exit
    private static void showLogin(DatabaseManager db){
        JTextField idTxt = new JTextField(15);
        JPasswordField passTxt = new JPasswordField(15);
        JPanel panel = new JPanel(new GridLayout(2, 2, 5, 5));
        panel.add(new JLabel("University ID:"));
        panel.add(idTxt);
        panel.add(new JLabel("Password:"));
        panel.add(passTxt);

        String[] options = {"Login", "Register", "Exit"};
        while(true){
            passTxt.setText("");
            int choice = JOptionPane.showOptionDialog(null, panel, "Campus Lost and Found - Login",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
            if(choice == 1){
                showRegister(db);
            }
            else if(choice == 0){
                try{
                    Student user = db.login(idTxt.getText().trim(), passTxt.getPassword());
                    if(user != null){
                        new LostFoundApp(db, user).setVisible(true);
                        return;
                    }
                    showError(null, "Wrong university ID or password.");
                }
                catch(SQLException ex){
                    databaseError(null, ex);
                }
            }
            else{
                System.exit(0);
            }
        }
    }

    private static void showRegister(DatabaseManager db){
        JTextField idTxt = new JTextField(15);
        JTextField nameTxt = new JTextField(15);
        JTextField phoneTxt = new JTextField(15);
        JPasswordField passTxt = new JPasswordField(15);
        JPanel panel = new JPanel(new GridLayout(4, 2, 5, 5));
        panel.add(new JLabel("University ID:"));
        panel.add(idTxt);
        panel.add(new JLabel("Full name:"));
        panel.add(nameTxt);
        panel.add(new JLabel("Phone:"));
        panel.add(phoneTxt);
        panel.add(new JLabel("Password (6 or more):"));
        panel.add(passTxt);

        while(JOptionPane.showConfirmDialog(null, panel, "Register",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION){
            String id = idTxt.getText().trim();
            String name = nameTxt.getText().trim();
            String phone = phoneTxt.getText().trim();
            if(!id.matches("\\d+")){
                showError(null, "University ID must contain digits only.");
            }
            else if(name.isEmpty()){
                showError(null, "Name is required.");
            }
            else if(!phone.matches("\\+?\\d{8,15}")){
                showError(null, "Phone must be 8 to 15 digits.");
            }
            else if(passTxt.getPassword().length < 6){
                showError(null, "Password must be at least 6 characters.");
            }
            else{
                try{
                    db.register(id, name, phone, passTxt.getPassword());
                    showInfo(null, "Account created. You can log in now.");
                    return;
                }
                catch(IllegalStateException ex){
                    showWarning(null, ex.getMessage());
                }
                catch(SQLException ex){
                    databaseError(null, ex);
                    return;
                }
            }
        }
    }

    // ================= Messages =================

    private static void showInfo(Component parent, String message){
        JOptionPane.showMessageDialog(parent, message, "Done", JOptionPane.INFORMATION_MESSAGE);
    }

    private static void showWarning(Component parent, String message){
        JOptionPane.showMessageDialog(parent, message, "Warning", JOptionPane.WARNING_MESSAGE);
    }

    private static void showError(Component parent, String message){
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // The user gets a simple message, the details go to the console
    private static void databaseError(Component parent, SQLException ex){
        System.err.println("Database error: " + ex.getMessage());
        showError(parent, "The database operation failed. Please try again.");
    }

    private boolean confirm(String message){
        return JOptionPane.showConfirmDialog(this, message, "Confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> {
            DatabaseManager db = new DatabaseManager("campus_lostfound.db");
            try{
                db.createTables();
                showLogin(db);
            }
            catch(SQLException ex){
                System.err.println("Database error: " + ex.getMessage());
                showError(null, "Could not open the database. Check the two jar files in lib.");
            }
        });
    }
}
