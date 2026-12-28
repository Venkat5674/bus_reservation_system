// ==============================================================================
// Checkout Flow: Passenger Details -> Test-Mode Payment -> 3D Ticket Flip & PDF
// ==============================================================================

let activeBooking = null;
let countdownTimer = null;

function startHoldCountdown(expiresIso, onExpired) {
    const el = document.getElementById('hold-countdown');
    const pill = document.getElementById('timer-pill');
    if (!el || !expiresIso) return;

    const expiryMs = new Date(expiresIso).getTime();
    clearInterval(countdownTimer);

    function tick() {
        const diff = Math.floor((expiryMs - Date.now()) / 1000);
        if (diff <= 0) {
            clearInterval(countdownTimer);
            el.textContent = '00:00 (EXPIRED)';
            if (pill) pill.classList.add('urgent');
            if (onExpired) onExpired();
            return;
        }
        const m = String(Math.floor(diff / 60)).padStart(2, '0');
        const s = String(diff % 60).padStart(2, '0');
        el.textContent = `${m}:${s}`;
        if (pill && diff <= 60) pill.classList.add('urgent');
    }
    tick();
    countdownTimer = setInterval(tick, 1000);
}

// ---------- Passenger Details Page ----------
async function initPassengerDetailsPage() {
    if (!requireAuth()) return;
    const bookingId = new URLSearchParams(window.location.search).get('bookingId');
    if (!bookingId) {
        window.location.href = '/bus-search';
        return;
    }

    try {
        const res = await apiFetch(`/api/bookings/${encodeURIComponent(bookingId)}`);
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Booking hold not found');
        activeBooking = data.data;

        if (activeBooking.status === 'CONFIRMED') {
            window.location.href = `/confirmation?bookingId=${encodeURIComponent(activeBooking.id)}`;
            return;
        }
        if (activeBooking.status !== 'HELD') {
            throw new Error(`This seat hold is ${activeBooking.status}. Please select seats again.`);
        }

        document.getElementById('contactName').value = activeBooking.contactName || '';
        document.getElementById('contactEmail').value = activeBooking.contactEmail || '';
        document.getElementById('contactPhone').value = activeBooking.contactPhone || '';

        renderBookingSummarySidebar(activeBooking);
        renderPassengerInputs(activeBooking);
        startHoldCountdown(activeBooking.holdExpiresAt, () => {
            showToast('Seat hold expired. Redirecting back to seat selection.', 'error');
            setTimeout(() => {
                window.location.href = `/seat-selection?scheduleId=${encodeURIComponent(activeBooking.scheduleId)}`;
            }, 1500);
        });
    } catch (err) {
        document.getElementById('checkout-container').innerHTML = `
            <div class="state-box">
                <i class="fa-solid fa-clock fa-3x" style="color: var(--danger); margin-bottom: 1rem;"></i>
                <h3>${escapeHtml(err.message)}</h3>
                <a href="/bus-search" class="btn btn-primary" style="margin-top: 1.25rem;">Find Another Bus</a>
            </div>
        `;
    }
}

function renderPassengerInputs(booking) {
    const container = document.getElementById('passenger-forms-list');
    if (!container) return;
    container.innerHTML = (booking.seatNumbers || []).map((seat, i) => `
        <div class="card" style="padding: 1.25rem; margin-bottom: 1rem; background: #f8fafc;">
            <div style="font-weight: 800; margin-bottom: 0.75rem; color: var(--primary);">
                <i class="fa-solid fa-couch"></i> Passenger ${i + 1} &mdash; Seat #${seat}
            </div>
            <div style="display: grid; grid-template-columns: 2fr 1fr 1fr; gap: 0.9rem;">
                <div class="form-group" style="margin-bottom: 0;">
                    <label>Full Name</label>
                    <input type="text" class="form-control pax-name" data-seat="${seat}" required placeholder="Passenger full name">
                </div>
                <div class="form-group" style="margin-bottom: 0;">
                    <label>Age</label>
                    <input type="number" min="1" max="120" class="form-control pax-age" data-seat="${seat}" value="25" required>
                </div>
                <div class="form-group" style="margin-bottom: 0;">
                    <label>Gender</label>
                    <select class="form-control pax-gender" data-seat="${seat}" required>
                        <option value="MALE">Male</option>
                        <option value="FEMALE">Female</option>
                        <option value="OTHER">Other</option>
                    </select>
                </div>
            </div>
        </div>
    `).join('');
}

