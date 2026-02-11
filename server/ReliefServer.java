package server;

import backend.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

public class ReliefServer {

    private static final int PORT = 8000;
    private static DisasterReliefSystem system;
    private static int currentTime = 0;
    // Log capture to send to frontend
    private static List<LogEntry> logs = Collections.synchronizedList(new ArrayList<>());
    // Track disaster types since backend doesn't support it directly
    private static Map<String, String> disasterTypes = Collections.synchronizedMap(new HashMap<>());

    // Simple Log Model
    static class LogEntry {
        String timestamp;
        String level; // info, error, warning
        String message;

        LogEntry(String level, String message) {
            this.timestamp = new Date().toInstant().toString();
            this.level = level;
            this.message = message;
        }
    }

    public static void main(String[] args) throws IOException {
        // Initialize Backend
        int[] supplies = { 10, 20, 15, 25, 30, 40, 35, 50 }; // Default data
        system = new DisasterReliefSystem(supplies);

        // Capture stdout to logs for frontend visibility
        // Ideally we would wrap the system methods, but for now let's just log our API
        // actions
        // strictly and maybe capture System.out if needed?
        // The user said "dont change backend logic", so we can't inject a logger into
        // it easily.
        // We will just log our API interactions.

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Static Files
        server.createContext("/", new StaticFileHandler());

        // API Endpoints
        server.createContext("/api/state", new GetStateHandler());
        server.createContext("/api/road", new AddRoadHandler());
        server.createContext("/api/road/block", new BlockRoadHandler());
        server.createContext("/api/road/unblock", new UnblockRoadHandler());
        server.createContext("/api/disaster", new ReportDisasterHandler());
        server.createContext("/api/resource", new AddResourcesHandler());
        server.createContext("/api/vehicle", new AddVehicleHandler());
        server.createContext("/api/dispatch", new DispatchHandler());
        server.createContext("/api/reset", new ResetHandler());
        server.createContext("/api/reset-demo", new ResetDemoHandler());

        server.setExecutor(null);
        System.out.println("Server started at http://localhost:" + PORT);
        server.start();
    }

    // --- Handlers ---

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/"))
                path = "/index.html";

            File file = new File("frontend" + path);
            if (!file.exists()) {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }

