package backend;

import java.util.*;

public class CityCoords {
    private static final Map<String, double[]> COORDS = new HashMap<>();

    static {
        // Andhra Pradesh
        COORDS.put("Visakhapatnam", new double[]{17.6868, 83.2185});
        COORDS.put("Vijayawada", new double[]{16.5062, 80.6480});
        COORDS.put("Tirupati", new double[]{13.6288, 79.4192});
        COORDS.put("Guntur", new double[]{16.3067, 80.4365});
        
        // Karnataka
        COORDS.put("Bangalore", new double[]{12.9716, 77.5946});
        COORDS.put("Mysore", new double[]{12.2958, 76.6394});
        COORDS.put("Hubli", new double[]{15.3647, 75.1240});
        COORDS.put("Mangalore", new double[]{12.9141, 74.8560});
        
        // Tamil Nadu
        COORDS.put("Chennai", new double[]{13.0827, 80.2707});
        COORDS.put("Coimbatore", new double[]{11.0168, 76.9558});
        COORDS.put("Madurai", new double[]{9.9252, 78.1198});
        COORDS.put("Salem", new double[]{11.6643, 78.1460});
    }

    public static int calculateDistance(String city1, String city2) {
        if (!COORDS.containsKey(city1) || !COORDS.containsKey(city2)) {
            return 9999; 
        }

        double[] c1 = COORDS.get(city1);
        double[] c2 = COORDS.get(city2);

        double earthRadius = 6371;
        double dLat = Math.toRadians(c2[0] - c1[0]);
        double dLon = Math.toRadians(c2[1] - c1[1]);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(c1[0])) * Math.cos(Math.toRadians(c2[0])) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return (int) (earthRadius * c);
    }

    public static Set<String> getSupportedCities() {
        return COORDS.keySet();
    }
}