async function submitPassengerDetails(event) {
    event.preventDefault();
    if (!activeBooking) return;

    const btn = event.target.querySelector('button[type="submit"]');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Saving Details...';

    const passengers = (activeBooking.seatNumbers || []).map(seat => ({
        seatNumber: seat,
        name: document.querySelector(`.pax-name[data-seat="${seat}"]`).value.trim(),
        age: parseInt(document.querySelector(`.pax-age[data-seat="${seat}"]`).value, 10),
        gender: document.querySelector(`.pax-gender[data-seat="${seat}"]`).value
    }));

    try {
        const res = await apiFetch(`/api/bookings/${encodeURIComponent(activeBooking.id)}/passengers`, {
            method: 'PUT',
            body: JSON.stringify({
                contactName: document.getElementById('contactName').value.trim(),
                contactEmail: document.getElementById('contactEmail').value.trim(),
                contactPhone: document.getElementById('contactPhone').value.trim(),
                passengers
            })
        });
        const data = await res.json();
        if (!res.ok || !data.success) {
            throw new Error(data.message || 'Validation error');
        }
        window.location.href = `/payment?bookingId=${encodeURIComponent(activeBooking.id)}`;
    } catch (err) {
        showToast(err.message, 'error');
        btn.disabled = false;
        btn.innerHTML = orig;
    }
}

// ---------- Test-Mode Payment Page ----------
async function initPaymentPage() {
    if (!requireAuth()) return;
    const bookingId = new URLSearchParams(window.location.search).get('bookingId');
    if (!bookingId) {
        window.location.href = '/bus-search';
        return;
    }

    try {
        const res = await apiFetch(`/api/bookings/${encodeURIComponent(bookingId)}`);
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Booking not found');
        activeBooking = data.data;

        if (activeBooking.status === 'CONFIRMED') {
            window.location.href = `/confirmation?bookingId=${encodeURIComponent(activeBooking.id)}`;
            return;
        }
        if (activeBooking.status !== 'HELD') {
            throw new Error(`Cannot pay for booking in ${activeBooking.status} status.`);
        }

        renderBookingSummarySidebar(activeBooking);
        startHoldCountdown(activeBooking.holdExpiresAt, () => {
            showToast('5-minute seat hold expired before payment.', 'error');
            setTimeout(() => { window.location.href = '/bus-search'; }, 1500);
        });
    } catch (err) {
        document.getElementById('payment-container').innerHTML = `
            <div class="state-box">
                <i class="fa-solid fa-triangle-exclamation fa-3x" style="color: var(--danger); margin-bottom: 1rem;"></i>
                <h3>${escapeHtml(err.message)}</h3>
                <a href="/bus-search" class="btn btn-primary" style="margin-top: 1.25rem;">Search Buses</a>
            </div>
        `;
    }
}

async function submitTestPayment(event) {
    event.preventDefault();
    if (!activeBooking) return;

    const btn = document.getElementById('pay-submit-btn');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Authorizing Test Payment...';
    const errBox = document.getElementById('payment-error-box');
    if (errBox) errBox.style.display = 'none';

    const method = document.getElementById('payment-method').value;
    const accountRef = document.getElementById('account-reference').value.trim();
    const simulateFailure = document.getElementById('simulate-failure')?.checked || false;

    try {
        const res = await apiFetch('/api/payments/process', {
            method: 'POST',
            body: JSON.stringify({
                bookingId: activeBooking.id,
                paymentMethod: method,
                accountReference: accountRef,
                simulateFailure
            })
        });
        const data = await res.json();
        if (!res.ok || !data.success) {
            throw new Error(data.message || 'Payment declined');
        }
        showToast('Payment approved! Generating e-ticket...', 'success');
        window.location.href = `/confirmation?bookingId=${encodeURIComponent(activeBooking.id)}`;
    } catch (err) {
        if (errBox) {
            errBox.textContent = err.message;
            errBox.style.display = 'flex';
        }
        showToast(err.message, 'error');
        btn.disabled = false;
        btn.innerHTML = orig;
    }
}

