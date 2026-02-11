// Constants
const API_BASE = (() => {
    const host = window.location.hostname || '127.0.0.1';
    return `http://${host}:8000/api`;
})();

// State
let systemState = {
    roads: [],
    disasters: [],
    resources: [],
    vehicles: [],
    logs: []
};

let map;
let markers = [];
let dispatchLines = [];
let animatedRoutes = new Set();
let activeAnimMarkers = [];

// South India City Coordinates
const cityCoords = {
    "Visakhapatnam": [17.6868, 83.2185],
    "Vijayawada": [16.5062, 80.6480],
    "Tirupati": [13.6288, 79.4192],
    "Guntur": [16.3067, 80.4365],
    "Bangalore": [12.9716, 77.5946],
    "Mysore": [12.2958, 76.6394],
    "Hubli": [15.3647, 75.1240],
    "Mangalore": [12.9141, 74.8560],
    "Chennai": [13.0827, 80.2707],
    "Coimbatore": [11.0168, 76.9558],
    "Madurai": [9.9252, 78.1198],
    "Salem": [11.6643, 78.1460]
};

// DOM Elements
const views = document.querySelectorAll('.view');
const navLinks = document.querySelectorAll('.nav-links li');

// Navigation Logic
navLinks.forEach(link => {
    link.addEventListener('click', () => {
        navLinks.forEach(l => l.classList.remove('active'));
        link.classList.add('active');

        const tabId = link.getAttribute('data-tab');
        views.forEach(view => {
            view.classList.remove('active');
            if (view.id === tabId) view.classList.add('active');
        });

        // Trigger Leaflet resize calculation when dashboard is visible
        if (tabId === 'dashboard' && map) {
            setTimeout(() => map.invalidateSize(), 100);
        }
    });
});

// Fetch Data
async function fetchState() {
    try {
        const response = await fetch(`${API_BASE}/state`);
        if (!response.ok) throw new Error('Network response was not ok');
        systemState = await response.json();
        updateDashboard();
        updateLogs();
        updateMarkers();
        renderHeap();
        processRouteAnimations();

    } catch (error) {
        console.error('Error fetching state:', error);
    }
}

// Update Dashboard UI
function updateDashboard() {
    // Stats
    document.getElementById('stat-disasters').textContent = systemState.disasters.filter(d => d.status === 'active').length;
    document.getElementById('stat-vehicles').textContent = systemState.vehicles.filter(v => v.status === 'idle').length;
    document.getElementById('stat-resources').textContent = systemState.resources.reduce((acc, r) => acc + r.quantity, 0);
    const activeDisasters = systemState.disasters.filter(d => d.status === 'active').length;
    const vehicleCount = systemState.vehicles.length;
    const resourceTotal = systemState.resources.reduce((acc, r) => acc + (r.quantity || 0), 0);
    const chipD = document.getElementById('chip-disasters');
    const chipV = document.getElementById('chip-vehicles');
    const chipR = document.getElementById('chip-resources');
    const chipVR = document.getElementById('chip-view-resources');
    const chipVV = document.getElementById('chip-view-vehicles');
    if (chipD) chipD.textContent = activeDisasters;
    if (chipV) chipV.textContent = vehicleCount;
    if (chipR) chipR.textContent = resourceTotal;
    if (chipVR) chipVR.textContent = resourceTotal;
    if (chipVV) chipVV.textContent = vehicleCount;

    // Active Disasters List
    const disasterList = document.getElementById('dash-disaster-list');
    disasterList.innerHTML = systemState.disasters
        .filter(d => d.status === 'active')
        .map(d => `
            <div class="list-item">
                <div>
                    <strong>${d.type}</strong> at ${d.location}
                    <div style="font-size: 0.8rem; color: #888;">Severity: ${d.severity}/10</div>
                </div>
                <span class="tag" style="color: ${d.severity > 7 ? 'red' : 'orange'}">ACTIVE</span>
            </div>
        `).join('') || '<div style="padding: 1rem; color: #888;">No active emergencies.</div>';

    // Recent Logs List
    const dashLogList = document.getElementById('dash-log-list');
    const recentLogs = [...systemState.logs].reverse().slice(0, 10);
    dashLogList.innerHTML = recentLogs.map(log => {
        const time = new Date(log.timestamp).toLocaleTimeString();
        return `<div class="log-entry">
            <span class="log-timestamp">[${time}]</span>
            <span class="log-${log.level}">${log.message}</span>
        </div>`;
    }).join('') || '<div style="padding: 1rem; color: #888;">No recent logs.</div>';
}

