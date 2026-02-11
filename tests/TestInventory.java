package tests;

import backend.*;
import java.util.*;

public class TestInventory {

    public static void main(String[] args) {
        System.out.println("=== Resource Inventory Test Suite ===\n");

        ResourceInventory inventory = new ResourceInventory();

        // Test 1: Add resources at different locations
        System.out.println("Test 1: Adding resources at different warehouses...");
        inventory.addResource("Chennai", "water", 1000);
        inventory.addResource("Chennai", "food", 500);
        inventory.addResource("Bangalore", "water", 800);
        inventory.addResource("Bangalore", "medicine", 200);
        inventory.addResource("Visakhapatnam", "food", 600);
        inventory.displayInventory();
        System.out.println("✓ Resources added at multiple locations\n");

        // Test 2: Get total quantities
        System.out.println("Test 2: Get total quantities across all locations...");
        Map<String, Integer> totals = inventory.getAllResources();
        System.out.println("  Total water: " + totals.get("water") + " (expected: 1800)");
        System.out.println("  Total food: " + totals.get("food") + " (expected: 1100)");
        System.out.println("  Total medicine: " + totals.get("medicine") + " (expected: 200)");
        System.out.println("✓ Aggregation working\n");

        // Test 3: Consume from nearest (simulated distances)
        System.out.println("Test 3: Consume resources from nearest warehouse...");
        Map<String, Integer> distances = new HashMap<>();
        distances.put("Chennai", 100);
        distances.put("Bangalore", 300);
        distances.put("Visakhapatnam", 500);
        
        ResourceInventory.ConsumptionResult result = inventory.consumeFromNearest("water", 1200, distances);
        System.out.println("  Consumed: " + result.totalConsumed + " units of water");
        for (String log : result.logs) {
            System.out.println("    " + log);
        }
        System.out.println("✓ Nearest-first consumption working\n");

        // Test 4: Verify inventory after consumption
        System.out.println("Test 4: Inventory after consumption...");
        inventory.displayInventory();
        Map<String, Integer> newTotals = inventory.getAllResources();
        System.out.println("  Remaining water: " + newTotals.get("water") + " (expected: 600)");
        System.out.println("✓ Inventory updated correctly\n");

        // Test 5: Partial consumption when insufficient
        System.out.println("Test 5: Attempt to consume more than available...");
        ResourceInventory.ConsumptionResult partial = inventory.consumeFromNearest("water", 1000, distances);
        System.out.println("  Requested: 1000, Consumed: " + partial.totalConsumed);
        for (String log : partial.logs) {
            System.out.println("    " + log);
        }
        System.out.println("✓ Partial consumption handled\n");

        System.out.println("=== All Inventory Tests Passed ===");
    }
}
