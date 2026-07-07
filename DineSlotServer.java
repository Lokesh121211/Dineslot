import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DineSlotServer {

    static final String DB_URL = "jdbc:mysql://localhost:3306/dineslot_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";
    static final String DB_USER = "dineslot_user";
    static final String DB_PASSWORD = "dineslot123";

    // IMPORTANT PS-80 REQUIREMENT: Map prevents double booking
    static Map<TableSlotKey, Reservation> reservationMap = new ConcurrentHashMap<>();

    public static void main(String[] args) throws Exception {
        createTables();
        seedData();
        loadReservationsIntoMap();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        
        server.createContext("/", DineSlotServer::home);
server.createContext("/api/health", DineSlotServer::health);
server.createContext("/api/restaurants", DineSlotServer::restaurants);
server.createContext("/api/reservations", DineSlotServer::reservations);
server.createContext("/api/owner/reservations/walk-in", DineSlotServer::walkInReservation);
        server.setExecutor(null);
        server.start();

        System.out.println("DineSlot backend running at http://localhost:8080");
    }

    static Connection getConnection() throws Exception {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    static void createTables() throws Exception {
        try (Connection con = getConnection(); Statement st = con.createStatement()) {

            st.execute("""
                CREATE TABLE IF NOT EXISTS restaurants (
                    restaurant_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    name VARCHAR(100),
                    area VARCHAR(100),
                    cuisine VARCHAR(100),
                    address VARCHAR(255),
                    open_time TIME,
                    close_time TIME,
                    average_cost_for_two INT,
                    rating DOUBLE,
                    is_family_friendly BOOLEAN,
                    has_parking BOOLEAN,
                    has_ac BOOLEAN,
                    is_approved BOOLEAN
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS restaurant_tables (
                    table_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    restaurant_id BIGINT,
                    table_number VARCHAR(20),
                    capacity INT,
                    status VARCHAR(30)
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS menu_items (
                    menu_item_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    restaurant_id BIGINT,
                    name VARCHAR(100),
                    category VARCHAR(100),
                    price INT,
                    veg_type VARCHAR(20),
                    is_popular BOOLEAN,
                    is_chef_recommended BOOLEAN,
                    preparation_time INT
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS reservations (
                    reservation_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    user_name VARCHAR(100),
                    phone VARCHAR(20),
                    restaurant_id BIGINT,
                    table_id BIGINT,
                    reservation_date DATE,
                    slot_time TIME,
                    guest_count INT,
                    status VARCHAR(30),
                    channel VARCHAR(30),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY unique_table_slot_booking (
                        restaurant_id,
                        table_id,
                        reservation_date,
                        slot_time,
                        status
                    )
                )
            """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS waitlist_entries (
                    waitlist_id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    user_name VARCHAR(100),
                    phone VARCHAR(20),
                    restaurant_id BIGINT,
                    requested_date DATE,
                    requested_slot TIME,
                    guest_count INT,
                    queue_position INT,
                    status VARCHAR(30),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
        }
    }

    static void seedData() throws Exception {
        try (Connection con = getConnection()) {

            PreparedStatement check = con.prepareStatement("SELECT COUNT(*) FROM restaurants");
            ResultSet rs = check.executeQuery();
            rs.next();

            if (rs.getInt(1) > 0) {
                return;
            }

            PreparedStatement r = con.prepareStatement("""
                INSERT INTO restaurants
                (name, area, cuisine, address, open_time, close_time, average_cost_for_two, rating,
                 is_family_friendly, has_parking, has_ac, is_approved)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """);

            addRestaurant(r, "Paradise Biryani", "Gachibowli", "Biryani", "Gachibowli Main Road",
                    "11:00:00", "23:00:00", 600, 4.5, true, true, true, true);

            addRestaurant(r, "Chutneys", "Madhapur", "South Indian", "Madhapur Metro Road",
                    "08:00:00", "22:00:00", 500, 4.4, true, true, true, true);

            addRestaurant(r, "Pizza Hub", "Kukatpally", "Italian", "KPHB Road",
                    "10:00:00", "23:30:00", 800, 4.2, true, false, true, true);

            PreparedStatement t = con.prepareStatement("""
                INSERT INTO restaurant_tables
                (restaurant_id, table_number, capacity, status)
                VALUES (?, ?, ?, ?)
            """);

            for (int restaurantId = 1; restaurantId <= 3; restaurantId++) {
                for (int i = 1; i <= 6; i++) {
                    t.setLong(1, restaurantId);
                    t.setString(2, "T" + i);
                    t.setInt(3, i <= 2 ? 2 : i <= 4 ? 4 : 6);
                    t.setString(4, "AVAILABLE");
                    t.executeUpdate();
                }
            }

            PreparedStatement m = con.prepareStatement("""
                INSERT INTO menu_items
                (restaurant_id, name, category, price, veg_type, is_popular, is_chef_recommended, preparation_time)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """);

            addMenu(m, 1, "Chicken Biryani", "Main Course", 299, "NON_VEG", true, true, 20);
            addMenu(m, 1, "Paneer Biryani", "Main Course", 249, "VEG", true, false, 18);
            addMenu(m, 1, "Double Ka Meetha", "Dessert", 129, "VEG", true, true, 10);
            addMenu(m, 2, "Idli", "Breakfast", 80, "VEG", true, false, 8);
            addMenu(m, 2, "Masala Dosa", "Breakfast", 140, "VEG", true, true, 12);
            addMenu(m, 3, "Farmhouse Pizza", "Pizza", 399, "VEG", true, true, 18);
        }
    }

    static void addRestaurant(PreparedStatement ps, String name, String area, String cuisine, String address,
                              String open, String close, int cost, double rating,
                              boolean family, boolean parking, boolean ac, boolean approved) throws Exception {
        ps.setString(1, name);
        ps.setString(2, area);
        ps.setString(3, cuisine);
        ps.setString(4, address);
        ps.setTime(5, Time.valueOf(open));
        ps.setTime(6, Time.valueOf(close));
        ps.setInt(7, cost);
        ps.setDouble(8, rating);
        ps.setBoolean(9, family);
        ps.setBoolean(10, parking);
        ps.setBoolean(11, ac);
        ps.setBoolean(12, approved);
        ps.executeUpdate();
    }

    static void addMenu(PreparedStatement ps, int restaurantId, String name, String category,
                        int price, String vegType, boolean popular, boolean chef, int prep) throws Exception {
        ps.setInt(1, restaurantId);
        ps.setString(2, name);
        ps.setString(3, category);
        ps.setInt(4, price);
        ps.setString(5, vegType);
        ps.setBoolean(6, popular);
        ps.setBoolean(7, chef);
        ps.setInt(8, prep);
        ps.executeUpdate();
    }

    static void loadReservationsIntoMap() throws Exception {
        reservationMap.clear();

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT * FROM reservations
                WHERE status NOT IN ('CANCELLED', 'NO_SHOW')
             """)) {

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Reservation reservation = new Reservation(
                        rs.getLong("reservation_id"),
                        rs.getString("user_name"),
                        rs.getString("phone"),
                        rs.getLong("restaurant_id"),
                        rs.getLong("table_id"),
                        rs.getDate("reservation_date").toLocalDate(),
                        rs.getTime("slot_time").toLocalTime(),
                        rs.getInt("guest_count"),
                        rs.getString("status"),
                        rs.getString("channel")
                );

                TableSlotKey key = new TableSlotKey(
                        reservation.restaurantId,
                        reservation.tableId,
                        reservation.reservationDate,
                        reservation.slotTime
                );

                reservationMap.put(key, reservation);
            }
        }
    }
    static void home(HttpExchange exchange) throws IOException {
    send(exchange, 200, """
        {
            "app": "DineSlot",
            "message": "Welcome to DineSlot Backend",
            "healthApi": "http://localhost:8080/api/health",
            "restaurantsApi": "http://localhost:8080/api/restaurants?area=Gachibowli"
        }
    """);
}
    static void health(HttpExchange exchange) throws IOException {
        send(exchange, 200, "{\"message\":\"DineSlot backend is running\"}");
    }

    static void restaurants(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();

            if (path.equals("/api/restaurants/hungry-now")) {
                hungryNow(exchange);
                return;
            }

            if (path.contains("/menu")) {
                menu(exchange);
                return;
            }

            if (path.contains("/slots")) {
                slots(exchange);
                return;
            }

            if (path.contains("/available-tables")) {
                availableTables(exchange);
                return;
            }

            searchRestaurants(exchange);

        } catch (Exception e) {
            send(exchange, 500, jsonError(e.getMessage()));
        }
    }

    static void searchRestaurants(HttpExchange exchange) throws Exception {
        Map<String, String> query = queryParams(exchange);

        String area = query.getOrDefault("area", "");
        String openNow = query.getOrDefault("openNow", "false");
        String familyFriendly = query.getOrDefault("familyFriendly", "false");
        int budgetMax = Integer.parseInt(query.getOrDefault("budgetMax", "999999"));

        LocalDate selectedDate = LocalDate.parse(query.getOrDefault("date", LocalDate.now().toString()));
        LocalTime selectedSlot = LocalTime.parse(query.getOrDefault("slot", normalizeSlot(LocalTime.now()).toString()));

        StringBuilder sql = new StringBuilder("SELECT * FROM restaurants WHERE is_approved = true ");

        if (!area.isBlank()) {
            sql.append(" AND area = ? ");
        }

        if (familyFriendly.equalsIgnoreCase("true")) {
            sql.append(" AND is_family_friendly = true ");
        }

        sql.append(" AND average_cost_for_two <= ? ");

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            int index = 1;

            if (!area.isBlank()) {
                ps.setString(index++, area);
            }

            ps.setInt(index, budgetMax);

            ResultSet rs = ps.executeQuery();

            List<String> jsonList = new ArrayList<>();

            while (rs.next()) {
                boolean isOpen = isRestaurantOpen(rs.getTime("open_time").toLocalTime(),
                        rs.getTime("close_time").toLocalTime());

                if (openNow.equalsIgnoreCase("true") && !isOpen) {
                    continue;
                }

                long restaurantId = rs.getLong("restaurant_id");
                String nextSlot = getNextAvailableSlot(restaurantId, LocalDate.now());

                jsonList.add("""
                    {
                        "restaurantId": %d,
                        "name": "%s",
                        "area": "%s",
                        "cuisine": "%s",
                        "openStatus": "%s",
                        "todayHours": "%s - %s",
                        "nextAvailableSlot": "%s",
                        "averageCostForTwo": %d,
                        "rating": %.1f,
                        "familyFriendly": %s,
                        "parking": %s,
                        "ac": %s,
                        "crowdLevel": "%s"
                    }
                """.formatted(
                        restaurantId,
                        esc(rs.getString("name")),
                        esc(rs.getString("area")),
                        esc(rs.getString("cuisine")),
                        isOpen ? "Open Now" : "Closed",
                        rs.getTime("open_time"),
                        rs.getTime("close_time"),
                        nextSlot,
                        rs.getInt("average_cost_for_two"),
                        rs.getDouble("rating"),
                        rs.getBoolean("is_family_friendly"),
                        rs.getBoolean("has_parking"),
                        rs.getBoolean("has_ac"),
                        getSmartCrowdLevel(restaurantId, selectedDate, selectedSlot)
                ));
            }

            send(exchange, 200, "[" + String.join(",", jsonList) + "]");
        }
    }

    static void hungryNow(HttpExchange exchange) throws Exception {
        Map<String, String> query = queryParams(exchange);
        String area = query.getOrDefault("area", "Gachibowli");

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT * FROM restaurants
                WHERE area = ? AND is_approved = true
             """)) {

            ps.setString(1, area);
            ResultSet rs = ps.executeQuery();

            List<String> result = new ArrayList<>();

            while (rs.next()) {
                long restaurantId = rs.getLong("restaurant_id");
                boolean open = isRestaurantOpen(rs.getTime("open_time").toLocalTime(),
                        rs.getTime("close_time").toLocalTime());

                if (!open) {
                    continue;
                }

                LocalTime nowSlot = normalizeSlot(LocalTime.now());
                int availableNow = countAvailableTables(restaurantId, LocalDate.now(), nowSlot);

                if (availableNow > 0) {
                    result.add("""
                        {
                            "restaurantId": %d,
                            "name": "%s",
                            "area": "%s",
                            "openStatus": "Open Now",
                            "availableSlot": "%s",
                            "availableTables": %d,
                            "distance": "1.2 km",
                            "averageCostForTwo": %d,
                            "waitTime": "No waiting",
                            "crowdLevel": "%s"
                        }
                    """.formatted(
                            restaurantId,
                            esc(rs.getString("name")),
                            esc(rs.getString("area")),
                            nowSlot,
                            availableNow,
                            rs.getInt("average_cost_for_two"),
                            getSmartCrowdLevel(restaurantId, LocalDate.now(), nowSlot)
                    ));
                }
            }

            send(exchange, 200, "[" + String.join(",", result) + "]");
        }
    }

    static void slots(HttpExchange exchange) throws Exception {
        long restaurantId = extractRestaurantId(exchange.getRequestURI().getPath());
        Map<String, String> query = queryParams(exchange);

        LocalDate date = LocalDate.parse(query.getOrDefault("date", LocalDate.now().toString()));

        List<LocalTime> slots = List.of(
                LocalTime.of(12, 0),
                LocalTime.of(12, 30),
                LocalTime.of(13, 0),
                LocalTime.of(13, 30),
                LocalTime.of(19, 0),
                LocalTime.of(19, 30),
                LocalTime.of(20, 0),
                LocalTime.of(20, 30)
        );

        List<String> json = new ArrayList<>();

        for (LocalTime slot : slots) {
            int available = countAvailableTables(restaurantId, date, slot);
            json.add("""
                {
                    "slot": "%s",
                    "availableTables": %d,
                    "status": "%s"
                }
            """.formatted(slot, available, available > 0 ? "Available" : "Full"));
        }

        send(exchange, 200, "[" + String.join(",", json) + "]");
    }

    static void availableTables(HttpExchange exchange) throws Exception {
        long restaurantId = extractRestaurantId(exchange.getRequestURI().getPath());
        Map<String, String> query = queryParams(exchange);

        LocalDate date = LocalDate.parse(query.getOrDefault("date", LocalDate.now().toString()));
        LocalTime slot = LocalTime.parse(query.getOrDefault("slot", "19:30"));

        // IMPORTANT PS-80 REQUIREMENT: Set used for available table calculation
        Set<RestaurantTable> allTables = getAllTables(restaurantId);
        Set<RestaurantTable> bookedTables = getBookedTables(restaurantId, date, slot);

        Set<RestaurantTable> availableTables = new HashSet<>(allTables);
        availableTables.removeAll(bookedTables);

        List<String> json = new ArrayList<>();

        for (RestaurantTable table : availableTables) {
            json.add("""
                {
                    "tableId": %d,
                    "tableNumber": "%s",
                    "capacity": %d,
                    "status": "Available"
                }
            """.formatted(table.tableId, table.tableNumber, table.capacity));
        }

        send(exchange, 200, "[" + String.join(",", json) + "]");
    }

    static void menu(HttpExchange exchange) throws Exception {
        long restaurantId = extractRestaurantId(exchange.getRequestURI().getPath());

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT * FROM menu_items
                WHERE restaurant_id = ?
             """)) {

            ps.setLong(1, restaurantId);
            ResultSet rs = ps.executeQuery();

            List<String> json = new ArrayList<>();

            while (rs.next()) {
                json.add("""
                    {
                        "name": "%s",
                        "category": "%s",
                        "price": %d,
                        "vegType": "%s",
                        "popular": %s,
                        "chefRecommended": %s,
                        "preparationTime": %d
                    }
                """.formatted(
                        esc(rs.getString("name")),
                        esc(rs.getString("category")),
                        rs.getInt("price"),
                        rs.getString("veg_type"),
                        rs.getBoolean("is_popular"),
                        rs.getBoolean("is_chef_recommended"),
                        rs.getInt("preparation_time")
                ));
            }

            send(exchange, 200, "[" + String.join(",", json) + "]");
        }
    }

    static void reservations(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if (method.equalsIgnoreCase("POST") && path.equals("/api/reservations")) {
                createReservation(exchange, "ONLINE");
                return;
            }

            if (method.equalsIgnoreCase("GET") && path.equals("/api/reservations")) {
                listReservations(exchange);
                return;
            }

            if (method.equalsIgnoreCase("PUT") && path.endsWith("/cancel")) {
                cancelReservation(exchange);
                return;
            }

            if (method.equalsIgnoreCase("PUT") && path.endsWith("/no-show")) {
                markNoShow(exchange);
                return;
            }

            send(exchange, 404, jsonError("Reservation API not found"));

        } catch (Exception e) {
            send(exchange, 500, jsonError(e.getMessage()));
        }
    }

    static void walkInReservation(HttpExchange exchange) throws IOException {
        try {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                send(exchange, 405, jsonError("Only POST allowed"));
                return;
            }

            createReservation(exchange, "WALK_IN");

        } catch (Exception e) {
            send(exchange, 500, jsonError(e.getMessage()));
        }
    }

    static synchronized void createReservation(HttpExchange exchange, String channel) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = parseJson(body);

        String userName = data.getOrDefault("userName", "Demo User");
        String phone = data.getOrDefault("phone", "9999999999");
        long restaurantId = Long.parseLong(data.get("restaurantId"));
        long tableId = Long.parseLong(data.get("tableId"));
        LocalDate date = LocalDate.parse(data.get("reservationDate"));
        LocalTime slot = normalizeSlot(LocalTime.parse(data.get("slotTime")));
        int guestCount = Integer.parseInt(data.getOrDefault("guestCount", "2"));

        TableSlotKey key = new TableSlotKey(restaurantId, tableId, date, slot);

        // IMPORTANT PS-80 REQUIREMENT: Map conflict check
        if (reservationMap.containsKey(key)) {
            send(exchange, 409, """
                {
                    "success": false,
                    "message": "This table is already reserved for this slot. Double-booking prevented using Java Map.",
                    "nearbySlots": ["19:00", "20:00", "20:30"]
                }
            """);
            return;
        }

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                INSERT INTO reservations
                (user_name, phone, restaurant_id, table_id, reservation_date, slot_time,
                 guest_count, status, channel)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
             """, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, userName);
            ps.setString(2, phone);
            ps.setLong(3, restaurantId);
            ps.setLong(4, tableId);
            ps.setDate(5, java.sql.Date.valueOf(date));
            ps.setTime(6, Time.valueOf(slot));
            ps.setInt(7, guestCount);
            ps.setString(8, "CONFIRMED");
            ps.setString(9, channel);

            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            keys.next();
            long reservationId = keys.getLong(1);

            Reservation reservation = new Reservation(
                    reservationId,
                    userName,
                    phone,
                    restaurantId,
                    tableId,
                    date,
                    slot,
                    guestCount,
                    "CONFIRMED",
                    channel
            );

            reservationMap.put(key, reservation);

            send(exchange, 201, """
                {
                    "success": true,
                    "message": "Reservation confirmed successfully",
                    "reservationId": %d,
                    "normalizedSlot": "%s",
                    "channel": "%s"
                }
            """.formatted(reservationId, slot, channel));

        } catch (SQLIntegrityConstraintViolationException duplicate) {
            send(exchange, 409, jsonError("MySQL unique constraint blocked double booking."));
        }
    }

    static void listReservations(HttpExchange exchange) throws Exception {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT r.*, rt.table_number, res.name AS restaurant_name
                FROM reservations r
                JOIN restaurant_tables rt ON r.table_id = rt.table_id
                JOIN restaurants res ON r.restaurant_id = res.restaurant_id
                ORDER BY r.reservation_id DESC
             """)) {

            ResultSet rs = ps.executeQuery();
            List<String> json = new ArrayList<>();

            while (rs.next()) {
                json.add("""
                    {
                        "reservationId": %d,
                        "userName": "%s",
                        "restaurantName": "%s",
                        "tableNumber": "%s",
                        "reservationDate": "%s",
                        "slotTime": "%s",
                        "guestCount": %d,
                        "status": "%s",
                        "channel": "%s"
                    }
                """.formatted(
                        rs.getLong("reservation_id"),
                        esc(rs.getString("user_name")),
                        esc(rs.getString("restaurant_name")),
                        esc(rs.getString("table_number")),
                        rs.getDate("reservation_date"),
                        rs.getTime("slot_time"),
                        rs.getInt("guest_count"),
                        rs.getString("status"),
                        rs.getString("channel")
                ));
            }

            send(exchange, 200, "[" + String.join(",", json) + "]");
        }
    }

    static void cancelReservation(HttpExchange exchange) throws Exception {
        long reservationId = extractReservationId(exchange.getRequestURI().getPath());

        try (Connection con = getConnection()) {
            PreparedStatement find = con.prepareStatement("SELECT * FROM reservations WHERE reservation_id = ?");
            find.setLong(1, reservationId);
            ResultSet rs = find.executeQuery();

            if (!rs.next()) {
                send(exchange, 404, jsonError("Reservation not found"));
                return;
            }

            TableSlotKey key = new TableSlotKey(
                    rs.getLong("restaurant_id"),
                    rs.getLong("table_id"),
                    rs.getDate("reservation_date").toLocalDate(),
                    rs.getTime("slot_time").toLocalTime()
            );

            PreparedStatement update = con.prepareStatement("""
                UPDATE reservations SET status = 'CANCELLED'
                WHERE reservation_id = ?
            """);

            update.setLong(1, reservationId);
            update.executeUpdate();

            reservationMap.remove(key);

            send(exchange, 200, """
                {
                    "success": true,
                    "message": "Reservation cancelled. Table slot is now available again."
                }
            """);
        }
    }

    static void markNoShow(HttpExchange exchange) throws Exception {
        long reservationId = extractReservationId(exchange.getRequestURI().getPath());

        try (Connection con = getConnection()) {
            PreparedStatement find = con.prepareStatement("SELECT * FROM reservations WHERE reservation_id = ?");
            find.setLong(1, reservationId);
            ResultSet rs = find.executeQuery();

            if (!rs.next()) {
                send(exchange, 404, jsonError("Reservation not found"));
                return;
            }

            TableSlotKey key = new TableSlotKey(
                    rs.getLong("restaurant_id"),
                    rs.getLong("table_id"),
                    rs.getDate("reservation_date").toLocalDate(),
                    rs.getTime("slot_time").toLocalTime()
            );

            PreparedStatement update = con.prepareStatement("""
                UPDATE reservations SET status = 'NO_SHOW'
                WHERE reservation_id = ?
            """);

            update.setLong(1, reservationId);
            update.executeUpdate();

            reservationMap.remove(key);

            send(exchange, 200, """
                {
                    "success": true,
                    "message": "Reservation marked as no-show. Table released and waitlist can be notified."
                }
            """);
        }
    }

    static Set<RestaurantTable> getAllTables(long restaurantId) throws Exception {
        Set<RestaurantTable> tables = new HashSet<>();

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT * FROM restaurant_tables
                WHERE restaurant_id = ? AND status != 'BLOCKED'
             """)) {

            ps.setLong(1, restaurantId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                tables.add(new RestaurantTable(
                        rs.getLong("table_id"),
                        rs.getLong("restaurant_id"),
                        rs.getString("table_number"),
                        rs.getInt("capacity"),
                        rs.getString("status")
                ));
            }
        }

        return tables;
    }

    static Set<RestaurantTable> getBookedTables(long restaurantId, LocalDate date, LocalTime slot) throws Exception {
        Set<RestaurantTable> tables = new HashSet<>();

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT rt.*
                FROM restaurant_tables rt
                JOIN reservations r ON rt.table_id = r.table_id
                WHERE r.restaurant_id = ?
                AND r.reservation_date = ?
                AND r.slot_time = ?
                AND r.status NOT IN ('CANCELLED', 'NO_SHOW')
             """)) {

            ps.setLong(1, restaurantId);
            ps.setDate(2, java.sql.Date.valueOf(date));
            ps.setTime(3, Time.valueOf(slot));

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                tables.add(new RestaurantTable(
                        rs.getLong("table_id"),
                        rs.getLong("restaurant_id"),
                        rs.getString("table_number"),
                        rs.getInt("capacity"),
                        rs.getString("status")
                ));
            }
        }

        return tables;
    }

    static int countAvailableTables(long restaurantId, LocalDate date, LocalTime slot) throws Exception {
        Set<RestaurantTable> allTables = getAllTables(restaurantId);
        Set<RestaurantTable> bookedTables = getBookedTables(restaurantId, date, slot);

        Set<RestaurantTable> availableTables = new HashSet<>(allTables);
        availableTables.removeAll(bookedTables);

        return availableTables.size();
    }

    static String getNextAvailableSlot(long restaurantId, LocalDate date) throws Exception {
        List<LocalTime> slots = List.of(
                LocalTime.of(12, 0),
                LocalTime.of(12, 30),
                LocalTime.of(13, 0),
                LocalTime.of(13, 30),
                LocalTime.of(19, 0),
                LocalTime.of(19, 30),
                LocalTime.of(20, 0),
                LocalTime.of(20, 30)
        );

        for (LocalTime slot : slots) {
            if (countAvailableTables(restaurantId, date, slot) > 0) {
                return slot.toString();
            }
        }

        return "Fully Booked";
    }

    static String getCrowdLevel(long restaurantId, LocalDate date, LocalTime slot) throws Exception {
        int total = getAllTables(restaurantId).size();
        int available = countAvailableTables(restaurantId, date, normalizeSlot(slot));

        if (total == 0) {
            return "FULLY_PACKED";
        }

        int occupiedPercent = (int) (((total - available) * 100.0) / total);

        if (occupiedPercent <= 40) return "LOW_CROWD";
        if (occupiedPercent <= 70) return "MEDIUM_CROWD";
        if (occupiedPercent <= 95) return "HEAVY_CROWD";
        return "FULLY_PACKED";
    }


    static String getSmartCrowdLevel(long restaurantId, LocalDate date, LocalTime slot) throws Exception {
        int actualCrowdPercent = getActualCrowdPercent(restaurantId, date, slot);
        int predictedCrowdPercent = getPredictedCrowdPercent(restaurantId, date, slot);

        int finalCrowdPercent = Math.max(actualCrowdPercent, predictedCrowdPercent);

        if (finalCrowdPercent <= 40) return "LOW_CROWD";
        if (finalCrowdPercent <= 70) return "MEDIUM_CROWD";
        if (finalCrowdPercent <= 95) return "HEAVY_CROWD";
        return "FULLY_PACKED";
    }

    static int getActualCrowdPercent(long restaurantId, LocalDate date, LocalTime slot) throws Exception {
        int total = getAllTables(restaurantId).size();

        if (total == 0) {
            return 100;
        }

        int available = countAvailableTables(restaurantId, date, normalizeSlot(slot));
        int booked = total - available;

        return (int) ((booked * 100.0) / total);
    }

    static int getPredictedCrowdPercent(long restaurantId, LocalDate date, LocalTime slot) throws Exception {
        RestaurantMeta meta = getRestaurantMeta(restaurantId);

        int hour = slot.getHour();
        DayOfWeek day = date.getDayOfWeek();
        boolean weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;

        int crowd = 20;

        // Morning breakfast rush
        if (hour >= 7 && hour <= 10) {
            crowd = 35;

            if (meta.cuisine.toLowerCase().contains("south") ||
                    meta.cuisine.toLowerCase().contains("tiffin") ||
                    meta.name.toLowerCase().contains("tiffin") ||
                    meta.name.toLowerCase().contains("chutneys")) {
                crowd = 75;
            }
        }

        // Lunch rush
        else if (hour >= 12 && hour <= 14) {
            crowd = 60;

            if (meta.area.toLowerCase().contains("gachibowli") ||
                    meta.area.toLowerCase().contains("madhapur")) {
                crowd += 10;
            }
        }

        // Evening snacks rush
        else if (hour >= 17 && hour < 19) {
            crowd = 45;

            if (meta.cuisine.toLowerCase().contains("fast") ||
                    meta.cuisine.toLowerCase().contains("pizza") ||
                    meta.cuisine.toLowerCase().contains("cafe") ||
                    meta.name.toLowerCase().contains("burger")) {
                crowd = 65;
            }
        }

        // Dinner rush
        else if (hour >= 19 && hour <= 22) {
            crowd = 70;

            if (meta.cuisine.toLowerCase().contains("biryani") ||
                    meta.cuisine.toLowerCase().contains("barbecue") ||
                    meta.name.toLowerCase().contains("grill") ||
                    meta.name.toLowerCase().contains("bawarchi") ||
                    meta.name.toLowerCase().contains("paradise")) {
                crowd = 85;
            }
        }

        // Late night rush
        else if (hour >= 23 || hour <= 1) {
            crowd = 30;

            if (meta.cuisine.toLowerCase().contains("biryani") ||
                    meta.cuisine.toLowerCase().contains("fast") ||
                    meta.cuisine.toLowerCase().contains("pizza") ||
                    meta.name.toLowerCase().contains("burger")) {
                crowd = 55;
            }
        }

        // Normal non-peak time
        else {
            crowd = 25;
        }

        // Weekend restaurants are usually more crowded
        if (weekend) {
            crowd += 15;
        }

        // Premium restaurants may have slightly lower crowd
        if (meta.averageCostForTwo >= 1200) {
            crowd -= 10;
        }

        // Highly rated restaurants attract more users
        if (meta.rating >= 4.5) {
            crowd += 8;
        }

        if (crowd < 5) crowd = 5;
        if (crowd > 100) crowd = 100;

        return crowd;
    }

    static RestaurantMeta getRestaurantMeta(long restaurantId) throws Exception {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("""
                SELECT name, area, cuisine, average_cost_for_two, rating
                FROM restaurants
                WHERE restaurant_id = ?
             """)) {

            ps.setLong(1, restaurantId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new RestaurantMeta(
                        rs.getString("name"),
                        rs.getString("area"),
                        rs.getString("cuisine"),
                        rs.getInt("average_cost_for_two"),
                        rs.getDouble("rating")
                );
            }
        }

        return new RestaurantMeta("Restaurant", "", "", 500, 4.0);
    }

    static boolean isRestaurantOpen(LocalTime open, LocalTime close) {
        LocalTime now = LocalTime.now();

        if (close.isAfter(open)) {
            return !now.isBefore(open) && !now.isAfter(close);
        }

        return !now.isBefore(open) || !now.isAfter(close);
    }

    static LocalTime normalizeSlot(LocalTime time) {
        int minute = time.getMinute();

        if (minute < 15) {
            return LocalTime.of(time.getHour(), 0);
        } else if (minute < 45) {
            return LocalTime.of(time.getHour(), 30);
        } else {
            return time.plusHours(1).withMinute(0).withSecond(0).withNano(0);
        }
    }

    static Map<String, String> queryParams(HttpExchange exchange) throws UnsupportedEncodingException {
        Map<String, String> map = new HashMap<>();
        String query = exchange.getRequestURI().getRawQuery();

        if (query == null || query.isBlank()) {
            return map;
        }

        String[] pairs = query.split("&");

        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(key, value);
        }

        return map;
    }

    static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    static Map<String, String> parseJson(String json) {
        Map<String, String> map = new HashMap<>();

        json = json.trim()
                .replace("{", "")
                .replace("}", "")
                .replace("\"", "");

        if (json.isBlank()) {
            return map;
        }

        String[] pairs = json.split(",");

        for (String pair : pairs) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) {
                map.put(kv[0].trim(), kv[1].trim());
            }
        }

        return map;
    }

    static long extractRestaurantId(String path) {
        String[] parts = path.split("/");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("restaurants") && i + 1 < parts.length) {
                return Long.parseLong(parts[i + 1]);
            }
        }
        throw new RuntimeException("Restaurant ID missing in URL");
    }

    static long extractReservationId(String path) {
        String[] parts = path.split("/");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("reservations") && i + 1 < parts.length) {
                return Long.parseLong(parts[i + 1]);
            }
        }
        throw new RuntimeException("Reservation ID missing in URL");
    }

    static String esc(String value) {
        if (value == null) return "";
        return value.replace("\"", "\\\"");
    }

    static String jsonError(String message) {
        return """
            {
                "success": false,
                "message": "%s"
            }
        """.formatted(esc(message));
    }

    static void send(HttpExchange exchange, int status, String response) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    static class TableSlotKey {
        long restaurantId;
        long tableId;
        LocalDate reservationDate;
        LocalTime slotTime;

        TableSlotKey(long restaurantId, long tableId, LocalDate reservationDate, LocalTime slotTime) {
            this.restaurantId = restaurantId;
            this.tableId = tableId;
            this.reservationDate = reservationDate;
            this.slotTime = slotTime;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof TableSlotKey other)) return false;

            return restaurantId == other.restaurantId &&
                    tableId == other.tableId &&
                    Objects.equals(reservationDate, other.reservationDate) &&
                    Objects.equals(slotTime, other.slotTime);
        }

        @Override
        public int hashCode() {
            return Objects.hash(restaurantId, tableId, reservationDate, slotTime);
        }
    }

    static class Reservation {
        long reservationId;
        String userName;
        String phone;
        long restaurantId;
        long tableId;
        LocalDate reservationDate;
        LocalTime slotTime;
        int guestCount;
        String status;
        String channel;

        Reservation(long reservationId, String userName, String phone, long restaurantId,
                    long tableId, LocalDate reservationDate, LocalTime slotTime,
                    int guestCount, String status, String channel) {
            this.reservationId = reservationId;
            this.userName = userName;
            this.phone = phone;
            this.restaurantId = restaurantId;
            this.tableId = tableId;
            this.reservationDate = reservationDate;
            this.slotTime = slotTime;
            this.guestCount = guestCount;
            this.status = status;
            this.channel = channel;
        }
    }

    static class RestaurantTable {
        long tableId;
        long restaurantId;
        String tableNumber;
        int capacity;
        String status;

        RestaurantTable(long tableId, long restaurantId, String tableNumber, int capacity, String status) {
            this.tableId = tableId;
            this.restaurantId = restaurantId;
            this.tableNumber = tableNumber;
            this.capacity = capacity;
            this.status = status;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof RestaurantTable other)) return false;
            return tableId == other.tableId;
        }

        @Override
        public int hashCode() {
            return Objects.hash(tableId);
        }
    }


    static class RestaurantMeta {
        String name;
        String area;
        String cuisine;
        int averageCostForTwo;
        double rating;

        RestaurantMeta(String name, String area, String cuisine, int averageCostForTwo, double rating) {
            this.name = name == null ? "" : name;
            this.area = area == null ? "" : area;
            this.cuisine = cuisine == null ? "" : cuisine;
            this.averageCostForTwo = averageCostForTwo;
            this.rating = rating;
        }
    }

}