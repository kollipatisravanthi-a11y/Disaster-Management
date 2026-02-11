package backend;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class DisasterReliefSystem {

    private Graph graph;
    private RegionPriorityQueue priorityQueue;
    private ResourceInventory inventory;
    private VehicleQueue vehicleQueue;
    private SupplySegmentTree supplyTimeline;
    private static final Map<String, Double> CITY_WEIGHT;

    static {
        CITY_WEIGHT = new HashMap<>();
        CITY_WEIGHT.put("Chennai", 1.5);
        CITY_WEIGHT.put("Bangalore", 1.5);
        CITY_WEIGHT.put("Visakhapatnam", 1.3);
        CITY_WEIGHT.put("Vijayawada", 1.2);
        CITY_WEIGHT.put("Coimbatore", 1.2);
        CITY_WEIGHT.put("Tirupati", 1.0);
        CITY_WEIGHT.put("Guntur", 1.0);
        CITY_WEIGHT.put("Mysore", 1.0);
        CITY_WEIGHT.put("Hubli", 0.9);
        CITY_WEIGHT.put("Mangalore", 1.0);
        CITY_WEIGHT.put("Madurai", 1.0);
        CITY_WEIGHT.put("Salem", 0.9);
    }

    public DisasterReliefSystem(int[] supplyTimelineData) {
        graph = new Graph();
        priorityQueue = new RegionPriorityQueue();
        inventory = new ResourceInventory();
        vehicleQueue = new VehicleQueue();
        supplyTimeline = new SupplySegmentTree(supplyTimelineData);
    }

    // setup regions and roads with distance
    public void addRoad(String r1, String r2, int distance) {
        graph.addRoad(r1, r2, distance);
    }

    // block a road (e.g., due to flooding, debris)
    public void blockRoad(String city1, String city2) {
        graph.blockRoad(city1, city2);
    }

    // unblock a previously blocked road
    public void unblockRoad(String city1, String city2) {
        graph.unblockRoad(city1, city2);
    }

    // get list of blocked roads
    public java.util.List<String[]> getBlockedRoads() {
        return graph.getBlockedRoads();
    }

    // register affected region
    public void reportDisaster(String region, int severity) {
        priorityQueue.addRegion(region, severity);
    }

    // add resources to a specific warehouse
    public void addResources(String location, String resource, int qty) {
        inventory.addResource(location, resource, qty);
    }

    public java.util.Map<String, Integer> getInventory() {
        return inventory.getAllResources();
    }

    public java.util.Map<String, java.util.Map<String, Integer>> getInventoryByLocation() {
        return inventory.getFullInventory();
    }

    public java.util.Map<String, java.util.List<String>> getGraphData() {
        return graph.getAdjList();
    }

    // Get shortest path between two locations
    public java.util.List<String> getShortestPath(String from, String to) {
        return graph.getShortestPath(from, to);
    }

    public java.util.List<RegionPriorityQueue.Region> getDisasterData() {
        return priorityQueue.getRegions();
    }

    public java.util.List<String> getVehicleData() {
        return vehicleQueue.getVehicles();
    }

    // register relief vehicles
    public void addVehicle(String vehicleId) {
        vehicleQueue.enqueueVehicle(vehicleId);
    }

    // core decision method: Proximity-Based Dispatch
    // Returns a list of log lines describing the dispatch path (for UI visualization)
    public List<String> dispatchRelief(int currentTime) {

        List<String> logs = new ArrayList<>();

        if (priorityQueue.isEmpty()) {
            logs.add("No regions need relief right now.");
            return logs;
        }
        if (vehicleQueue.isEmpty()) {
            logs.add("No vehicles available!");
            return logs;
        }

        // Peek original location instead of poll for logic? 
        // Original polling logic: 
        // Peek original location instead of poll for logic? 
        // Original polling logic: 
        RegionPriorityQueue.Region criticalRegion = priorityQueue.getNextCriticalRegion();
        String targetRegion = criticalRegion.name;
        int severity = criticalRegion.severity;

        // Use Dijkstra's algorithm to compute shortest paths from target region
        Map<String, Integer> graphDistances = graph.getShortestDistances(targetRegion);
        logs.add("[Dijkstra] Computed shortest paths from " + targetRegion);

        // Determine if helicopter should be prioritized:
        // 1. High severity disasters (>= 7)
        // 2. Area is isolated (no road connections or all roads blocked)
        boolean isIsolated = graphDistances.values().stream()
                .allMatch(d -> d == Integer.MAX_VALUE || d == 0);
        boolean preferHelicopter = severity >= 7 || isIsolated;
        
        if (preferHelicopter) {
            logs.add("[Priority] Helicopter preferred - Severity: " + severity + ", Isolated: " + isIsolated);
        }

        // Dispatch vehicle with helicopter priority when needed
        String vehicle;
        String vehicleType = "ground";
        String[] dispatchResult = vehicleQueue.dispatchWithHelicopterPriority(targetRegion, graphDistances, preferHelicopter);
        
        if (dispatchResult != null) {
            vehicle = dispatchResult[0];
            vehicleType = dispatchResult[1];
            if ("helicopter".equals(vehicleType)) {
                logs.add("[HELICOPTER DISPATCH] " + vehicle + " deployed for critical mission");
            }
        } else {
            vehicle = vehicleQueue.dispatchNearestVehicle(targetRegion, graphDistances);
        }
        
        if (vehicle == null) {
            logs.add("No vehicles available after dispatch attempt!");
            return logs;
        }

        // time-based availability check (Segment Tree)
        int availableNow = supplyTimeline.query(0, currentTime);
        if (availableNow <= 0) {
            logs.add("Total Supply shortage (Segment Tree)! Cannot dispatch.");
            return logs;
        }

        // Proximity-Based Resource Consumption using Dijkstra distances
        Map<String, Map<String, Integer>> fullInv = inventory.getFullInventory();
        // Use graph distances for warehouse proximity (already computed via Dijkstra)
        Map<String, Integer> distances = new HashMap<>();
        for (String location : fullInv.keySet()) {
            // Use Dijkstra distance if available, fallback to Haversine for disconnected nodes
            int dist = graphDistances.getOrDefault(location, Integer.MAX_VALUE);
            if (dist == Integer.MAX_VALUE) {
                dist = CityCoords.calculateDistance(targetRegion, location);
                logs.add("  [Fallback] " + location + " not in road network, using Haversine: " + dist + "km");
            }
            distances.put(location, dist);
        }
        
        // Choose primary resource type: prefer generic "resources", else water, else food
        String primaryResource = null;
        if (hasResourceType(fullInv, "resources")) primaryResource = "resources";
        else if (hasResourceType(fullInv, "water")) primaryResource = "water";
        else if (hasResourceType(fullInv, "food")) primaryResource = "food";
        else {
            logs.add("No resources available in inventory.");
            return logs;
        }
        
        // Calculate based on severity and city size (weight). Base is 100 units per severity level.
        double weight = CITY_WEIGHT.getOrDefault(targetRegion, 1.0);
        int requiredAmount = (int) Math.ceil(100 * severity * weight);
        if (requiredAmount == 0) requiredAmount = 100; // Minimum fallback
        logs.add("Demand calc: severity " + severity + " × weight " + weight + " × 100 => " + requiredAmount + " units");
        
        // Consume primary resource
        ResourceInventory.ConsumptionResult result = inventory.consumeFromNearest(primaryResource, requiredAmount, distances);
        List<String> dispatchLogs = result.logs;
        int consumed = result.totalConsumed;
        String fallback = null;

        // Fallback to another available resource if insufficient
        if (consumed < requiredAmount) {
            int remaining = requiredAmount - consumed;
            if (!"water".equals(primaryResource) && hasResourceType(fullInv, "water")) fallback = "water";
            else if (!"food".equals(primaryResource) && hasResourceType(fullInv, "food")) fallback = "food";

            if (fallback != null) {
                logs.add("  [INFO] insufficient " + primaryResource + ", falling back to " + fallback + " for " + remaining + " units...");
                ResourceInventory.ConsumptionResult fbResult = inventory.consumeFromNearest(fallback, remaining, distances);
                dispatchLogs.addAll(fbResult.logs);
                consumed += fbResult.totalConsumed;
            }
        }

        logs.add("Dispatching vehicle " + vehicle + " to " + targetRegion);
        
        // Extract resource location for route visualization
        // use the first successful location found
        String resourceLoc = "Unknown";
        for (String log : dispatchLogs) {
            logs.add("  " + log);
            if (resourceLoc.equals("Unknown") && log.contains("from ")) {
                 // Log format: "Took ... from [Location] (Distance..."
                int start = log.indexOf("from ") + 5;
                int end = log.indexOf(" (Distance");
                if (end > start) {
                    resourceLoc = log.substring(start, end).trim();
                }
            }
        }

        // Construct full route log: Vehicle@VLoc -> ResourceLoc -> DisasterLoc
        String vLoc = "Unknown";
        if (vehicle.contains("@")) {
            vLoc = vehicle.split("@")[1];
        }
        
        // Get actual road path using Dijkstra (Vehicle -> Resource -> Disaster)
        List<String> pathVehicleToResource = graph.getShortestPath(vLoc, resourceLoc);
        List<String> pathResourceToDisaster = graph.getShortestPath(resourceLoc, targetRegion);
        
        // Build full path string showing all intermediate nodes
        StringBuilder fullPath = new StringBuilder();
        fullPath.append("FullPath: ");
        
        // Path from Vehicle to Resource
        if (!pathVehicleToResource.isEmpty()) {
            for (int i = 0; i < pathVehicleToResource.size(); i++) {
                fullPath.append(pathVehicleToResource.get(i));
                if (i < pathVehicleToResource.size() - 1) fullPath.append(" -> ");
            }
        } else {
            fullPath.append(vLoc).append(" -> ").append(resourceLoc);
        }
        
        fullPath.append(" [LOAD] ");
        
        // Path from Resource to Disaster (skip first node since it's same as resource)
        if (!pathResourceToDisaster.isEmpty()) {
            for (int i = 0; i < pathResourceToDisaster.size(); i++) {
                fullPath.append(pathResourceToDisaster.get(i));
                if (i < pathResourceToDisaster.size() - 1) fullPath.append(" -> ");
            }
        } else {
            fullPath.append(resourceLoc).append(" -> ").append(targetRegion);
        }
        
        logs.add(fullPath.toString());
        logs.add("Route: " + vehicle + " @ " + vLoc + " -> " + resourceLoc + " -> " + targetRegion);

        // Delivery summary for clarity in the UI logs
        StringBuilder delivery = new StringBuilder("Delivered ");
        delivery.append(consumed).append(" units to ").append(targetRegion);
        delivery.append(" [");
        delivery.append(primaryResource);
        if (consumed > result.totalConsumed) {
            int fbAmount = consumed - result.totalConsumed;
            delivery.append(" + fallback ").append(fallback != null ? fallback : "extra").append(" (").append(fbAmount).append(")");
        }
        delivery.append("] from ").append(resourceLoc);
        logs.add(delivery.toString());

        // Park the vehicle at the disaster location so it is available for the next dispatch
        // from its new position.
        String vehicleId = vehicle.contains("@") ? vehicle.substring(0, vehicle.indexOf("@")) : vehicle;
        String updatedVehicle = vehicleId + "@" + targetRegion;
        vehicleQueue.enqueueVehicle(updatedVehicle);
        logs.add("Vehicle repositioned: " + updatedVehicle + " (available for next dispatch)");

        return logs;
    }

    private boolean hasResourceType(Map<String, Map<String, Integer>> fullInv, String key) {
        return fullInv.values().stream().anyMatch(m -> m.containsKey(key) && m.get(key) > 0);
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        // Default supply timeline
        int[] supplies = { 10, 20, 15, 25, 30, 40, 35, 50 };
        DisasterReliefSystem system = new DisasterReliefSystem(supplies);

        System.out.println("=== Disaster Relief Command Center (Terminal Mode) ===");

        while (true) {
            System.out.println("\nSelect Operation:");
            System.out.println("1. Add Road Connection");
            System.out.println("2. Report Disaster");
            System.out.println("3. Add Resources");
            System.out.println("4. Add Vehicle");
            System.out.println("5. Dispatch Relief");
            System.out.println("6. Exit");
            System.out.print("> ");

            int choice;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input.");
                continue;
            }

            switch (choice) {
                case 1:
                    System.out.print("Enter Region 1: ");
                    String r1 = scanner.nextLine();
                    System.out.print("Enter Region 2: ");
                    String r2 = scanner.nextLine();
                    system.addRoad(r1, r2, 1);
                    System.out.println("Road added.");
                    break;
                case 2:
                    System.out.print("Enter Region Name: ");
                    String region = scanner.nextLine();
                    System.out.print("Enter Severity (1-10): ");
                    int severity = Integer.parseInt(scanner.nextLine());
                    system.reportDisaster(region, severity);
                    System.out.println("Disaster reported.");
                    break;
                case 3:
                    System.out.print("Enter Resource Name (e.g., water): ");
                    String res = scanner.nextLine();
                    System.out.print("Enter Quantity: ");
                    int qty = Integer.parseInt(scanner.nextLine());
                    system.addResources("Base Warehouse", res, qty);
                    System.out.println("Resources added.");
                    break;
                case 4:
                    System.out.print("Enter Vehicle ID: ");
                    String vId = scanner.nextLine();
                    system.addVehicle(vId);
                    System.out.println("Vehicle added.");
                    break;
                case 5:
                    System.out.print("Enter Current Time Index (0-7): ");
                    int time = Integer.parseInt(scanner.nextLine());
                    List<String> dLogs = system.dispatchRelief(time);
                    for (String l : dLogs) {
                        System.out.println(l);
                    }
                    break;
                case 6:
                    System.out.println("Exiting system...");
                    scanner.close();
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }
}
