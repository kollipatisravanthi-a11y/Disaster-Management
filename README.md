# Disaster Management System

A comprehensive disaster management system that tracks severity information of affected places, manages vehicle resources, and handles route planning for disaster response operations.

## Features

### 1. Place Severity Tracking
- Track multiple locations with severity levels (LOW, MEDIUM, HIGH, CRITICAL)
- Store location coordinates (latitude/longitude)
- Monitor population affected
- Timestamp-based severity updates
- Query places by severity level

### 2. Vehicle Management
- Support for multiple vehicle types:
  - Ambulance
  - Fire Truck
  - Rescue Vehicle
  - Supply Truck
  - Helicopter
- Track vehicle status (Available, In Use, Maintenance)
- Vehicle capacity management
- Assignment and release operations
- Filter vehicles by type and availability

### 3. Route Management
- Track routes between locations
- Distance and estimated time information
- Road condition monitoring
- Route accessibility status
- Update route accessibility in real-time
- Query routes by start/end location

## Installation

### Prerequisites
- Python 3.7 or higher

### Setup
```bash
# Clone the repository
git clone https://github.com/kollipatisravanthi-a11y/Disaster-Management.git
cd Disaster-Management

# No additional dependencies needed - uses Python standard library only
```

## Usage

### Running the Demo
```bash
python disaster_management.py
```

The demo will:
1. Create sample places with different severity levels
2. Register various types of vehicles
3. Define routes between locations
4. Demonstrate system operations
5. Generate a comprehensive summary report

### Using as a Module

```python
from disaster_management import (
    DisasterManagementSystem,
    Place, Vehicle, Route,
    SeverityLevel, VehicleType, VehicleStatus
)
from datetime import datetime

# Initialize the system
dms = DisasterManagementSystem()

# Add a place with severity information
place = Place(
    name="City Center",
    latitude=40.7128,
    longitude=-74.0060,
    severity=SeverityLevel.HIGH,
    population=100000,
    description="Earthquake damage",
    timestamp=datetime.now()
)
dms.add_place(place)

# Add a vehicle
vehicle = Vehicle(
    vehicle_id="AMB-001",
    vehicle_type=VehicleType.AMBULANCE,
    capacity=4,
    status=VehicleStatus.AVAILABLE
)
dms.add_vehicle(vehicle)

# Add a route
route = Route(
    route_id="R-001",
    start_location="Base Station",
    end_location="City Center",
    distance_km=10.5,
    estimated_time_minutes=15,
    road_condition="Good",
    is_accessible=True
)
dms.add_route(route)

# Query critical places
critical_places = dms.get_critical_places()

# Get available vehicles
available_vehicles = dms.get_available_vehicles()

# Assign vehicle to route
dms.assign_vehicle("AMB-001", "R-001", "City Center")

# Generate summary
dms.generate_summary()
```

## API Reference

### Classes

#### DisasterManagementSystem
Main system class for managing disaster response.

**Methods:**
- `add_place(place: Place)` - Add a place with severity information
- `get_place(name: str)` - Get place by name
- `update_severity(place_name: str, new_severity: SeverityLevel)` - Update place severity
- `get_places_by_severity(severity: SeverityLevel)` - Get places by severity level
- `get_critical_places()` - Get all critical severity places
- `add_vehicle(vehicle: Vehicle)` - Add a vehicle
- `get_vehicle(vehicle_id: str)` - Get vehicle by ID
- `get_available_vehicles()` - Get all available vehicles
- `get_vehicles_by_type(vehicle_type: VehicleType)` - Get vehicles by type
- `assign_vehicle(vehicle_id: str, route_id: str, location: str)` - Assign vehicle to route
- `release_vehicle(vehicle_id: str)` - Release vehicle from assignment
- `add_route(route: Route)` - Add a route
- `get_route(route_id: str)` - Get route by ID
- `get_routes_from_location(location: str)` - Get routes from a location
- `get_routes_to_location(location: str)` - Get routes to a location
- `get_accessible_routes()` - Get all accessible routes
- `update_route_accessibility(route_id: str, is_accessible: bool)` - Update route status
- `generate_summary()` - Generate system summary report

#### Place
Represents a location with severity information.

**Attributes:**
- `name: str` - Place name
- `latitude: float` - Latitude coordinate
- `longitude: float` - Longitude coordinate
- `severity: SeverityLevel` - Severity level
- `population: int` - Affected population
- `description: str` - Description of situation
- `timestamp: datetime` - Last update timestamp

#### Vehicle
Represents a disaster response vehicle.

**Attributes:**
- `vehicle_id: str` - Unique vehicle identifier
- `vehicle_type: VehicleType` - Type of vehicle
- `capacity: int` - Passenger/cargo capacity
- `status: VehicleStatus` - Current status
- `current_location: str` - Current location (optional)
- `assigned_route: str` - Assigned route ID (optional)

#### Route
Represents a route between locations.

**Attributes:**
- `route_id: str` - Unique route identifier
- `start_location: str` - Starting location
- `end_location: str` - Destination location
- `distance_km: float` - Distance in kilometers
- `estimated_time_minutes: int` - Estimated travel time
- `road_condition: str` - Road condition description
- `is_accessible: bool` - Whether route is accessible

### Enums

#### SeverityLevel
- `LOW` - Low severity (1)
- `MEDIUM` - Medium severity (2)
- `HIGH` - High severity (3)
- `CRITICAL` - Critical severity (4)

#### VehicleType
- `AMBULANCE` - Medical emergency vehicle
- `FIRE_TRUCK` - Fire fighting vehicle
- `RESCUE_VEHICLE` - General rescue vehicle
- `SUPPLY_TRUCK` - Supply transportation
- `HELICOPTER` - Air rescue/transport

#### VehicleStatus
- `AVAILABLE` - Vehicle ready for assignment
- `IN_USE` - Vehicle currently assigned
- `MAINTENANCE` - Vehicle under maintenance

## Example Output

```
=== All Places ===
Place: Downtown Area | Severity: CRITICAL | Population: 50000 | Coordinates: (40.7128, -74.006)
Place: Suburban Zone | Severity: MEDIUM | Population: 20000 | Coordinates: (40.7589, -73.9851)
Place: Rural Area | Severity: LOW | Population: 5000 | Coordinates: (40.6782, -73.9442)

=== All Vehicles ===
Vehicle ID: AMB-001 | Type: Ambulance | Status: Available | Capacity: 4
Vehicle ID: FIRE-001 | Type: Fire Truck | Status: Available | Capacity: 8
Vehicle ID: RESCUE-001 | Type: Rescue Vehicle | Status: Available | Capacity: 12

=== All Routes ===
Route ID: R-001 | Base Station -> Downtown Area | Distance: 15.5km | Time: 25min
Route ID: R-002 | Fire Station -> Suburban Zone | Distance: 8.3km | Time: 15min
Route ID: R-003 | Central Hub -> Rural Area | Distance: 22.0km | Time: 35min

==================================================
DISASTER MANAGEMENT SYSTEM SUMMARY
==================================================
Total Places: 3
  - LOW: 1
  - MEDIUM: 1
  - CRITICAL: 1

Total Vehicles: 3
  - Available: 2
  - In Use: 1

Total Routes: 3
  - Accessible: 2
  - Blocked: 1
==================================================
```

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## License

This project is open source and available for educational and disaster management purposes.