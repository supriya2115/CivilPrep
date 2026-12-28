(() => {
    'use strict';

    const libraryName = document.getElementById('staff-library-name');
    const bookingList = document.getElementById('staff-booking-list');
    const seatList = document.getElementById('staff-seat-list');
    const message = document.getElementById('staff-dashboard-message');

    const escapeHTML = value => String(value ?? '').replace(/[&<>"']/g, char => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[char]));

    const showError = error => {
        console.error('Staff dashboard request failed:', error);
        message.className = 'alert alert-danger';
        message.textContent = error.message || 'Unable to load your library data.';
    };

    async function getJson(path) {
        const response = await CivilPrepApi.request(path);
        const result = await CivilPrepApi.readJson(response);
        if (!response.ok) {
            if (response.status === 401 || response.status === 403) {
                window.location.replace('admin-login.html');
            }
            throw new Error(result.message || 'Unable to load staff data.');
        }
        return result;
    }

    async function loadBookings() {
        const bookings = await getJson('/api/staff/bookings');
        bookingList.innerHTML = bookings.length
            ? bookings.map(booking => `
                <tr>
                    <td>${escapeHTML(booking.studentName)}</td>
                    <td>${escapeHTML(booking.bookingDate)}</td>
                    <td>${escapeHTML(booking.timeSlot)}</td>
                    <td>${escapeHTML(booking.seatNumber)}</td>
                    <td>${escapeHTML(booking.status)}</td>
                    <td>${booking.status === 'CONFIRMED'
                        ? `<button class="btn btn-sm btn-outline-danger" data-cancel-booking="${escapeHTML(booking.id)}">Cancel</button>`
                        : '—'}</td>
                </tr>`).join('')
            : '<tr><td colspan="6" class="text-secondary">No bookings for this library.</td></tr>';
    }

    async function loadSeats() {
        const seats = await getJson('/api/staff/seats');
        seatList.innerHTML = seats.length
            ? seats.map(seat => `
                <tr>
                    <td>${escapeHTML(seat.seatNumber)}</td>
                    <td>${escapeHTML(seat.seatType)}</td>
                    <td>${seat.active ? 'Active' : 'Inactive'}</td>
                    <td><button class="btn btn-sm btn-outline-secondary"
                        data-seat-id="${escapeHTML(seat.id)}" data-seat-active="${seat.active}">
                        ${seat.active ? 'Mark unavailable' : 'Mark available'}
                    </button></td>
                </tr>`).join('')
            : '<tr><td colspan="4" class="text-secondary">No seats configured.</td></tr>';
    }

    seatList.addEventListener('click', async event => {
        const button = event.target.closest('[data-seat-id]');
        if (!button) return;
        button.disabled = true;
        try {
            const response = await CivilPrepApi.request(
                `/api/staff/seats/${encodeURIComponent(button.dataset.seatId)}/active`,
                {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ active: button.dataset.seatActive !== 'true' })
                }
            );
            if (!response.ok) {
                const result = await CivilPrepApi.readJson(response);
                throw new Error(result.message || 'Unable to update seat availability.');
            }
            await loadSeats();
        } catch (error) {
            showError(error);
            button.disabled = false;
        }
    });

    bookingList.addEventListener('click', async event => {
        const button = event.target.closest('[data-cancel-booking]');
        if (!button || !window.confirm('Cancel this library booking?')) return;
        button.disabled = true;
        try {
            const response = await CivilPrepApi.request(
                `/api/staff/bookings/${encodeURIComponent(button.dataset.cancelBooking)}/cancel`,
                { method: 'POST' }
            );
            if (!response.ok) {
                const result = await CivilPrepApi.readJson(response);
                throw new Error(result.message || 'Unable to cancel the booking.');
            }
            await loadBookings();
        } catch (error) {
            showError(error);
            button.disabled = false;
        }
    });

    async function loadDashboard() {
        try {
            const [library] = await Promise.all([
                getJson('/api/staff/me/library'),
                loadBookings(),
                loadSeats()
            ]);
            libraryName.textContent = [
                library.libraryName,
                library.city,
                library.state
            ].filter(Boolean).join(' · ');
        } catch (error) {
            showError(error);
        }
    }

    loadDashboard();
})();
