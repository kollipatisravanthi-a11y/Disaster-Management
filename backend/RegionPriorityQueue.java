package backend;

import java.util.*;

public class RegionPriorityQueue {

    public static class Region {
        public String name;
        public int severity; // higher = more critical

        public Region(String name, int severity) {
            this.name = name;
            this.severity = severity;
        }
    }

    private PriorityQueue<Region> pq;

    public RegionPriorityQueue() {
        pq = new PriorityQueue<>(
                (a, b) -> b.severity - a.severity);
    }

    // get all regions (for display only - converts to list)
    public List<Region> getRegions() {
        List<Region> list = new ArrayList<>(pq);
        list.sort((a, b) -> b.severity - a.severity);
        return list;
    }

    // add region with urgency
    public void addRegion(String name, int severity) {
        pq.offer(new Region(name, severity));
    }

    // get most critical region
    public Region getNextCriticalRegion() {
        if (pq.isEmpty())
            return null;
        return pq.poll();
    }

    // check if empty
    public boolean isEmpty() {
        return pq.isEmpty();
    }
}
