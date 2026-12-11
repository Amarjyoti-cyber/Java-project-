
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ApiServer {

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(8080), 0
        );

        server.createContext("/api/items", ApiServer::handleRequest);

        server.setExecutor(null);
        server.start();

        System.out.println("API Server Started Successfully!");
        System.out.println("URL: http://localhost:8080/api/items");
    }

    private static void handleRequest(HttpExchange exchange)
            throws IOException {

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );

        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (method.equals("OPTIONS")) {
            sendResponse(exchange, 200, "");
            return;
        }

        try {

            if (method.equals("GET") && path.equals("/api/items")) {
                getItems(exchange);
            }

            else if (method.equals("POST") && path.equals("/api/items")) {
                addItem(exchange);
            }

            else if (method.equals("PUT")) {
                updateItem(exchange, path);
            }

            else if (method.equals("DELETE")) {
                deleteItem(exchange, path);
            }

            else {
                sendResponse(exchange, 404,
                    "{\"message\":\"Endpoint not found\"}");
            }

        } catch (Exception e) {

            e.printStackTrace();

            sendResponse(exchange, 500,
                "{\"message\":\"Server error\"}");
        }
    }

    // GET: View all items

    private static void getItems(HttpExchange exchange)
            throws Exception {

        String sql = "SELECT * FROM items ORDER BY item_id DESC";

        StringBuilder json = new StringBuilder("[");
        boolean first = true;

        try (Connection con = DbConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                if (!first) {
                    json.append(",");
                }

                first = false;

                json.append("{")
                    .append("\"id\":").append(rs.getInt("item_id")).append(",")
                    .append("\"name\":\"").append(escape(rs.getString("item_name"))).append("\",")
                    .append("\"category\":\"").append(escape(rs.getString("category"))).append("\",")
                    .append("\"location\":\"").append(escape(rs.getString("location"))).append("\",")
                    .append("\"type\":\"").append(escape(rs.getString("item_type"))).append("\",")
                    .append("\"date\":\"").append(escape(rs.getString("item_date"))).append("\",")
                    .append("\"description\":\"").append(escape(rs.getString("description"))).append("\",")
                    .append("\"status\":\"").append(escape(rs.getString("status"))).append("\"")
                    .append("}");
            }
        }

        json.append("]");

        sendResponse(exchange, 200, json.toString());
    }

    // POST: Add a new item

    private static void addItem(HttpExchange exchange)
            throws Exception {

        String body = new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );

        String name = getValue(body, "name");
        String category = getValue(body, "category");
        String description = getValue(body, "description");
        String location = getValue(body, "location");
        String type = getValue(body, "type");

        String date = getValue(body, "date");

        if (date.isEmpty()) {
            date = LocalDate.now().toString();
        }

        if (name.isEmpty() || category.isEmpty()
                || location.isEmpty() || type.isEmpty()) {

            sendResponse(exchange, 400,
                "{\"message\":\"Required fields are missing\"}");
            return;
        }

        try (Connection con = DbConnection.getConnection()) {

            // Find an existing user for the new report

            int userId;

            String userSql = "SELECT user_id FROM users ORDER BY user_id LIMIT 1";

            try (PreparedStatement userPs =
                    con.prepareStatement(userSql);
                 ResultSet userRs = userPs.executeQuery()) {

                if (!userRs.next()) {
                    sendResponse(exchange, 400,
                        "{\"message\":\"Please add a user first\"}");
                    return;
                }

                userId = userRs.getInt("user_id");
            }

            String sql = "INSERT INTO items "
                    + "(user_id, item_name, category, description, "
                    + "location, item_date, item_type, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt(1, userId);
                ps.setString(2, name);
                ps.setString(3, category);
                ps.setString(4, description);
                ps.setString(5, location);
                ps.setString(6, date);
                ps.setString(7, type);
                ps.setString(8, type);

                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {

                    if (keys.next()) {
                        int id = keys.getInt(1);

                        sendResponse(exchange, 201,
                            "{\"message\":\"Item added successfully\","
                            + "\"id\":" + id + "}");
                        return;
                    }
                }
            }
        }

        sendResponse(exchange, 201,
            "{\"message\":\"Item added successfully\"}");
    }

    // PUT: Update item status

    private static void updateItem(
            HttpExchange exchange, String path) throws Exception {

        String[] parts = path.split("/");

        if (parts.length != 5 || !parts[4].equals("status")) {
            sendResponse(exchange, 404,
                "{\"message\":\"Invalid update URL\"}");
            return;
        }

        int itemId = Integer.parseInt(parts[3]);

        String body = new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );

        String status = getValue(body, "status");

        if (status.isEmpty()) {
            sendResponse(exchange, 400,
                "{\"message\":\"Status is required\"}");
            return;
        }

        String sql = "UPDATE items SET status = ? WHERE item_id = ?";

        try (Connection con = DbConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, itemId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                sendResponse(exchange, 200,
                    "{\"message\":\"Item updated successfully\"}");
            } else {
                sendResponse(exchange, 404,
                    "{\"message\":\"Item not found\"}");
            }
        }
    }

    // DELETE: Delete an item

    private static void deleteItem(
            HttpExchange exchange, String path) throws Exception {

        String[] parts = path.split("/");

        if (parts.length != 4) {
            sendResponse(exchange, 404,
                "{\"message\":\"Invalid delete URL\"}");
            return;
        }

        int itemId = Integer.parseInt(parts[3]);

        String sql = "DELETE FROM items WHERE item_id = ?";

        try (Connection con = DbConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                sendResponse(exchange, 200,
                    "{\"message\":\"Item deleted successfully\"}");
            } else {
                sendResponse(exchange, 404,
                    "{\"message\":\"Item not found\"}");
            }
        }
    }

    // Read a string value from JSON

    private static String getValue(String json, String key) {

        Pattern pattern = Pattern.compile(
            "\"" + Pattern.quote(key)
            + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        );

        Matcher matcher = pattern.matcher(json);

        if (matcher.find()) {
            return unescape(matcher.group(1));
        }

        return "";
    }

    // Handle JSON special characters

    private static String unescape(String value) {

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < value.length(); i++) {

            char ch = value.charAt(i);

            if (ch == '\\' && i + 1 < value.length()) {

                char next = value.charAt(++i);

                switch (next) {
                    case 'n': result.append('\n'); break;
                    case 'r': result.append('\r'); break;
                    case 't': result.append('\t'); break;
                    case '"': result.append('"'); break;
                    case '\\': result.append('\\'); break;
                    case '/': result.append('/'); break;
                    default: result.append(next);
                }

            } else {
                result.append(ch);
            }
        }

        return result.toString();
    }

    // Escape text before sending JSON

    private static String escape(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    // Send HTTP response

    private static void sendResponse(
            HttpExchange exchange, int statusCode, String response)
            throws IOException {

        byte[] data = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(statusCode, data.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }
}