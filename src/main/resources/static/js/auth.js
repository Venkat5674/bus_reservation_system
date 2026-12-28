const API_BASE_URL = '/api/auth';

function handleRegister(event) {
    event.preventDefault();
    const btn = event.target.querySelector('button[type="submit"]');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Creating account...';

    const name = document.getElementById('name').value.trim();
    const email = document.getElementById('email').value.trim();
    const phoneEl = document.getElementById('phone');
    const phone = phoneEl ? phoneEl.value.trim() : '';
    const password = document.getElementById('password').value;

    fetch(`${API_BASE_URL}/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, email, phone, password })
    })
    .then(r => r.json())
    .then(data => {
        if (data.success && data.data && data.data.token) {
            localStorage.setItem('token', data.data.token);
            localStorage.setItem('role', data.data.role);
            const redirectUrl = sessionStorage.getItem('redirect_after_login');
            sessionStorage.removeItem('redirect_after_login');
            window.location.href = redirectUrl || '/my-bookings';
        } else {
            let msg = data.message || 'Registration failed';
            if (data.data && typeof data.data === 'object') {
                msg = Object.values(data.data).join(', ');
            }
            showError(msg);
            btn.disabled = false;
            btn.innerHTML = orig;
        }
    })
    .catch(() => {
        showError('Unable to reach server. Please try again.');
        btn.disabled = false;
        btn.innerHTML = orig;
    });
}

function handleLogin(event, roleCheck) {
    event.preventDefault();
    const btn = event.target.querySelector('button[type="submit"]');
    const orig = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin"></i> Signing in...';

    const email = document.getElementById('email').value.trim();
    const password = document.getElementById('password').value;

    fetch(`${API_BASE_URL}/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password })
    })
    .then(r => r.json())
    .then(data => {
        if (data.success && data.data && data.data.token) {
            const role = data.data.role;
            if (roleCheck && role !== roleCheck) {
                showError('Access Denied: Please use the portal matching your account role.');
                btn.disabled = false;
                btn.innerHTML = orig;
                return;
            }
            localStorage.setItem('token', data.data.token);
            localStorage.setItem('role', role);

            const redirectUrl = sessionStorage.getItem('redirect_after_login');
            sessionStorage.removeItem('redirect_after_login');
            if (redirectUrl) {
                window.location.href = redirectUrl;
            } else {
                window.location.href = role === 'ROLE_ADMIN' ? '/admin-dashboard' : '/my-bookings';
            }
        } else {
            showError(data.message || 'Invalid email or password');
            btn.disabled = false;
            btn.innerHTML = orig;
        }
    })
    .catch(() => {
        showError('Network error during login. Please try again.');
        btn.disabled = false;
        btn.innerHTML = orig;
    });
}

function showError(message) {
    const alert = document.getElementById('error-alert');
    if (alert) {
        alert.textContent = message;
        alert.style.display = 'block';
    }
}
