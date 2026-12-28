// ==============================================================================
// Passenger Dashboard, Profile, and Admin Operations (Buses / Routes / Schedules)
// ==============================================================================

let adminBusesCache = [];
let adminRoutesCache = [];
let adminSchedulesCache = [];

function showAdminIdentity() {
    const payload = typeof getTokenPayload === 'function' ? getTokenPayload() : null;
    const badge = document.getElementById('admin-identity-badge');
    if (badge && payload && payload.sub) {
        badge.innerHTML = `<i class="fa-solid fa-user-shield"></i> ${escapeHtml(payload.sub)}`;
    }
}

async function loadMyBookings() {
    if (!requireAuth()) return;
    const container = document.getElementById('booking-list');
    if (!container) return;

    container.innerHTML = `<div class="state-box"><i class="fa-solid fa-spinner fa-spin fa-2x" style="color:var(--primary);"></i><p style="margin-top:0.8rem;color:var(--text-muted);">Loading your bookings...</p></div>`;

    try {
        const res = await apiFetch('/api/bookings/my');
        const data = await res.json();
        if (!data.success) throw new Error(data.message || 'Unable to load bookings');

        const bookings = data.data || [];
        const confirmed = bookings.filter(b => b.status === 'CONFIRMED').length;
        const cancelled = bookings.filter(b => b.status === 'CANCELLED').length;

        if (document.getElementById('stat-total-trips')) {
            document.getElementById('stat-total-trips').textContent = bookings.length;
            document.getElementById('stat-confirmed-trips').textContent = confirmed;
            document.getElementById('stat-cancelled-trips').textContent = cancelled;
        }

        if (bookings.length === 0) {
            container.innerHTML = `
                <div class="state-box">
                    <i class="fa-solid fa-ticket-simple fa-3x" style="color:#cbd5e1;margin-bottom:1rem;"></i>
                    <h3>No Bookings Yet</h3>
                    <p style="color:var(--text-muted);margin-top:0.4rem;">Book your first trip with instant seat selection and downloadable PDF tickets.</p>
                    <a href="/bus-search" class="btn btn-primary" style="margin-top:1.25rem;">Search Buses</a>
                </div>
            `;
            return;
        }

        container.innerHTML = bookings.map(renderTicketCard).join('');
    } catch (err) {
        container.innerHTML = `<div class="state-box"><p style="color:var(--danger);font-weight:700;">${escapeHtml(err.message)}</p></div>`;
    }
}

