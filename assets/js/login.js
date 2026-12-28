
(() => {
    'use strict';

    const loginForm = document.getElementById('login-form');

    if (!loginForm) return;

    const emailInput = document.getElementById('login-email');
    const passwordInput = document.getElementById('login-password');
    const message = document.getElementById('login-message');
    const submitButton = loginForm.querySelector('button[type="submit"]');

    if (new URLSearchParams(window.location.search).has('registered')) {
        message.className = 'alert alert-success mt-3';
        message.textContent = 'Account created. Sign in with your new credentials.';
    }

    loginForm.addEventListener('submit', async (event) => {

        event.preventDefault();

        if (!loginForm.checkValidity()) {
            loginForm.classList.add('was-validated');
            return;
        }

        const loginData = {
            email: emailInput.value.trim(),
            password: passwordInput.value
        };

        message.className = 'alert alert-info mt-3';
        message.textContent = 'Signing in...';

        submitButton.disabled = true;

        try {

            const response = await CivilPrepApi.request(
                '/api/students/login',
                {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(loginData)
                }
            );
            const result = await CivilPrepApi.readJson(response);

            if (!response.ok) {
                throw new Error(
                    result.message || 'Invalid email or password.'
                );
            }

            window.sessionStorage.setItem('civilprep.role', 'STUDENT');
            message.className = 'alert alert-success mt-3';
            message.textContent = 'Login successful! Opening dashboard...';

            setTimeout(() => {
                window.location.href = 'student-dashboard.html';
            }, 1000);

        } catch (error) {

            console.error('Login error:', error);

            message.className = 'alert alert-danger mt-3';
            message.textContent =
                error.message || 'Unable to login. Please try again.';

        } finally {

            submitButton.disabled = false;

        }

    });

})();
