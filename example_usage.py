"""
Example usage of the Disaster Management System
"""

from disaster_management import (
    DisasterManagementSystem,
    Place, Vehicle, Route,
    SeverityLevel, VehicleType, VehicleStatus
)
from datetime import datetime


def example_usage():
    """Demonstrates basic usage of the disaster management system"""
    
    # Create a new instance of the system
    dms = DisasterManagementSystem()
    
    print("Example: Disaster Management System Usage\n")
    
    # Example 1: Adding places with different severity levels
    print("1. Adding affected places...")
    
    place1 = Place(
        name="City Center",
        latitude=40.7128,
        longitude=-74.0060,
        severity=SeverityLevel.HIGH,
        population=100000,
        description="Earthquake damage - multiple buildings collapsed",
        timestamp=datetime.now()
    )
    dms.add_place(place1)
    
    place2 = Place(
        name="Harbor District",
        latitude=40.7051,
        longitude=-74.0088,
        severity=SeverityLevel.CRITICAL,
        population=30000,
        description="Flooding and gas leaks",
        timestamp=datetime.now()
    )
    dms.add_place(place2)
    
    # Example 2: Adding various types of vehicles
    print("\n2. Registering emergency vehicles...")
    
    vehicles_data = [
        ("AMB-101", VehicleType.AMBULANCE, 6),
        ("AMB-102", VehicleType.AMBULANCE, 4),
        ("FIRE-201", VehicleType.FIRE_TRUCK, 10),
        ("RESCUE-301", VehicleType.RESCUE_VEHICLE, 15),
        ("SUPPLY-401", VehicleType.SUPPLY_TRUCK, 20),
        ("HELI-501", VehicleType.HELICOPTER, 8),
    ]
    
    for vid, vtype, capacity in vehicles_data:
        vehicle = Vehicle(
            vehicle_id=vid,
            vehicle_type=vtype,
            capacity=capacity,
            status=VehicleStatus.AVAILABLE,
            current_location="Emergency Center"
        )
        dms.add_vehicle(vehicle)
    
    # Example 3: Adding routes
    print("\n3. Mapping routes...")
    
    routes_data = [
        ("ROUTE-01", "Emergency Center", "City Center", 12.3, 20, "Partially damaged", True),
        ("ROUTE-02", "Emergency Center", "Harbor District", 8.5, 15, "Severely damaged", True),
        ("ROUTE-03", "Fire Station", "Harbor District", 5.2, 10, "Good", True),
    ]
    
    for rid, start, end, distance, time, condition, accessible in routes_data:
        route = Route(
            route_id=rid,
            start_location=start,
            end_location=end,
            distance_km=distance,
            estimated_time_minutes=time,
            road_condition=condition,
            is_accessible=accessible
        )
        dms.add_route(route)
    
    # Example 4: Query and display information
    print("\n4. Querying critical areas...")
    critical_places = dms.get_critical_places()
    for place in critical_places:
        print(f"   CRITICAL: {place.name} - {place.description}")
    
    # Example 5: Assign vehicles to routes
    print("\n5. Deploying resources...")
    
    # Deploy ambulance to critical area
    dms.assign_vehicle("AMB-101", "ROUTE-02", "Harbor District")
    
    # Deploy fire truck
    dms.assign_vehicle("FIRE-201", "ROUTE-03", "Harbor District")
    
    # Deploy rescue vehicle
    dms.assign_vehicle("RESCUE-301", "ROUTE-01", "City Center")
    
    # Example 6: Check available resources
    print("\n6. Checking remaining available vehicles...")
    available = dms.get_available_vehicles()
    print(f"   Available vehicles: {len(available)}")
    for vehicle in available:
        print(f"   - {vehicle.vehicle_id} ({vehicle.vehicle_type.value})")
    
    # Example 7: Update severity
    print("\n7. Updating situation severity...")
    dms.update_severity("City Center", SeverityLevel.CRITICAL)
    
    # Example 8: Generate final summary
    print("\n8. Final System Summary:")
    dms.generate_summary()
    
    # Example 9: Query routes to a specific location
    print("\n9. Routes to Harbor District:")
    routes_to_harbor = dms.get_routes_to_location("Harbor District")
    for route in routes_to_harbor:
        print(f"   {route.start_location} -> {route.end_location} ({route.distance_km}km)")


if __name__ == "__main__":
    example_usage()