// Update Logs View
function updateLogs() {
    const fullLogList = document.getElementById('full-log-list');
    if (fullLogList) {
        fullLogList.innerHTML = systemState.logs.slice().reverse().map(log => {
            const time = new Date(log.timestamp).toLocaleTimeString();
            return `<div class="log-entry">
                <span class="log-timestamp">[${time}]</span>
                <span class="log-${log.level}">${log.message}</span>
            </div>`;
        }).join('');
    }
}

// Haversine Distance Helper
function calculateDistance(lat1, lon1, lat2, lon2) {
    const R = 6371; // Radius of the earth in km
    const dLat = deg2rad(lat2 - lat1);
    const dLon = deg2rad(lon2 - lon1);
    const a =
        Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(deg2rad(lat1)) * Math.cos(deg2rad(lat2)) *
        Math.sin(dLon / 2) * Math.sin(dLon / 2);
    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    const d = R * c; // Distance in km
    return d;
}

function deg2rad(deg) {
    return deg * (Math.PI / 180);
}

// Form Handling
function handleFormSubmit(formId, apiEndpoint) {
    const form = document.getElementById(formId);
    if (!form) return;
    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const formData = new FormData(form);
        const data = Object.fromEntries(formData.entries());

        ['severity', 'quantity', 'capacity', 'disasterId', 'vehicleId', 'resourceId', 'resourceAmount'].forEach(field => {
            if (data[field]) data[field] = Number(data[field]);
        });

        try {
            const response = await fetch(`${API_BASE}${apiEndpoint}`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            });

            if (response.ok) {
                alert('Request Processed Successfully');
                form.reset();
                fetchState();
            } else {
                let errorMsg = 'Server returned an error';
                try {
                    const contentType = response.headers.get("content-type");
                    if (contentType && contentType.indexOf("application/json") !== -1) {
                        const err = await response.json();
                        errorMsg = err.error || err.message || errorMsg;
                    } else {
                        const text = await response.text();
                        if (text) errorMsg += ": " + text;
                    }
                } catch (parseError) {
                    console.error("Failed to parse error response", parseError);
                }
                alert('Error: ' + errorMsg);
            }
        } catch (error) {
            alert('Network Error: ' + error.message);
        }
    });
}

// Initialize Map
async function initMap() {
    if (map) return;
    map = L.map('map').setView([13.0827, 80.2707], 6);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);

    // Initial size fix
    setTimeout(() => map.invalidateSize(), 500);
}

// Update Markers
function updateMarkers() {
    if (!map) return;

    // Clear existing markers and lines
    markers.forEach(m => map.removeLayer(m));
    dispatchLines.forEach(l => map.removeLayer(l));
    markers = [];
    dispatchLines = [];

    // Add Disasters
    systemState.disasters.filter(d => d.status === 'active').forEach(d => {
        addMarkerToMap(d.location, `${d.type.toUpperCase()}: Severity ${d.severity}`, 'red');
    });

    // Add Vehicles
    const vehicleCounts = {};
    systemState.vehicles.forEach(v => {
        if (!vehicleCounts[v.location]) vehicleCounts[v.location] = 0;
        vehicleCounts[v.location] += 1;
    });
    Object.entries(vehicleCounts).forEach(([loc, count]) => {
        addMarkerToMap(loc, `Trucks available: ${count}`, 'blue');
    });

    // Add Resources (by location)
    const resourceTotals = {};
    systemState.resources.forEach(r => {
        if (!resourceTotals[r.location]) resourceTotals[r.location] = 0;
        resourceTotals[r.location] += r.quantity || 0;
    });
    Object.entries(resourceTotals).forEach(([loc, qty]) => {
        addMarkerToMap(loc, `Resources: ${qty}`, 'green');
    });

    // Draw Dotted Lines for Active Dispatches (Parsed from Logs)
    systemState.logs.forEach(log => {
        // Full Path Format: "FullPath: City1 -> City2 -> City3 [LOAD] City3 -> City4 -> City5"
        if (log.message.startsWith("FullPath:")) {
            const content = log.message.substring(9).trim(); // Remove "FullPath: "
            const segments = content.split("[LOAD]");
            
            // First segment: Vehicle to Resource (blue)
            if (segments[0]) {
                const cities = segments[0].trim().split("->").map(c => c.trim()).filter(c => c);
                drawMultiPointRoute(cities, '#3b82f6', 'Vehicle → Resource'); // Blue
            }
            
            // Second segment: Resource to Disaster (red)
            if (segments[1]) {
                const cities = segments[1].trim().split("->").map(c => c.trim()).filter(c => c);
                drawMultiPointRoute(cities, '#ef4444', 'Resource → Disaster'); // Red
            }
        }
        
        // Legacy Route Format (fallback): "Route: Vehicle... @ VLoc -> RLoc -> DLoc"
        else if (log.message.startsWith("Route:")) {
            const parts = log.message.split("->");
            if (parts.length === 3) {
                const part1 = parts[0].split("@"); // "Route: Vehicle... @ VLoc"
                if (part1.length === 2) {
                    const vLoc = part1[1].trim();
                    const rLoc = parts[1].trim();
                    const dLoc = parts[2].trim();
                    drawDispatchPath("Dispatch", vLoc, rLoc); // Vehicle to Resource
                    drawDispatchPath("Resource", rLoc, dLoc); // Resource to Disaster
                }
            }
        }
    });
}

