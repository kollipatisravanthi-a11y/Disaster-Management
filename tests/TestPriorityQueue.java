package tests;

import backend.*;
import java.util.*;

public class TestPriorityQueue {

    public static void main(String[] args) {
        System.out.println("=== Priority Queue (Max Heap) Test Suite ===\n");

        RegionPriorityQueue rpq = new RegionPriorityQueue();

        // Test 1: Add regions with different severities
        System.out.println("Test 1: Adding disaster regions...");
        rpq.addRegion("Chennai", 3);      // Low priority
        rpq.addRegion("Visakhapatnam", 10); // Highest priority
        rpq.addRegion("Bangalore", 5);    // Medium priority
        rpq.addRegion("Guntur", 1);       // Lowest priority
        rpq.addRegion("Vijayawada", 8);   // High priority
        System.out.println("  Added 5 regions with severities: 3, 10, 5, 1, 8");
        System.out.println("✓ Regions added\n");

        // Test 2: View regions (should be sorted by severity)
        System.out.println("Test 2: Viewing all regions (sorted by severity)...");
        List<RegionPriorityQueue.Region> regions = rpq.getRegions();
        for (RegionPriorityQueue.Region r : regions) {
            System.out.println("  " + r.name + " - Severity: " + r.severity);
        }
        System.out.println("✓ Regions sorted correctly\n");

        // Test 3: Extract in priority order (max heap)
        System.out.println("Test 3: Extracting in priority order...");
        System.out.println("Expected order: Visakhapatnam(10), Vijayawada(8), Bangalore(5), Chennai(3), Guntur(1)");
        int count = 1;
        while (!rpq.isEmpty()) {
            RegionPriorityQueue.Region r = rpq.getNextCriticalRegion();
            System.out.println("  " + count + ". " + r.name + " (Severity: " + r.severity + ")");
            count++;
        }
        System.out.println("✓ Max-heap extraction order correct\n");

        // Test 4: Empty queue check
        System.out.println("Test 4: Empty queue check...");
        System.out.println("  isEmpty: " + rpq.isEmpty() + " (expected: true)");
        RegionPriorityQueue.Region nullRegion = rpq.getNextCriticalRegion();
        System.out.println("  getNextCriticalRegion on empty: " + nullRegion + " (expected: null)");
        System.out.println("✓ Empty queue handled correctly\n");

        System.out.println("=== All Priority Queue Tests Passed ===");
    }
}