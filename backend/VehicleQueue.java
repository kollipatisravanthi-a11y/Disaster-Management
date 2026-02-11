package backend;
import java.util.*;

public class VehicleQueue {

    private Queue<String> queue;

    public VehicleQueue() {
        queue = new LinkedList<>();
    }

    // add vehicle to dispatch line
    public void enqueueVehicle(String vehicleId) {
        queue.offer(vehicleId);
    }

    // dispatch next vehicle
    public String dispatchVehicle() {
        if (queue.isEmpty())
            return null;
        return queue.poll();
    }

    // check if queue is empty
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    // view next vehicle without removing
    public String peekNext() {
        return queue.peek();
    }

    public List<String> getVehicles() {
        return new ArrayList<>(queue);
    }

    // Dispatch vehicle nearest to target location using Dijkstra graph distances
    public String dispatchNearestVehicle(String targetLocation, Map<String, Integer> graphDistances) {
        if (queue.isEmpty()) return null;

        String bestVehicle = null;
        int minDistance = Integer.MAX_VALUE;

        for (String v : queue) {
            String vLoc = "Unknown";
            if (v.contains("@")) {
                vLoc = v.split("@")[1];
            } else {
                vLoc = "Visakhapatnam"; // Default base
            }

            // Use Dijkstra distance from graph, fallback to Haversine if not connected
            int dist = graphDistances.getOrDefault(vLoc, Integer.MAX_VALUE);
            if (dist == Integer.MAX_VALUE) {
                dist = CityCoords.calculateDistance(vLoc, targetLocation);
            }
            
            if (dist < minDistance) {
                minDistance = dist;
                bestVehicle = v;
            }
        }

        if (bestVehicle != null) {
            queue.remove(bestVehicle);
        }
        return bestVehicle;
    }

    // Dispatch with helicopter priority - tries helicopter first, falls back to ground vehicles
    // Returns: [0] = vehicle dispatched, [1] = "helicopter" or "ground"
    public String[] dispatchWithHelicopterPriority(String targetLocation, Map<String, Integer> graphDistances, boolean preferHelicopter) {
        if (queue.isEmpty()) return null;

        String bestHelicopter = null;
        int minHeliDistance = Integer.MAX_VALUE;
        String bestGround = null;
        int minGroundDistance = Integer.MAX_VALUE;

        for (String v : queue) {
            String vLoc = "Unknown";
            if (v.contains("@")) {
                vLoc = v.split("@")[1];
            } else {
                vLoc = "Visakhapatnam"; // Default base
            }

            // Use Dijkstra distance from graph, fallback to Haversine if not connected
            int dist = graphDistances.getOrDefault(vLoc, Integer.MAX_VALUE);
            if (dist == Integer.MAX_VALUE) {
                dist = CityCoords.calculateDistance(vLoc, targetLocation);
            }

            // Check if vehicle is a helicopter
            String vType = v.toLowerCase();
            boolean isHelicopter = vType.contains("helicopter") || vType.contains("heli") || vType.contains("chopper");

            if (isHelicopter) {
                if (dist < minHeliDistance) {
                    minHeliDistance = dist;
                    bestHelicopter = v;
                }
            } else {
                if (dist < minGroundDistance) {
                    minGroundDistance = dist;
                    bestGround = v;
                }
            }
        }

        // Decision: prefer helicopter if available and requested
        String chosen = null;
        String type = "ground";

        if (preferHelicopter && bestHelicopter != null) {
            chosen = bestHelicopter;
            type = "helicopter";
        } else if (bestGround != null) {
            chosen = bestGround;
            type = "ground";
        } else if (bestHelicopter != null) {
            // No ground vehicles, use helicopter anyway
            chosen = bestHelicopter;
            type = "helicopter";
        }

        if (chosen != null) {
            queue.remove(chosen);
        }

        return chosen != null ? new String[]{chosen, type} : null;
    }

    // Check if any helicopter is available
    public boolean hasHelicopter() {
        for (String v : queue) {
            String vType = v.toLowerCase();
            if (vType.contains("helicopter") || vType.contains("heli") || vType.contains("chopper")) {
                return true;
            }
        }
        return false;
    }
}