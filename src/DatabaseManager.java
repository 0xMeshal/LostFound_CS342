import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.sql.*;
import java.util.ArrayList;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// All the SQL and the important rules are here.
// IllegalStateException = a rule was broken, SecurityException = wrong role
public class DatabaseManager{
    private String url;

    public DatabaseManager(String fileName){
        url = "jdbc:sqlite:" + fileName;
    }

    private Connection connect() throws SQLException{
        Connection con = DriverManager.getConnection(url);
        try (Statement st = con.createStatement()){
            st.execute("PRAGMA foreign_keys = ON");
        }
        return con;
    }

    // Creates the tables, categories and admin account on first run
    public void createTables() throws SQLException{
        try (Connection con = connect(); Statement st = con.createStatement()){
            st.execute("CREATE TABLE IF NOT EXISTS students("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "student_number TEXT NOT NULL UNIQUE, name TEXT NOT NULL, "
                    + "phone TEXT NOT NULL, password_hash TEXT NOT NULL, "
                    + "role TEXT NOT NULL DEFAULT 'Student' CHECK (role IN ('Student','Admin')))");
            st.execute("CREATE TABLE IF NOT EXISTS item_categories("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE)");
            st.execute("CREATE TABLE IF NOT EXISTS items("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "type TEXT NOT NULL CHECK (type IN ('Lost','Found')), title TEXT NOT NULL, "
                    + "category_id INTEGER NOT NULL REFERENCES item_categories(id), "
                    + "location TEXT NOT NULL, item_date TEXT NOT NULL, "
                    + "description TEXT NOT NULL DEFAULT '', private_details TEXT NOT NULL DEFAULT '', "
                    + "status TEXT NOT NULL DEFAULT 'Open' CHECK (status IN ('Open','Returned')), "
                    + "reported_by INTEGER NOT NULL REFERENCES students(id))");
            st.execute("CREATE TABLE IF NOT EXISTS claims("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "item_id INTEGER NOT NULL REFERENCES items(id), "
                    + "student_id INTEGER NOT NULL REFERENCES students(id), proof TEXT NOT NULL, "
                    + "claim_date TEXT NOT NULL DEFAULT (date('now','localtime')), "
                    + "status TEXT NOT NULL DEFAULT 'Pending' "
                    + "CHECK (status IN ('Pending','Approved','Rejected')))");
            // The database also refuses a second pending claim
            st.execute("CREATE UNIQUE INDEX IF NOT EXISTS one_pending_claim "
                    + "ON claims(item_id, student_id) WHERE status='Pending'");
            st.execute("INSERT OR IGNORE INTO item_categories(name) VALUES "
                    + "('Electronics'), ('Cards'), ('Keys'), ('Books'), ('Clothing'), ('Other')");
        }
        // Demo admin account for the course project
        if(!exists("SELECT 1 FROM students WHERE role='Admin'")){
            runUpdate("INSERT INTO students(student_number, name, phone, password_hash, role) "
                    + "VALUES('admin', 'Administrator', '-', ?, 'Admin')",
                    hash("admin", "admin123".toCharArray()));
        }
    }

    // ----- Accounts -----

    // Gives null if the ID or password is wrong
    public Student login(String number, char[] password) throws SQLException{
        if(number.isEmpty()){
            return null;
        }
        String sql = "SELECT id, student_number, name, role FROM students "
                + "WHERE student_number=? AND password_hash=?";
        try (Connection con = connect();
             PreparedStatement ps = prepare(con, sql, number, hash(number, password));
             ResultSet rs = ps.executeQuery()){
            if(!rs.next()){
                return null;
            }
            return new Student(rs.getInt("id"), rs.getString("student_number"),
                    rs.getString("name"), rs.getString("role"));
        }
    }

    public void register(String number, String name, String phone, char[] password) throws SQLException{
        if(exists("SELECT 1 FROM students WHERE student_number=?", number)){
            throw new IllegalStateException("This university ID is already registered.");
        }
        runUpdate("INSERT INTO students(student_number, name, phone, password_hash) VALUES(?, ?, ?, ?)",
                number, name, phone, hash(number, password));
    }

    // Passwords are never saved as plain text
    private String hash(String number, char[] password){
        try{
            PBEKeySpec spec = new PBEKeySpec(password,
                    number.getBytes(StandardCharsets.UTF_8), 65536, 256);
            byte[] result = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(result);
        }
        catch(GeneralSecurityException ex){
            throw new IllegalStateException("Password hashing is not available.");
        }
    }

