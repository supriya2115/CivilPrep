(() => {
    'use strict';

    const form = document.getElementById('reset-password-form');
    if (!form) return;

    const token = new URLSearchParams(window.location.search).get('token');
    const newPassword = document.getElementById('new-password');
    const confirmPassword = document.getElementById('confirm-password');
    const message = document.getElementById('reset-message');
    const submitButton = form.querySelector('button[type="submit"]');

    if (!token) {
        message.className = 'alert alert-danger mt-3';
        message.textContent = 'This reset link is incomplete. Request a new one to continue.';
        submitButton.disabled = true;
        return;
    }

    form.addEventListener('submit', async event => {
        event.preventDefault();
        confirmPassword.setCustomValidity(
            confirmPassword.value === newPassword.value ? '' : 'Passwords do not match.'
        );

        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }

        message.className = 'alert alert-info mt-3';
        message.textContent = 'Updating your password...';
        submitButton.disabled = true;

        try {
            const response = await CivilPrepApi.request('/api/auth/password-resets', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ token, newPassword: newPassword.value })
            });
            const result = await CivilPrepApi.readJson(response);
            if (!response.ok) {
                throw new Error(result.message || 'Unable to reset the password.');
            }

            message.className = 'alert alert-success mt-3';
            message.textContent = `${result.message} You can now sign in.`;
            form.reset();
            submitButton.disabled = true;
        } catch (error) {
            message.className = 'alert alert-danger mt-3';
            message.textContent = error.message || 'Unable to reset the password.';
            submitButton.disabled = false;
        }
    });
})();
