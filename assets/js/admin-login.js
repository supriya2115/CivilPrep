(() => {
    'use strict';

    const form = document.getElementById('admin-login-form');
    const message = document.getElementById('admin-login-message');
    const submitButton = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', async event => {
        event.preventDefault();

        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }

        submitButton.disabled = true;
        message.className = 'alert alert-info';
        message.textContent = 'Signing in...';

        try {
            let response = await CivilPrepApi.request('/api/auth/platform-login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    email: document.getElementById('admin-email').value.trim(),
                    password: document.getElementById('admin-password').value
                })
            });
            let result = await CivilPrepApi.readJson(response);

            if (!response.ok && response.status === 401) {
                response = await CivilPrepApi.request('/api/admin/login', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        email: document.getElementById('admin-email').value.trim(),
                        password: document.getElementById('admin-password').value
                    })
                });
                result = await CivilPrepApi.readJson(response);
            }

            if (!response.ok) {
                throw new Error(result.message || 'Invalid email or password.');
            }

            window.sessionStorage.setItem('civilprep.role', result.role);
            const dashboardByRole = {
                SUPER_ADMIN: 'admin-dashboard.html',
                ADMIN: 'admin-dashboard.html',
                OWNER: 'owner-dashboard.html',
                STAFF: 'staff-dashboard.html'
            };
            window.location.href = dashboardByRole[result.role] || 'admin-dashboard.html';
        } catch (error) {
            console.error('Administrator login error:', error);
            message.className = 'alert alert-danger';
            message.textContent = error.message || 'Unable to sign in.';
        } finally {
            submitButton.disabled = false;
        }
    });
})();