            String contentType = "text/html";
            if (path.endsWith(".css"))
                contentType = "text/css";
            else if (path.endsWith(".js"))
                contentType = "application/javascript";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, file.length());
            try (OutputStream os = exchange.getResponseBody()) {
                Files.copy(file.toPath(), os);
            }
        }
    }

    static class GetStateHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method Not Allowed");
                return;
            }

            // Construct JSON manually to avoid dependencies
            StringBuilder json = new StringBuilder();
            json.append("{");

            // 1. Roads (Nodes/Edges)
            json.append("\"roads\": [");
            Map<String, List<String>> adjList = system.getGraphData();
            // We need to convert this to a list of edge objects for frontend
            // Frontend expects specific objects? Wait, script.js just shows length.
            // Actually, let's see script.js... "systemState.roads.length"
            // But if we want to visualize graph later...
            // For now let's just return a simple list of strings or dummy objects.
            // Let's iterate edges.
            List<String> edges = new ArrayList<>();
            for (String u : adjList.keySet()) {
                for (String v : adjList.get(u)) {
                    // avoid duplicates for undirected? set logic?
                    // simple undirected check: u < v
                    if (u.compareTo(v) < 0) {
                        edges.add(String.format("{\"u\":\"%s\",\"v\":\"%s\"}", u, v));
                    }
                }
            }
            json.append(String.join(",", edges));
            json.append("],");

            // 2. Disasters (Regions in PQ)
            json.append("\"disasters\": [");
            List<RegionPriorityQueue.Region> regions = system.getDisasterData();
            List<String> disasterJsons = new ArrayList<>();
            for (int i = 0; i < regions.size(); i++) {
                RegionPriorityQueue.Region r = regions.get(i);
                // Frontend expects: id, type, location, severity, status
                // Backend has: name (location), severity
                String type = disasterTypes.getOrDefault(r.name, "General");
                disasterJsons.add(String.format(
                        "{\"id\":%d,\"type\":\"%s\",\"location\":\"%s\",\"severity\":%d,\"status\":\"active\"}",
                        i, type, r.name, r.severity));
                // Wait, fields in Region are package private? Check RegionPriorityQueue.java
                // Yes: "String name; int severity;" (default access)
                // ReliefServer is in same package (default package), so it can access.
            }
            json.append(String.join(",", disasterJsons));
            json.append("],");

            // 3. Resources (Inventory)
            json.append("\"resources\": [");
            Map<String, Map<String, Integer>> inventory = system.getInventoryByLocation();
            List<String> resJsons = new ArrayList<>();
            int idCounter = 0;
            for (Map.Entry<String, Map<String, Integer>> locEntry : inventory.entrySet()) {
                String loc = locEntry.getKey();
                Map<String, Integer> resMap = locEntry.getValue();
                for (Map.Entry<String, Integer> entry : resMap.entrySet()) {
                    // Frontend: id, name, type, quantity, location
                    resJsons.add(String.format("{\"id\":%d,\"name\":\"%s\",\"type\":\"Supply\",\"quantity\":%d,\"location\":\"%s\"}",
                            idCounter++, entry.getKey(), entry.getValue(), loc));
                }
            }
            json.append(String.join(",", resJsons));
            json.append("],");

            // 4. Vehicles (Queue)
            json.append("\"vehicles\": [");
            List<String> vehicles = system.getVehicleData();
            List<String> vehicleJsons = new ArrayList<>();
            int vIdCounter = 0;
            for (String v : vehicles) {
                // Frontend: id, type, location, capacity, status
                // Backend string format example: "Truck-123@Base Station" (as I implemented in
                // AddVehicleHandler)
                // or just raw string if added via console.
                // Let's parse it if possible, or provide defaults.
                String type = "Vehicle";
                String loc = "Unknown";
                String raw = v;

                if (v.contains("@")) {
                    String[] parts = v.split("@");
                    raw = parts[0];
                    if (parts.length > 1)
                        loc = parts[1];
                }
                if (raw.contains("-")) {
                    type = raw.split("-")[0];
                }

                vehicleJsons.add(String.format(
                        "{\"id\":%d,\"type\":\"%s\",\"location\":\"%s\",\"capacity\":%d,\"status\":\"idle\"}",
                        vIdCounter++, type, loc, 1));
            }
            json.append(String.join(",", vehicleJsons));
            json.append("],");

            // 5. Blocked Roads
            json.append("\"blockedRoads\": [");
            List<String[]> blockedRoads = system.getBlockedRoads();
            List<String> blockedJsons = new ArrayList<>();
            for (String[] road : blockedRoads) {
                blockedJsons.add(String.format("{\"city1\":\"%s\",\"city2\":\"%s\"}", road[0], road[1]));
            }
            json.append(String.join(",", blockedJsons));
            json.append("],");

            json.append("\"logs\": [");
            List<LogEntry> logsCopy;
            synchronized (logs) {
                logsCopy = new ArrayList<>(logs);
            }
            List<String> logJsons = logsCopy.stream()
                    .map(l -> String.format("{\"timestamp\":\"%s\",\"level\":\"%s\",\"message\":\"%s\"}",
                            l.timestamp, l.level, l.message))
                    .collect(Collectors.toList());
            json.append(String.join(",", logJsons));
            json.append("]");

            json.append("}");

            sendJSON(exchange, json.toString());
        }
    }

    static class AddRoadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> data = parseFormData(exchange);
                    String r1 = data.get("startNode");
                    if (r1 == null)
                        r1 = data.get("r1"); // fallback
                    String r2 = data.get("endNode");
                    if (r2 == null)
                        r2 = data.get("r2"); // fallback

                    if (r1 != null && r2 != null) {
                        int dist = 1; // Default
                        try {
                            if (data.get("distance") != null)
                                dist = Integer.parseInt(data.get("distance"));
                        } catch (NumberFormatException e) {
                            System.err.println("Invalid distance, using 1");
                        }
                        system.addRoad(r1, r2, dist);
                        log("info", "Road added between " + r1 + " and " + r2 + " (" + dist + "km)");
                        sendJSON(exchange, "{\"status\":\"ok\"}");
                    } else {
                        sendError(exchange, 400, "Missing parameters");
                    }
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class BlockRoadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> data = parseFormData(exchange);
                    String city1 = data.get("city1");
                    String city2 = data.get("city2");

                    if (city1 != null && city2 != null) {
                        system.blockRoad(city1, city2);
                        log("warning", "ROAD BLOCKED: " + city1 + " <-> " + city2 + " (Dijkstra will route around)");
                        sendJSON(exchange, "{\"status\":\"ok\",\"blocked\":true}");
                    } else {
                        sendError(exchange, 400, "Missing city1 or city2 parameters");
                    }
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class UnblockRoadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> data = parseFormData(exchange);
                    String city1 = data.get("city1");
                    String city2 = data.get("city2");

                    if (city1 != null && city2 != null) {
                        system.unblockRoad(city1, city2);
                        log("info", "ROAD UNBLOCKED: " + city1 + " <-> " + city2);
                        sendJSON(exchange, "{\"status\":\"ok\",\"blocked\":false}");
                    } else {
                        sendError(exchange, 400, "Missing city1 or city2 parameters");
                    }
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class ReportDisasterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> data = parseFormData(exchange);
                    String region = data.get("location");
                    String severityStr = data.get("severity");
                    String type = data.get("type");

                    if (region != null && severityStr != null) {
                        int severity = Integer.parseInt(severityStr);
                        if (type != null)
                            disasterTypes.put(region, type);
                        system.reportDisaster(region, severity);
                        log("warning", (type != null ? type : "Disaster") + " reported at " + region + " (Severity: "
                                + severity + ")");
                        sendJSON(exchange, "{\"status\":\"ok\"}");
                    } else {
                        sendError(exchange, 400, "Missing parameters");
                    }
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class AddResourcesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> data = parseFormData(exchange);
                    String name = data.get("name"); // resource name
                    String qtyStr = data.get("quantity");
                    String location = data.get("location");

                    if (name != null && qtyStr != null) {
                        int qty = Integer.parseInt(qtyStr);
                        if (location == null)
                            location = "General Warehouse";
                        system.addResources(location, name, qty);
                        log("info", "Added " + qty + " units of " + name + " at " + location);
                        sendJSON(exchange, "{\"status\":\"ok\"}");
                    } else {
                        sendError(exchange, 400, "Missing parameters");
                    }
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class AddVehicleHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> data = parseFormData(exchange);
                    // Simplified input: count, location (hardware scan mimic)
                    String loc = data.get("location");
                    String type = data.getOrDefault("type", "Truck");
                    int count = 1;
                    try {
                        if (data.get("count") != null)
                            count = Integer.parseInt(data.get("count"));
                    } catch (NumberFormatException ignored) {
                    }

                    if (loc != null && !loc.isEmpty()) {
                        for (int i = 0; i < count; i++) {
                            String vId = type + "-" + (int) (Math.random() * 9000 + 1000) + "@"+ loc;
                            system.addVehicle(vId);
                            log("info", "Vehicle registered: " + vId + " (500 capacity)");
                        }
                        sendJSON(exchange, "{\"status\":\"ok\"}");
                    } else {
                        sendError(exchange, 400, "Missing location");
                    }
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class DispatchHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    // Only dispatch if resources are available
                    Map<String, Integer> inv = system.getInventory();
                    int total = inv.values().stream().mapToInt(v -> Math.max(v, 0)).sum();
                    if (total <= 0) {
                        log("warning", "Dispatch skipped: no resources available.");
                        sendJSON(exchange, "{\"status\":\"skipped\",\"reason\":\"no_resources\"}");
                        return;
                    }
                    // Also require at least one vehicle
                    if (system.getVehicleData().isEmpty()) {
                        log("warning", "Dispatch skipped: no vehicles available.");
                        sendJSON(exchange, "{\"status\":\"skipped\",\"reason\":\"no_vehicles\"}");
                        return;
                    }

                    // Frontend sends specific IDs, but we ignore them as per backend logic requirement
                    log("info", "Dispatch sequence initiated for time T=" + currentTime);

                    List<String> dispatchLogs = system.dispatchRelief(currentTime++);
                    if (dispatchLogs != null) {
                        for (String dl : dispatchLogs) {
                            log("info", dl);
                        }
                    }

                    log("info", "Dispatch sequence completed.");

                    sendJSON(exchange, "{\"status\":\"ok\"}");
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                log("error", "Dispatch Error: " + e.getMessage());
                e.printStackTrace();
                sendError(exchange, 500, "Execution Error: " + e.getMessage());
            }
        }
    }

    static class ResetHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    // Re-initialize the system to clear all state
                    int[] supplies = { 10, 20, 15, 25, 30, 40, 35, 50 };
                    system = new DisasterReliefSystem(supplies);
                    currentTime = 0;
                    logs.clear();
                    disasterTypes.clear();

                    log("warning", "SYSTEM RESET: Use caution, all data has been cleared.");
                    System.out.println("--- SYSTEM RESET ---");

                    sendJSON(exchange, "{\"status\":\"ok\"}");
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    static class ResetDemoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (handlePreflight(exchange))
                return;
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    resetSystem();
                    seedDemoData();
                    log("warning", "SYSTEM DEMO SEED: demo data loaded.");
                    sendJSON(exchange, "{\"status\":\"ok\",\"demo\":true}");
                } else {
                    sendError(exchange, 405, "Method Not Allowed");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Internal Server Error: " + e.getMessage());
            }
        }
    }

    // --- Helpers ---

    private static void sendJSON(HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        addCorsHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void resetSystem() {
        int[] supplies = { 10, 20, 15, 25, 30, 40, 35, 50 };
        system = new DisasterReliefSystem(supplies);
        currentTime = 0;
        logs.clear();
        disasterTypes.clear();
    }

    private static void seedDemoData() {
        // Roads
        String[] cities = { "Visakhapatnam", "Vijayawada", "Tirupati", "Guntur", "Bangalore", "Chennai", "Coimbatore" };
        for (int i = 0; i < cities.length - 1; i++) {
            system.addRoad(cities[i], cities[i + 1], 1);
        }
        system.addRoad("Chennai", "Visakhapatnam", 2);

        // Resources
        system.addResources("Chennai", "water", 3000);
        system.addResources("Bangalore", "water", 2000);
        system.addResources("Visakhapatnam", "food", 1500);
        system.addResources("Guntur", "food", 800);

        // Vehicles
        system.addVehicle("Truck-101@Chennai");
        system.addVehicle("Truck-102@Bangalore");
        system.addVehicle("Ambulance-201@Visakhapatnam");
        system.addVehicle("Helicopter-301@Tirupati");

        // Disasters
        system.reportDisaster("Visakhapatnam", 7);
        disasterTypes.put("Visakhapatnam", "Fire");
        system.reportDisaster("Guntur", 5);
        disasterTypes.put("Guntur", "Fire");
        system.reportDisaster("Coimbatore", 6);
        disasterTypes.put("Coimbatore", "Flood");
    }

    private static void sendError(HttpExchange exchange, int code, String msg) throws IOException {
        // Escape quotes and backslashes to ensure valid JSON
        String safeMsg = msg.replace("\\", "\\\\").replace("\"", "\\\"");
        String json = "{\"error\":\"" + safeMsg + "\"}";
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        addCorsHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static boolean handlePreflight(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            addCorsHeaders(exchange);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return true;
        }
        return false;
    }

    // Very simple JSON parser for flat KV pairs from the frontend
    private static Map<String, String> parseFormData(HttpExchange exchange) throws IOException {
        Map<String, String> map = new HashMap<>();
        String query = null;

        // Check if JSON body
        try (InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
                BufferedReader br = new BufferedReader(isr)) {
            query = br.lines().collect(Collectors.joining("\n"));
        }

        if (query == null || query.isEmpty())
            return map;

        // Manual JSON parsing (very brittle, essentially assumes "key": "value" or
        // "key": 123)
        // Remove braces
        query = query.trim();
        if (query.startsWith("{"))
            query = query.substring(1);
        if (query.endsWith("}"))
            query = query.substring(0, query.length() - 1);

        // Split by comma
        // NOTE: This fails if values contain commas. Valid enough for this demo.
        String[] pairs = query.split(",");
        for (String pair : pairs) {
            String[] kv = pair.split(":");
            if (kv.length >= 2) {
                String key = kv[0].trim().replace("\"", "");
                // Reconstruct value if it contained colons (e.g. timestamps or messages)
                String val = kv[1].trim().replace("\"", "");
                if (kv.length > 2) {
                    for (int i = 2; i < kv.length; i++) {
                        val += ":" + kv[i].trim().replace("\"", "");
                    }
                }
                map.put(key, val);
            }
        }
        return map;
    }

    private static void log(String level, String msg) {
        System.out.println("[" + level.toUpperCase() + "] " + msg);
        logs.add(new LogEntry(level, msg));
    }
}