    // ----- Items -----

    public ArrayList<String> getCategories() throws SQLException{
        ArrayList<String> list = new ArrayList<>();
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement("SELECT name FROM item_categories ORDER BY id");
             ResultSet rs = ps.executeQuery()){
            while(rs.next()){
                list.add(rs.getString("name"));
            }
        }
        return list;
    }

    // "All" or an empty text means no filter. Private columns are not selected
    public ArrayList<Item> searchItems(String word, String type, String category,
                                       String status, String fromDate) throws SQLException{
        String like = "%" + word + "%";
        String sql = "SELECT i.id, i.type, i.title, c.name AS category, i.location, "
                + "i.item_date, i.description, i.status "
                + "FROM items i JOIN item_categories c ON c.id = i.category_id "
                + "WHERE (i.title LIKE ? OR i.location LIKE ?) "
                + "AND (? = 'All' OR i.type = ?) "
                + "AND (? = 'All' OR c.name = ?) "
                + "AND (? = 'All' OR i.status = ?) "
                + "AND (? = '' OR i.item_date >= ?) "
                + "ORDER BY i.item_date DESC, i.id DESC";
        ArrayList<Item> list = new ArrayList<>();
        try (Connection con = connect();
             PreparedStatement ps = prepare(con, sql, like, like, type, type, category, category,
                     status, status, fromDate, fromDate);
             ResultSet rs = ps.executeQuery()){
            while(rs.next()){
                list.add(new Item(rs.getInt("id"), rs.getString("type"), rs.getString("title"),
                        rs.getString("category"), rs.getString("location"),
                        rs.getString("item_date"), rs.getString("description"),
                        rs.getString("status")));
            }
        }
        return list;
    }

    public void addItem(Student user, Item i, String privateDetails) throws SQLException{
        runUpdate("INSERT INTO items(type, title, category_id, location, item_date, "
                + "description, private_details, reported_by) "
                + "VALUES(?, ?, (SELECT id FROM item_categories WHERE name=?), ?, ?, ?, ?, ?)",
                i.getType(), i.getTitle(), i.getCategory(), i.getLocation(), i.getDate(),
                i.getDescription(), privateDetails, user.getId());
    }

    // Admin only. The status is not changed here
    public void updateItem(Student user, Item i, String privateDetails) throws SQLException{
        requireAdmin(user);
        if(exists("SELECT 1 FROM items i JOIN claims c ON c.item_id = i.id "
                + "WHERE i.id=? AND i.type<>?", i.getId(), i.getType())){
            throw new IllegalStateException("This item has claims, so its type cannot be changed.");
        }
        int changed = runUpdate("UPDATE items SET type=?, title=?, "
                + "category_id=(SELECT id FROM item_categories WHERE name=?), location=?, "
                + "item_date=?, description=?, private_details=? WHERE id=? AND status='Open'",
                i.getType(), i.getTitle(), i.getCategory(), i.getLocation(), i.getDate(),
                i.getDescription(), privateDetails, i.getId());
        if(changed == 0){
            throw new IllegalStateException("This item is already returned or no longer exists.");
        }
    }

    // Admin only
    public void deleteItem(Student user, int itemId) throws SQLException{
        requireAdmin(user);
        if(exists("SELECT 1 FROM claims WHERE item_id=?", itemId)){
            throw new IllegalStateException("This item has claims, so it is kept as a record.");
        }
        if(runUpdate("DELETE FROM items WHERE id=?", itemId) == 0){
            throw new IllegalStateException("This item no longer exists.");
        }
    }

    // ----- Private information, admin only -----

    public String getPrivateDetails(Student user, int itemId) throws SQLException{
        requireAdmin(user);
        return readText("SELECT private_details FROM items WHERE id=?", itemId);
    }

    public String getReporter(Student user, int itemId) throws SQLException{
        requireAdmin(user);
        return readText("SELECT s.name || ' (ID ' || s.student_number || '), phone ' || s.phone "
                + "FROM items i JOIN students s ON s.id = i.reported_by WHERE i.id=?", itemId);
    }

    public String getClaimantPhone(Student user, int claimId) throws SQLException{
        requireAdmin(user);
        return readText("SELECT s.phone FROM claims c JOIN students s ON s.id = c.student_id "
                + "WHERE c.id=?", claimId);
    }

    // ----- Claims -----

    // Throws if this student is not allowed to claim this item
    public void checkCanClaim(Student user, int itemId) throws SQLException{
        if(user.isAdmin()){
            throw new SecurityException("Only students can claim items.");
        }
        String status = readText("SELECT status FROM items WHERE id=?", itemId);
        if(status.isEmpty()){
            throw new IllegalStateException("This item no longer exists.");
        }
        if(status.equals("Returned")){
            throw new IllegalStateException("This item is already returned.");
        }
        if(!exists("SELECT 1 FROM items WHERE id=? AND type='Found'", itemId)){
            throw new IllegalStateException("Claims are only for Found items.");
        }
        if(exists("SELECT 1 FROM claims WHERE item_id=? AND student_id=? AND status='Pending'",
                itemId, user.getId())){
            throw new IllegalStateException("You already have a pending claim for this item.");
        }
    }

    public void addClaim(Student user, int itemId, String proof) throws SQLException{
        checkCanClaim(user, itemId);
        runUpdate("INSERT INTO claims(item_id, student_id, proof) VALUES(?, ?, ?)",
                itemId, user.getId(), proof);
    }

    // Admin gets all claims, a student gets only their own
    public ArrayList<Claim> getClaims(Student user) throws SQLException{
        String sql = "SELECT c.id, c.item_id, i.title, s.name, s.student_number, c.proof, "
                + "c.claim_date, c.status FROM claims c "
                + "JOIN items i ON i.id = c.item_id JOIN students s ON s.id = c.student_id "
                + "WHERE (? = 'Admin' OR c.student_id = ?) ORDER BY c.id";
        ArrayList<Claim> list = new ArrayList<>();
        try (Connection con = connect();
             PreparedStatement ps = prepare(con, sql, user.getRole(), user.getId());
             ResultSet rs = ps.executeQuery()){
            while(rs.next()){
                list.add(new Claim(rs.getInt("id"), rs.getInt("item_id"), rs.getString("title"),
                        rs.getString("name"), rs.getString("student_number"),
                        rs.getString("proof"), rs.getString("claim_date"), rs.getString("status")));
            }
        }
        return list;
    }

    // The only place where an item becomes Returned.
    // All three changes happen together, or none of them
    public void approveClaim(Student user, int claimId) throws SQLException{
        requireAdmin(user);
        try (Connection con = connect()){
            con.setAutoCommit(false);
            try{
                int approved = update(con, "UPDATE claims SET status='Approved' "
                        + "WHERE id=? AND status='Pending' "
                        + "AND item_id IN (SELECT id FROM items WHERE status='Open')", claimId);
                if(approved == 0){
                    throw new IllegalStateException(
                            "This claim was already decided or the item is already returned.");
                }
                update(con, "UPDATE items SET status='Returned' "
                        + "WHERE id=(SELECT item_id FROM claims WHERE id=?)", claimId);
                update(con, "UPDATE claims SET status='Rejected' WHERE status='Pending' "
                        + "AND item_id=(SELECT item_id FROM claims WHERE id=?)", claimId);
                con.commit();
            }
            catch(SQLException | IllegalStateException ex){
                con.rollback();
                throw ex;
            }
        }
    }

    public void rejectClaim(Student user, int claimId) throws SQLException{
        requireAdmin(user);
        if(runUpdate("UPDATE claims SET status='Rejected' WHERE id=? AND status='Pending'",
                claimId) == 0){
            throw new IllegalStateException("This claim was already decided.");
        }
    }

    // ----- Helpers, PreparedStatement protects from SQL injection -----

    private void requireAdmin(Student user){
        if(!user.isAdmin()){
            throw new SecurityException("Only the administrator can do this.");
        }
    }

    private PreparedStatement prepare(Connection con, String sql, Object... values) throws SQLException{
        PreparedStatement ps = con.prepareStatement(sql);
        for(int i = 0; i < values.length; i++){
            ps.setObject(i + 1, values[i]);
        }
        return ps;
    }

    private int update(Connection con, String sql, Object... values) throws SQLException{
        try (PreparedStatement ps = prepare(con, sql, values)){
            return ps.executeUpdate();
        }
    }

    // Gives the number of changed rows
    private int runUpdate(String sql, Object... values) throws SQLException{
        try (Connection con = connect()){
            return update(con, sql, values);
        }
    }

    private boolean exists(String sql, Object... values) throws SQLException{
        try (Connection con = connect();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()){
            return rs.next();
        }
    }

    // First column of the first row, or empty text
    private String readText(String sql, Object... values) throws SQLException{
        try (Connection con = connect();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()){
            return rs.next() ? rs.getString(1) : "";
        }
    }
}
