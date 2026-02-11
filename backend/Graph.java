package backend;

import java.util.*;

public class Graph {

    public static class Edge {
        public String destination;
        public int distance;

        public Edge(String destination, int distance) {
            this.destination = destination;
            this.distance = distance;
        }
    }

    private Map<String, List<Edge>> adjList;
    private Set<String> blockedRoads; // Stores "city1|city2" pairs

    public Graph() {
        adjList = new HashMap<>();
        blockedRoads = new HashSet<>();
    }

    // Check if a road between two cities is blocked
    private boolean isBlocked(String city1, String city2) {
        String key1 = city1 + "|" + city2;
        String key2 = city2 + "|" + city1;
        return blockedRoads.contains(key1) || blockedRoads.contains(key2);
    }

    // Block a road between two cities
    public void blockRoad(String city1, String city2) {
        String key = city1 + "|" + city2;
        blockedRoads.add(key);
    }

    // Unblock a road between two cities
    public void unblockRoad(String city1, String city2) {
        blockedRoads.remove(city1 + "|" + city2);
        blockedRoads.remove(city2 + "|" + city1);
    }

    // Get all blocked roads for API
    public List<String[]> getBlockedRoads() {
        List<String[]> result = new ArrayList<>();
        for (String road : blockedRoads) {
            String[] parts = road.split("\\|");
            result.add(parts);
        }
        return result;
    }

    // add a region (node)
    public void addRegion(String region) {
        adjList.putIfAbsent(region, new ArrayList<>());
    }

    // get graph data
    public Map<String, List<String>> getAdjList() {
        Map<String, List<String>> simpleAdj = new HashMap<>();
        for (String node : adjList.keySet()) {
            List<String> neighbors = new ArrayList<>();
            for (Edge e : adjList.get(node)) {
                neighbors.add(e.destination);
            }
            simpleAdj.put(node, neighbors);
        }
        return simpleAdj;
    }

    // add a road (edge) - undirected
    public void addRoad(String r1, String r2, int distance) {
        addRegion(r1);
        addRegion(r2);

        adjList.get(r1).add(new Edge(r2, distance));
        adjList.get(r2).add(new Edge(r1, distance));
    }

    // Dijkstra's Algorithm for shortest paths from startNode
    public Map<String, Integer> getShortestDistances(String startNode) {
        Map<String, Integer> distances = new HashMap<>();
        PriorityQueue<NodeDistance> pq = new PriorityQueue<>(Comparator.comparingInt(nd -> nd.distance));

        for (String node : adjList.keySet()) {
            distances.put(node, Integer.MAX_VALUE);
        }

        if (!adjList.containsKey(startNode)) return distances;

        distances.put(startNode, 0);
        pq.add(new NodeDistance(startNode, 0));

        while (!pq.isEmpty()) {
            NodeDistance current = pq.poll();

            if (current.distance > distances.get(current.node)) continue;

            for (Edge edge : adjList.getOrDefault(current.node, new ArrayList<>())) {
                // Skip blocked roads
                if (isBlocked(current.node, edge.destination)) continue;
                
                int newDist = distances.get(current.node) + edge.distance;
                if (newDist < distances.get(edge.destination)) {
                    distances.put(edge.destination, newDist);
                    pq.add(new NodeDistance(edge.destination, newDist));
                }
            }
        }
        return distances;
    }

    // Dijkstra's Algorithm to get actual path from startNode to endNode
    public List<String> getShortestPath(String startNode, String endNode) {
        Map<String, Integer> distances = new HashMap<>();
        Map<String, String> previous = new HashMap<>(); // Track path
        PriorityQueue<NodeDistance> pq = new PriorityQueue<>(Comparator.comparingInt(nd -> nd.distance));

        for (String node : adjList.keySet()) {
            distances.put(node, Integer.MAX_VALUE);
            previous.put(node, null);
        }

        if (!adjList.containsKey(startNode)) return new ArrayList<>();

        distances.put(startNode, 0);
        pq.add(new NodeDistance(startNode, 0));

        while (!pq.isEmpty()) {
            NodeDistance current = pq.poll();

            if (current.node.equals(endNode)) break; // Found target

            if (current.distance > distances.get(current.node)) continue;

            for (Edge edge : adjList.getOrDefault(current.node, new ArrayList<>())) {
                // Skip blocked roads
                if (isBlocked(current.node, edge.destination)) continue;
                
                int newDist = distances.get(current.node) + edge.distance;
                if (newDist < distances.get(edge.destination)) {
                    distances.put(edge.destination, newDist);
                    previous.put(edge.destination, current.node);
                    pq.add(new NodeDistance(edge.destination, newDist));
                }
            }
        }

        // Reconstruct path from endNode to startNode
        List<String> path = new ArrayList<>();
        String current = endNode;
        while (current != null) {
            path.add(0, current); // Add to front
            current = previous.get(current);
        }

        // If path doesn't start with startNode, there's no valid path
        if (path.isEmpty() || !path.get(0).equals(startNode)) {
            return new ArrayList<>();
        }

        return path;
    }

    private static class NodeDistance {
        String node;
        int distance;

        NodeDistance(String node, int distance) {
            this.node = node;
            this.distance = distance;
        }
    }

    // display graph
    public void display() {
        for (String region : adjList.keySet()) {
            System.out.print(region + " -> ");
            for (Edge e : adjList.get(region)) {
                System.out.print(e.destination + "(" + e.distance + "km) ");
            }
            System.out.println();
        }
    }
}
