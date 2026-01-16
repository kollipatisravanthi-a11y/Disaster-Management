"""
Disaster Management System
Tracks severity of places, vehicles, and routes for disaster response
"""

from enum import Enum
from dataclasses import dataclass
from typing import List, Dict, Optional
from datetime import datetime


class SeverityLevel(Enum):
    """Severity levels for disaster-affected areas"""
    LOW = 1
    MEDIUM = 2
    HIGH = 3
    CRITICAL = 4


class VehicleType(Enum):
    """Types of vehicles available for disaster response"""
    AMBULANCE = "Ambulance"
    FIRE_TRUCK = "Fire Truck"
    RESCUE_VEHICLE = "Rescue Vehicle"
    SUPPLY_TRUCK = "Supply Truck"
    HELICOPTER = "Helicopter"


class VehicleStatus(Enum):
    """Status of vehicles"""
    AVAILABLE = "Available"
    IN_USE = "In Use"
    MAINTENANCE = "Maintenance"


@dataclass
class Place:
    """Represents a location with severity information"""
    name: str
    latitude: float
    longitude: float
    severity: SeverityLevel
    population: int
    description: str
    timestamp: datetime

    def __str__(self):
        return (f"Place: {self.name} | "
                f"Severity: {self.severity.name} | "
                f"Population: {self.population} | "
                f"Coordinates: ({self.latitude}, {self.longitude})")


@dataclass
class Vehicle:
    """Represents a vehicle for disaster response"""
    vehicle_id: str
    vehicle_type: VehicleType
    capacity: int
    status: VehicleStatus
    current_location: Optional[str] = None
    assigned_route: Optional[str] = None

    def __str__(self):
        return (f"Vehicle ID: {self.vehicle_id} | "
                f"Type: {self.vehicle_type.value} | "
                f"Status: {self.status.value} | "
                f"Capacity: {self.capacity}")


@dataclass
class Route:
    """Represents a route between locations"""
    route_id: str
    start_location: str
    end_location: str
    distance_km: float
    estimated_time_minutes: int
    road_condition: str
    is_accessible: bool

    def __str__(self):
        return (f"Route ID: {self.route_id} | "
                f"{self.start_location} -> {self.end_location} | "
                f"Distance: {self.distance_km}km | "
                f"Time: {self.estimated_time_minutes}min | "
                f"Accessible: {self.is_accessible}")


