package tests;

import backend.*;
import java.util.*;

public class TestNearestDispatch {
    public static void main(String[] args) {
        System.out.println("=== Nearest Vehicle Dispatch Test Suite ===\n");

        int[] supplies = { 100, 200, 150, 250, 300, 400, 350, 500 };
        DisasterReliefSystem system = new DisasterReliefSystem(supplies);

        // Setup road network (required for Dijkstra)
        System.out.println("Setting up road network...");
        system.addRoad("Visakhapatnam", "Vijayawada", 350);
        system.addRoad("Vijayawada", "Guntur", 80);
        system.addRoad("Vijayawada", "Chennai", 400);
        system.addRoad("Chennai", "Bangalore", 350);
        system.addRoad("Bangalore", "Mysore", 150);
        System.out.println("✓ Roads configured\n");

        // Add resources at warehouses
        System.out.println("Adding resources to warehouses...");
        system.addResources("Visakhapatnam", "water", 2000);
        system.addResources("Chennai", "food", 1500);
        System.out.println("✓ Resources stocked\n");

        // Report disaster
        System.out.println("Test 1: Report disaster at Vijayawada (severity 8)...");
        system.reportDisaster("Vijayawada", 8);
        System.out.println("✓ Disaster reported\n");

        // Add vehicles at different locations
        System.out.println("Test 2: Adding vehicles...");
        system.addVehicle("Truck-101@Visakhapatnam"); // Closer to Vijayawada
        system.addVehicle("Truck-102@Bangalore");     // Farther
        system.addVehicle("Helicopter-301@Chennai");  // Helicopter for emergencies
        System.out.println("  Added Truck-101@Visakhapatnam (350km from Vijayawada)");
        System.out.println("  Added Truck-102@Bangalore (750km from Vijayawada)");
        System.out.println("  Added Helicopter-301@Chennai");
        System.out.println("✓ Vehicles registered\n");

        // Dispatch - should pick Truck-101 (nearest) or Helicopter (if severity >= 7)
        System.out.println("Test 3: Dispatching relief...");
        System.out.println("Expecting: Helicopter-301 (severity 8 >= 7 triggers helicopter priority)");
        System.out.println("------ Dispatch Logs ------");
        List<String> logs = system.dispatchRelief(0);
        for (String log : logs) {
            System.out.println("  " + log);
        }
        System.out.println("---------------------------\n");

        // Second dispatch - helicopter used, should now use nearest ground vehicle
        System.out.println("Test 4: Second dispatch (no more helicopters)...");
        system.reportDisaster("Guntur", 6); // Lower severity
        List<String> logs2 = system.dispatchRelief(1);
        System.out.println("Expected: Ground vehicle (severity 6 < 7)");
        for (String log : logs2) {
            System.out.println("  " + log);
        }
        System.out.println();

        System.out.println("=== All Nearest Dispatch Tests Completed ===");
    }
}
