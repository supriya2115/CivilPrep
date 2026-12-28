(() => {
    'use strict';

    const message = document.getElementById('owner-dashboard-message');
    const libraryList = document.getElementById('owner-library-list');
    const librarySelect = document.getElementById('staff-library');
    const staffList = document.getElementById('owner-staff-list');
    const staffForm = document.getElementById('owner-staff-form');
    const seatForm = document.getElementById('owner-seat-form');
    const seatList = document.getElementById('owner-seat-list');
    const planForm = document.getElementById('owner-plan-form');
    const membershipForm = document.getElementById('owner-membership-form');
    const paymentForm = document.getElementById('owner-payment-form');
    let libraries = [];

    const escapeHTML = value => String(value ?? '').replace(/[&<>"']/g, char => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[char]));

    const showMessage = (text, type) => {
        message.className = `alert alert-${type}`;
        message.textContent = text;
    };

    async function readApi(path, options) {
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

    async function loadStaff() {
        const libraryId = librarySelect.value;
        if (!libraryId) {
            staffList.innerHTML = '<tr><td colspan="4" class="text-secondary">No library selected.</td></tr>';
            return;
        }
        const staff = await readApi(`/api/owner/staff?libraryId=${encodeURIComponent(libraryId)}`);
        const selectedLibrary = libraries.find(item => String(item.id) === libraryId);
        staffForm.querySelector('button[type="submit"]').disabled =
            !selectedLibrary || (selectedLibrary.approvalStatus
                && selectedLibrary.approvalStatus !== 'APPROVED');
        staffList.innerHTML = staff.length
            ? staff.map(account => `
                <tr>
                    <td>${escapeHTML(account.fullName)}</td>
                    <td>${escapeHTML(account.email)}</td>
                    <td>${account.active ? 'Active' : 'Inactive'}</td>
                    <td><button class="btn btn-sm btn-outline-secondary"
                        type="button" data-staff-id="${escapeHTML(account.id)}"
                        data-staff-active="${account.active}">
                        ${account.active ? 'Deactivate' : 'Activate'}
                    </button></td>
                </tr>`).join('')
            : '<tr><td colspan="4" class="text-secondary">No staff accounts for this library.</td></tr>';
    }

    async function loadSeats() {
        const library = libraries.find(item => String(item.id) === librarySelect.value);
        if (!librarySelect.value) {
            seatList.innerHTML = '<tr><td colspan="4" class="text-secondary">No library selected.</td></tr>';
            return;
        }
        const seats = await readApi(
            `/api/owner/libraries/${encodeURIComponent(librarySelect.value)}/seats`
        );
        seatList.innerHTML = seats.length
            ? seats.map(seat => `
                <tr>
                    <td>${escapeHTML(seat.seatNumber)}</td>
                    <td>${escapeHTML(seat.seatType)}</td>
                    <td>${seat.active ? 'Active' : 'Inactive'}</td>
                    <td><button class="btn btn-sm btn-outline-secondary"
                        type="button" data-seat-id="${escapeHTML(seat.id)}"
                        data-seat-active="${seat.active}">
                        ${seat.active ? 'Deactivate' : 'Activate'}
                    </button></td>
                </tr>`).join('')
            : '<tr><td colspan="4" class="text-secondary">No seats configured.</td></tr>';
        const canManage = !library || !library.approvalStatus || library.approvalStatus === 'APPROVED';
        seatForm.querySelector('button[type="submit"]').disabled = !canManage;
    }

    async function loadMembershipData() {
        const library = libraries.find(item => String(item.id) === librarySelect.value);
        const tableBodies = [
            ['owner-plan-list', 5],
            ['owner-membership-list', 4],
            ['owner-payment-list', 5]
        ];
        const canManage = Boolean(library) && library.approvalStatus === 'APPROVED';
        [planForm, membershipForm, paymentForm].forEach(form => {
            form.querySelector('button[type="submit"]').disabled = !canManage;
        });
        if (!librarySelect.value) {
            tableBodies.forEach(([id, columns]) => {
                document.getElementById(id).innerHTML =
                    `<tr><td colspan="${columns}">Select a library.</td></tr>`;
            });
            return;
        }
        if (!canManage) {
            tableBodies.forEach(([id, columns]) => {
                document.getElementById(id).innerHTML =
                    `<tr><td colspan="${columns}">Available after library approval.</td></tr>`;
            });
            return;
        }

        const base = `/api/owner/libraries/${encodeURIComponent(librarySelect.value)}`;
        const [plans, memberships, payments] = await Promise.all([
            readApi(`${base}/plans`),
            readApi(`${base}/memberships`),
            readApi(`${base}/payments`)
        ]);
        document.getElementById('owner-plan-list').innerHTML = plans.length
            ? plans.map(plan => `<tr>
                <td>${escapeHTML(plan.name)}</td>
                <td>${escapeHTML(plan.durationDays)}</td>
                <td>${escapeHTML(plan.price)}</td>
                <td>${plan.active ? 'Active' : 'Inactive'}</td>
                <td><button class="btn btn-sm btn-outline-secondary" type="button"
                    data-plan-id="${escapeHTML(plan.id)}" data-plan-active="${plan.active}">
                    ${plan.active ? 'Deactivate' : 'Activate'}
                </button></td>
            </tr>`).join('')
            : '<tr><td colspan="5">No plans created.</td></tr>';
        document.getElementById('membership-plan').innerHTML = plans
            .filter(plan => plan.active)
            .map(plan => `<option value="${escapeHTML(plan.id)}">${escapeHTML(plan.name)}</option>`)
            .join('');
        document.getElementById('owner-membership-list').innerHTML = memberships.length
            ? memberships.map(item => `<tr>
                <td>${escapeHTML(item.studentId)}</td>
                <td>${escapeHTML(item.planId)}</td>
                <td>${escapeHTML(item.validUntil)}</td>
                <td>${escapeHTML(item.status)}</td>
            </tr>`).join('')
            : '<tr><td colspan="4">No memberships recorded.</td></tr>';
        document.getElementById('owner-payment-list').innerHTML = payments.length
            ? payments.map(item => `<tr>
                <td>${escapeHTML(item.studentId)}</td>
                <td>${escapeHTML(item.amount)}</td>
                <td>${escapeHTML(item.paymentMethod)}</td>
                <td>${escapeHTML(item.status)}</td>
                <td>${escapeHTML(item.paidAt)}</td>
            </tr>`).join('')
            : '<tr><td colspan="5">No payments recorded.</td></tr>';
        membershipForm.querySelector('button[type="submit"]').disabled = !plans.some(plan => plan.active);
    }

    async function loadDashboard() {
        try {
            const [owner, ownedLibraries] = await Promise.all([
                readApi('/api/owner/me'),
                readApi('/api/owner/libraries')
            ]);
            document.title = `${owner.fullName || 'Owner'} — CivilPrep`;
            libraries = ownedLibraries;
            if (!libraries.length) {
                libraryList.innerHTML = '<tr><td colspan="3" class="text-secondary">No libraries are assigned to this account.</td></tr>';
                librarySelect.innerHTML = '';
                staffForm.querySelector('button[type="submit"]').disabled = true;
                await loadMembershipData();
                await loadStaff();
                return;
            }

            libraryList.innerHTML = libraries.map(library => `
                <tr>
                    <td>${escapeHTML(library.libraryName)}</td>
                    <td>${escapeHTML([library.city, library.state].filter(Boolean).join(', '))}</td>
                    <td>${escapeHTML(library.approvalStatus || 'APPROVED')}</td>
                </tr>`).join('');
            librarySelect.innerHTML = libraries.map(library => `
                <option value="${escapeHTML(library.id)}">${escapeHTML(library.libraryName)}</option>
            `).join('');
            await Promise.all([loadStaff(), loadSeats(), loadMembershipData()]);
        } catch (error) {
            console.error('Owner dashboard load failed:', error);
            showMessage(error.message || 'Unable to load your library data.', 'danger');
        }
    }

    librarySelect.addEventListener('change', () => {
        Promise.all([loadStaff(), loadSeats(), loadMembershipData()]).catch(error => {
            console.error('Staff list load failed:', error);
            showMessage(error.message || 'Unable to load staff.', 'danger');
        });
    });

    seatForm.addEventListener('submit', async event => {
        event.preventDefault();
        if (!seatForm.checkValidity()) {
            seatForm.classList.add('was-validated');
            return;
        }
        const button = seatForm.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            await readApi(`/api/owner/libraries/${encodeURIComponent(librarySelect.value)}/seats`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    seatNumber: document.getElementById('seat-number').value.trim(),
                    seatType: document.getElementById('seat-type').value
                })
            });
            seatForm.reset();
            await loadSeats();
            showMessage('Seat added to the library inventory.', 'success');
        } catch (error) {
            console.error('Seat creation failed:', error);
            showMessage(error.message || 'Unable to add seat.', 'danger');
        } finally {
            const library = libraries.find(item => String(item.id) === librarySelect.value);
            button.disabled = !library || (library.approvalStatus && library.approvalStatus !== 'APPROVED');
        }
    });

    seatList.addEventListener('click', async event => {
        const button = event.target.closest('[data-seat-id]');
        if (!button) return;
        button.disabled = true;
        try {
            await readApi(`/api/owner/seats/${encodeURIComponent(button.dataset.seatId)}/active`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ active: button.dataset.seatActive !== 'true' })
            });
            await loadSeats();
        } catch (error) {
            console.error('Seat status update failed:', error);
            showMessage(error.message || 'Unable to update seat.', 'danger');
            button.disabled = false;
        }
    });

    staffForm.addEventListener('submit', async event => {
        event.preventDefault();
        if (!staffForm.checkValidity()) {
            staffForm.classList.add('was-validated');
            return;
        }
        const submitButton = staffForm.querySelector('button[type="submit"]');
        submitButton.disabled = true;
        try {
            await readApi('/api/owner/staff', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    fullName: document.getElementById('staff-name').value.trim(),
                    email: document.getElementById('staff-email').value.trim(),
                    password: document.getElementById('staff-password').value,
                    libraryId: Number(librarySelect.value)
                })
            });
            staffForm.reset();
            await loadStaff();
            showMessage('Staff account created.', 'success');
        } catch (error) {
            console.error('Staff creation failed:', error);
            showMessage(error.message || 'Unable to create staff account.', 'danger');
        } finally {
            submitButton.disabled = !librarySelect.value;
        }
    });

    staffList.addEventListener('click', async event => {
        const button = event.target.closest('[data-staff-id]');
        if (!button) return;
        button.disabled = true;
        try {
            await readApi(`/api/owner/staff/${encodeURIComponent(button.dataset.staffId)}/active`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ active: button.dataset.staffActive !== 'true' })
            });
            await loadStaff();
        } catch (error) {
            console.error('Staff status update failed:', error);
            showMessage(error.message || 'Unable to update staff account.', 'danger');
            button.disabled = false;
        }
    });

    planForm.addEventListener('submit', async event => {
        event.preventDefault();
        if (!planForm.checkValidity()) {
            planForm.classList.add('was-validated');
            return;
        }
        const button = planForm.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            await readApi(`/api/owner/libraries/${encodeURIComponent(librarySelect.value)}/plans`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    name: document.getElementById('plan-name').value.trim(),
                    durationDays: Number(document.getElementById('plan-duration').value),
                    price: Number(document.getElementById('plan-price').value)
                })
            });
            planForm.reset();
            await loadMembershipData();
            showMessage('Membership plan created.', 'success');
        } catch (error) {
            showMessage(error.message, 'danger');
        } finally {
            button.disabled = false;
        }
    });

    document.getElementById('owner-plan-list').addEventListener('click', async event => {
        const button = event.target.closest('[data-plan-id]');
        if (!button) return;
        button.disabled = true;
        try {
            await readApi(
                `/api/owner/libraries/${encodeURIComponent(librarySelect.value)}/plans/${encodeURIComponent(button.dataset.planId)}/active`,
                {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ active: button.dataset.planActive !== 'true' })
                }
            );
            await loadMembershipData();
        } catch (error) {
            showMessage(error.message, 'danger');
            button.disabled = false;
        }
    });

    membershipForm.addEventListener('submit', async event => {
        event.preventDefault();
        if (!membershipForm.checkValidity()) {
            membershipForm.classList.add('was-validated');
            return;
        }
        const button = membershipForm.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            await readApi(`/api/owner/libraries/${encodeURIComponent(librarySelect.value)}/memberships`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    studentId: Number(document.getElementById('membership-student').value),
                    planId: Number(document.getElementById('membership-plan').value),
                    validFrom: document.getElementById('membership-start').value
                })
            });
            membershipForm.reset();
            await loadMembershipData();
            showMessage('Membership recorded.', 'success');
        } catch (error) {
            showMessage(error.message, 'danger');
        } finally {
            button.disabled = false;
        }
    });

    paymentForm.addEventListener('submit', async event => {
        event.preventDefault();
        if (!paymentForm.checkValidity()) {
            paymentForm.classList.add('was-validated');
            return;
        }
        const button = paymentForm.querySelector('button[type="submit"]');
        button.disabled = true;
        const membershipId = document.getElementById('payment-membership').value;
        try {
            await readApi(`/api/owner/libraries/${encodeURIComponent(librarySelect.value)}/payments`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    studentId: Number(document.getElementById('payment-student').value),
                    membershipId: membershipId ? Number(membershipId) : null,
                    amount: Number(document.getElementById('payment-amount').value),
                    paidAt: document.getElementById('payment-paid-at').value,
                    paymentMethod: document.getElementById('payment-method').value,
                    status: document.getElementById('payment-status').value,
                    note: document.getElementById('payment-note').value.trim() || null
                })
            });
            paymentForm.reset();
            await loadMembershipData();
            showMessage('Offline payment record saved.', 'success');
        } catch (error) {
            showMessage(error.message, 'danger');
        } finally {
            button.disabled = false;
        }
    });

    loadDashboard();
})();
