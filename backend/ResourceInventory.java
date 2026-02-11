package backend;

import java.util.*;

public class ResourceInventory {

    // Map<Location, Map<ResourceName, Quantity>>
    private Map<String, Map<String, Integer>> inventory;

    public ResourceInventory() {
        inventory = new HashMap<>();
    }

    // add or update resource at a specific location
    public void addResource(String location, String resource, int quantity) {
        inventory.putIfAbsent(location, new HashMap<>());
        Map<String, Integer> localInventory = inventory.get(location);
        localInventory.put(resource, localInventory.getOrDefault(resource, 0) + quantity);
    }

    public static class ConsumptionResult {
        public List<String> logs;
        public int totalConsumed;

        public ConsumptionResult(List<String> logs, int totalConsumed) {
            this.logs = logs;
            this.totalConsumed = totalConsumed;
        }
    }

    // consume resource from the nearest warehouses first
    public ConsumptionResult consumeFromNearest(String resource, int quantity, Map<String, Integer> distances) {
        List<String> logs = new ArrayList<>();
        int remaining = quantity;
        int initialQuantity = quantity;

        // Sort locations by distance
        List<String> locations = new ArrayList<>(inventory.keySet());
        locations.sort(Comparator.comparingInt(loc -> distances.getOrDefault(loc, Integer.MAX_VALUE)));

        for (String loc : locations) {
            if (remaining <= 0) break;

            Map<String, Integer> localInv = inventory.get(loc);
            int available = localInv.getOrDefault(resource, 0);

            if (available > 0) {
                int toTake = Math.min(available, remaining);
                localInv.put(resource, available - toTake);
                remaining -= toTake;
                logs.add("Took " + toTake + " units of " + resource + " from " + loc + " (Distance: " + distances.getOrDefault(loc, -1) + "km)");
            }
        }

        if (remaining > 0) {
            logs.add("Partial dispatch: " + remaining + " units of " + resource + " still needed!");
        }

        return new ConsumptionResult(logs, initialQuantity - remaining);
    }

    // get current quantity of a resource across ALL locations
    public int getTotalQuantity(String resource) {
        int total = 0;
        for (Map<String, Integer> localInv : inventory.values()) {
            total += localInv.getOrDefault(resource, 0);
        }
        return total;
    }

    // get all inventory data
    public Map<String, Map<String, Integer>> getFullInventory() {
        return inventory;
    }

    // compatibility method (summed up for legacy code if any)
    public Map<String, Integer> getAllResources() {
        Map<String, Integer> totals = new HashMap<>();
        for (Map<String, Integer> localInv : inventory.values()) {
            for (Map.Entry<String, Integer> entry : localInv.entrySet()) {
                totals.put(entry.getKey(), totals.getOrDefault(entry.getKey(), 0) + entry.getValue());
            }
        }
        return totals;
    }

    // display inventory
    public void displayInventory() {
        for (String loc : inventory.keySet()) {
            System.out.println("Warehouse: " + loc);
            Map<String, Integer> localInv = inventory.get(loc);
            for (String res : localInv.keySet()) {
                System.out.println("  - " + res + " : " + localInv.get(res));
            }
        }
    }
}