
const bookingList = document.getElementById("booking-list");
const bookingMessage = document.getElementById("booking-message");
const today = new Date();
today.setMinutes(today.getMinutes() - today.getTimezoneOffset());
const todayIso = today.toISOString().slice(0, 10);

// Display bookings
async function loadMyBookings() {
    try {
        const response = await CivilPrepApi.request('/api/bookings/mine');

        if (!response.ok) {
            if (response.status === 401) {
                window.location.href = 'login.html';
                return;
            }

            throw new Error("Unable to load bookings.");
        }

        const bookings = await CivilPrepApi.readJson(response);

        bookingList.innerHTML = "";

        if (bookings.length === 0) {
            bookingList.innerHTML = `
                <tr>
                    <td colspan="6" class="text-center text-muted">
                        No bookings found.
                    </td>
                </tr>
            `;
            return;
        }

        bookings.forEach(booking => {

            const row = document.createElement("tr");

            const values = [
                booking.libraryName,
                booking.seatNumber,
                booking.bookingDate,
                booking.timeSlot,
                booking.status
            ];

            values.forEach(value => {
                const cell = document.createElement("td");
                cell.textContent = value ?? "";
                row.appendChild(cell);
            });

            const actions = document.createElement("td");
            if (
                booking.status === "CONFIRMED" &&
                booking.bookingDate >= todayIso
            ) {
                const cancelButton = document.createElement("button");
                cancelButton.type = "button";
                cancelButton.className = "btn btn-sm btn-outline-danger";
                cancelButton.textContent = "Cancel";
                cancelButton.dataset.cancelBooking = booking.id;
                actions.appendChild(cancelButton);
            } else {
                actions.textContent = "—";
            }
            row.appendChild(actions);

            bookingList.appendChild(row);
        });

    } catch (error) {
        bookingMessage.textContent =
            "Unable to load bookings. Please try again.";

        bookingMessage.className = "text-danger mb-3";

        console.error(error);
    }
}

bookingList.addEventListener("click", async event => {
    const button = event.target.closest("[data-cancel-booking]");
    if (!button || !window.confirm("Cancel this seat booking?")) return;

    button.disabled = true;

    try {
        const response = await CivilPrepApi.request(
            `/api/bookings/${encodeURIComponent(button.dataset.cancelBooking)}`,
            { method: "DELETE" }
        );
        const result = await CivilPrepApi.readJson(response);

        if (response.status === 401) {
            window.location.href = "login.html";
            return;
        }

        if (!response.ok) {
            throw new Error(result.message || "Unable to cancel booking.");
        }

        bookingMessage.textContent = result.message || "Booking cancelled.";
        bookingMessage.className = "text-success mb-3";
        await loadMyBookings();
    } catch (error) {
        bookingMessage.textContent = error.message || "Unable to cancel booking.";
        bookingMessage.className = "text-danger mb-3";
        console.error("Booking cancellation error:", error);
    } finally {
        button.disabled = false;
    }
});

// Load bookings when page opens
loadMyBookings();
