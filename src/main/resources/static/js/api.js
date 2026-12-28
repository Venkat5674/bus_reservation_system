// ==============================================================================
// Shared API Helpers, Safe Escaping, Auth Navbar & Reduced Motion Preferences
// ==============================================================================

function escapeHtml(val) {
    if (val === null || val === undefined) return '';
    return String(val)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function showToast(message, type = 'info') {
    let toast = document.getElementById('toast');
    if (!toast) {
        toast = document.createElement('div');
        toast.id = 'toast';
        toast.className = 'toast';
        toast.setAttribute('role', 'status');
        toast.setAttribute('aria-live', 'polite');
        document.body.appendChild(toast);
    }
    const icon = type === 'success'
        ? '<i class="fa-solid fa-circle-check"></i> '
        : (type === 'error' ? '<i class="fa-solid fa-triangle-exclamation"></i> ' : '<i class="fa-solid fa-circle-info"></i> ');
    toast.innerHTML = icon + escapeHtml(message);
    toast.className = `toast show ${type}`;
    clearTimeout(window.__toastTimer);
    window.__toastTimer = setTimeout(() => {
        toast.className = 'toast';
    }, 3800);
}

function getToken() {
    const token = localStorage.getItem('token');
    if (!token) return null;
    try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        if (payload.exp && payload.exp < Math.floor(Date.now() / 1000)) {
            localStorage.removeItem('token');
            localStorage.removeItem('role');
            return null;
        }
        return token;
    } catch (e) {
        localStorage.removeItem('token');
        localStorage.removeItem('role');
        return null;
    }
}

function getTokenPayload() {
    const token = getToken();
    if (!token) return null;
    try {
        return JSON.parse(atob(token.split('.')[1]));
    } catch (e) {
        return null;
    }
}

async function apiFetch(url, options = {}) {
    const token = getToken();
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (token) {
        headers['Authorization'] = 'Bearer ' + token;
    }
    const res = await fetch(url, Object.assign({}, options, { headers }));
    if (res.status === 401 && options.redirectOnUnauthorized !== false) {
        localStorage.removeItem('token');
        localStorage.removeItem('role');
        sessionStorage.setItem('redirect_after_login', window.location.pathname + window.location.search);
        window.location.href = '/login';
        throw new Error('Session expired');
    }
    return res;
}

function renderNavbarAuth() {
    const navLinks = document.getElementById('nav-links');
    if (!navLinks) return;

    const token = getToken();
    const role = localStorage.getItem('role');
    const motionBtn = `<button type="button" onclick="toggleReducedMotion()" class="btn btn-secondary btn-sm" id="motion-toggle-btn" title="Toggle 2D / Reduced Motion Mode"><i class="fa-solid fa-universal-access"></i> 3D/2D</button>`;

    if (token) {
        if (role === 'ROLE_ADMIN') {
            navLinks.innerHTML = `
                <a href="/bus-search"><i class="fa-solid fa-magnifying-glass"></i> Search</a>
                <a href="/admin-dashboard" class="btn btn-secondary btn-sm"><i class="fa-solid fa-gauge-high"></i> Admin</a>
                <a href="/profile" class="btn btn-secondary btn-sm"><i class="fa-solid fa-user"></i> Profile</a>
                ${motionBtn}
                <button type="button" onclick="logout()" class="btn btn-danger-outline btn-sm"><i class="fa-solid fa-arrow-right-from-bracket"></i> Logout</button>
            `;
        } else {
            navLinks.innerHTML = `
                <a href="/bus-search"><i class="fa-solid fa-magnifying-glass"></i> Search</a>
                <a href="/my-bookings" class="btn btn-secondary btn-sm"><i class="fa-solid fa-ticket"></i> My Bookings</a>
                <a href="/profile" class="btn btn-secondary btn-sm"><i class="fa-solid fa-user"></i> Profile</a>
                ${motionBtn}
                <button type="button" onclick="logout()" class="btn btn-danger-outline btn-sm"><i class="fa-solid fa-arrow-right-from-bracket"></i> Logout</button>
            `;
        }
    } else {
        navLinks.innerHTML = `
            <a href="/bus-search"><i class="fa-solid fa-magnifying-glass"></i> Search Buses</a>
            ${motionBtn}
            <a href="/login" class="btn btn-secondary btn-sm"><i class="fa-solid fa-user"></i> Login</a>
            <a href="/register" class="btn btn-primary btn-sm"><i class="fa-solid fa-user-plus"></i> Register</a>
        `;
    }
    syncReducedMotionState();
}

function isReducedMotionPreferred() {
    if (localStorage.getItem('busbooker_2d_mode') === 'true') return true;
    return window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

function syncReducedMotionState() {
    const reduced = isReducedMotionPreferred();
    document.body.classList.toggle('reduced-motion-mode', reduced);
    const btn = document.getElementById('motion-toggle-btn');
    if (btn) {
        btn.innerHTML = reduced
            ? '<i class="fa-solid fa-square"></i> 2D Mode'
            : '<i class="fa-solid fa-cube"></i> 3D On';
    }
}

function toggleReducedMotion() {
    const next = localStorage.getItem('busbooker_2d_mode') !== 'true';
    localStorage.setItem('busbooker_2d_mode', String(next));
    syncReducedMotionState();
    window.dispatchEvent(new CustomEvent('busbooker:motionchange', { detail: { reduced: next } }));
}

function requireAuth(requiredRole) {
    const token = getToken();
    const role = localStorage.getItem('role');
    if (!token) {
        sessionStorage.setItem('redirect_after_login', window.location.pathname + window.location.search);
        window.location.href = requiredRole === 'ROLE_ADMIN' ? '/admin-login' : '/login';
        return false;
    }
    if (requiredRole && role !== requiredRole) {
        showToast('Access restricted for your account role', 'error');
        setTimeout(() => {
            window.location.href = role === 'ROLE_ADMIN' ? '/admin-dashboard' : '/my-bookings';
        }, 900);
        return false;
    }
    return true;
}

function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    window.location.href = '/';
}

document.addEventListener('DOMContentLoaded', () => {
    renderNavbarAuth();
});
