// ==============================================================================
// Schedule Search, 3D Card Tilt & Leaflet Interactive Route Map
// ==============================================================================

let currentSchedules = [];
let currentBusTypeFilter = 'ALL';
let currentSortBy = 'departureAsc';
let leafletMap = null;

const CITY_COORDINATES = {
    hyderabad: [17.3850, 78.4867],
    bangalore: [12.9716, 77.5946],
    bengaluru: [12.9716, 77.5946],
    mumbai: [19.0760, 72.8777],
    pune: [18.5204, 73.8567],
    chennai: [13.0827, 80.2707],
    delhi: [28.6139, 77.2090],
    jaipur: [26.9124, 75.7873],
    goa: [15.2993, 74.1240],
    vijayawada: [16.5062, 80.6480],
    visakhapatnam: [17.6868, 83.2185],
    tirupati: [13.6288, 79.4192]
};

function swapCities() {
    const srcInput = document.getElementById('source');
    const destInput = document.getElementById('destination');
    if (!srcInput || !destInput) return;
    const temp = srcInput.value;
    srcInput.value = destInput.value;
    destInput.value = temp;
}

function fillRoute(source, dest) {
    const srcInput = document.getElementById('source');
    const destInput = document.getElementById('destination');
    if (srcInput) srcInput.value = source;
    if (destInput) destInput.value = dest;
    const searchForm = document.getElementById('search-form');
    if (searchForm && document.getElementById('search-results')) {
        handleSearch(null);
    }
}

function setBusTypeFilter(busType, el) {
    currentBusTypeFilter = busType;
    document.querySelectorAll('.filter-pill').forEach(p => p.classList.remove('active'));
    if (el) el.classList.add('active');
    handleSearch(null);
}

function setSortBy(sortBy, el) {
    currentSortBy = sortBy;
    document.querySelectorAll('.sort-pill').forEach(p => p.classList.remove('active'));
    if (el) el.classList.add('active');
    handleSearch(null);
}

function handleSearch(event) {
    if (event) event.preventDefault();
    const container = document.getElementById('search-results');
    if (!container) return;

    const source = (document.getElementById('source')?.value || '').trim();
    const destination = (document.getElementById('destination')?.value || '').trim();
    const travelDate = (document.getElementById('travel-date')?.value || '').trim();

    container.innerHTML = renderSearchSkeletons();

    const params = new URLSearchParams();
    if (source) params.set('source', source);
    if (destination) params.set('destination', destination);
    if (travelDate) params.set('travelDate', travelDate);
    if (currentBusTypeFilter && currentBusTypeFilter !== 'ALL') params.set('busType', currentBusTypeFilter);
    if (currentSortBy) params.set('sortBy', currentSortBy);

    fetch(`/api/schedules/search?${params.toString()}`)
        .then(res => res.json())
        .then(data => {
            if (!data.success) {
                throw new Error(data.message || 'Search failed');
            }
            currentSchedules = (data.data && data.data.content) ? data.data.content : [];
            const countEl = document.getElementById('results-count');
            if (countEl) countEl.textContent = `${currentSchedules.length} Schedule(s) Found`;

            if (currentSchedules.length === 0) {
                container.innerHTML = `
                    <div class="state-box">
                        <i class="fa-solid fa-bus-simple fa-3x" style="color: #cbd5e1; margin-bottom: 1rem;"></i>
                        <h3>No schedules found for this filter</h3>
                        <p style="color: var(--text-muted); margin-top: 0.4rem;">Try clearing the date filter or checking popular corridors like Hyderabad to Bangalore.</p>
                        <button type="button" onclick="clearSearchFilters()" class="btn btn-secondary" style="margin-top: 1.25rem;">
                            <i class="fa-solid fa-rotate-left"></i> Show All Upcoming Buses
                        </button>
                    </div>
                `;
                return;
            }

            container.innerHTML = currentSchedules.map((s, idx) => renderScheduleCard(s, idx)).join('');
            attachTiltEffects();
        })
        .catch(err => {
            container.innerHTML = `
                <div class="state-box">
                    <i class="fa-solid fa-triangle-exclamation fa-3x" style="color: var(--danger); margin-bottom: 1rem;"></i>
                    <h3>Unable to load bus schedules</h3>
                    <p style="color: var(--text-muted); margin-top: 0.4rem;">${escapeHtml(err.message)}</p>
                    <button type="button" onclick="handleSearch(null)" class="btn btn-primary" style="margin-top: 1.25rem;">Retry Search</button>
                </div>
            `;
        });
}

function clearSearchFilters() {
    if (document.getElementById('source')) document.getElementById('source').value = '';
    if (document.getElementById('destination')) document.getElementById('destination').value = '';
    if (document.getElementById('travel-date')) document.getElementById('travel-date').value = '';
    currentBusTypeFilter = 'ALL';
    handleSearch(null);
}

function renderSearchSkeletons() {
    return [1, 2, 3].map(() => `
        <div class="card" style="padding: 1.5rem;">
            <div class="skeleton" style="height: 22px; width: 35%; margin-bottom: 1rem;"></div>
            <div class="skeleton" style="height: 44px; width: 100%; margin-bottom: 0.75rem;"></div>
            <div class="skeleton" style="height: 16px; width: 55%;"></div>
        </div>
    `).join('');
}