// Draw a route through multiple cities
function drawMultiPointRoute(cities, color, label) {
    if (cities.length < 2) return;
    
    const coords = cities.map(city => cityCoords[city]).filter(c => c);
    if (coords.length < 2) return;
    
    const line = L.polyline(coords, {
        color: color,
        weight: 4,
        dashArray: '10, 6',
        opacity: 0.9,
        lineCap: 'round'
    }).addTo(map);
    
    line.bindPopup(`<strong>${label}</strong><br>Path: ${cities.join(' → ')}`);
    dispatchLines.push(line);
    
    // Add small markers at intermediate points
    for (let i = 1; i < coords.length - 1; i++) {
        const marker = L.circleMarker(coords[i], {
            radius: 4,
            fillColor: color,
            color: "#fff",
            weight: 1,
            opacity: 1,
            fillOpacity: 0.8
        }).addTo(map);
        marker.bindPopup(`Waypoint: ${cities[i]}`);
        dispatchLines.push(marker);
    }
}

function drawDispatchPath(vId, source, target) {
    const startCoord = cityCoords[source];
    const endCoord = cityCoords[target];

    if (startCoord && endCoord) {
        const line = L.polyline([startCoord, endCoord], {
            color: '#3b82f6',
            weight: 3,
            dashArray: '10, 10',
            opacity: 0.8,
            lineCap: 'round'
        }).addTo(map);
        line.bindPopup(`<strong>Vehicle: ${vId}</strong><br>Route: ${source} ➔ ${target}`);
        dispatchLines.push(line);
    }
}

function addMarkerToMap(cityName, title, color) {
    const coords = cityCoords[cityName];
    if (coords) {
        const marker = L.circleMarker(coords, {
            radius: 8,
            fillColor: color,
            color: "#fff",
            weight: 2,
            opacity: 1,
            fillOpacity: 0.8
        }).addTo(map);
        marker.bindPopup(title);
        markers.push(marker);
    }
}

// Heap visualizer
function renderHeap() {
    const container = document.getElementById('heap-visualizer');
    if (!container) return;

    const heap = systemState.disasters.filter(d => d.status === 'active');
    if (heap.length === 0) {
        container.innerHTML = '<div style="color:#94a3b8">No active disasters</div>';
        return;
    }

    const levels = [];
    let level = 0;
    let index = 0;
    while (index < heap.length) {
        const levelCount = Math.pow(2, level);
        const slice = heap.slice(index, index + levelCount);
        levels.push(slice);
        index += levelCount;
        level++;
    }

    container.innerHTML = levels.map((nodes, i) => {
        const items = nodes.map((n, idx) => {
            const isRoot = i === 0 && idx === 0;
            const sevColor = severityColor(n.severity);
            return `<div class="heap-node ${isRoot ? 'root' : ''}" style="border-color:${sevColor};">
                        <div><strong>${n.type}</strong> @ ${n.location}</div>
                        <div class="meta" style="color:${sevColor};">Severity ${n.severity}</div>
                    </div>`;
        }).join('');
        return `<div class="heap-level">${items}</div>`;
    }).join('');
}

