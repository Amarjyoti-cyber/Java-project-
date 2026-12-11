import java.sql.Connection;
import java.sql.Date;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ItemService {
    private static volatile boolean featureTablesReady;

    // 1. Add Item
    public void addItem(Item item) {
        try {
            createItem(item);
            System.out.println("Item Added Successfully!");
        } catch (Exception e) {
            System.out.println("Error adding item!");
            e.printStackTrace();
        }
    }

    public int getFirstUserId() throws SQLException {
        String sql = "SELECT user_id FROM users ORDER BY user_id LIMIT 1";

        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("user_id");
            }
        }

        throw new SQLException(
            "No registered user exists. Add a user before reporting an item."
        );
    }

    public int createItem(Item item) throws SQLException {
        if (item == null) {
            throw new IllegalArgumentException("Item details are required.");
        }

        String itemType = item.getItemType() == null
            ? ""
            : item.getItemType().trim().toUpperCase(Locale.ROOT);
        if (!"LOST".equals(itemType) && !"FOUND".equals(itemType)) {
            throw new IllegalArgumentException(
                "Item type must be LOST or FOUND."
            );
        }
        if (item.getUserId() <= 0) {
            throw new IllegalArgumentException("A valid user is required.");
        }

        Date itemDate = Date.valueOf(LocalDate.parse(item.getItemDate()));
        String sql = "INSERT INTO items "
                + "(user_id, item_name, category, description, "
                + "location, item_date, item_type, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, item.getUserId());
                ps.setString(2, item.getItemName());
                ps.setString(3, item.getCategory());
                ps.setString(4, item.getDescription());
                ps.setString(5, item.getLocation());
                ps.setDate(6, itemDate);
                ps.setString(7, itemType);
                ps.setString(8, itemType);

                ps.executeUpdate();
                int itemId;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException(
                            "The item was saved but no item ID was returned."
                        );
                    }
                    itemId = keys.getInt(1);
                }

                recordActivity(
                    con, "ITEM_REPORTED", "ITEM", itemId,
                    itemType + " item reported"
                );
                con.commit();
                return itemId;
            } catch (SQLException | RuntimeException exception) {
                rollback(con, exception);
                throw exception;
            }
        }
    }

    public List<Item> getItemsByType(String itemType) throws SQLException {
        String normalizedType = itemType == null
            ? ""
            : itemType.trim().toUpperCase(Locale.ROOT);
        if (!"LOST".equals(normalizedType)
                && !"FOUND".equals(normalizedType)) {
            throw new IllegalArgumentException(
                "Item type must be LOST or FOUND."
            );
        }

        return queryItems(normalizedType, null);
    }

    public List<Item> getAllItems() throws SQLException {
        return queryItems(null, null);
    }

    public List<Item> searchItems(String searchText) throws SQLException {
        String query = searchText == null ? "" : searchText.trim();
        if (query.isEmpty()) {
            throw new IllegalArgumentException(
                "Enter a search term before searching."
            );
        }
        return queryItems(null, query);
    }

    private List<Item> queryItems(String itemType, String searchText)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT item_id, user_id, item_name, category, description, "
            + "location, item_date, item_type, status FROM items"
        );
        if (itemType != null) {
            sql.append(" WHERE UPPER(item_type) = ?");
        }
        if (searchText != null) {
            sql.append(itemType == null ? " WHERE " : " AND ");
            sql.append("(CAST(item_id AS CHAR) LIKE ? "
                + "OR LOWER(COALESCE(item_name, '')) LIKE ? "
                + "OR LOWER(COALESCE(category, '')) LIKE ? "
                + "OR LOWER(COALESCE(description, '')) LIKE ? "
                + "OR LOWER(COALESCE(location, '')) LIKE ? "
                + "OR LOWER(COALESCE(item_type, '')) LIKE ? "
                + "OR LOWER(COALESCE(status, '')) LIKE ?)");
        }
        sql.append(" ORDER BY item_date DESC, item_id DESC");

        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            int parameterIndex = 1;
            if (itemType != null) {
                ps.setString(parameterIndex++, itemType);
            }
            if (searchText != null) {
                String pattern = "%" + searchText.toLowerCase(Locale.ROOT) + "%";
                for (int i = 0; i < 7; i++) {
                    ps.setString(parameterIndex++, pattern);
                }
            }
            List<Item> items = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Item item = new Item(
                        rs.getInt("user_id"),
                        rs.getString("item_name"),
                        rs.getString("category"),
                        rs.getString("description"),
                        rs.getString("location"),
                        rs.getString("item_date"),
                        rs.getString("item_type"),
                        rs.getString("status")
                    );
                    item.setItemId(rs.getInt("item_id"));
                    items.add(item);
                }
            }
            return items;
        }
    }

    public DashboardCounts getDashboardCounts() throws SQLException {
        String sql = "SELECT COUNT(*) AS total_items, "
                + "COALESCE(SUM(CASE WHEN UPPER(item_type) = 'LOST' "
                + "THEN 1 ELSE 0 END), 0) AS lost_items, "
                + "COALESCE(SUM(CASE WHEN UPPER(item_type) = 'FOUND' "
                + "THEN 1 ELSE 0 END), 0) AS found_items, "
                + "(SELECT COUNT(*) FROM claims "
                + "WHERE UPPER(claim_status) = 'PENDING') AS pending_claims "
                + "FROM items";

        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return new DashboardCounts(
                    rs.getInt("total_items"),
                    rs.getInt("lost_items"),
                    rs.getInt("found_items"),
                    rs.getInt("pending_claims")
                );
            }
        }

        throw new SQLException("Unable to read dashboard statistics.");
    }

    public AnalyticsSnapshot getAnalyticsSnapshot() throws SQLException {
        String itemSql = "SELECT COUNT(*) AS total_items, "
                + "COALESCE(SUM(CASE WHEN UPPER(TRIM(item_type)) = 'LOST' "
                + "THEN 1 ELSE 0 END), 0) AS lost_items, "
                + "COALESCE(SUM(CASE WHEN UPPER(TRIM(item_type)) = 'FOUND' "
                + "THEN 1 ELSE 0 END), 0) AS found_items, "
                + "COALESCE(SUM(CASE WHEN UPPER(TRIM(status)) "
                + "IN ('RESOLVED', 'RETURNED', 'CLOSED') "
                + "THEN 1 ELSE 0 END), 0) AS resolved_items FROM items";
        String categorySql = "SELECT COALESCE(NULLIF(TRIM(category), ''), "
                + "'Uncategorized') AS item_category, COUNT(*) AS item_count "
                + "FROM items GROUP BY COALESCE(NULLIF(TRIM(category), ''), "
                + "'Uncategorized') ORDER BY item_count DESC, item_category";
        String claimsSql = "SELECT COALESCE(NULLIF(UPPER(TRIM(claim_status)), "
                + "''), 'UNKNOWN') AS normalized_status, COUNT(*) AS status_count "
                + "FROM claims GROUP BY COALESCE(NULLIF(UPPER(TRIM(claim_status)), "
                + "''), 'UNKNOWN') ORDER BY status_count DESC, normalized_status";

        try (Connection con = requireConnection();
             PreparedStatement itemStatement = con.prepareStatement(itemSql);
             ResultSet itemResults = itemStatement.executeQuery()) {
            if (!itemResults.next()) {
                throw new SQLException("Unable to read item analytics.");
            }
            int total = itemResults.getInt("total_items");
            int lost = itemResults.getInt("lost_items");
            int found = itemResults.getInt("found_items");
            int resolved = itemResults.getInt("resolved_items");
            Map<String, Integer> categories = new LinkedHashMap<>();
            Map<String, Integer> claimStatuses = new LinkedHashMap<>();

            try (PreparedStatement categoryStatement =
                    con.prepareStatement(categorySql);
                 ResultSet categoryResults = categoryStatement.executeQuery()) {
                while (categoryResults.next()) {
                    categories.put(
                        categoryResults.getString("item_category"),
                        categoryResults.getInt("item_count")
                    );
                }
            }
            try (PreparedStatement claimStatement = con.prepareStatement(claimsSql);
                 ResultSet claimResults = claimStatement.executeQuery()) {
                while (claimResults.next()) {
                    claimStatuses.put(
                        claimResults.getString("normalized_status"),
                        claimResults.getInt("status_count")
                    );
                }
            }
            return new AnalyticsSnapshot(
                total, lost, found, resolved, categories, claimStatuses
            );
        }
    }

    public List<UserRecord> getUsers(String searchText, boolean includeSensitive)
            throws SQLException {
        String query = searchText == null ? "" : searchText.trim();
        String columns = "user_id, name, "
                + (includeSensitive
                    ? "email, student_id, "
                    : "NULL AS email, NULL AS student_id, ")
                + "department, role";
        StringBuilder sql = new StringBuilder(
            "SELECT " + columns + " FROM users"
        );
        if (!query.isEmpty()) {
            if (includeSensitive) {
                sql.append(" WHERE CONCAT_WS(' ', CAST(user_id AS CHAR), "
                    + "name, email, student_id, department, role) LIKE ?");
            } else {
                sql.append(" WHERE CAST(user_id AS CHAR) LIKE ? "
                    + "OR COALESCE(name, '') LIKE ? "
                    + "OR COALESCE(department, '') LIKE ? "
                    + "OR COALESCE(role, '') LIKE ?");
            }
        }
        sql.append(" ORDER BY user_id");

        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            if (!query.isEmpty()) {
                String pattern = "%" + query + "%";
                if (includeSensitive) {
                    ps.setString(1, pattern);
                } else {
                    for (int i = 1; i <= 4; i++) {
                        ps.setString(i, pattern);
                    }
                }
            }
            List<UserRecord> users = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(new UserRecord(
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("student_id"),
                        rs.getString("department"),
                        rs.getString("role")
                    ));
                }
            }
            return users;
        }
    }

    public int authenticateAdmin(String email, char[] password)
            throws SQLException {
        if (email == null || email.trim().isEmpty()
                || password == null || password.length == 0) {
            return 0;
        }
        String sql = "SELECT user_id FROM users WHERE LOWER(email) = LOWER(?) "
                + "AND password = ? AND UPPER(role) = 'ADMIN' LIMIT 1";
        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            ps.setString(2, new String(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("user_id") : 0;
            }
        }
    }

    public List<Item> getRecentItems(int limit) throws SQLException {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException(
                "Recent item limit must be between 1 and 100."
            );
        }
        String sql = "SELECT item_id, user_id, item_name, category, description, "
                + "location, item_date, item_type, status FROM items "
                + "ORDER BY item_date DESC, item_id DESC LIMIT ?";
        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Item> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(readItem(rs));
                }
                return items;
            }
        }
    }

    public List<ActivityRecord> getActivityLogs(String searchText, int limit)
            throws SQLException {
        if (limit < 1 || limit > 500) {
            throw new IllegalArgumentException(
                "Activity log limit must be between 1 and 500."
            );
        }
        String query = searchText == null ? "" : searchText.trim();
        StringBuilder sql = new StringBuilder(
            "SELECT activity_id, action_type, record_type, record_id, details, "
                + "occurred_at FROM unifind_activity_logs"
        );
        if (!query.isEmpty()) {
            sql.append(" WHERE action_type LIKE ? OR record_type LIKE ? "
                + "OR CAST(record_id AS CHAR) LIKE ? OR details LIKE ?");
        }
        sql.append(" ORDER BY occurred_at DESC, activity_id DESC LIMIT ?");

        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
                int index = 1;
                if (!query.isEmpty()) {
                    String pattern = "%" + query + "%";
                    for (int i = 0; i < 4; i++) {
                        ps.setString(index++, pattern);
                    }
                }
                ps.setInt(index, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    List<ActivityRecord> logs = new ArrayList<>();
                    while (rs.next()) {
                        Number recordId = (Number) rs.getObject("record_id");
                        logs.add(new ActivityRecord(
                            rs.getLong("activity_id"),
                            rs.getString("action_type"),
                            rs.getString("record_type"),
                            recordId == null ? null : recordId.intValue(),
                            rs.getString("details"),
                            rs.getTimestamp("occurred_at")
                        ));
                    }
                    return logs;
                }
            }
        }
    }

    public List<Item> getSavedItems(int userId) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("A valid user is required.");
        }
        String sql = "SELECT i.item_id, i.user_id, i.item_name, i.category, "
                + "i.description, i.location, i.item_date, i.item_type, i.status "
                + "FROM unifind_saved_items s "
                + "JOIN items i ON i.item_id = s.item_id "
                + "WHERE s.user_id = ? ORDER BY s.saved_at DESC, i.item_id DESC";
        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Item> items = new ArrayList<>();
                    while (rs.next()) {
                        items.add(readItem(rs));
                    }
                    return items;
                }
            }
        }
    }

    public boolean saveItem(int userId, int itemId) throws SQLException {
        if (userId <= 0 || itemId <= 0) {
            throw new IllegalArgumentException(
                "Valid user and item IDs are required."
            );
        }
        String sql = "INSERT IGNORE INTO unifind_saved_items (user_id, item_id) "
                + "VALUES (?, ?)";
        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, itemId);
                return ps.executeUpdate() > 0;
            }
        }
    }

    public boolean removeSavedItem(int userId, int itemId) throws SQLException {
        String sql = "DELETE FROM unifind_saved_items "
                + "WHERE user_id = ? AND item_id = ?";
        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, itemId);
                return ps.executeUpdate() > 0;
            }
        }
    }

    public List<Claim> getClaims() throws SQLException {
        String sql = "SELECT c.claim_id, c.item_id, c.user_id, i.item_name, "
                + "c.claim_description, c.claim_date, c.claim_status "
                + "FROM claims c LEFT JOIN items i ON i.item_id = c.item_id "
                + "ORDER BY c.claim_date DESC, c.claim_id DESC";
        List<Claim> claims = new ArrayList<>();

        try (Connection con = requireConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                claims.add(new Claim(
                    rs.getInt("claim_id"),
                    rs.getInt("item_id"),
                    rs.getInt("user_id"),
                    rs.getString("item_name"),
                    rs.getString("claim_description"),
                    rs.getString("claim_date"),
                    rs.getString("claim_status")
                ));
            }
        }

        return claims;
    }

    public boolean updateClaimStatus(int claimId, String status)
            throws SQLException {
        String normalizedStatus = status == null
            ? ""
            : status.trim().toUpperCase(Locale.ROOT);
        if (!"PENDING".equals(normalizedStatus)
                && !"APPROVED".equals(normalizedStatus)
                && !"REJECTED".equals(normalizedStatus)) {
            throw new IllegalArgumentException(
                "Claim status must be PENDING, APPROVED, or REJECTED."
            );
        }
        if (claimId <= 0) {
            throw new IllegalArgumentException("A valid claim ID is required.");
        }

        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            con.setAutoCommit(false);
            try {
                String previousStatus;
                try (PreparedStatement select = con.prepareStatement(
                        "SELECT claim_status FROM claims WHERE claim_id = ? "
                            + "FOR UPDATE")) {
                    select.setInt(1, claimId);
                    try (ResultSet rs = select.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Claim " + claimId + " was not found."
                            );
                        }
                        previousStatus = rs.getString("claim_status");
                    }
                }
                if (normalizedStatus.equalsIgnoreCase(
                        previousStatus == null ? "" : previousStatus.trim())) {
                    con.rollback();
                    return false;
                }
                try (PreparedStatement update = con.prepareStatement(
                        "UPDATE claims SET claim_status = ? WHERE claim_id = ?")) {
                    update.setString(1, normalizedStatus);
                    update.setInt(2, claimId);
                    if (update.executeUpdate() == 0) {
                        throw new SQLException(
                            "Claim " + claimId + " was not updated."
                        );
                    }
                }
                recordActivity(
                    con, "CLAIM_STATUS_UPDATED", "CLAIM", claimId,
                    String.valueOf(previousStatus) + " -> " + normalizedStatus
                );
                con.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                rollback(con, exception);
                throw exception;
            }
        }
    }

    public boolean updateItemStatusWithAudit(int itemId, String status)
            throws SQLException {
        String normalizedStatus = status == null
            ? ""
            : status.trim().toUpperCase(Locale.ROOT);
        if (itemId <= 0 || normalizedStatus.isEmpty()) {
            throw new IllegalArgumentException(
                "A valid item ID and status are required."
            );
        }

        try (Connection con = requireConnection()) {
            ensureFeatureTables(con);
            con.setAutoCommit(false);
            try {
                String oldStatus;
                try (PreparedStatement select = con.prepareStatement(
                        "SELECT status FROM items WHERE item_id = ? FOR UPDATE")) {
                    select.setInt(1, itemId);
                    try (ResultSet rs = select.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Item " + itemId + " was not found."
                            );
                        }
                        oldStatus = rs.getString("status");
                    }
                }
                if (normalizedStatus.equalsIgnoreCase(
                        oldStatus == null ? "" : oldStatus.trim())) {
                    con.rollback();
                    return false;
                }
                try (PreparedStatement update = con.prepareStatement(
                        "UPDATE items SET status = ? WHERE item_id = ?")) {
                    update.setString(1, normalizedStatus);
                    update.setInt(2, itemId);
                    if (update.executeUpdate() == 0) {
                        throw new SQLException(
                            "Item " + itemId + " was not updated."
                        );
                    }
                }
                recordActivity(
                    con, "ITEM_STATUS_UPDATED", "ITEM", itemId,
                    String.valueOf(oldStatus) + " -> " + normalizedStatus
                );
                con.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                rollback(con, exception);
                throw exception;
            }
        }
    }

    private Connection requireConnection() throws SQLException {
        Connection con = DbConnection.getConnection();
        if (con == null) {
            throw new SQLException(
                "Database connection failed. Check MySQL and JDBC settings."
            );
        }
        return con;
    }

    private static synchronized void ensureFeatureTables(Connection con)
            throws SQLException {
        if (featureTablesReady) {
            return;
        }

        DatabaseMetaData metadata = con.getMetaData();
        String catalog = con.getCatalog();
        if (!tableExists(metadata, catalog, "unifind_activity_logs")) {
            try (Statement statement = con.createStatement()) {
                statement.execute(
                    "CREATE TABLE IF NOT EXISTS unifind_activity_logs ("
                        + "activity_id BIGINT NOT NULL AUTO_INCREMENT, "
                        + "action_type VARCHAR(50) NOT NULL, "
                        + "record_type VARCHAR(30) NOT NULL, "
                        + "record_id INT NULL, "
                        + "details VARCHAR(500) NOT NULL, "
                        + "occurred_at TIMESTAMP NOT NULL "
                        + "DEFAULT CURRENT_TIMESTAMP, "
                        + "PRIMARY KEY (activity_id), "
                        + "KEY idx_unifind_activity_time "
                        + "(occurred_at, activity_id)"
                        + ") ENGINE=InnoDB"
                );
            }
        }
        if (!tableExists(metadata, catalog, "unifind_saved_items")) {
            try (Statement statement = con.createStatement()) {
                statement.execute(
                    "CREATE TABLE IF NOT EXISTS unifind_saved_items ("
                        + "user_id INT NOT NULL, "
                        + "item_id INT NOT NULL, "
                        + "saved_at TIMESTAMP NOT NULL "
                        + "DEFAULT CURRENT_TIMESTAMP, "
                        + "PRIMARY KEY (user_id, item_id), "
                        + "KEY idx_unifind_saved_item (item_id), "
                        + "CONSTRAINT fk_unifind_saved_user "
                        + "FOREIGN KEY (user_id) REFERENCES users (user_id) "
                        + "ON DELETE CASCADE, "
                        + "CONSTRAINT fk_unifind_saved_item "
                        + "FOREIGN KEY (item_id) REFERENCES items (item_id) "
                        + "ON DELETE CASCADE"
                        + ") ENGINE=InnoDB"
                );
            }
        }
        featureTablesReady = true;
    }

    private static boolean tableExists(
            DatabaseMetaData metadata, String catalog, String tableName)
            throws SQLException {
        try (ResultSet tables = metadata.getTables(
                catalog, null, tableName, new String[] {"TABLE"})) {
            while (tables.next()) {
                if (tableName.equalsIgnoreCase(tables.getString("TABLE_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void recordActivity(
            Connection con, String action, String recordType, Integer recordId,
            String details) throws SQLException {
        String sql = "INSERT INTO unifind_activity_logs "
                + "(action_type, record_type, record_id, details) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, action);
            ps.setString(2, recordType);
            if (recordId == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, recordId);
            }
            ps.setString(4, details == null ? "" : details);
            ps.executeUpdate();
        }
    }

    private static void rollback(Connection con, Throwable original) {
        try {
            con.rollback();
        } catch (SQLException rollbackError) {
            original.addSuppressed(rollbackError);
        }
    }

    private static Item readItem(ResultSet rs) throws SQLException {
        Item item = new Item(
            rs.getInt("user_id"),
            rs.getString("item_name"),
            rs.getString("category"),
            rs.getString("description"),
            rs.getString("location"),
            rs.getString("item_date"),
            rs.getString("item_type"),
            rs.getString("status")
        );
        item.setItemId(rs.getInt("item_id"));
        return item;
    }

    public static final class DashboardCounts {
        private final int totalItems;
        private final int lostItems;
        private final int foundItems;
        private final int pendingClaims;

        public DashboardCounts(
                int totalItems, int lostItems, int foundItems,
                int pendingClaims) {
            this.totalItems = totalItems;
            this.lostItems = lostItems;
            this.foundItems = foundItems;
            this.pendingClaims = pendingClaims;
        }

        public int getTotalItems() {
            return totalItems;
        }

        public int getLostItems() {
            return lostItems;
        }

        public int getFoundItems() {
            return foundItems;
        }

        public int getPendingClaims() {
            return pendingClaims;
        }
    }

    public static final class Claim {
        private final int claimId;
        private final int itemId;
        private final int userId;
        private final String itemName;
        private final String description;
        private final String date;
        private final String status;

        public Claim(
                int claimId, int itemId, int userId, String itemName,
                String description, String date, String status) {
            this.claimId = claimId;
            this.itemId = itemId;
            this.userId = userId;
            this.itemName = itemName;
            this.description = description;
            this.date = date;
            this.status = status;
        }

        public int getClaimId() {
            return claimId;
        }

        public int getItemId() {
            return itemId;
        }

        public int getUserId() {
            return userId;
        }

        public String getItemName() {
            return itemName;
        }

        public String getDescription() {
            return description;
        }

        public String getDate() {
            return date;
        }

        public String getStatus() {
            return status;
        }
    }

    public static final class UserRecord {
        private final int userId;
        private final String name;
        private final String email;
        private final String studentId;
        private final String department;
        private final String role;

        public UserRecord(
                int userId, String name, String email, String studentId,
                String department, String role) {
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.studentId = studentId;
            this.department = department;
            this.role = role;
        }

        public int getUserId() {
            return userId;
        }

        public String getName() {
            return name;
        }

        public String getEmail() {
            return email;
        }

        public String getStudentId() {
            return studentId;
        }

        public String getDepartment() {
            return department;
        }

        public String getRole() {
            return role;
        }
    }

    public static final class ActivityRecord {
        private final long activityId;
        private final String action;
        private final String recordType;
        private final Integer recordId;
        private final String details;
        private final Timestamp occurredAt;

        public ActivityRecord(
                long activityId, String action, String recordType,
                Integer recordId, String details, Timestamp occurredAt) {
            this.activityId = activityId;
            this.action = action;
            this.recordType = recordType;
            this.recordId = recordId;
            this.details = details;
            this.occurredAt = occurredAt;
        }

        public long getActivityId() {
            return activityId;
        }

        public String getAction() {
            return action;
        }

        public String getRecordType() {
            return recordType;
        }

        public Integer getRecordId() {
            return recordId;
        }

        public String getDetails() {
            return details;
        }

        public Timestamp getOccurredAt() {
            return occurredAt;
        }
    }

    public static final class AnalyticsSnapshot {
        private final int totalItems;
        private final int lostItems;
        private final int foundItems;
        private final int resolvedItems;
        private final Map<String, Integer> categories;
        private final Map<String, Integer> claimStatuses;

        public AnalyticsSnapshot(
                int totalItems, int lostItems, int foundItems,
                int resolvedItems, Map<String, Integer> categories,
                Map<String, Integer> claimStatuses) {
            this.totalItems = totalItems;
            this.lostItems = lostItems;
            this.foundItems = foundItems;
            this.resolvedItems = resolvedItems;
            this.categories = Collections.unmodifiableMap(
                new LinkedHashMap<>(categories)
            );
            this.claimStatuses = Collections.unmodifiableMap(
                new LinkedHashMap<>(claimStatuses)
            );
        }

        public int getTotalItems() {
            return totalItems;
        }

        public int getLostItems() {
            return lostItems;
        }

        public int getFoundItems() {
            return foundItems;
        }

        public int getResolvedItems() {
            return resolvedItems;
        }

        public Map<String, Integer> getCategories() {
            return categories;
        }

        public Map<String, Integer> getClaimStatuses() {
            return claimStatuses;
        }
    }

    // 2. View All Items
    public void viewItems() {

        String sql = "SELECT * FROM items";

        try (Connection con = DbConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                System.out.println("ID: " + rs.getInt("item_id"));
                System.out.println("Name: " + rs.getString("item_name"));
                System.out.println("Category: " + rs.getString("category"));
                System.out.println("Location: " + rs.getString("location"));
                System.out.println("Type: " + rs.getString("item_type"));
                System.out.println("Status: " + rs.getString("status"));
                System.out.println("----------------------");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 3. Search Item
    public void searchItem(int itemId) {

        String sql = "SELECT * FROM items WHERE item_id = ?";

        try (Connection con = DbConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Item: " + rs.getString("item_name"));
                    System.out.println("Category: " + rs.getString("category"));
                    System.out.println("Location: " + rs.getString("location"));
                    System.out.println("Status: " + rs.getString("status"));
                } else {
                    System.out.println("Item Not Found!");
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 4. Update Item Status
    public void updateItemStatus(int itemId, String status) {
        try {
            if (updateItemStatusWithAudit(itemId, status)) {
                System.out.println("Item Updated Successfully!");
            } else {
                System.out.println("Item status is already set to that value.");
            }
        } catch (SQLException | IllegalArgumentException exception) {
            System.err.println("Error updating item status: "
                + exception.getMessage());
        }
    }

    // 5. Delete Item
    public void deleteItem(int itemId) {

        String sql = "DELETE FROM items WHERE item_id = ?";

        try (Connection con = DbConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                System.out.println("Item Deleted Successfully!");
            } else {
                System.out.println("Item Not Found!");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
