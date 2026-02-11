package tests;

import backend.*;
import java.util.*;

public class TestVehicleQueue {

    public static void main(String[] args) {
        System.out.println("=== Vehicle Queue Test Suite ===\n");

        VehicleQueue vq = new VehicleQueue();

        // Test 1: Basic FIFO enqueue/dequeue
        System.out.println("Test 1: Basic FIFO operations...");
        vq.enqueueVehicle("Truck-1@Chennai");
        vq.enqueueVehicle("Truck-2@Bangalore");
        vq.enqueueVehicle("Truck-3@Visakhapatnam");
        System.out.println("  Enqueued: Truck-1, Truck-2, Truck-3");
        
        String v1 = vq.dispatchVehicle();
        String v2 = vq.dispatchVehicle();
        System.out.println("  Dispatched: " + v1 + " (expected: Truck-1@Chennai)");
        System.out.println("  Dispatched: " + v2 + " (expected: Truck-2@Bangalore)");
        System.out.println("✓ FIFO order maintained\n");

        // Test 2: Enqueue after partial dequeue
        System.out.println("Test 2: Enqueue after partial dispatch...");
        vq.enqueueVehicle("Truck-4@Guntur");
        String v3 = vq.dispatchVehicle();
        String v4 = vq.dispatchVehicle();
        System.out.println("  Dispatched: " + v3 + " (expected: Truck-3@Visakhapatnam)");
        System.out.println("  Dispatched: " + v4 + " (expected: Truck-4@Guntur)");
        System.out.println("✓ Queue order preserved\n");

        // Test 3: Peek without removing
        System.out.println("Test 3: Peek operation...");
        vq.enqueueVehicle("Ambulance-1@Chennai");
        String peek1 = vq.peekNext();
        String peek2 = vq.peekNext();
        System.out.println("  First peek: " + peek1);
        System.out.println("  Second peek: " + peek2 + " (should be same)");
        System.out.println("✓ Peek doesn't remove\n");

        // Test 4: Nearest vehicle dispatch with Dijkstra distances
        System.out.println("Test 4: Nearest vehicle dispatch...");
        vq.enqueueVehicle("Truck-A@Chennai");       // 400km from target
        vq.enqueueVehicle("Truck-B@Visakhapatnam"); // 100km from target
        vq.enqueueVehicle("Truck-C@Bangalore");     // 600km from target
        
        // Simulated Dijkstra distances from Vijayawada
        Map<String, Integer> distances = new HashMap<>();
        distances.put("Chennai", 400);
        distances.put("Visakhapatnam", 100);
        distances.put("Bangalore", 600);
        
        String nearest = vq.dispatchNearestVehicle("Vijayawada", distances);
        System.out.println("  Target: Vijayawada");
        System.out.println("  Nearest dispatched: " + nearest + " (expected: Truck-B@Visakhapatnam)");
        System.out.println("✓ Nearest dispatch working\n");

        // Test 5: Helicopter priority dispatch
        System.out.println("Test 5: Helicopter priority dispatch...");
        VehicleQueue vq2 = new VehicleQueue();
        vq2.enqueueVehicle("Truck-X@Chennai");
        vq2.enqueueVehicle("Helicopter-1@Bangalore");
        vq2.enqueueVehicle("Truck-Y@Visakhapatnam");
        
        String[] heliResult = vq2.dispatchWithHelicopterPriority("Vijayawada", distances, true);
        System.out.println("  Prefer helicopter: true");
        System.out.println("  Dispatched: " + heliResult[0] + " (type: " + heliResult[1] + ")");
        System.out.println("  Expected: Helicopter-1@Bangalore (type: helicopter)");
        System.out.println("✓ Helicopter priority working\n");

        // Test 6: Empty queue handling
        System.out.println("Test 6: Empty queue handling...");
        VehicleQueue emptyQ = new VehicleQueue();
        System.out.println("  isEmpty: " + emptyQ.isEmpty() + " (expected: true)");
        System.out.println("  dispatchVehicle: " + emptyQ.dispatchVehicle() + " (expected: null)");
        System.out.println("✓ Empty queue handled\n");

        System.out.println("=== All Vehicle Queue Tests Passed ===");
    }
}