function severityColor(sev) {
    if (sev >= 8) return '#ef4444';
    if (sev >= 5) return '#f97316';
    return '#22c55e';
}

// Parse and animate routes based on log entries
function processRouteAnimations() {
    if (!map) return;
    systemState.logs.forEach(log => {
        if (!log.message || !log.message.startsWith("Route:")) return;
        if (animatedRoutes.has(log.message)) return;
        const route = parseRouteLog(log.message);
        if (route) {
            animatedRoutes.add(log.message);
            animateRoute(route);
        }
    });
}

function parseRouteLog(msg) {
    // Format: "Route: VehicleName @ Start -> Mid -> End"
    try {
        const parts = msg.replace("Route:", "").split("->").map(p => p.trim());
        if (parts.length !== 3) return null;
        const startPart = parts[0]; // "Vehicle @ Start"
        const atSplit = startPart.split("@");
        if (atSplit.length !== 2) return null;
        const vehicle = atSplit[0].trim();
        const start = atSplit[1].trim();
        const mid = parts[1];
        const end = parts[2];
        if (!cityCoords[start] || !cityCoords[mid] || !cityCoords[end]) return null;
        return { vehicle, start, mid, end };
    } catch (e) {
        return null;
    }
}

function animateRoute(route) {
    const icon = L.divIcon({
        className: 'moving-vehicle',
        html: '🚚',
        iconSize: [24, 24],
        iconAnchor: [12, 12]
    });

    const marker = L.marker(cityCoords[route.start], { icon }).addTo(map);
    activeAnimMarkers.push(marker);

    const legs = [
        { from: cityCoords[route.start], to: cityCoords[route.mid] },
        { from: cityCoords[route.mid], to: cityCoords[route.end] }
    ];

    const runLeg = (idx) => {
        if (idx >= legs.length) {
            marker.bindPopup(`${route.vehicle} arrived at ${route.end}`).openPopup();
            // Keep marker at destination to indicate vehicle relocation
            return;
        }
        animateMarker(marker, legs[idx].from, legs[idx].to, 2000, () => runLeg(idx + 1));
    };

    runLeg(0);
}

function animateMarker(marker, from, to, duration, done) {
    const start = performance.now();
    const latDiff = to[0] - from[0];
    const lonDiff = to[1] - from[1];

    function step(ts) {
        const progress = Math.min((ts - start) / duration, 1);
        const lat = from[0] + latDiff * progress;
        const lon = from[1] + lonDiff * progress;
        marker.setLatLng([lat, lon]);
        if (progress < 1) {
            requestAnimationFrame(step);
        } else {
            done && done();
        }
    }
    requestAnimationFrame(step);
}

// Render Resources View
function renderResourcesView() {
    const summaryContainer = document.getElementById('resource-summary');
    const locationContainer = document.getElementById('resources-by-location');
    
    if (!summaryContainer || !locationContainer) return;
    
    const resources = systemState.resources || [];
    
    // Update the chip count
    const viewResourcesChip = document.getElementById('chip-view-resources');
    const totalQty = resources.reduce((acc, r) => acc + (r.quantity || 0), 0);
    if (viewResourcesChip) viewResourcesChip.textContent = totalQty;
    
    if (resources.length === 0) {
        summaryContainer.innerHTML = '';
        locationContainer.innerHTML = '<div class="no-resources">No resources available. Add resources from the "Add Resource" page.</div>';
        return;
    }
    
    // Group resources by location
    const byLocation = {};
    const byType = {};
    let totalResources = 0;
    
    resources.forEach(r => {
        const loc = r.location || 'Unknown';
        const type = r.type || 'Supplies';
        const qty = r.quantity || 0;
        
        if (!byLocation[loc]) byLocation[loc] = [];
        byLocation[loc].push(r);
        
        if (!byType[type]) byType[type] = 0;
        byType[type] += qty;
        
        totalResources += qty;
    });
    
    // Render summary cards
    let summaryHTML = `
        <div class="resource-summary-card">
            <h3>Total Resources</h3>
            <div class="count">${totalResources}</div>
        </div>
        <div class="resource-summary-card">
            <h3>Locations</h3>
            <div class="count">${Object.keys(byLocation).length}</div>
        </div>
    `;
    
    // Add cards for each resource type
    Object.keys(byType).forEach(type => {
        summaryHTML += `
            <div class="resource-summary-card">
                <h3>${type}</h3>
                <div class="count">${byType[type]}</div>
            </div>
        `;
    });
    
    summaryContainer.innerHTML = summaryHTML;
    
    // Render location cards
    let locationHTML = '';
    Object.keys(byLocation).sort().forEach(location => {
        const locResources = byLocation[location];
        let itemsHTML = '';
        
        locResources.forEach(r => {
            const qty = r.quantity || 0;
            const qtyClass = qty < 50 ? 'low' : '';
            itemsHTML += `
                <div class="resource-item">
                    <span class="resource-name">${r.type || 'Supplies'}</span>
                    <span class="resource-qty ${qtyClass}">${qty} units</span>
                </div>
            `;
        });
        
        locationHTML += `
            <div class="location-card">
                <h3><span class="location-icon">📍</span> ${location}</h3>
                ${itemsHTML}
            </div>
        `;
    });
    
    locationContainer.innerHTML = locationHTML;
}

