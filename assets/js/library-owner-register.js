(() => {
    'use strict';

    const form = document.getElementById('owner-registration-form');
    const message = document.getElementById('owner-registration-message');
    const submitButton = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }

        const value = id => document.getElementById(id).value.trim();
        const request = {
            email: value('owner-email'),
            password: document.getElementById('owner-password').value,
            fullName: value('owner-name'),
            ownerPhoneNumber: value('owner-phone'),
            libraryName: value('library-name'),
            address: value('library-address'),
            city: value('library-city'),
            state: value('library-state'),
            pincode: value('library-pincode'),
            contactNumber: value('library-phone'),
            description: value('library-description')
        };

        submitButton.disabled = true;
        message.className = 'alert alert-info';
        message.textContent = 'Submitting your library for review...';
        try {
            const response = await CivilPrepApi.request('/api/library-owners/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(request)
            });
            const result = await CivilPrepApi.readJson(response);
            if (!response.ok) {
                throw new Error(result.message || 'Unable to register this library.');
            }
            form.reset();
            message.className = 'alert alert-success';
            message.textContent =
                'Registration received. Your library is pending Super Admin review; you can sign in as the owner.';
        } catch (error) {
            console.error('Library owner registration failed:', error);
            message.className = 'alert alert-danger';
            message.textContent = error.message || 'Unable to register this library.';
        } finally {
            submitButton.disabled = false;
        }
    });
})();