function renderScheduleCard(s, idx) {
    const dep = new Date(s.departureTime);
    const arr = new Date(s.arrivalTime);
    const diffMins = Math.max(0, Math.round((arr - dep) / 60000));
    const hrs = Math.floor(diffMins / 60);
    const mins = diffMins % 60;
    const duration = hrs > 0 ? `${hrs}h ${mins}m` : `${mins}m`;
    const depTime = dep.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const arrTime = arr.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const depDateStr = dep.toLocaleDateString([], { month: 'short', day: 'numeric' });

    const amenitiesHtml = (s.amenities || ['AC', 'Wi-Fi', 'GPS']).slice(0, 5)
        .map(a => `<span class="badge badge-info">${escapeHtml(a)}</span>`).join(' ');

    return `
        <article class="bus-card tilt-card" data-idx="${idx}">
            <div class="bus-card-header">
                <div>
                    <h3 style="font-size: 1.15rem; font-weight: 800;">
                        <i class="fa-solid fa-bus" style="color: var(--primary);"></i> ${escapeHtml(s.operatorName || 'BusBooker Express')}
                    </h3>
                    <div style="font-size: 0.85rem; color: var(--text-muted); font-weight: 600;">
                        ${escapeHtml(s.busNumber)} &bull; ${escapeHtml((s.busType || 'AC').replace(/_/g, ' '))}
                    </div>
                    <div style="margin-top: 0.45rem;">${amenitiesHtml}</div>
                </div>

                <div class="journey-timeline">
                    <div>
                        <div class="point-time">${escapeHtml(depTime)}</div>
                        <div class="point-city">${escapeHtml(s.source)} (${escapeHtml(depDateStr)})</div>
                    </div>
                    <div style="flex: 1; text-align: center; padding: 0 0.75rem;">
                        <span style="font-size: 0.76rem; font-weight: 700; color: var(--text-muted);">${escapeHtml(duration)}</span>
                        <div class="duration-line"></div>
                    </div>
                    <div style="text-align: right;">
                        <div class="point-time">${escapeHtml(arrTime)}</div>
                        <div class="point-city">${escapeHtml(s.destination)}</div>
                    </div>
                </div>

                <div style="text-align: right;">
                    <div style="font-size: 0.74rem; color: var(--text-muted); text-transform: uppercase; font-weight: 700;">Base Fare</div>
                    <div style="font-size: 1.55rem; font-weight: 800;">$${Number(s.baseFare || 0).toFixed(2)}</div>
                    <div style="font-size: 0.82rem; font-weight: 700; color: ${s.availableSeats > 5 ? '#047857' : '#b91c1c'};">
                        ${s.availableSeats} / ${s.totalSeats} Seats Left
                    </div>
                </div>

                <div style="display: flex; flex-direction: column; gap: 0.5rem;">
                    <a href="/seat-selection?scheduleId=${encodeURIComponent(s.id)}" class="btn btn-primary">
                        <i class="fa-solid fa-couch"></i> Select Seats
                    </a>
                    <button type="button" onclick="openRouteMapByIndex(${idx})" class="btn btn-secondary btn-sm">
                        <i class="fa-solid fa-map-location-dot"></i> Route Map
                    </button>
                </div>
            </div>

            <div class="bus-card-footer">
                <div><strong>Stops:</strong> ${escapeHtml((s.stops || [s.source, s.destination]).join(' \u2192 '))}</div>
                <span style="color: var(--success); font-weight: 700;"><i class="fa-solid fa-shield-check"></i> Instant 5-min Seat Hold</span>
            </div>
        </article>
    `;
}

function attachTiltEffects() {
    if (typeof isReducedMotionPreferred === 'function' && isReducedMotionPreferred()) return;
    if (window.matchMedia && window.matchMedia('(pointer: coarse)').matches) return;

    document.querySelectorAll('.tilt-card').forEach(card => {
        card.addEventListener('mousemove', (e) => {
            if (isReducedMotionPreferred()) {
                card.style.transform = '';
                return;
            }
            const rect = card.getBoundingClientRect();
            const x = (e.clientX - rect.left) / rect.width - 0.5;
            const y = (e.clientY - rect.top) / rect.height - 0.5;
            card.style.transform = `perspective(900px) rotateX(${(-y * 3.5).toFixed(2)}deg) rotateY(${(x * 3.5).toFixed(2)}deg)`;
        });
        card.addEventListener('mouseleave', () => {
            card.style.transform = '';
        });
    });
}

function openRouteMapByIndex(idx) {
    const s = currentSchedules[idx];
    if (!s) return;
    const backdrop = document.getElementById('map-modal-backdrop');
    if (!backdrop) return;
    backdrop.classList.add('active');
    document.getElementById('map-modal-title').textContent = `${s.source} \u2192 ${s.destination} (${s.busNumber})`;

    setTimeout(() => {
        if (leafletMap) {
            leafletMap.remove();
            leafletMap = null;
        }
        const srcCoords = (s.sourceLat && s.sourceLng)
            ? [s.sourceLat, s.sourceLng]
            : (CITY_COORDINATES[s.source.toLowerCase()] || [17.3850, 78.4867]);
        const destCoords = (s.destLat && s.destLng)
            ? [s.destLat, s.destLng]
            : (CITY_COORDINATES[s.destination.toLowerCase()] || [12.9716, 77.5946]);

        leafletMap = L.map('route-map-container').setView(srcCoords, 6);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; OpenStreetMap contributors'
        }).addTo(leafletMap);

        L.marker(srcCoords).addTo(leafletMap).bindPopup(`<b>Boarding:</b> ${escapeHtml(s.source)}`).openPopup();
        L.marker(destCoords).addTo(leafletMap).bindPopup(`<b>Destination:</b> ${escapeHtml(s.destination)}`);
        const line = L.polyline([srcCoords, destCoords], { color: '#d84e55', weight: 4, dashArray: '8, 8' }).addTo(leafletMap);
        leafletMap.fitBounds(line.getBounds(), { padding: [45, 45] });
    }, 150);
}

function closeMapModal() {
    document.getElementById('map-modal-backdrop')?.classList.remove('active');
}