class DisasterManagementSystem:
    """Main system to manage disaster response"""

    def __init__(self):
        self.places: Dict[str, Place] = {}
        self.vehicles: Dict[str, Vehicle] = {}
        self.routes: Dict[str, Route] = {}

    # Place Management
    def add_place(self, place: Place) -> None:
        """Add a place with severity information"""
        self.places[place.name] = place
        print(f"Added place: {place.name} with severity {place.severity.name}")

    def get_place(self, name: str) -> Optional[Place]:
        """Get place information by name"""
        return self.places.get(name)

    def update_severity(self, place_name: str, new_severity: SeverityLevel) -> bool:
        """Update severity level of a place"""
        if place_name in self.places:
            old_severity = self.places[place_name].severity
            self.places[place_name].severity = new_severity
            self.places[place_name].timestamp = datetime.now()
            print(f"Updated {place_name} severity: {old_severity.name} -> {new_severity.name}")
            return True
        return False

    def get_places_by_severity(self, severity: SeverityLevel) -> List[Place]:
        """Get all places with specified severity level"""
        return [place for place in self.places.values() if place.severity == severity]

    def get_critical_places(self) -> List[Place]:
        """Get all critical severity places"""
        return self.get_places_by_severity(SeverityLevel.CRITICAL)

    # Vehicle Management
    def add_vehicle(self, vehicle: Vehicle) -> None:
        """Add a vehicle to the system"""
        self.vehicles[vehicle.vehicle_id] = vehicle
        print(f"Added vehicle: {vehicle.vehicle_id} ({vehicle.vehicle_type.value})")

    def get_vehicle(self, vehicle_id: str) -> Optional[Vehicle]:
        """Get vehicle information by ID"""
        return self.vehicles.get(vehicle_id)

    def get_available_vehicles(self) -> List[Vehicle]:
        """Get all available vehicles"""
        return [v for v in self.vehicles.values() if v.status == VehicleStatus.AVAILABLE]

    def get_vehicles_by_type(self, vehicle_type: VehicleType) -> List[Vehicle]:
        """Get all vehicles of a specific type"""
        return [v for v in self.vehicles.values() if v.vehicle_type == vehicle_type]

    def assign_vehicle(self, vehicle_id: str, route_id: str, location: str) -> bool:
        """Assign a vehicle to a route
        
        Validates that both vehicle and route exist, vehicle is available,
        and route is accessible before assignment.
        
        Returns:
            True if assignment successful, False otherwise
        """
        if vehicle_id not in self.vehicles:
            print(f"Error: Vehicle {vehicle_id} not found")
            return False
        if route_id not in self.routes:
            print(f"Error: Route {route_id} not found")
            return False
            
        vehicle = self.vehicles[vehicle_id]
        route = self.routes[route_id]
        
        if vehicle.status != VehicleStatus.AVAILABLE:
            print(f"Error: Vehicle {vehicle_id} is not available (status: {vehicle.status.value})")
            return False
        
        if not route.is_accessible:
            print(f"Error: Route {route_id} is not accessible (blocked)")
            return False
            
        vehicle.status = VehicleStatus.IN_USE
        vehicle.assigned_route = route_id
        vehicle.current_location = location
        print(f"Assigned vehicle {vehicle_id} to route {route_id}")
        return True

    def release_vehicle(self, vehicle_id: str) -> bool:
        """Release a vehicle from its assignment
        
        Only releases vehicles that are currently IN_USE.
        Vehicles in MAINTENANCE status remain in that status.
        
        Returns:
            True if release successful, False otherwise
        """
        if vehicle_id not in self.vehicles:
            print(f"Error: Vehicle {vehicle_id} not found")
            return False
            
        vehicle = self.vehicles[vehicle_id]
        if vehicle.status == VehicleStatus.IN_USE:
            vehicle.status = VehicleStatus.AVAILABLE
            vehicle.assigned_route = None
            print(f"Released vehicle {vehicle_id}")
            return True
        else:
            print(f"Warning: Vehicle {vehicle_id} is not in use (status: {vehicle.status.value})")
            return False

    # Route Management
    def add_route(self, route: Route) -> None:
        """Add a route to the system"""
        self.routes[route.route_id] = route
        print(f"Added route: {route.route_id} ({route.start_location} -> {route.end_location})")

    def get_route(self, route_id: str) -> Optional[Route]:
        """Get route information by ID"""
        return self.routes.get(route_id)

    def get_routes_from_location(self, location: str) -> List[Route]:
        """Get all routes starting from a location"""
        return [r for r in self.routes.values() if r.start_location == location]

    def get_routes_to_location(self, location: str) -> List[Route]:
        """Get all routes leading to a location"""
        return [r for r in self.routes.values() if r.end_location == location]

    def get_accessible_routes(self) -> List[Route]:
        """Get all accessible routes"""
        return [r for r in self.routes.values() if r.is_accessible]

    def update_route_accessibility(self, route_id: str, is_accessible: bool) -> bool:
        """Update route accessibility status
        
        If a route becomes inaccessible, prints a warning about vehicles
        currently assigned to that route.
        
        Returns:
            True if update successful, False otherwise
        """
        if route_id not in self.routes:
            print(f"Error: Route {route_id} not found")
            return False
            
        self.routes[route_id].is_accessible = is_accessible
        status = "accessible" if is_accessible else "blocked"
        print(f"Route {route_id} is now {status}")
        
        # Warn about vehicles assigned to this route if it becomes blocked
        if not is_accessible:
            affected_vehicles = [v for v in self.vehicles.values() 
                               if v.assigned_route == route_id]
            if affected_vehicles:
                print(f"WARNING: {len(affected_vehicles)} vehicle(s) currently assigned to this blocked route:")
                for vehicle in affected_vehicles:
                    print(f"  - {vehicle.vehicle_id} ({vehicle.vehicle_type.value})")
        
        return True

    # Reporting and Display
    def display_all_places(self) -> None:
        """Display all places with their severity"""
        if not self.places:
            print("No places registered in the system.")
            return
        print("\n=== All Places ===")
        for place in self.places.values():
            print(place)

    def display_all_vehicles(self) -> None:
        """Display all vehicles"""
        if not self.vehicles:
            print("No vehicles registered in the system.")
            return
        print("\n=== All Vehicles ===")
        for vehicle in self.vehicles.values():
            print(vehicle)

    def display_all_routes(self) -> None:
        """Display all routes"""
        if not self.routes:
            print("No routes registered in the system.")
            return
        print("\n=== All Routes ===")
        for route in self.routes.values():
            print(route)

    def generate_summary(self) -> None:
        """Generate a summary report of the disaster management system"""
        print("\n" + "=" * 50)
        print("DISASTER MANAGEMENT SYSTEM SUMMARY")
        print("=" * 50)
        
        print(f"\nTotal Places: {len(self.places)}")
        for severity in SeverityLevel:
            count = len(self.get_places_by_severity(severity))
            if count > 0:
                print(f"  - {severity.name}: {count}")
        
        # Count vehicle statuses in a single pass for efficiency
        print(f"\nTotal Vehicles: {len(self.vehicles)}")
        vehicle_status_counts = {}
        for vehicle in self.vehicles.values():
            status = vehicle.status
            vehicle_status_counts[status] = vehicle_status_counts.get(status, 0) + 1
        
        print(f"  - Available: {vehicle_status_counts.get(VehicleStatus.AVAILABLE, 0)}")
        print(f"  - In Use: {vehicle_status_counts.get(VehicleStatus.IN_USE, 0)}")
        if VehicleStatus.MAINTENANCE in vehicle_status_counts:
            print(f"  - Maintenance: {vehicle_status_counts.get(VehicleStatus.MAINTENANCE, 0)}")
        
        print(f"\nTotal Routes: {len(self.routes)}")
        accessible = len(self.get_accessible_routes())
        print(f"  - Accessible: {accessible}")
        print(f"  - Blocked: {len(self.routes) - accessible}")
        print("=" * 50)


