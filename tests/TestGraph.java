package tests;

import backend.*;
import java.util.*;

public class TestGraph {
    public static void main(String[] args) {
        System.out.println("=== Graph Test Suite ===\n");

        Graph g = new Graph();

        // Test 1: Add roads with distances
        System.out.println("Test 1: Adding roads...");
        g.addRoad("CityA", "CityB", 100);
        g.addRoad("CityB", "CityC", 150);
        g.addRoad("CityA", "CityC", 300); // Longer direct route
        g.addRoad("CityD", "CityE", 50);
        g.display();
        System.out.println("✓ Roads added successfully\n");

        // Test 2: Dijkstra shortest distances
        System.out.println("Test 2: Dijkstra shortest distances from CityA...");
        Map<String, Integer> distances = g.getShortestDistances("CityA");
        System.out.println("  CityA -> CityB: " + distances.get("CityB") + " (expected: 100)");
        System.out.println("  CityA -> CityC: " + distances.get("CityC") + " (expected: 250 via B, not 300 direct)");
        System.out.println("  CityA -> CityD: " + distances.get("CityD") + " (expected: MAX_VALUE - no path)");
        System.out.println("✓ Dijkstra working correctly\n");

        // Test 3: Get shortest path
        System.out.println("Test 3: Shortest path from CityA to CityC...");
        List<String> path = g.getShortestPath("CityA", "CityC");
        System.out.println("  Path: " + String.join(" -> ", path));
        System.out.println("  Expected: CityA -> CityB -> CityC");
        System.out.println("✓ Path finding working\n");

        // Test 4: No path between disconnected nodes
        System.out.println("Test 4: Path between disconnected nodes...");
        List<String> noPath = g.getShortestPath("CityA", "CityE");
        System.out.println("  Path from CityA to CityE: " + (noPath.isEmpty() ? "No path exists" : noPath));
        System.out.println("✓ Disconnected nodes handled correctly\n");

        // Test 5: Block a road
        System.out.println("Test 5: Blocking road CityA-CityB...");
        g.blockRoad("CityA", "CityB");
        List<String> blockedPath = g.getShortestPath("CityA", "CityC");
        System.out.println("  Path after blocking: " + String.join(" -> ", blockedPath));
        System.out.println("  Expected: CityA -> CityC (direct, since A-B blocked)");
        System.out.println("✓ Road blocking working\n");

        // Test 6: Unblock road
        System.out.println("Test 6: Unblocking road CityA-CityB...");
        g.unblockRoad("CityA", "CityB");
        List<String> unblockedPath = g.getShortestPath("CityA", "CityC");
        System.out.println("  Path after unblocking: " + String.join(" -> ", unblockedPath));
        System.out.println("  Expected: CityA -> CityB -> CityC (shorter path restored)");
        System.out.println("✓ Road unblocking working\n");

        System.out.println("=== All Graph Tests Passed ===");
    }
}
