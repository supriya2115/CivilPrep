
(() => {
    'use strict';

    const form = document.getElementById('profile-form');
    const nameInput = document.getElementById('profile-name');
    const emailInput = document.getElementById('profile-email');
    const cityInput = document.getElementById('profile-city');
    const examInput = document.getElementById('profile-exam');
    const phoneInput = document.getElementById('profile-phone');
    const message = document.getElementById('profile-message');

    async function loadProfile() {
        message.textContent = 'Loading profile...';

        try {
            const response = await CivilPrepApi.request('/api/students/me');

            if (response.status === 401) {
                window.location.href = 'login.html';
                return;
            }

            if (!response.ok) {
                throw new Error('Unable to load profile.');
            }

            const profile = await response.json();

            nameInput.value = profile.fullName || '';
            emailInput.value = profile.email || '';
            cityInput.value = profile.city || '';
            examInput.value = profile.exam || 'UPSC';
            phoneInput.value = profile.phoneNumber || '';

            message.textContent = '';

        } catch (error) {
            console.error('Profile loading error:', error);
            message.textContent = error.message;
            message.className = 'text-danger mt-3';
        }
    }

    form.addEventListener('submit', async event => {
        event.preventDefault();

        const profileData = {
            fullName: nameInput.value.trim(),
            phoneNumber: phoneInput.value.trim(),
            city: cityInput.value.trim(),
            exam: examInput.value
        };

        message.textContent = 'Updating profile...';
        message.className = 'text-secondary mt-3';

        try {
            const response = await CivilPrepApi.request(
                '/api/students/me',
                {
                    method: 'PUT',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(profileData)
                }
            );

            const result = await CivilPrepApi.readJson(response);

            if (!response.ok) {
                throw new Error(
                    result.message || 'Unable to update profile.'
                );
            }

            message.textContent = 'Profile updated successfully!';
            message.className = 'text-success fw-bold mt-3';

        } catch (error) {
            console.error('Profile update error:', error);
            message.textContent = error.message;
            message.className = 'text-danger mt-3';
        }
    });

    loadProfile();

})();