// Render Vehicles View
function renderVehiclesView() {
    const summaryContainer = document.getElementById('vehicle-summary');
    const locationContainer = document.getElementById('vehicles-by-location');
    
    if (!summaryContainer || !locationContainer) return;
    
    const vehicles = systemState.vehicles || [];
    
    // Update the chip count
    const viewVehiclesChip = document.getElementById('chip-view-vehicles');
    if (viewVehiclesChip) viewVehiclesChip.textContent = vehicles.length;
    
    if (vehicles.length === 0) {
        summaryContainer.innerHTML = '';
        locationContainer.innerHTML = '<div class="no-vehicles">No vehicles available. Add vehicles from the "Add Vehicle" page.</div>';
        return;
    }
    
    // Group vehicles by location and type
    const byLocation = {};
    const byType = {};
    let idleCount = 0;
    let dispatchedCount = 0;
    
    vehicles.forEach(v => {
        const loc = v.location || 'Unknown';
        const type = v.type || 'Truck';
        const status = v.status || 'idle';
        
        if (!byLocation[loc]) byLocation[loc] = [];
        byLocation[loc].push(v);
        
        if (!byType[type]) byType[type] = 0;
        byType[type]++;
        
        if (status === 'idle') idleCount++;
        else dispatchedCount++;
    });
    
    // Render summary cards
    let summaryHTML = `
        <div class="vehicle-summary-card">
            <h3>Total Vehicles</h3>
            <div class="count">${vehicles.length}</div>
        </div>
        <div class="vehicle-summary-card">
            <h3>Idle</h3>
            <div class="count" style="color: var(--accent-green);">${idleCount}</div>
        </div>
        <div class="vehicle-summary-card">
            <h3>Dispatched</h3>
            <div class="count" style="color: var(--accent-red);">${dispatchedCount}</div>
        </div>
        <div class="vehicle-summary-card">
            <h3>Locations</h3>
            <div class="count">${Object.keys(byLocation).length}</div>
        </div>
    `;
    
    // Add cards for each vehicle type
    Object.keys(byType).forEach(type => {
        const icon = type === 'Helicopter' ? '🚁' : '🚛';
        summaryHTML += `
            <div class="vehicle-summary-card">
                <h3>${icon} ${type}s</h3>
                <div class="count">${byType[type]}</div>
            </div>
        `;
    });
    
    summaryContainer.innerHTML = summaryHTML;
    
    // Render location cards
    let locationHTML = '';
    Object.keys(byLocation).sort().forEach(location => {
        const locVehicles = byLocation[location];
        let itemsHTML = '';
        
        locVehicles.forEach(v => {
            const type = v.type || 'Truck';
            const status = v.status || 'idle';
            const icon = type === 'Helicopter' ? '🚁' : '🚛';
            const statusClass = status === 'idle' ? 'idle' : 'dispatched';
            itemsHTML += `
                <div class="vehicle-item">
                    <span class="vehicle-name"><span class="vehicle-icon">${icon}</span> ${type}</span>
                    <span class="vehicle-status ${statusClass}">${status.toUpperCase()}</span>
                </div>
            `;
        });
        
        locationHTML += `
            <div class="vehicle-location-card">
                <h3><span class="location-icon">📍</span> ${location}</h3>
                ${itemsHTML}
            </div>
        `;
    });
    
    locationContainer.innerHTML = locationHTML;
}

