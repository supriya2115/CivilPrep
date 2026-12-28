(() => {
    'use strict';

    const form = document.getElementById('register-form');

    if (!form) return;

    const message = document.getElementById('register-message');
    const submitButton = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', async event => {
        event.preventDefault();

        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }

        const registration = {
            fullName: document.getElementById('reg-name').value.trim(),
            email: document.getElementById('reg-email').value.trim(),
            phoneNumber: document.getElementById('reg-phone').value.trim(),
            city: document.getElementById('reg-city').value.trim(),
            exam: document.getElementById('reg-exam').value,
            password: document.getElementById('reg-password').value
        };

        message.classList.remove('d-none');
        message.textContent = 'Creating your account...';
        submitButton.disabled = true;

        try {
            const response = await CivilPrepApi.request('/api/students/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(registration)
            });
            const result = await CivilPrepApi.readJson(response);

            if (!response.ok) {
                throw new Error(result.message || 'Unable to create your account.');
            }

            form.reset();
            form.classList.remove('was-validated');
            message.className = 'alert alert-success mb-0';
            message.textContent = 'Account created. You can now sign in.';
        } catch (error) {
            console.error('Registration error:', error);
            message.className = 'alert alert-danger mb-0';
            message.textContent = error.message || 'Unable to create your account.';
        } finally {
            submitButton.disabled = false;
        }
    });
})();
