# 🚨 Disaster Relief Management System

A real-time disaster relief coordination system for South India built with **Java** and **Data Structures & Algorithms**. This system optimizes emergency response through intelligent vehicle dispatch, resource allocation, and route optimization across 12 cities.

![Java](https://img.shields.io/badge/Java-8+-orange)
![License](https://img.shields.io/badge/License-MIT-blue)
![Status](https://img.shields.io/badge/Status-Active-green)

## 📋 Table of Contents

- [Features](#-features)
- [Data Structures Used](#-data-structures-used)
- [System Architecture](#-system-architecture)
- [Installation](#-installation)
- [Usage](#-usage)
- [API Endpoints](#-api-endpoints)
- [City Coverage](#-city-coverage)
- [Screenshots](#-screenshots)
- [Testing](#-testing)
- [Algorithm Complexity](#-algorithm-complexity)
- [Future Enhancements](#-future-enhancements)

## ✨ Features

### Intelligent Dispatch System
- **Dijkstra-based routing** - Finds optimal path using actual road distances, not straight-line
- **Helicopter priority** - Severity ≥7 or isolated areas get helicopter dispatch first
- **Dynamic road blocking** - Avoid flooded or debris-blocked roads in real-time
- **Nearest resource consumption** - Takes supplies from closest warehouses first

### Real-time Visualization
- **Interactive Leaflet.js map** - South India cities with live markers
- **Animated route display** - Shows vehicle → resource → disaster paths with waypoints
- **Priority heap visualization** - Visual representation of disaster queue
- **Live system logs** - Timestamped operation tracking

### Auto-Dispatch
- Runs every **6 seconds** automatically
- Triggers when: active disasters + available resources + idle vehicles
- Intelligent prioritization based on severity and city importance

## 🔧 Data Structures Used

| Data Structure | File | Purpose | Time Complexity |
|----------------|------|---------|-----------------|
| **Graph (Dijkstra)** | `Graph.java` | Road network & shortest paths | O((V+E) log V) |
| **Max-Heap** | `RegionPriorityQueue.java` | Prioritize disasters by severity | O(log n) |
| **Segment Tree** | `SupplySegmentTree.java` | Track supplies over time intervals | O(log n) |
| **Queue (FIFO)** | `VehicleQueue.java` | Manage vehicle dispatch order | O(n) |
| **HashMap** | `ResourceInventory.java` | Location-based resource tracking | O(1) avg |

### Graph Implementation
```java
// Dijkstra's Algorithm for shortest path
public Map<String, Integer> getShortestDistances(String startNode) {
    // Uses PriorityQueue for efficient min-distance extraction
    // Skips blocked roads dynamically
}

// Get actual path with intermediate cities
public List<String> getShortestPath(String from, String to) {
    // Returns: ["CityA", "CityB", "CityC"]
}
```

### Priority Queue (Max-Heap)
```java
// Higher severity = higher priority
pq = new PriorityQueue<>((a, b) -> b.severity - a.severity);

// Extract most critical disaster
public Region getNextCriticalRegion() {
    return pq.poll();
}
```

### Segment Tree
```java
// Query total supply between time l and r
public int query(int l, int r) {
    return queryUtil(0, 0, n - 1, l, r);
}

// Update supply at specific time index
public void update(int index, int value) {
    updateUtil(0, 0, n - 1, index, value);
}
```

## 🏗 System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                   Frontend (Leaflet.js + JS)                │
│  ┌─────────┐  ┌──────────┐  ┌──────────┐  ┌─────────────┐  │
│  │Dashboard│  │Disasters │  │Resources │  │  Vehicles   │  │
│  │  (Map)  │  │ Reports  │  │  View    │  │    View     │  │
│  └────┬────┘  └────┬─────┘  └────┬─────┘  └──────┬──────┘  │
└───────┼────────────┼─────────────┼───────────────┼──────────┘
        │            │             │               │
        └────────────┴──────┬──────┴───────────────┘
                            │ HTTP REST API (Port 8000)
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                    ReliefServer.java                        │
│  /api/state  /api/disaster  /api/resource  /api/dispatch   │
└───────────────────────────┬─────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────┐
│               DisasterReliefSystem.java                     │
│  ┌────────┐  ┌──────────────┐  ┌─────────────────────────┐ │
│  │ Graph  │  │ PriorityQueue│  │    ResourceInventory    │ │
│  │(Roads) │  │  (Disasters) │  │    (Warehouses)         │ │
│  └────────┘  └──────────────┘  └─────────────────────────┘ │
│  ┌────────────────┐  ┌──────────────────────────────────┐  │
│  │  VehicleQueue  │  │      SupplySegmentTree           │  │
│  └────────────────┘  └──────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## 🚀 Installation

### Prerequisites
- Java 8 or higher
- Web browser (Chrome, Firefox, Edge)

### Steps

```bash
# Clone the repository
git clone https://github.com/kollipatisravanthi-a11y/Disaster-Management.git
cd Disaster-Management

# Compile the project
javac -source 1.8 -target 1.8 backend/*.java server/*.java

# Run the server
java -cp . server.ReliefServer
```

The server will start at `http://localhost:8000`

## 📖 Usage

1. **Open Dashboard** - Navigate to `http://localhost:8000`
2. **Load Demo Data** - Click "Load Demo Data" button for sample disasters/resources
3. **Report Disaster** - Select city, type, and severity (1-10)
4. **Add Resources** - Stock warehouses with supplies
5. **Add Vehicles** - Register trucks, ambulances, helicopters
6. **Watch Auto-Dispatch** - System automatically dispatches every 6 seconds
7. **View Routes** - See animated paths on the map

### Blocking Roads
```javascript
// Via API
POST /api/road/block
{ "city1": "Chennai", "city2": "Bangalore" }

// Dijkstra will automatically avoid blocked roads
```

## 🔌 API Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/state` | GET | Get full system state (disasters, resources, vehicles, logs) |
| `/api/disaster` | POST | Report new disaster `{type, location, severity}` |
| `/api/resource` | POST | Add resources `{name, quantity, location}` |
| `/api/vehicle` | POST | Add vehicles `{count, location, type}` |
| `/api/dispatch` | POST | Trigger manual dispatch |
| `/api/road/block` | POST | Block a road `{city1, city2}` |
| `/api/road/unblock` | POST | Unblock a road `{city1, city2}` |
| `/api/reset` | POST | Reset entire system |
| `/api/reset-demo` | POST | Load demo data |

## 🗺 City Coverage

### 12 South Indian Cities

| State | Cities |
|-------|--------|
| **Andhra Pradesh** | Visakhapatnam, Vijayawada, Tirupati, Guntur |
| **Karnataka** | Bangalore, Mysore, Hubli, Mangalore |
| **Tamil Nadu** | Chennai, Coimbatore, Madurai, Salem |

### Road Network
Cities are connected with weighted edges representing actual road distances in kilometers.

## 📸 Screenshots

### Dashboard with Live Map
- Interactive Leaflet.js map showing all 12 cities
- Red markers for active disasters
- Blue markers for vehicles
- Green markers for resources
- Animated route lines

### Priority Heap Visualization
- Visual display of disaster queue
- Higher severity disasters shown at top
- Real-time updates as disasters are resolved

## 🧪 Testing

Run the test suite:

```bash
# Compile tests
javac -cp . tests/*.java

# Run individual tests
java -cp . tests.TestGraph
java -cp . tests.TestPriorityQueue
java -cp . tests.TestSegmentTree
java -cp . tests.TestVehicleQueue
java -cp . tests.TestInventory
java -cp . tests.TestNearestDispatch
```

### Test Coverage

| Test File | What It Tests |
|-----------|---------------|
| `TestGraph.java` | Dijkstra algorithm, path finding, road blocking/unblocking |
| `TestPriorityQueue.java` | Max-heap extraction order, severity prioritization |
| `TestSegmentTree.java` | Range queries, point updates |
| `TestVehicleQueue.java` | FIFO dispatch, nearest vehicle, helicopter priority |
| `TestInventory.java` | Location-based inventory, nearest consumption |
| `TestNearestDispatch.java` | Full integration dispatch test |

## ⚡ Algorithm Complexity

| Operation | Data Structure | Time | Space |
|-----------|----------------|------|-------|
| Find shortest path | Graph (Dijkstra) | O((V+E) log V) | O(V) |
| Get highest priority disaster | Max-Heap | O(log n) | O(n) |
| Query supply range | Segment Tree | O(log n) | O(n) |
| Update supply point | Segment Tree | O(log n) | O(1) |
| Dispatch nearest vehicle | Queue + Graph | O(n × Dijkstra) | O(V) |
| Consume nearest resources | HashMap + Sort | O(n log n) | O(n) |

## 🔮 Future Enhancements

- [ ] Real-time traffic data integration
- [ ] Multiple resource types with different priorities
- [ ] Vehicle capacity constraints
- [ ] Historical analytics dashboard
- [ ] Mobile app for field responders
- [ ] Predictive disaster modeling using ML
- [ ] Multi-language support
- [ ] SMS/Email alerts

## 📁 Project Structure

```
DSA_PROJECT/
├── backend/
│   ├── CityCoords.java         # City coordinates for Haversine
│   ├── DisasterReliefSystem.java # Main system orchestrator
│   ├── Graph.java              # Dijkstra & road network
│   ├── RegionPriorityQueue.java # Max-heap for disasters
│   ├── ResourceInventory.java  # Location-based inventory
│   ├── SupplySegmentTree.java  # Segment tree for supplies
│   └── VehicleQueue.java       # Vehicle dispatch queue
├── frontend/
│   ├── index.html              # Main UI
│   ├── script.js               # Frontend logic
│   └── style.css               # Styling
├── server/
│   └── ReliefServer.java       # HTTP server & API
├── tests/
│   ├── TestGraph.java
│   ├── TestInventory.java
│   ├── TestNearestDispatch.java
│   ├── TestPriorityQueue.java
│   ├── TestSegmentTree.java
│   └── TestVehicleQueue.java
└── README.md
```

## 👨‍💻 Author

**Kollipati Sravanthi**

## 📄 License

This project is licensed under the MIT License.

---

⭐ Star this repository if you found it helpful!