// Navigate to a specific tab
function navigateToTab(tabId) {
    const navLinks = document.querySelectorAll('.nav-links li');
    const views = document.querySelectorAll('.view');
    
    navLinks.forEach(l => {
        l.classList.remove('active');
        if (l.getAttribute('data-tab') === tabId) {
            l.classList.add('active');
        }
    });
    
    views.forEach(view => {
        view.classList.remove('active');
        if (view.id === tabId) view.classList.add('active');
    });
    
    // Render resources if navigating to that view
    if (tabId === 'view-resources') {
        renderResourcesView();
    }
    
    // Render vehicles if navigating to that view
    if (tabId === 'view-vehicles') {
        renderVehiclesView();
    }
    
    // Trigger Leaflet resize calculation when dashboard is visible
    if (tabId === 'dashboard' && map) {
        setTimeout(() => map.invalidateSize(), 100);
    }
}

// Lifecycle
document.addEventListener('DOMContentLoaded', () => {
    handleFormSubmit('form-disaster', '/disaster');
    handleFormSubmit('form-resource', '/resource');
    initVehicleForm();
    // auto-dispatch; keep manual form but auto handles it
    handleFormSubmit('form-dispatch', '/dispatch');

    document.getElementById('refresh-btn').onclick = fetchState;
    document.getElementById('demo-btn').onclick = async () => {
        await loadDemoData();
        fetchState();
    };
    document.getElementById('reset-btn').onclick = async () => {
        if (confirm('Full System Reset?')) {
            await fetch(`${API_BASE}/reset`, { method: 'POST' });
            fetchState();
        }
    };
    
    // Click handler for resources stat to navigate to view-resources
    const resourceStat = document.getElementById('stat-resources');
    if (resourceStat) {
        resourceStat.addEventListener('click', () => {
            navigateToTab('view-resources');
        });
    }
    
    // Refresh button for resources view
    const refreshResourcesBtn = document.getElementById('refresh-resources-btn');
    if (refreshResourcesBtn) {
        refreshResourcesBtn.addEventListener('click', () => {
            fetchState();
            renderResourcesView();
        });
    }
    
    // Click handler for vehicles stat to navigate to view-vehicles
    const vehicleStat = document.getElementById('stat-vehicles');
    if (vehicleStat) {
        vehicleStat.addEventListener('click', () => {
            navigateToTab('view-vehicles');
        });
    }
    
    // Refresh button for vehicles view
    const refreshVehiclesBtn = document.getElementById('refresh-vehicles-btn');
    if (refreshVehiclesBtn) {
        refreshVehiclesBtn.addEventListener('click', () => {
            fetchState();
            renderVehiclesView();
        });
    }

    initMap();
    fetchState();
    setInterval(fetchState, 5000);
    setInterval(autoDispatchIfNeeded, 6000);
});

async function loadDemoData() {
    try {
        const resp = await fetch(`${API_BASE}/reset-demo`, { method: 'POST' });
        if (resp.ok) {
            alert('Demo data loaded');
        } else {
            alert('Failed to load demo data');
        }
    } catch (e) {
        console.error('Demo load error', e);
    }
}

function initVehicleForm() {
    const form = document.getElementById('form-vehicle');
    if (!form) return;
    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const count = Number(form.count.value || 0);
        const location = form.location.value;
        const type = form.type.value || 'Truck';
        if (count <= 0 || !location) {
            alert('Enter at least 1 truck and select a location');
            return;
        }
        try {
            const response = await fetch(`${API_BASE}/vehicle`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ count, location, type })
            });
            if (!response.ok) throw new Error('Server error');
            alert('Vehicles recorded');
            form.reset();
            fetchState();
        } catch (err) {
            alert('Error: ' + err.message);
        }
    });
}

async function autoDispatchIfNeeded() {
    // If any active disaster exists AND resources > 0 AND vehicles > 0, trigger dispatch automatically
    if (!systemState.disasters || systemState.disasters.length === 0) return;
    const hasActive = systemState.disasters.some(d => d.status === 'active');
    if (!hasActive) return;

    const totalResources = systemState.resources.reduce((acc, r) => acc + (r.quantity || 0), 0);
    if (totalResources <= 0) return;

    const totalVehicles = systemState.vehicles.length;
    if (totalVehicles <= 0) return;

    try {
        await fetch(`${API_BASE}/dispatch`, { method: 'POST' });
        fetchState();
    } catch (e) {
        console.warn('Auto dispatch failed', e);
    }
}