function renderTicketCard(b) {
    const dep = b.departureTime ? new Date(b.departureTime) : new Date();
    const arr = b.arrivalTime ? new Date(b.arrivalTime) : new Date();
    const statusMap = {
        CONFIRMED: 'badge-success',
        CANCELLED: 'badge-danger',
        HELD: 'badge-warning',
        EXPIRED: 'badge-info'
    };
    const badgeCls = statusMap[b.status] || 'badge-info';

    let actions = '';
    if (b.status === 'CONFIRMED') {
        actions = `
            <button type="button" onclick="downloadTicketPdf('${escapeHtml(b.id)}', '${escapeHtml(b.pnr)}')" class="btn btn-primary btn-sm" style="width:100%;margin-bottom:0.45rem;">
                <i class="fa-solid fa-file-pdf"></i> E-Ticket PDF
            </button>
            <button type="button" onclick="handleCancelBooking('${escapeHtml(b.id)}', '${escapeHtml(b.pnr)}')" class="btn btn-danger-outline btn-sm" style="width:100%;">
                <i class="fa-solid fa-ban"></i> Cancel & Refund
            </button>
        `;
    } else if (b.status === 'HELD') {
        actions = `
            <a href="/payment?bookingId=${encodeURIComponent(b.id)}" class="btn btn-primary btn-sm" style="width:100%;margin-bottom:0.45rem;">
                <i class="fa-solid fa-credit-card"></i> Complete Payment
            </a>
            <button type="button" onclick="handleCancelBooking('${escapeHtml(b.id)}', '${escapeHtml(b.pnr)}')" class="btn btn-secondary btn-sm" style="width:100%;">Release Hold</button>
        `;
    } else if (b.status === 'CANCELLED') {
        actions = `<div style="font-size:0.82rem;color:#b91c1c;font-weight:700;">Refunded: $${Number(b.refundAmount || 0).toFixed(2)}</div>`;
    } else {
        actions = `<div style="font-size:0.82rem;color:var(--text-muted);font-weight:700;">Hold Expired</div>`;
    }

    return `
        <article class="ticket-card">
            <div class="ticket-main">
                <div style="display:flex;justify-content:space-between;align-items:flex-start;margin-bottom:1rem;gap:0.75rem;flex-wrap:wrap;">
                    <div>
                        <div style="font-size:0.76rem;font-weight:700;color:var(--text-muted);">PNR: ${escapeHtml(b.pnr)}</div>
                        <h3 style="font-size:1.15rem;font-weight:800;">${escapeHtml(b.operatorName || 'BusBooker')} &bull; ${escapeHtml(b.busNumber)}</h3>
                    </div>
                    <span class="badge ${badgeCls}">${escapeHtml(b.status)}</span>
                </div>

                <div class="journey-timeline" style="margin-bottom:1rem;">
                    <div>
                        <div class="point-time">${escapeHtml(dep.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }))}</div>
                        <div class="point-city">${escapeHtml(b.source)} (${escapeHtml(dep.toLocaleDateString())})</div>
                    </div>
                    <i class="fa-solid fa-arrow-right-long" style="color:var(--primary);"></i>
                    <div style="text-align:right;">
                        <div class="point-time">${escapeHtml(arr.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }))}</div>
                        <div class="point-city">${escapeHtml(b.destination)}</div>
                    </div>
                </div>

                <div style="display:flex;gap:1.5rem;flex-wrap:wrap;font-size:0.86rem;color:var(--text-muted);border-top:1px dashed var(--border-color);padding-top:0.75rem;">
                    <span><strong>Contact:</strong> ${escapeHtml(b.contactEmail)}</span>
                    <span><strong>Total:</strong> $${Number(b.totalAmount || 0).toFixed(2)}</span>
                    <span><strong>Payment:</strong> ${escapeHtml(b.paymentStatus)}</span>
                </div>
            </div>

            <div class="ticket-stub">
                <div style="font-size:0.74rem;font-weight:700;color:var(--text-muted);text-transform:uppercase;">Seats</div>
                <div style="font-size:1.6rem;font-weight:800;color:var(--primary);margin:0.25rem 0 0.8rem;">
                    ${escapeHtml((b.seatNumbers || []).join(', '))}
                </div>
                ${actions}
            </div>
        </article>
    `;
}

