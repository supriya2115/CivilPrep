(() => {
    'use strict';

    const form = document.getElementById('forgot-password-form');
    if (!form) return;

    const emailInput = document.getElementById('recovery-email');
    const message = document.getElementById('recovery-message');
    const submitButton = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }

        message.className = 'alert alert-info mt-3';
        message.textContent = 'Requesting a reset link...';
        submitButton.disabled = true;

        try {
            const response = await CivilPrepApi.request('/api/auth/password-reset-requests', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ email: emailInput.value.trim() })
            });
            const result = await CivilPrepApi.readJson(response);
            if (!response.ok) {
                throw new Error(result.message || 'Unable to request a reset link.');
            }

            message.className = 'alert alert-success mt-3';
            message.textContent = result.message;
            form.reset();
            form.classList.remove('was-validated');
        } catch (error) {
            message.className = 'alert alert-danger mt-3';
            message.textContent = error.message || 'Unable to request a reset link.';
        } finally {
            submitButton.disabled = false;
        }
    });
})();
