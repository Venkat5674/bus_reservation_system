// ==============================================================================
// Perspective 3D / 2D Interactive Seat Selection & 5-Minute Seat Hold
// ==============================================================================

let seatMapData = null;
let scheduleInfo = null;
let selectedSeats = new Set();
let isPerspective3D = true;

async function initSeatSelectionPage() {
    const params = new URLSearchParams(window.location.search);
    const scheduleId = params.get('scheduleId');
    const grid = document.getElementById('seat-grid');

    if (!scheduleId) {
        showSeatError('Missing schedule ID. Please select a bus from search results.');
        return;
    }

    if (typeof isReducedMotionPreferred === 'function' && isReducedMotionPreferred()) {
        isPerspective3D = false;
    }
    applyCoachPerspective();

    try {
        const headers = {};
        const token = getToken();
        if (token) headers['Authorization'] = 'Bearer ' + token;

        const [schedRes, seatsRes] = await Promise.all([
            fetch(`/api/schedules/${encodeURIComponent(scheduleId)}`, { headers }),
            fetch(`/api/schedules/${encodeURIComponent(scheduleId)}/seats`, { headers })
        ]);

        const schedJson = await schedRes.json();
        const seatsJson = await seatsRes.json();

        if (!schedJson.success || !seatsJson.success) {
            throw new Error(schedJson.message || seatsJson.message || 'Unable to load seat map');
        }

        scheduleInfo = schedJson.data;
        seatMapData = seatsJson.data;

        document.getElementById('trip-header-title').textContent =
            `${scheduleInfo.source} \u2192 ${scheduleInfo.destination}`;
        document.getElementById('trip-header-sub').textContent =
            `${scheduleInfo.operatorName} (${scheduleInfo.busNumber}) \u2022 ${new Date(scheduleInfo.departureTime).toLocaleString()}`;

        renderCoachSeats();
        updateFareSummary();
    } catch (err) {
        showSeatError(err.message || 'Failed to load live seat layout');
    }
}

function toggleCoachPerspective() {
    isPerspective3D = !isPerspective3D;
    applyCoachPerspective();
}

function applyCoachPerspective() {
    const container = document.getElementById('coach-container');
    const btn = document.getElementById('toggle-perspective-btn');
    if (!container) return;
    const reduced = typeof isReducedMotionPreferred === 'function' && isReducedMotionPreferred();
    const use3d = isPerspective3D && !reduced;
    container.classList.toggle('mode-3d', use3d);
    container.classList.toggle('mode-2d', !use3d);
    if (btn) {
        btn.innerHTML = use3d
            ? '<i class="fa-solid fa-table-cells"></i> Switch to 2D Flat Map'
            : '<i class="fa-solid fa-cubes"></i> Switch to 3D Perspective';
    }
}

function renderCoachSeats() {
    const grid = document.getElementById('seat-grid');
    if (!grid || !seatMapData) return;
    grid.innerHTML = '';

    const confirmed = new Set(seatMapData.confirmedSeats || []);
    const heldOther = new Set(seatMapData.heldSeats || []);
    const myHeld = new Set(seatMapData.myHeldSeats || []);
    const total = seatMapData.totalSeats || 40;
    const rows = Math.ceil(total / 4);

    let seatNo = 1;
    for (let r = 1; r <= rows; r++) {
        for (let col = 0; col < 5; col++) {
            if (col === 2) {
                const aisle = document.createElement('div');
                aisle.className = 'seat-aisle';
                aisle.textContent = `R${r}`;
                grid.appendChild(aisle);
                continue;
            }
            if (seatNo > total) {
                const spacer = document.createElement('div');
                grid.appendChild(spacer);
                continue;
            }
            const num = seatNo++;
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'seat-item';
            btn.id = `seat-btn-${num}`;

            if (confirmed.has(num)) {
                btn.classList.add('booked');
                btn.disabled = true;
                btn.setAttribute('aria-label', `Seat ${num} booked`);
                btn.innerHTML = `<i class="fa-solid fa-lock"></i><span>${num}</span>`;
            } else if (heldOther.has(num)) {
                btn.classList.add('held-other');
                btn.disabled = true;
                btn.setAttribute('aria-label', `Seat ${num} temporarily held`);
                btn.innerHTML = `<i class="fa-solid fa-clock"></i><span>${num}</span>`;
            } else {
                if (myHeld.has(num)) btn.classList.add('my-hold');
                if (selectedSeats.has(num)) btn.classList.add('selected');
                btn.setAttribute('aria-label', `Select seat ${num}`);
                btn.innerHTML = `<i class="fa-solid fa-couch"></i><span>${num}</span>`;
                btn.addEventListener('click', () => toggleSeat(num));
            }
            grid.appendChild(btn);
        }
    }
}

function toggleSeat(num) {
    if (selectedSeats.has(num)) {
        selectedSeats.delete(num);
    } else {
        if (selectedSeats.size >= 6) {
            showToast('Maximum 6 seats can be held in a single reservation.', 'error');
            return;
        }
        selectedSeats.add(num);
    }
    const el = document.getElementById(`seat-btn-${num}`);
    if (el) el.classList.toggle('selected', selectedSeats.has(num));
    updateFareSummary();
}

function updateFareSummary() {
    if (!seatMapData) return;
    const seatsArr = Array.from(selectedSeats).sort((a, b) => a - b);
    const base = seatMapData.baseFare * seatsArr.length;
    const tax = base * (seatMapData.taxRate || 0.05);
    const total = base + tax;

    document.getElementById('summary-seats').textContent = seatsArr.length ? seatsArr.map(s => `#${s}`).join(', ') : 'None';
    document.getElementById('summary-base').textContent = `$${base.toFixed(2)}`;
    document.getElementById('summary-tax').textContent = `$${tax.toFixed(2)}`;
    document.getElementById('summary-total').textContent = `$${total.toFixed(2)}`;

    const proceedBtn = document.getElementById('hold-proceed-btn');
    if (proceedBtn) proceedBtn.disabled = seatsArr.length === 0;
}

async function holdSeatsAndProceed() {
    if (!selectedSeats.size) return;
    if (!getToken()) {
        sessionStorage.setItem('redirect_after_login', window.location.pathname + window.location.search);
        showToast('Please login first to hold your seats for 5 minutes.', 'info');
        setTimeout(() => { window.location.href = '/login'; }, 800);
        return;
    }

    const btn = document.getElementById('hold-proceed-btn');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Locking Seats...';

    try {
        const res = await apiFetch('/api/holds', {
            method: 'POST',
            body: JSON.stringify({
                scheduleId: seatMapData.scheduleId,
                seatNumbers: Array.from(selectedSeats).sort((a, b) => a - b)
            })
        });
        const data = await res.json();
        if (!res.ok || !data.success) {
            throw new Error(data.message || 'Could not hold selected seats');
        }
        window.location.href = `/passenger-details?bookingId=${encodeURIComponent(data.data.id)}`;
    } catch (err) {
        showToast(err.message, 'error');
        btn.disabled = false;
        btn.innerHTML = orig;
        initSeatSelectionPage();
    }
}

function showSeatError(msg) {
    const body = document.getElementById('seat-page-content');
    if (body) {
        body.innerHTML = `
            <div class="state-box">
                <i class="fa-solid fa-triangle-exclamation fa-3x" style="color: var(--danger); margin-bottom: 1rem;"></i>
                <h3>${escapeHtml(msg)}</h3>
                <a href="/bus-search" class="btn btn-primary" style="margin-top: 1.25rem;">Back to Bus Search</a>
            </div>
        `;
    }
}