async function handleCancelBooking(bookingId, pnr) {
    if (!confirm(`Cancel reservation ${pnr}? Seats will be released immediately and refund processed.`)) return;
    try {
        const res = await apiFetch(`/api/bookings/cancel/${encodeURIComponent(bookingId)}`, { method: 'PUT' });
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Cancellation failed');
        showToast(data.message || 'Booking cancelled', 'success');
        if (document.getElementById('booking-list')) {
            loadMyBookings();
        } else if (document.getElementById('recent-bookings-body')) {
            initAdminDashboard();
        }
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ---------- Profile Page ----------
async function initProfilePage() {
    if (!requireAuth()) return;
    try {
        const res = await apiFetch('/api/profile');
        const data = await res.json();
        if (data.success && data.data) {
            document.getElementById('prof-name').value = data.data.name || '';
            document.getElementById('prof-email').value = data.data.email || '';
            document.getElementById('prof-phone').value = data.data.phone || '';
            document.getElementById('prof-role').textContent = data.data.role;
        }
    } catch (err) {
        showToast('Failed to load profile', 'error');
    }
}

async function handleProfileUpdate(event) {
    event.preventDefault();
    try {
        const res = await apiFetch('/api/profile', {
            method: 'PUT',
            body: JSON.stringify({
                name: document.getElementById('prof-name').value.trim(),
                phone: document.getElementById('prof-phone').value.trim()
            })
        });
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Update failed');
        showToast('Profile updated!', 'success');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handlePasswordChange(event) {
    event.preventDefault();
    try {
        const res = await apiFetch('/api/profile/password', {
            method: 'PUT',
            body: JSON.stringify({
                currentPassword: document.getElementById('curr-pass').value,
                newPassword: document.getElementById('new-pass').value
            })
        });
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Failed to change password');
        event.target.reset();
        showToast('Password updated successfully', 'success');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ---------- Admin Dashboard & Reports ----------
async function initAdminDashboard() {
    if (!requireAuth('ROLE_ADMIN')) return;
    showAdminIdentity();
    try {
        const [repRes, bookRes] = await Promise.all([
            apiFetch('/api/admin/reports/summary'),
            apiFetch('/api/bookings?size=12&page=0')
        ]);
        const repJson = await repRes.json();
        const bookJson = await bookRes.json();

        if (repJson.success && repJson.data) {
            const r = repJson.data;
            document.getElementById('kpi-revenue').textContent = `$${Number(r.netRevenue || 0).toFixed(2)}`;
            const revSub = document.getElementById('kpi-revenue-sub');
            if (revSub) revSub.textContent = `Gross $${Number(r.totalRevenue || 0).toFixed(2)} \u2022 Refunded $${Number(r.totalRefunded || 0).toFixed(2)}`;

            document.getElementById('kpi-bookings').textContent = `${r.confirmedBookings} / ${r.totalBookings}`;
            const bookSub = document.getElementById('kpi-bookings-sub');
            if (bookSub) bookSub.textContent = `${r.heldBookings} held \u2022 ${r.cancelledBookings} cancelled`;

            document.getElementById('kpi-occupancy').textContent = `${r.averageOccupancyPercent}%`;
            const occBar = document.getElementById('kpi-occupancy-bar');
            if (occBar) occBar.style.width = `${Math.min(100, r.averageOccupancyPercent)}%`;

            document.getElementById('kpi-fleet').textContent = `${r.totalBuses} Buses \u2022 ${r.totalRoutes} Routes`;
            const usrSub = document.getElementById('kpi-users-sub');
            if (usrSub) usrSub.textContent = `${r.totalSchedules} schedules \u2022 ${r.totalUsers} users`;

            const topBody = document.getElementById('top-routes-body');
            if (topBody) {
                topBody.innerHTML = (r.topRoutes || []).length
                    ? r.topRoutes.map(tr => `<tr><td><strong>${escapeHtml(tr.route)}</strong></td><td><span class="badge badge-info">${tr.bookingsCount}</span></td><td><strong>$${Number(tr.revenue).toFixed(2)}</strong></td></tr>`).join('')
                    : '<tr><td colspan="3" style="text-align:center;color:var(--text-muted);padding:1.5rem;">No confirmed route revenue yet</td></tr>';
            }
        }

        const recentBody = document.getElementById('recent-bookings-body');
        if (recentBody && bookJson.success && bookJson.data) {
            const list = bookJson.data.content || [];
            recentBody.innerHTML = list.length
                ? list.map(b => {
                    const badgeCls = b.status === 'CONFIRMED' ? 'badge-success' : (b.status === 'CANCELLED' ? 'badge-danger' : 'badge-warning');
                    const actionBtn = b.status === 'CONFIRMED'
                        ? `<button type="button" onclick="handleCancelBooking('${escapeHtml(b.id)}', '${escapeHtml(b.pnr)}')" class="btn btn-danger-outline btn-sm" title="Cancel & Refund"><i class="fa-solid fa-ban"></i></button>`
                        : `<span style="font-size:0.78rem;color:var(--text-muted);">&mdash;</span>`;
                    return `
                        <tr>
                            <td><strong>${escapeHtml(b.pnr)}</strong><div style="font-size:0.76rem;color:var(--text-muted);">${escapeHtml(b.contactEmail || '-')}</div></td>
                            <td>${escapeHtml(b.source)} &rarr; ${escapeHtml(b.destination)}</td>
                            <td>${escapeHtml((b.seatNumbers || []).join(', '))}</td>
                            <td><span class="badge ${badgeCls}">${escapeHtml(b.status)}</span></td>
                            <td><strong>$${Number(b.totalAmount || 0).toFixed(2)}</strong></td>
                            <td>${actionBtn}</td>
                        </tr>`;
                }).join('')
                : '<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:1.5rem;">No bookings recorded yet</td></tr>';
        }
    } catch (err) {
        showToast('Failed to load admin analytics', 'error');
    }
}

// ---------- Admin CRUD: Buses ----------
async function loadAdminBuses() {
    if (!requireAuth('ROLE_ADMIN')) return;
    showAdminIdentity();
    const tbody = document.getElementById('admin-buses-body');
    if (!tbody) return;
    try {
        const res = await apiFetch('/api/buses?size=100');
        const data = await res.json();
        adminBusesCache = (data.data && data.data.content) || [];
        const cntEl = document.getElementById('buses-count');
        if (cntEl) cntEl.textContent = adminBusesCache.length;

        tbody.innerHTML = adminBusesCache.length
            ? adminBusesCache.map((b, idx) => {
                const amenities = (b.amenities || []).map(a => `<span class="badge badge-info">${escapeHtml(a)}</span>`).join(' ');
                return `
                    <tr>
                        <td><strong>${escapeHtml(b.busNumber)}</strong></td>
                        <td>${escapeHtml(b.operatorName)}</td>
                        <td><span class="badge badge-primary">${escapeHtml((b.busType || '').replace(/_/g, ' '))}</span></td>
                        <td><strong>${b.totalSeats}</strong> seats</td>
                        <td>${amenities || '-'}</td>
                        <td style="white-space:nowrap;">
                            <button type="button" onclick="editAdminBus(${idx})" class="btn btn-secondary btn-sm" title="Edit Bus"><i class="fa-solid fa-pen"></i></button>
                            <button type="button" onclick="deleteAdminBus('${escapeHtml(b.id)}')" class="btn btn-danger-outline btn-sm" title="Delete Bus"><i class="fa-solid fa-trash"></i></button>
                        </td>
                    </tr>`;
            }).join('')
            : '<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:1.5rem;">No buses in fleet yet. Add one above.</td></tr>';
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="6" style="text-align:center;color:var(--danger);">Failed to load buses.</td></tr>';
    }
}

function editAdminBus(idx) {
    const b = adminBusesCache[idx];
    if (!b) return;
    document.getElementById('edit-bus-id').value = b.id;
    document.getElementById('bus-number').value = b.busNumber || '';
    document.getElementById('bus-operator').value = b.operatorName || '';
    document.getElementById('bus-type').value = b.busType || 'AC_SLEEPER';
    document.getElementById('bus-seats').value = b.totalSeats || 40;
    document.getElementById('bus-amenities').value = (b.amenities || []).join(', ');
    document.getElementById('bus-form-title').innerHTML = `<i class="fa-solid fa-pen-to-square" style="color:var(--accent);"></i> Edit Bus (${escapeHtml(b.busNumber)})`;
    document.getElementById('bus-submit-btn').innerHTML = `<i class="fa-solid fa-floppy-disk"></i> Update Bus`;
    document.getElementById('bus-cancel-edit-btn').style.display = 'inline-flex';
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetBusForm() {
    document.getElementById('bus-form')?.reset();
    document.getElementById('edit-bus-id').value = '';
    document.getElementById('bus-form-title').innerHTML = `<i class="fa-solid fa-circle-plus" style="color:var(--primary);"></i> Register New Bus`;
    document.getElementById('bus-submit-btn').innerHTML = `<i class="fa-solid fa-plus"></i> Add Bus to Fleet`;
    document.getElementById('bus-cancel-edit-btn').style.display = 'none';
}

async function handleSaveBus(event) {
    event.preventDefault();
    const f = event.target;
    const btn = document.getElementById('bus-submit-btn');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Saving...';

    const editId = document.getElementById('edit-bus-id').value.trim();
    const amenitiesRaw = f.amenities.value.trim();
    const payload = {
        busNumber: f.busNumber.value.trim(),
        operatorName: f.operatorName.value.trim(),
        busType: f.busType.value,
        totalSeats: parseInt(f.totalSeats.value, 10),
        amenities: amenitiesRaw ? amenitiesRaw.split(',').map(s => s.trim()).filter(Boolean) : ['AC', 'Wi-Fi', 'Live GPS']
    };
    try {
        const url = editId ? `/api/buses/${encodeURIComponent(editId)}` : '/api/buses';
        const method = editId ? 'PUT' : 'POST';
        const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Failed to save bus');
        resetBusForm();
        showToast(editId ? 'Bus updated successfully!' : 'Bus added to fleet!', 'success');
        loadAdminBuses();
    } catch (err) {
        showToast(err.message, 'error');
    } finally {
        btn.disabled = false;
        btn.innerHTML = document.getElementById('edit-bus-id').value ? '<i class="fa-solid fa-floppy-disk"></i> Update Bus' : orig;
    }
}

async function deleteAdminBus(id) {
    if (!confirm('Delete this bus from fleet?')) return;
    const res = await apiFetch(`/api/buses/${encodeURIComponent(id)}`, { method: 'DELETE' });
    if (res.ok) {
        showToast('Bus removed', 'success');
        loadAdminBuses();
    }
}

// ---------- Admin CRUD: Routes ----------
async function loadAdminRoutes() {
    if (!requireAuth('ROLE_ADMIN')) return;
    showAdminIdentity();
    const tbody = document.getElementById('admin-routes-body');
    if (!tbody) return;
    try {
        const res = await apiFetch('/api/routes?size=100');
        const data = await res.json();
        adminRoutesCache = (data.data && data.data.content) || [];
        const cntEl = document.getElementById('routes-count');
        if (cntEl) cntEl.textContent = adminRoutesCache.length;

        tbody.innerHTML = adminRoutesCache.length
            ? adminRoutesCache.map((r, idx) => {
                const hrs = Math.floor(r.estimatedDurationMinutes / 60);
                const mins = r.estimatedDurationMinutes % 60;
                const durLabel = hrs > 0 ? `${hrs}h ${mins}m` : `${mins}m`;
                return `
                    <tr>
                        <td><strong>${escapeHtml(r.source)} &rarr; ${escapeHtml(r.destination)}</strong></td>
                        <td>${r.distanceKm} km</td>
                        <td><span class="badge badge-info">${durLabel}</span></td>
                        <td style="font-size:0.84rem;color:var(--text-muted);">${escapeHtml((r.stops || []).join(' \u2192 '))}</td>
                        <td style="white-space:nowrap;">
                            <button type="button" onclick="editAdminRoute(${idx})" class="btn btn-secondary btn-sm" title="Edit Route"><i class="fa-solid fa-pen"></i></button>
                            <button type="button" onclick="deleteAdminRoute('${escapeHtml(r.id)}')" class="btn btn-danger-outline btn-sm" title="Delete Route"><i class="fa-solid fa-trash"></i></button>
                        </td>
                    </tr>`;
            }).join('')
            : '<tr><td colspan="5" style="text-align:center;color:var(--text-muted);padding:1.5rem;">No routes configured yet.</td></tr>';
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--danger);">Failed to load routes.</td></tr>';
    }
}

function editAdminRoute(idx) {
    const r = adminRoutesCache[idx];
    if (!r) return;
    document.getElementById('edit-route-id').value = r.id;
    document.getElementById('route-source').value = r.source || '';
    document.getElementById('route-dest').value = r.destination || '';
    document.getElementById('route-dist').value = r.distanceKm || 100;
    document.getElementById('route-dur').value = r.estimatedDurationMinutes || 120;
    document.getElementById('route-stops').value = (r.stops || []).join(', ');
    document.getElementById('route-form-title').innerHTML = `<i class="fa-solid fa-pen-to-square" style="color:var(--accent);"></i> Edit Route (${escapeHtml(r.source)} \u2192 ${escapeHtml(r.destination)})`;
    document.getElementById('route-submit-btn').innerHTML = `<i class="fa-solid fa-floppy-disk"></i> Update Corridor`;
    document.getElementById('route-cancel-edit-btn').style.display = 'inline-flex';
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetRouteForm() {
    document.getElementById('route-form')?.reset();
    document.getElementById('edit-route-id').value = '';
    document.getElementById('route-form-title').innerHTML = `<i class="fa-solid fa-circle-plus" style="color:var(--primary);"></i> Create New Corridor`;
    document.getElementById('route-submit-btn').innerHTML = `<i class="fa-solid fa-plus"></i> Save Corridor Route`;
    document.getElementById('route-cancel-edit-btn').style.display = 'none';
}

async function handleSaveRoute(event) {
    event.preventDefault();
    const f = event.target;
    const btn = document.getElementById('route-submit-btn');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Saving...';

    const editId = document.getElementById('edit-route-id').value.trim();
    const stopsRaw = f.stops.value.trim();
    const payload = {
        source: f.source.value.trim(),
        destination: f.destination.value.trim(),
        distanceKm: parseInt(f.distanceKm.value, 10),
        estimatedDurationMinutes: parseInt(f.estimatedDurationMinutes.value, 10),
        stops: stopsRaw ? stopsRaw.split(',').map(s => s.trim()).filter(Boolean) : []
    };
    try {
        const url = editId ? `/api/routes/${encodeURIComponent(editId)}` : '/api/routes';
        const method = editId ? 'PUT' : 'POST';
        const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Failed to save route');
        resetRouteForm();
        showToast(editId ? 'Route updated!' : 'Route created!', 'success');
        loadAdminRoutes();
    } catch (err) {
        showToast(err.message, 'error');
    } finally {
        btn.disabled = false;
        btn.innerHTML = document.getElementById('edit-route-id').value ? '<i class="fa-solid fa-floppy-disk"></i> Update Corridor' : orig;
    }
}

async function deleteAdminRoute(id) {
    if (!confirm('Delete this route?')) return;
    const res = await apiFetch(`/api/routes/${encodeURIComponent(id)}`, { method: 'DELETE' });
    if (res.ok) {
        showToast('Route deleted', 'success');
        loadAdminRoutes();
    }
}

// ---------- Admin CRUD: Schedules ----------
function setDefaultScheduleTimes() {
    const pad = n => String(n).padStart(2, '0');
    const fmt = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
    const dep = new Date(); dep.setDate(dep.getDate() + 1); dep.setHours(21, 0, 0, 0);
    const arr = new Date(dep); arr.setHours(arr.getHours() + 8);
    if (document.getElementById('sched-dep')) document.getElementById('sched-dep').value = fmt(dep);
    if (document.getElementById('sched-arr')) document.getElementById('sched-arr').value = fmt(arr);
}

async function initAdminSchedulesPage() {
    if (!requireAuth('ROLE_ADMIN')) return;
    showAdminIdentity();
    setDefaultScheduleTimes();

    const [busRes, routeRes] = await Promise.all([
        apiFetch('/api/buses?size=100'),
        apiFetch('/api/routes?size=100')
    ]);
    const busJson = await busRes.json();
    const routeJson = await routeRes.json();

    const busSel = document.getElementById('sched-bus-id');
    const routeSel = document.getElementById('sched-route-id');
    if (busSel && busJson.success) {
        const list = busJson.data.content || [];
        busSel.innerHTML = list.length
            ? list.map(b => `<option value="${escapeHtml(b.id)}">${escapeHtml(b.busNumber)} (${escapeHtml(b.operatorName)} - ${b.totalSeats} seats)</option>`).join('')
            : '<option value="">No buses available (create bus first)</option>';
    }
    if (routeSel && routeJson.success) {
        const list = routeJson.data.content || [];
        routeSel.innerHTML = list.length
            ? list.map(r => `<option value="${escapeHtml(r.id)}">${escapeHtml(r.source)} \u2192 ${escapeHtml(r.destination)} (${r.distanceKm}km)</option>`).join('')
            : '<option value="">No routes available (create route first)</option>';
    }
    loadAdminSchedules();
}

async function loadAdminSchedules() {
    const tbody = document.getElementById('admin-schedules-body');
    if (!tbody) return;
    try {
        const res = await apiFetch('/api/schedules?size=100');
        const data = await res.json();
        adminSchedulesCache = (data.data && data.data.content) || [];
        const cntEl = document.getElementById('schedules-count');
        if (cntEl) cntEl.textContent = adminSchedulesCache.length;

        tbody.innerHTML = adminSchedulesCache.length
            ? adminSchedulesCache.map((s, idx) => {
                const booked = Math.max(0, s.totalSeats - s.availableSeats);
                const pct = s.totalSeats > 0 ? Math.round((booked / s.totalSeats) * 100) : 0;
                const fillClr = pct > 80 ? 'var(--danger)' : (pct > 40 ? 'var(--warning)' : 'var(--success)');
                const depStr = new Date(s.departureTime).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
                const arrStr = new Date(s.arrivalTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
                return `
                    <tr>
                        <td><strong>${escapeHtml(s.busNumber)}</strong><div style="font-size:0.78rem;color:var(--text-muted);">${escapeHtml(s.operatorName)}</div></td>
                        <td><strong>${escapeHtml(s.source)} &rarr; ${escapeHtml(s.destination)}</strong></td>
                        <td>${escapeHtml(depStr)} &rarr; ${escapeHtml(arrStr)}</td>
                        <td><strong>$${Number(s.baseFare).toFixed(2)}</strong></td>
                        <td>
                            <div style="font-size:0.82rem;font-weight:700;">${s.availableSeats} / ${s.totalSeats} left (${pct}% full)</div>
                            <div class="occupancy-bar"><div class="occupancy-fill" style="width:${pct}%;background:${fillClr};"></div></div>
                        </td>
                        <td style="white-space:nowrap;">
                            <button type="button" onclick="editAdminSchedule(${idx})" class="btn btn-secondary btn-sm" title="Edit Schedule"><i class="fa-solid fa-pen"></i></button>
                            <button type="button" onclick="cancelAdminSchedule('${escapeHtml(s.id)}')" class="btn btn-danger-outline btn-sm" title="Cancel Schedule"><i class="fa-solid fa-ban"></i></button>
                        </td>
                    </tr>`;
            }).join('')
            : '<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:1.5rem;">No active schedules published yet.</td></tr>';
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="6" style="text-align:center;color:var(--danger);">Failed to load schedules.</td></tr>';
    }
}

function editAdminSchedule(idx) {
    const s = adminSchedulesCache[idx];
    if (!s) return;
    document.getElementById('edit-sched-id').value = s.id;
    document.getElementById('sched-bus-id').value = s.busId;
    document.getElementById('sched-route-id').value = s.routeId;
    document.getElementById('sched-dep').value = (s.departureTime || '').slice(0, 16);
    document.getElementById('sched-arr').value = (s.arrivalTime || '').slice(0, 16);
    document.getElementById('sched-fare').value = s.baseFare;
    document.getElementById('schedule-form-title').innerHTML = `<i class="fa-solid fa-pen-to-square" style="color:var(--accent);"></i> Edit Schedule (${escapeHtml(s.busNumber)})`;
    document.getElementById('sched-submit-btn').innerHTML = `<i class="fa-solid fa-floppy-disk"></i> Update Schedule`;
    document.getElementById('sched-cancel-edit-btn').style.display = 'inline-flex';
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function resetScheduleForm() {
    document.getElementById('schedule-form')?.reset();
    document.getElementById('edit-sched-id').value = '';
    setDefaultScheduleTimes();
    document.getElementById('schedule-form-title').innerHTML = `<i class="fa-solid fa-calendar-plus" style="color:var(--primary);"></i> Schedule Departure`;
    document.getElementById('sched-submit-btn').innerHTML = `<i class="fa-solid fa-calendar-plus"></i> Publish Schedule`;
    document.getElementById('sched-cancel-edit-btn').style.display = 'none';
}

async function handleSaveSchedule(event) {
    event.preventDefault();
    const f = event.target;
    const btn = document.getElementById('sched-submit-btn');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Saving...';

    const editId = document.getElementById('edit-sched-id').value.trim();
    const payload = {
        busId: f.busId.value,
        routeId: f.routeId.value,
        departureTime: f.departureTime.value,
        arrivalTime: f.arrivalTime.value,
        baseFare: parseFloat(f.baseFare.value)
    };
    try {
        const url = editId ? `/api/schedules/${encodeURIComponent(editId)}` : '/api/schedules';
        const method = editId ? 'PUT' : 'POST';
        const res = await apiFetch(url, { method, body: JSON.stringify(payload) });
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Failed to schedule trip');
        resetScheduleForm();
        showToast(editId ? 'Schedule updated!' : 'Schedule published!', 'success');
        loadAdminSchedules();
    } catch (err) {
        showToast(err.message, 'error');
    } finally {
        btn.disabled = false;
        btn.innerHTML = document.getElementById('edit-sched-id').value ? '<i class="fa-solid fa-floppy-disk"></i> Update Schedule' : orig;
    }
}

async function cancelAdminSchedule(id) {
    if (!confirm('Cancel this scheduled departure?')) return;
    const res = await apiFetch(`/api/schedules/${encodeURIComponent(id)}`, { method: 'DELETE' });
    if (res.ok) {
        showToast('Schedule cancelled', 'success');
        loadAdminSchedules();
    }
}