// ---------- Confirmation Page (3D Ticket Flip + PDF Download) ----------
async function initConfirmationPage() {
    if (!requireAuth()) return;
    const bookingId = new URLSearchParams(window.location.search).get('bookingId');
    if (!bookingId) {
        window.location.href = '/my-bookings';
        return;
    }

    try {
        const res = await apiFetch(`/api/bookings/${encodeURIComponent(bookingId)}`);
        const data = await res.json();
        if (!res.ok || !data.success) throw new Error(data.message || 'Ticket not found');
        activeBooking = data.data;

        document.getElementById('conf-pnr').textContent = activeBooking.pnr;
        document.getElementById('conf-route').textContent = `${activeBooking.source} \u2192 ${activeBooking.destination}`;
        document.getElementById('conf-bus').textContent = `${activeBooking.operatorName} (${activeBooking.busNumber})`;
        document.getElementById('conf-dep').textContent = new Date(activeBooking.departureTime).toLocaleString();
        document.getElementById('conf-seats').textContent = (activeBooking.seatNumbers || []).join(', ');
        document.getElementById('conf-total').textContent = `$${Number(activeBooking.totalAmount || 0).toFixed(2)}`;
        document.getElementById('conf-base').textContent = `$${Number(activeBooking.baseFare || 0).toFixed(2)}`;
        document.getElementById('conf-tax').textContent = `$${Number(activeBooking.taxAmount || 0).toFixed(2)}`;
        document.getElementById('conf-status').textContent = activeBooking.status;
        document.getElementById('conf-contact').textContent = activeBooking.contactEmail || '-';
    } catch (err) {
        document.getElementById('confirmation-container').innerHTML = `
            <div class="state-box">
                <h3>${escapeHtml(err.message)}</h3>
                <a href="/my-bookings" class="btn btn-primary" style="margin-top: 1rem;">View My Bookings</a>
            </div>
        `;
    }
}

function flipTicketCard() {
    const card = document.getElementById('ticket-flip-card');
    if (card) card.classList.toggle('flipped');
}

async function downloadTicketPdf(bookingId, pnrLabel) {
    const token = getToken();
    if (!token) return;
    try {
        showToast('Preparing E-Ticket PDF...', 'info');
        const res = await fetch(`/api/tickets/${encodeURIComponent(bookingId)}/pdf`, {
            headers: { 'Authorization': 'Bearer ' + token }
        });
        if (!res.ok) throw new Error('Unable to download PDF ticket');
        const blob = await res.blob();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `BusBooker-Ticket-${pnrLabel || bookingId}.pdf`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        window.URL.revokeObjectURL(url);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function renderBookingSummarySidebar(b) {
    const el = document.getElementById('checkout-summary-card');
    if (!el) return;
    el.innerHTML = `
        <h3 style="font-size: 1.1rem; font-weight: 800; margin-bottom: 1rem;">Trip & Fare Summary</h3>
        <div style="font-size: 0.9rem; display: flex; flex-direction: column; gap: 0.55rem;">
            <div><strong>Route:</strong> ${escapeHtml(b.source)} &rarr; ${escapeHtml(b.destination)}</div>
            <div><strong>Coach:</strong> ${escapeHtml(b.operatorName)} (${escapeHtml(b.busNumber)})</div>
            <div><strong>Departure:</strong> ${escapeHtml(new Date(b.departureTime).toLocaleString())}</div>
            <div><strong>Seats:</strong> ${(b.seatNumbers || []).map(s => '#' + s).join(', ')}</div>
            <hr style="border: none; border-top: 1px dashed var(--border-color); margin: 0.35rem 0;">
            <div style="display:flex;justify-content:space-between;"><span>Base Fare</span><strong>$${Number(b.baseFare).toFixed(2)}</strong></div>
            <div style="display:flex;justify-content:space-between;"><span>Taxes (5%)</span><strong>$${Number(b.taxAmount).toFixed(2)}</strong></div>
            <div style="display:flex;justify-content:space-between;font-size:1.15rem;color:var(--primary);font-weight:800;padding-top:0.4rem;border-top:1px solid var(--border-color);">
                <span>Total Payable</span><span>$${Number(b.totalAmount).toFixed(2)}</span>
            </div>
        </div>
    `;
}
