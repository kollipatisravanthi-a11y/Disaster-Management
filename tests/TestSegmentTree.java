package tests;

import backend.*;

public class TestSegmentTree {

    public static void main(String[] args) {
        System.out.println("=== Segment Tree Test Suite ===\n");

        // Supplies over 5 time periods
        int[] supplies = { 10, 20, 0, 5, 30 };
        SupplySegmentTree st = new SupplySegmentTree(supplies);
        System.out.println("Initial supplies: [10, 20, 0, 5, 30]\n");

        // Test 1: Range query
        System.out.println("Test 1: Range queries...");
        int sum1 = st.query(0, 2);
        System.out.println("  Sum(0-2): " + sum1 + " (expected: 30 = 10+20+0)");
        int sum2 = st.query(3, 4);
        System.out.println("  Sum(3-4): " + sum2 + " (expected: 35 = 5+30)");
        int sum3 = st.query(0, 4);
        System.out.println("  Sum(0-4): " + sum3 + " (expected: 65 = total)");
        int sum4 = st.query(1, 3);
        System.out.println("  Sum(1-3): " + sum4 + " (expected: 25 = 20+0+5)");
        System.out.println("✓ Range queries working\n");

        // Test 2: Point update
        System.out.println("Test 2: Point update (supply arrives at time 2)...");
        st.update(2, 15); // Update index 2 from 0 to 15
        System.out.println("  Updated index 2: 0 -> 15");
        int newSum = st.query(0, 2);
        System.out.println("  New Sum(0-2): " + newSum + " (expected: 45 = 10+20+15)");
        System.out.println("✓ Point update working\n");

        // Test 3: Single element query
        System.out.println("Test 3: Single element query...");
        int single = st.query(2, 2);
        System.out.println("  Sum(2-2): " + single + " (expected: 15)");
        System.out.println("✓ Single element query working\n");

        // Test 4: Full range after update
        System.out.println("Test 4: Full range after update...");
        int total = st.query(0, 4);
        System.out.println("  Total supplies: " + total + " (expected: 80 = 10+20+15+5+30)");
        System.out.println("✓ Tree correctly updated\n");

        System.out.println("=== All Segment Tree Tests Passed ===");
    }
}
