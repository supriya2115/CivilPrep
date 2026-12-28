(() => {
    'use strict';

    const message = document.getElementById('admin-dashboard-message');
    const identity = document.getElementById('admin-identity');
    const escapeHTML = value => String(value ?? '').replace(/[&<>"']/g, char => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[char]));

    const showMessage = (text, type = 'danger') => {
        message.className = `alert alert-${type}`;
        message.textContent = text;
    };

    async function requestJson(path, options) {
        const response = await CivilPrepApi.request(path, options);
        const result = await CivilPrepApi.readJson(response);
        if (!response.ok) {
            if (response.status === 401 || response.status === 403) {
                window.location.replace('admin-login.html');
            }
            throw new Error(result.message || 'The request could not be completed.');
        }
        return result;
    }

    const showRows = (id, rows, emptyMessage, columns) => {
        const body = document.getElementById(id);
        body.innerHTML = rows.length
            ? rows.map(row => `<tr>${columns(row)}</tr>`).join('')
            : `<tr><td colspan="${body.closest('table').querySelectorAll('thead th').length}"
                class="text-secondary">${escapeHTML(emptyMessage)}</td></tr>`;
    };

    async function loadPlatformData(role) {
        const [stats, libraries, students, bookings] = await Promise.all([
            requestJson('/api/admin/stats'),
            requestJson('/api/admin/libraries'),
            requestJson('/api/admin/students'),
            requestJson('/api/admin/bookings')
        ]);
        document.getElementById('stat-students').textContent = stats.totalStudents;
        document.getElementById('stat-libraries').textContent = stats.totalLibraries;
        document.getElementById('stat-pending-libraries').textContent = stats.pendingLibraries;
        document.getElementById('stat-bookings').textContent = stats.totalBookings;
        showRows('admin-library-list', libraries, 'No approved libraries.', library => `
            <td>${escapeHTML(library.libraryName)}</td>
            <td>${escapeHTML(library.city)}</td>
            <td>${escapeHTML(library.approvalStatus || 'APPROVED')}</td>`);
        showRows('admin-student-list', students, 'No students registered.', student => `
            <td>${escapeHTML(student.fullName)}</td>
            <td>${escapeHTML(student.email)}</td>
            <td>${escapeHTML(student.city)}</td>
            <td>${escapeHTML(student.exam)}</td>
            <td>${escapeHTML(student.createdAt)}</td>`);
        showRows('admin-booking-list', bookings, 'No bookings recorded.', booking => `
            <td>${escapeHTML(booking.studentName)}</td>
            <td>${escapeHTML(booking.libraryName)}</td>
            <td>${escapeHTML(booking.bookingDate)}</td>
            <td>${escapeHTML(booking.timeSlot)}</td>
            <td>${escapeHTML(booking.seatNumber)}</td>
            <td>${escapeHTML(booking.status)}</td>`);

        if (role === 'SUPER_ADMIN') {
            document.getElementById('super-admin-review').classList.remove('d-none');
            document.getElementById('super-admin-accounts').classList.remove('d-none');
            document.getElementById('super-admin-seats').classList.remove('d-none');
            await Promise.all([
                loadPendingLibraries(),
                loadAdminAccounts(),
                setupAdminSeatInventory(libraries)
            ]);
        }
        await loadAdminMaterials();
    }

    async function loadPendingLibraries() {
        const libraries = await requestJson('/api/libraries/pending');
        showRows('pending-library-list', libraries, 'No pending library registrations.', library => `
            <td>${escapeHTML(library.libraryName)}</td>
            <td>${escapeHTML([library.city, library.state].filter(Boolean).join(', '))}</td>
            <td>${escapeHTML(library.ownerAccountId)}</td>
            <td class="d-flex gap-2">
                <button class="btn btn-sm btn-success" data-review-library="${escapeHTML(library.id)}"
                    data-review-status="APPROVED">Approve</button>
                <button class="btn btn-sm btn-outline-danger" data-review-library="${escapeHTML(library.id)}"
                    data-review-status="REJECTED">Reject</button>
            </td>`);
    }

    async function loadAdminAccounts() {
        const accounts = await requestJson('/api/admin/accounts');
        showRows('admin-account-list', accounts, 'No database-backed Admin accounts.', account => `
            <td>${escapeHTML(account.fullName)}</td>
            <td>${escapeHTML(account.email)}</td>
            <td>${account.active ? 'Active' : 'Inactive'}</td>
            <td><button class="btn btn-sm btn-outline-secondary"
                data-admin-account="${escapeHTML(account.id)}"
                data-admin-active="${account.active}">
                ${account.active ? 'Deactivate' : 'Activate'}
            </button></td>`);
    }

    async function loadAdminMaterials() {
        const materials = await requestJson('/api/admin/study-materials');
        showRows('admin-material-list', materials, 'No study materials uploaded.', material => `
            <td>${escapeHTML(material.title)}</td>
            <td>${escapeHTML(material.category)}</td>
            <td>${escapeHTML(material.subject)}</td>
            <td>${material.active ? 'Active' : 'Inactive'}</td>
            <td><button class="btn btn-sm btn-outline-secondary"
                data-material-id="${escapeHTML(material.id)}" data-material-active="${material.active}">
                ${material.active ? 'Deactivate' : 'Activate'}
            </button></td>`);
    }

    async function loadAdminSeats() {
        const libraryId = document.getElementById('admin-seat-library').value;
        if (!libraryId) {
            showRows('admin-seat-list', [], 'No approved library selected.', () => '');
            return;
        }
        const seats = await requestJson(`/api/admin/libraries/${encodeURIComponent(libraryId)}/seats`);
        showRows('admin-seat-list', seats, 'No seats configured.', seat => `
            <td>${escapeHTML(seat.seatNumber)}</td>
            <td>${escapeHTML(seat.seatType)}</td>
            <td>${seat.active ? 'Active' : 'Inactive'}</td>
            <td><button class="btn btn-sm btn-outline-secondary"
                data-seat-id="${escapeHTML(seat.id)}" data-seat-active="${seat.active}">
                ${seat.active ? 'Deactivate' : 'Activate'}
            </button></td>`);
    }

    async function setupAdminSeatInventory(libraries) {
        const approved = libraries.filter(library =>
            !library.approvalStatus || library.approvalStatus === 'APPROVED'
        );
        const select = document.getElementById('admin-seat-library');
        select.innerHTML = approved.map(library => `
            <option value="${escapeHTML(library.id)}">${escapeHTML(library.libraryName)}</option>
        `).join('');
        await loadAdminSeats();
    }

    document.getElementById('admin-seat-library').addEventListener('change', () => {
        loadAdminSeats().catch(error => showMessage(error.message));
    });

    document.getElementById('admin-seat-form').addEventListener('submit', async event => {
        event.preventDefault();
        const form = event.currentTarget;
        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }
        const button = form.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            await requestJson(
                `/api/admin/libraries/${encodeURIComponent(document.getElementById('admin-seat-library').value)}/seats`,
                {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        seatNumber: document.getElementById('admin-seat-number').value.trim(),
                        seatType: document.getElementById('admin-seat-type').value
                    })
                }
            );
            form.reset();
            await loadAdminSeats();
        } catch (error) {
            showMessage(error.message);
        } finally {
            button.disabled = !document.getElementById('admin-seat-library').value;
        }
    });

    document.getElementById('admin-seat-list').addEventListener('click', async event => {
        const button = event.target.closest('[data-seat-id]');
        if (!button) return;
        button.disabled = true;
        try {
            await requestJson(`/api/admin/libraries/seats/${encodeURIComponent(button.dataset.seatId)}/active`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ active: button.dataset.seatActive !== 'true' })
            });
            await loadAdminSeats();
        } catch (error) {
            showMessage(error.message);
            button.disabled = false;
        }
    });

    document.getElementById('admin-material-form').addEventListener('submit', async event => {
        event.preventDefault();
        const form = event.currentTarget;
        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }
        const button = form.querySelector('button[type="submit"]');
        button.disabled = true;
        const data = new FormData();
        data.set('title', document.getElementById('material-title').value.trim());
        data.set('category', document.getElementById('material-category').value);
        data.set('subject', document.getElementById('material-subject').value.trim());
        data.set('topic', document.getElementById('material-topic').value.trim());
        data.set('description', document.getElementById('material-description').value.trim());
        data.set('rightsConfirmed', String(document.getElementById('material-rights').checked));
        data.set('file', document.getElementById('material-file').files[0]);
        try {
            await requestJson('/api/admin/study-materials', {
                method: 'POST',
                body: data
            });
            form.reset();
            await loadAdminMaterials();
            showMessage('Study material uploaded.', 'success');
        } catch (error) {
            showMessage(error.message);
        } finally {
            button.disabled = false;
        }
    });

    document.getElementById('admin-material-list').addEventListener('click', async event => {
        const button = event.target.closest('[data-material-id]');
        if (!button) return;
        button.disabled = true;
        try {
            await requestJson(`/api/admin/study-materials/${encodeURIComponent(button.dataset.materialId)}/active`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ active: button.dataset.materialActive !== 'true' })
            });
            await loadAdminMaterials();
        } catch (error) {
            showMessage(error.message);
            button.disabled = false;
        }
    });

    document.getElementById('pending-library-list').addEventListener('click', async event => {
        const button = event.target.closest('[data-review-library]');
        if (!button) return;
        button.disabled = true;
        try {
            await requestJson(`/api/libraries/${encodeURIComponent(button.dataset.reviewLibrary)}/approval`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ status: button.dataset.reviewStatus })
            });
            await loadPendingLibraries();
            await loadPlatformData('SUPER_ADMIN');
            showMessage('Library review saved.', 'success');
        } catch (error) {
            showMessage(error.message);
            button.disabled = false;
        }
    });

    document.getElementById('create-admin-form').addEventListener('submit', async event => {
        event.preventDefault();
        const form = event.currentTarget;
        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }
        const button = form.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            await requestJson('/api/admin/accounts', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    fullName: document.getElementById('new-admin-name').value.trim(),
                    email: document.getElementById('new-admin-email').value.trim(),
                    password: document.getElementById('new-admin-password').value
                })
            });
            form.reset();
            await loadAdminAccounts();
            showMessage('Admin account created.', 'success');
        } catch (error) {
            showMessage(error.message);
        } finally {
            button.disabled = false;
        }
    });

    document.getElementById('admin-account-list').addEventListener('click', async event => {
        const button = event.target.closest('[data-admin-account]');
        if (!button) return;
        button.disabled = true;
        try {
            await requestJson(`/api/admin/accounts/${encodeURIComponent(button.dataset.adminAccount)}/active`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ active: button.dataset.adminActive !== 'true' })
            });
            await loadAdminAccounts();
            showMessage('Admin account status updated.', 'success');
        } catch (error) {
            showMessage(error.message);
            button.disabled = false;
        }
    });

    async function start() {
        try {
            const admin = await requestJson('/api/admin/me');
            identity.textContent = `${admin.email} · ${admin.role}`;
            if (admin.databaseBacked) {
                document.getElementById('admin-materials').classList.remove('d-none');
            } else {
                document.getElementById('admin-material-access-note').classList.remove('d-none');
            }
            await loadPlatformData(admin.role);
        } catch (error) {
            console.error('Admin dashboard load failed:', error);
            showMessage(error.message || 'Unable to load platform data.');
        }
    }

    start();
})();