def main():
    """Demo of the disaster management system"""
    print("Disaster Management System - Demo")
    print("=" * 50)
    
    # Initialize system
    dms = DisasterManagementSystem()
    
    # Add places with severity information
    place1 = Place(
        name="Downtown Area",
        latitude=40.7128,
        longitude=-74.0060,
        severity=SeverityLevel.CRITICAL,
        population=50000,
        description="Flooding and structural damage",
        timestamp=datetime.now()
    )
    
    place2 = Place(
        name="Suburban Zone",
        latitude=40.7589,
        longitude=-73.9851,
        severity=SeverityLevel.MEDIUM,
        population=20000,
        description="Power outage",
        timestamp=datetime.now()
    )
    
    place3 = Place(
        name="Rural Area",
        latitude=40.6782,
        longitude=-73.9442,
        severity=SeverityLevel.LOW,
        population=5000,
        description="Minor road damage",
        timestamp=datetime.now()
    )
    
    dms.add_place(place1)
    dms.add_place(place2)
    dms.add_place(place3)
    
    # Add vehicles
    vehicle1 = Vehicle(
        vehicle_id="AMB-001",
        vehicle_type=VehicleType.AMBULANCE,
        capacity=4,
        status=VehicleStatus.AVAILABLE,
        current_location="Base Station"
    )
    
    vehicle2 = Vehicle(
        vehicle_id="FIRE-001",
        vehicle_type=VehicleType.FIRE_TRUCK,
        capacity=8,
        status=VehicleStatus.AVAILABLE,
        current_location="Fire Station"
    )
    
    vehicle3 = Vehicle(
        vehicle_id="RESCUE-001",
        vehicle_type=VehicleType.RESCUE_VEHICLE,
        capacity=12,
        status=VehicleStatus.AVAILABLE,
        current_location="Central Hub"
    )
    
    dms.add_vehicle(vehicle1)
    dms.add_vehicle(vehicle2)
    dms.add_vehicle(vehicle3)
    
    # Add routes
    route1 = Route(
        route_id="R-001",
        start_location="Base Station",
        end_location="Downtown Area",
        distance_km=15.5,
        estimated_time_minutes=25,
        road_condition="Partially damaged",
        is_accessible=True
    )
    
    route2 = Route(
        route_id="R-002",
        start_location="Fire Station",
        end_location="Suburban Zone",
        distance_km=8.3,
        estimated_time_minutes=15,
        road_condition="Good",
        is_accessible=True
    )
    
    route3 = Route(
        route_id="R-003",
        start_location="Central Hub",
        end_location="Rural Area",
        distance_km=22.0,
        estimated_time_minutes=35,
        road_condition="Severely damaged",
        is_accessible=False
    )
    
    dms.add_route(route1)
    dms.add_route(route2)
    dms.add_route(route3)
    
    # Display information
    dms.display_all_places()
    dms.display_all_vehicles()
    dms.display_all_routes()
    
    # Demonstrate operations
    print("\n\n=== Operations Demo ===")
    print("\n1. Getting critical places:")
    critical = dms.get_critical_places()
    for place in critical:
        print(f"  - {place.name}")
    
    print("\n2. Assigning vehicle to critical area:")
    dms.assign_vehicle("AMB-001", "R-001", "Downtown Area")
    
    print("\n3. Getting available vehicles:")
    available = dms.get_available_vehicles()
    for vehicle in available:
        print(f"  - {vehicle.vehicle_id} ({vehicle.vehicle_type.value})")
    
    print("\n4. Updating route accessibility:")
    dms.update_route_accessibility("R-003", True)
    
    # Generate summary
    dms.generate_summary()


if __name__ == "__main__":
    main()
