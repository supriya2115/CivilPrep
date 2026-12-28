(() => {
  'use strict';

  // ==============================
  // LOGIN CHECK
  // ==============================

  const page = document.body.dataset.page || '';

  if (page === 'admin-dashboard') {
    CivilPrepApi.request('/api/admin/me')
      .then(response => {
        if (response.status === 401 || response.status === 403) {
          window.location.replace('admin-login.html');
          return;
        }

        if (!response.ok) {
          throw new Error('Unable to verify the administrator session.');
        }
      })
      .catch(error => {
        console.error('Administrator session check failed:', error);
        window.location.replace('admin-login.html');
      });
  }

  if (page === 'student-dashboard') {
    const name = document.getElementById('dashboard-student-name');
    const initials = document.getElementById('dashboard-profile-initials');
    const exam = document.getElementById('dashboard-exam');
    const bookingDate = document.getElementById('dashboard-booking-date');
    const bookingDetails = document.getElementById('dashboard-booking-details');

    const formatBookingDate = value => new Date(`${value}T12:00:00`)
      .toLocaleDateString('en-IN', {
        day: 'numeric',
        month: 'short',
        year: 'numeric'
      });

    const loadStudentProfile = async () => {
      try {
        const response = await CivilPrepApi.request('/api/students/me');

        if (response.status === 401) {
          window.location.replace('login.html');
          return;
        }

        if (!response.ok) {
          throw new Error('Unable to load your student profile.');
        }

        const student = await CivilPrepApi.readJson(response);
        const fullName = typeof student.fullName === 'string'
          ? student.fullName.trim()
          : '';
        const nameParts = fullName.split(/\s+/).filter(Boolean);

        name.textContent = fullName || 'Student';
        initials.textContent = nameParts.length
          ? nameParts.slice(0, 2).map(part => part.charAt(0).toUpperCase()).join('')
          : '--';

        if (exam) {
          exam.value = student.exam === 'UPSC' || student.exam === 'MPSC'
            ? student.exam
            : '';
        }
      } catch (error) {
        console.error('Student profile loading failed:', error);
        window.location.replace('login.html');
      }
    };

    const loadUpcomingBooking = async () => {
      try {
        const response = await CivilPrepApi.request('/api/bookings/mine');

        if (response.status === 401) {
          window.location.replace('login.html');
          return;
        }

        if (!response.ok) {
          throw new Error('Unable to load your bookings.');
        }

        const bookings = await CivilPrepApi.readJson(response);
        if (!Array.isArray(bookings)) {
          throw new Error('The bookings response is invalid.');
        }

        const upcomingBookings = bookings
          .filter(booking =>
            booking.status === 'CONFIRMED' &&
            typeof booking.bookingDate === 'string' &&
            /^\d{4}-\d{2}-\d{2}$/.test(booking.bookingDate) &&
            booking.bookingDate >= todayISO()
          )
          .sort((first, second) =>
            first.bookingDate.localeCompare(second.bookingDate) ||
            Number(first.id || 0) - Number(second.id || 0)
          );
        const nextBooking = upcomingBookings[0];

        if (!nextBooking) {
          bookingDate.textContent = 'No upcoming bookings';
          bookingDetails.textContent =
            'Confirmed seat bookings for your account will appear here.';
          return;
        }

        bookingDate.textContent = formatBookingDate(nextBooking.bookingDate);
        bookingDetails.textContent = [
          nextBooking.libraryName,
          nextBooking.seatNumber ? `Seat ${nextBooking.seatNumber}` : '',
          nextBooking.timeSlot
        ].filter(value => typeof value === 'string' && value.trim()).join(' · ');
      } catch (error) {
        console.error('Student booking loading failed:', error);
        bookingDate.textContent = 'Booking details unavailable';
        bookingDetails.textContent =
          'Unable to load your bookings. Please try again later.';
      }
    };

    loadStudentProfile();
    loadUpcomingBooking();
  }

  // ==============================
  // COMMON FUNCTIONS
  // ==============================

  const todayISO = () => {
    const date = new Date();
    date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
    return date.toISOString().slice(0, 10);
  };

  const showAlert = (element, text) => {
    if (!element) return;
    element.textContent = text;
    element.classList.remove('d-none');
  };

  // Safely display API text inside HTML
  const escapeHTML = value => {
    return String(value ?? '').replace(/[&<>"']/g, character => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#039;'
    })[character]);
  };

  const readResponse = async response => {
    const text = await response.text();

    if (!text) return {};

    try {
      return JSON.parse(text);
    } catch {
      return { message: text };
    }
  };

  // ==============================
  // ADMIN - MANAGE LIBRARIES
  // ==============================

  const adminLibraryList = document.getElementById('admin-library-list');

  if (page === 'admin-dashboard' && adminLibraryList) {

    const API_URL = '/api/libraries';

    const editModalElement = document.getElementById('editLibraryModal');
    const editForm = document.getElementById('edit-library-form');
    const editMessage = document.getElementById('edit-library-message');

    const editModal = editModalElement && window.bootstrap
      ? bootstrap.Modal.getOrCreateInstance(editModalElement)
      : null;

    // Load all libraries from database
    const loadAdminLibraries = async () => {

      adminLibraryList.innerHTML = `
        <tr>
          <td colspan="5" class="text-center">
            Loading libraries...
          </td>
        </tr>
      `;

      try {

        const response = await CivilPrepApi.request(API_URL);
        const libraries = await readResponse(response);

        if (!response.ok) {
          throw new Error(libraries.message || 'Unable to load libraries.');
        }

        if (!Array.isArray(libraries) || libraries.length === 0) {

          adminLibraryList.innerHTML = `
            <tr>
              <td colspan="5" class="text-center text-secondary">
                No libraries registered yet.
              </td>
            </tr>
          `;

          return;
        }

        adminLibraryList.innerHTML = libraries.map(library => `

          <tr>

            <td>${escapeHTML(library.id)}</td>

            <td class="fw-semibold">
              ${escapeHTML(library.libraryName)}
            </td>

            <td>${escapeHTML(library.city)}</td>

            <td>${escapeHTML(library.address)}</td>

            <td>

              <button
                type="button"
                class="btn btn-sm btn-outline-primary me-1"
                data-edit-library="${escapeHTML(library.id)}"
                title="Edit Library">

                <i class="bi bi-pencil-square"></i>

              </button>

              <button
                type="button"
                class="btn btn-sm btn-outline-danger"
                data-delete-library="${escapeHTML(library.id)}"
                title="Delete Library">

                <i class="bi bi-trash"></i>

              </button>

            </td>

          </tr>

        `).join('');

      } catch (error) {

        console.error('Load libraries error:', error);

        adminLibraryList.innerHTML = `
          <tr>
            <td colspan="5" class="text-center text-danger">
              ${escapeHTML(error.message)}
            </td>
          </tr>
        `;
      }
    };


    // Open edit modal and load selected library
    const openEditLibrary = async id => {

      if (!editModal || !editForm) {
        window.alert('Edit form or Bootstrap modal is not available.');
        return;
      }

      editForm.reset();
      editMessage.textContent = 'Loading library information...';
      editMessage.className = 'mt-3 text-secondary';

      document.getElementById('edit-library-id').value = id;

      editModal.show();

      try {

        const response = await CivilPrepApi.request(
          `${API_URL}/${encodeURIComponent(id)}`
        );

        const library = await readResponse(response);

        if (!response.ok) {
          throw new Error(library.message || 'Library not found.');
        }

        document.getElementById('edit-library-name').value =
          library.libraryName || '';

        document.getElementById('edit-library-contact').value =
          library.contactNumber || '';

        document.getElementById('edit-library-address').value =
          library.address || '';

        document.getElementById('edit-library-city').value =
          library.city || '';

        document.getElementById('edit-library-state').value =
          library.state || '';

        document.getElementById('edit-library-pincode').value =
          library.pincode || '';

        document.getElementById('edit-library-description').value =
          library.description || '';

        editMessage.textContent = '';

      } catch (error) {

        console.error('Edit library error:', error);

        editMessage.textContent = error.message;
        editMessage.className = 'mt-3 text-danger fw-bold';
      }
    };


    // Save updated library information
    if (editForm) {

      editForm.addEventListener('submit', async event => {

        event.preventDefault();

        if (!editForm.reportValidity()) return;

        const id = document.getElementById('edit-library-id').value;

        const updatedLibrary = {

          libraryName: document.getElementById('edit-library-name').value.trim(),

          contactNumber: document.getElementById('edit-library-contact').value.trim(),

          address: document.getElementById('edit-library-address').value.trim(),

          city: document.getElementById('edit-library-city').value.trim(),

          state: document.getElementById('edit-library-state').value.trim(),

          pincode: document.getElementById('edit-library-pincode').value.trim(),

          description: document.getElementById('edit-library-description').value.trim()

        };

        editMessage.textContent = 'Updating library...';
        editMessage.className = 'mt-3 text-secondary';

        try {

          const response = await CivilPrepApi.request(
            `${API_URL}/${encodeURIComponent(id)}`,
            {
              method: 'PUT',

              headers: {
                'Content-Type': 'application/json'
              },

              body: JSON.stringify(updatedLibrary)
            }
          );

          const result = await readResponse(response);

          if (!response.ok) {
            throw new Error(result.message || 'Unable to update library.');
          }

          editMessage.textContent = 'Library updated successfully!';
          editMessage.className = 'mt-3 text-success fw-bold';

          await loadAdminLibraries();

          window.setTimeout(() => {
            editModal.hide();
          }, 800);

        } catch (error) {

          console.error('Update library error:', error);

          editMessage.textContent = error.message;
          editMessage.className = 'mt-3 text-danger fw-bold';
        }

      });

    }


    // Delete library
    adminLibraryList.addEventListener('click', async event => {

      const editButton = event.target.closest('[data-edit-library]');
      const deleteButton = event.target.closest('[data-delete-library]');

      if (editButton) {

        openEditLibrary(editButton.dataset.editLibrary);
        return;
      }

      if (deleteButton) {

        const id = deleteButton.dataset.deleteLibrary;

        const confirmed = window.confirm(
          `Are you sure you want to delete Library ID ${id}?`
        );

        if (!confirmed) return;

        try {

          const response = await CivilPrepApi.request(
            `${API_URL}/${encodeURIComponent(id)}`,
            {
              method: 'DELETE'
            }
          );

          if (!response.ok) {

            const result = await readResponse(response);

            throw new Error(
              result.message || 'Unable to delete library.'
            );
          }

          window.alert('Library deleted successfully!');

          await loadAdminLibraries();

        } catch (error) {

          console.error('Delete library error:', error);

          window.alert(error.message);
        }
      }

    });


    window.addEventListener('civilprep:library-added', loadAdminLibraries);

    // Initial loading
    loadAdminLibraries();

  }
    // ==============================
  // BOOK SEARCH
  // ==============================

  const librarySearch = document.getElementById('book-search');
  const bookCategory = document.getElementById('book-category');

  if (librarySearch && bookCategory) {

    const cards = [...document.querySelectorAll('.book-item')];

    const filterBooks = () => {

      const query = librarySearch.value.trim().toLowerCase();
      const category = bookCategory.value;
      let count = 0;

      cards.forEach(card => {

        const match =
          card.dataset.search.includes(query) &&
          (category === 'all' || card.dataset.category === category);

        card.classList.toggle('d-none', !match);

        if (match) count++;
      });

      const empty = document.getElementById('book-empty');

      if (empty) empty.classList.toggle('d-none', count > 0);
    };

    librarySearch.addEventListener('input', filterBooks);
    bookCategory.addEventListener('change', filterBooks);
  }


  // ==============================
  // BOOK PREVIEW
  // ==============================

  document.querySelectorAll('[data-book-preview]').forEach(button => {

    button.addEventListener('click', () => {

      const title = document.getElementById('book-modal-title');
      const modalElement = document.getElementById('book-modal');

      if (title && modalElement) {

        title.textContent = button.dataset.bookPreview;

        bootstrap.Modal.getOrCreateInstance(modalElement).show();
      }

    });

  });


  document.querySelectorAll('[data-book-download]').forEach(button => {

    button.addEventListener('click', () => {

      window.alert(
        `“${button.dataset.bookDownload}” is sample content. No PDF is available to download.`
      );

    });

  });


  // ==============================
  // SEAT BOOKING
  // ==============================

  const seatLayout = document.getElementById('seat-layout');

  if (seatLayout) {
    const dateInput = document.getElementById('booking-date');
    const timeInput = document.getElementById('booking-time');
    const seatSummary = document.getElementById('summary-seat');
    const dateSummary = document.getElementById('summary-date');
    const timeSummary = document.getElementById('summary-time');
    const confirmButton = document.getElementById('confirm-booking');
    const confirmation = document.getElementById('booking-confirmation');
    const librarySummary = document.getElementById('summary-library');
    const resetButton = document.getElementById('reset-seats');

    const params = new URLSearchParams(window.location.search);
    const libraryId = params.get('libraryId');

    let student = null;
    let selectedSeat = '';
    let bookingSaved = false;
    let bookedSeats = new Set();
    let loadingSeats = false;
    let seatsLoadFailed = false;
    let loadRequestNumber = 0;

    const displayDate = value => {
      if (!value) return 'Choose a date';

      return new Date(`${value}T00:00:00`).toLocaleDateString(
        'en-IN',
        { day: 'numeric', month: 'short', year: 'numeric' }
      );
    };

    dateInput.min = todayISO();
    dateInput.value = todayISO();

    const refreshSummary = () => {
      seatSummary.textContent = selectedSeat || 'Not selected';
      dateSummary.textContent = displayDate(dateInput.value);
      timeSummary.textContent = timeInput.value;

      confirmButton.disabled = !(
        selectedSeat &&
        dateInput.value &&
        libraryId &&
        student?.id &&
        !bookingSaved &&
        !loadingSeats &&
        !seatsLoadFailed &&
        !bookedSeats.has(selectedSeat)
      );
    };

    // Render each seat according to its current booking status.
    const renderSeats = () => {
      seatLayout.querySelectorAll('.seat').forEach(seat => {
        const id = seat.dataset.seat;
        const isBooked = bookedSeats.has(id);
        const isSelected = selectedSeat === id && !isBooked;

        seat.disabled = isBooked || loadingSeats || seatsLoadFailed;

        seat.className = isBooked
          ? 'seat booked'
          : isSelected
            ? 'seat selected'
            : 'seat available';

        seat.setAttribute(
          'aria-label',
          `Seat ${id}, ${isBooked ? 'booked' : isSelected ? 'selected' : 'available'}`
        );

        seat.setAttribute('aria-pressed', String(isSelected));
      });
    };

    const renderSeatInventory = seats => {
      seatLayout.replaceChildren();
      if (!seats.length) {
        const emptyMessage = document.createElement('p');
        emptyMessage.className = 'text-secondary';
        emptyMessage.textContent = 'No active seats are configured for this library.';
        seatLayout.appendChild(emptyMessage);
        return;
      }

      seats.forEach(item => {
        const id = String(item.seatNumber);
        const seat = document.createElement('button');
        seat.type = 'button';
        seat.className = 'seat available';
        seat.textContent = id;
        seat.dataset.seat = id;
        seat.dataset.type = String(item.seatType || 'STANDARD');
        seat.setAttribute('aria-label', `Seat ${id}, ${item.available ? 'available' : 'booked'}`);
        seat.setAttribute('aria-pressed', 'false');
        seat.addEventListener('click', () => {
          if (
            bookingSaved ||
            loadingSeats ||
            seatsLoadFailed ||
            bookedSeats.has(id)
          ) return;
          selectedSeat = id;
          renderSeats();
          refreshSummary();
        });
        seatLayout.appendChild(seat);
      });
    };

    // Load database-backed seats and date/time availability.
    const loadBookedSeats = async () => {
      if (!libraryId || !dateInput.value || !timeInput.value) return;

      const currentRequest = ++loadRequestNumber;
      loadingSeats = true;
      seatsLoadFailed = false;
      selectedSeat = '';
      bookedSeats = new Set();
      seatLayout.replaceChildren();

      renderSeats();
      refreshSummary();

      try {
        const query = new URLSearchParams({
          bookingDate: dateInput.value,
          timeSlot: timeInput.value
        });

        const response = await CivilPrepApi.request(
          `/api/libraries/${encodeURIComponent(libraryId)}/seats/availability?${query.toString()}`
        );

        const result = await readResponse(response);

        if (!response.ok) {
          throw new Error(result.message || 'Unable to load seat availability.');
        }

        if (!Array.isArray(result)) {
          throw new Error('Invalid seat availability response.');
        }

        // Ignore an older response if the date/time was changed while loading.
        if (currentRequest !== loadRequestNumber) return;

        bookedSeats = new Set(
          result.filter(seat => !seat.available).map(seat => String(seat.seatNumber))
        );
        renderSeatInventory(result);

      } catch (error) {
        if (currentRequest !== loadRequestNumber) return;

        console.error('Load booked seats error:', error);

        seatsLoadFailed = true;

        showAlert(
          confirmation,
          'Unable to load seat availability. Please try again.'
        );

        confirmation.classList.remove('alert-success');
        confirmation.classList.add('alert-danger');

      } finally {
        if (currentRequest === loadRequestNumber) {
          loadingSeats = false;
          renderSeats();
          refreshSummary();
        }
      }
    };

    if (!libraryId) {
      showAlert(
        confirmation,
        'Library ID is missing. Please select a library first.'
      );

      confirmButton.disabled = true;

    } else {
      CivilPrepApi.request('/api/students/me')
        .then(async response => {
          if (response.status === 401) {
            window.location.replace('login.html');
            return null;
          }

          if (!response.ok) {
            throw new Error('Unable to verify your student session.');
          }

          return CivilPrepApi.readJson(response);
        })
        .then(currentStudent => {
          student = currentStudent;
          refreshSummary();
        })
        .catch(error => {
          console.error('Student session check failed:', error);
          showAlert(confirmation, 'Please sign in before booking a seat.');
          confirmation.classList.remove('alert-success');
          confirmation.classList.add('alert-danger');
          refreshSummary();
        });

      CivilPrepApi.request(`/api/libraries/${encodeURIComponent(libraryId)}`)
        .then(async response => {
          const library = await readResponse(response);

          if (!response.ok) {
            throw new Error(library.message || 'Unable to load library.');
          }

          librarySummary.textContent =
            library.libraryName || 'Selected Library';
        })
        .catch(error => {
          console.error('Library loading error:', error);
          librarySummary.textContent = 'Library information unavailable';
        });

      loadBookedSeats();
    }

    // Reload availability when the booking date changes.
    dateInput.addEventListener('change', () => {
      bookingSaved = false;
      confirmation.classList.add('d-none');
      loadBookedSeats();
    });

    // Reload availability when the time slot changes.
    timeInput.addEventListener('change', () => {
      bookingSaved = false;
      confirmation.classList.add('d-none');
      loadBookedSeats();
    });

    // Clear the current seat selection.
    if (resetButton) {
      resetButton.addEventListener('click', () => {
        if (bookingSaved || loadingSeats || seatsLoadFailed) return;

        selectedSeat = '';
        renderSeats();
        refreshSummary();
        confirmation.classList.add('d-none');
      });
    }

    // Save booking in the database.
    confirmButton.addEventListener('click', async () => {
      if (
        !selectedSeat ||
        !dateInput.value ||
        !student?.id ||
        !libraryId ||
        bookedSeats.has(selectedSeat) ||
        loadingSeats ||
        seatsLoadFailed
      ) return;

      confirmButton.disabled = true;
      confirmButton.textContent = 'Booking...';

      try {
        const response = await CivilPrepApi.request('/api/bookings', {
          method: 'POST',

          headers: {
            'Content-Type': 'application/json'
          },

          body: JSON.stringify({
            libraryId: Number(libraryId),
            seatNumber: selectedSeat,
            bookingDate: dateInput.value,
            timeSlot: timeInput.value
          })
        });

        const result = await readResponse(response);

        if (!response.ok) {
          throw new Error(result.message || 'Unable to complete booking.');
        }

        bookingSaved = true;
        bookedSeats.add(selectedSeat);

        renderSeats();

        showAlert(
          confirmation,
          result.message ||
          `Booking confirmed! Seat ${selectedSeat} is booked successfully.`
        );

        confirmation.classList.remove('alert-danger');
        confirmation.classList.add('alert-success');

      } catch (error) {
        console.error('Booking error:', error);

        showAlert(confirmation, error.message);

        confirmation.classList.remove('alert-success');
        confirmation.classList.add('alert-danger');

        // Refresh availability in case another student booked the seat first.
        await loadBookedSeats();

      } finally {
        confirmButton.textContent = 'Confirm Booking';
        refreshSummary();
      }
    });

    refreshSummary();
  }
    // ==============================
  // PRACTICE TEST
  // ==============================

  const questionText = document.getElementById('question-text');

  if (questionText) {

      let questions = [];
      let answers = [];
      let testId = null;
      let attemptResult = null;
    let current = 0;
    let remaining = 600;
    let submitted = false;
      let submitting = false;
    let countdown;

    const timer = document.getElementById('test-timer');
      const previousButton = document.getElementById('previous-question');
      const nextButton = document.getElementById('next-question');
      const submitButton = document.getElementById('submit-test');
      const result = document.getElementById('test-result');
      const questionArea = document.getElementById('question-area');
      const questionMeta = document.getElementById('question-number').closest('.d-flex');
      const progressContainer = document.getElementById('test-progress').parentElement;
      const navigation = previousButton.parentElement;

    const updateAnswered = () => {

      document.getElementById('answered-count').textContent =
        `${answers.filter(answer => answer !== null).length} / ${questions.length}`;
    };

      const requestApi = async (path, options) => {

        const response = await CivilPrepApi.request(path, options);
        const data = await CivilPrepApi.readJson(response);

        if (!response.ok) {
          if (response.status === 401) {
            throw new Error('Sign in to your CivilPrep account to take and save mock tests.');
          }
          throw new Error(data.message || `Unable to load mock test data (HTTP ${response.status}).`);
        }

        return data;
      };

      const showError = error => {

        result.replaceChildren();
        const message = document.createElement('p');
        message.className = 'text-danger mb-0';
        message.textContent = error.message || 'An unexpected error occurred.';
        result.appendChild(message);
        result.classList.remove('d-none');
      };

    const renderQuestion = () => {

      const question = questions[current];

      document.getElementById('question-number').textContent = current + 1;

      document.getElementById('question-text').textContent = question.text;

      document.getElementById('test-progress').style.width =
        `${((current + 1) / questions.length) * 100}%`;

      document.getElementById('previous-question').disabled = current === 0;

      document.getElementById('next-question')
        .classList.toggle('d-none', current === questions.length - 1);

      document.getElementById('submit-test')
        .classList.toggle('d-none', current !== questions.length - 1);

      const options = document.getElementById('answer-options');

      options.innerHTML = question.options.map(option => `

        <label class="answer-option">

          <input
            type="radio"
            name="answer"
            value="${option.id}"
            ${answers[current] === option.id ? 'checked' : ''}
            ${submitted || submitting ? 'disabled' : ''}
          >

          <span>${escapeHTML(option.text)}</span>

        </label>

      `).join('');

      options.querySelectorAll('input').forEach(input => {

        input.addEventListener('change', () => {

          if (submitted || submitting) return;
          answers[current] = Number(input.value);

          updateAnswered();

        });

      });

      updateAnswered();
    };

    const renderResults = () => {

      result.innerHTML = `
        <h2 class="h4 fw-bold mb-2">Test complete</h2>
        <p class="text-secondary mb-4">Here is your final result.</p>
        <div class="row g-3 text-start mb-4">
          <div class="col-6 col-md-3">
            <div class="border rounded p-3 h-100">
              <span class="small text-secondary d-block">Total questions</span>
              <strong class="fs-4">${attemptResult.totalQuestions}</strong>
            </div>
          </div>
          <div class="col-6 col-md-3">
            <div class="border rounded p-3 h-100">
              <span class="small text-secondary d-block">Correct</span>
              <strong class="fs-4 text-success">${attemptResult.correctAnswers}</strong>
            </div>
          </div>
          <div class="col-6 col-md-3">
            <div class="border rounded p-3 h-100">
              <span class="small text-secondary d-block">Wrong</span>
              <strong class="fs-4 text-danger">${attemptResult.wrongAnswers}</strong>
            </div>
          </div>
          <div class="col-6 col-md-3">
            <div class="border rounded p-3 h-100">
              <span class="small text-secondary d-block">Unanswered</span>
              <strong class="fs-4">${attemptResult.unanswered}</strong>
            </div>
          </div>
          <div class="col-6 col-md-3">
            <div class="border rounded p-3 h-100">
              <span class="small text-secondary d-block">Final score</span>
              <strong class="fs-4">${attemptResult.score} / ${attemptResult.totalQuestions}</strong>
              <span class="small text-secondary d-block">${attemptResult.percentage}%</span>
            </div>
          </div>
        </div>
        <button class="btn btn-teal" type="button" data-test-action="review">
          <i class="bi bi-card-checklist me-1"></i>Review answers
        </button>
      `;

      result.classList.remove('d-none');
    };

    const renderReview = detail => {

      result.innerHTML = `
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
          <div>
            <h2 class="h4 fw-bold mb-1">Answer review</h2>
            <p class="text-secondary mb-0">Your submitted answers are locked.</p>
          </div>
          <button class="btn btn-outline-navy" type="button" data-test-action="results">
            <i class="bi bi-arrow-left me-1"></i>Back to results
          </button>
        </div>
        ${detail.answers.map((answer, questionIndex) => `
          <section class="text-start border rounded p-3 mb-3">
            <h3 class="h6 fw-bold">Question ${questionIndex + 1}: ${escapeHTML(answer.questionText)}</h3>
            <div class="answer-options">
              ${answer.options.map(option => {
                const isCorrect = option.correct;
                const isSelected = option.selected;
                const stateClass = isCorrect
                  ? 'border-success bg-success-subtle'
                  : isSelected
                    ? 'border-danger bg-danger-subtle'
                    : '';
                const stateLabel = isCorrect
                  ? '<span class="badge text-bg-success ms-auto">Correct answer</span>'
                  : isSelected
                    ? '<span class="badge text-bg-danger ms-auto">Your answer</span>'
                    : '';

                return `
                  <div class="d-flex align-items-center gap-2 border rounded p-2 ${stateClass}">
                    <span>${escapeHTML(option.text)}</span>${stateLabel}
                  </div>
                `;
              }).join('')}
            </div>
            ${answer.unanswered
              ? '<p class="small text-danger mt-2 mb-0">You did not answer this question.</p>'
              : ''}
          </section>
        `).join('')}
      `;
    };

    if (result) {

      result.addEventListener('click', event => {

        const action = event.target.closest('[data-test-action]')?.dataset.testAction;

        if (action === 'review') {
          const reviewButton = event.target.closest('[data-test-action]');
          reviewButton.disabled = true;
          reviewButton.textContent = 'Loading review…';
          requestApi(`/api/mock-test-attempts/${attemptResult.id}`)
            .then(renderReview)
            .catch(error => {
              console.error('Unable to load mock test answer review:', error);
              const reviewError = document.createElement('p');
              reviewError.className = 'text-danger mt-3 mb-0';
              reviewError.textContent = error.message;
              result.appendChild(reviewError);
              reviewButton.disabled = false;
              reviewButton.textContent = 'Review answers';
            });
        } else if (action === 'results') {
          renderResults();
        }

      });

    }

    if (previousButton) {

      previousButton.addEventListener('click', () => {

        if (current > 0 && !submitted && !submitting) {

          current--;
          renderQuestion();

        }

      });

    }

    if (nextButton) {

      nextButton.addEventListener('click', () => {

        if (current < questions.length - 1 && !submitted && !submitting) {

          current++;
          renderQuestion();

        }

      });

    }


    const finishTest = async () => {

      if (submitted || submitting || questions.length === 0) return;

      submitting = true;
      clearInterval(countdown);
      submitButton.disabled = true;

      try {
        attemptResult = await requestApi(`/api/mock-tests/${testId}/attempts`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            answers: questions.map((question, index) => ({
              questionId: question.id,
              selectedOptionId: answers[index]
            }))
          })
        });

        submitted = true;
        questionArea.classList.add('d-none');
        questionMeta.classList.add('d-none');
        progressContainer.classList.add('d-none');
        navigation.classList.add('d-none');
        renderResults();
      } catch (error) {
        console.error('Unable to submit mock test:', error);
        showError(error);
        submitButton.classList.remove('d-none');
        submitButton.innerHTML = 'Retry submit <i class="bi bi-arrow-clockwise ms-1"></i>';
      } finally {
        submitting = false;
        if (!submitted) {
          submitButton.disabled = false;
          questionArea.querySelectorAll('input').forEach(input => {
            input.disabled = false;
          });
        }
      }

    };


    if (submitButton) {

      submitButton.addEventListener('click', finishTest);

    }


    const startTimer = () => {

      countdown = setInterval(() => {

        remaining--;

        const minutes = Math.floor(remaining / 60);
        const seconds = remaining % 60;

        if (timer) {

          timer.textContent =
            `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;

        }

        if (remaining <= 0) {
          timer.textContent = '00:00';
          finishTest();

        }

      }, 1000);

    };

    const loadTest = async () => {

      try {
        const tests = await requestApi('/api/mock-tests');
        const test = tests.find(item => item.slug === 'indian-polity-sample');
        if (!test || !Number.isSafeInteger(test.id)) {
          throw new Error('The sample mock test is not available.');
        }

        testId = test.id;
        const loadedQuestions = await requestApi(`/api/mock-tests/${testId}/questions`);
        if (!Array.isArray(loadedQuestions) || loadedQuestions.length === 0) {
          throw new Error('The sample mock test has no questions.');
        }

        questions = loadedQuestions.map(question => {
          if (
            !Number.isSafeInteger(question.id) ||
            typeof question.text !== 'string' ||
            !Array.isArray(question.options) ||
            question.options.some(option =>
              !Number.isSafeInteger(option.id) || typeof option.text !== 'string'
            )
          ) {
            throw new Error('The sample mock test contains invalid question data.');
          }
          return question;
        });

        answers = Array(questions.length).fill(null);
        remaining = test.timeLimitMinutes * 60;
        document.getElementById('question-total').textContent = questions.length;
        document.getElementById('answered-count').textContent = `0 / ${questions.length}`;
        timer.textContent =
          `${String(Math.floor(remaining / 60)).padStart(2, '0')}:${String(remaining % 60).padStart(2, '0')}`;
        renderQuestion();
        startTimer();
      } catch (error) {
        console.error('Unable to load mock test:', error);
        questionArea.classList.add('d-none');
        questionMeta.classList.add('d-none');
        progressContainer.classList.add('d-none');
        navigation.classList.add('d-none');
        showError(error);
      }

    };

    loadTest();

  }


  // ==============================
  // STUDY PLANNER
  // ==============================

  const plannerForm = document.getElementById('planner-form');

  if (plannerForm) {

    const taskList = document.getElementById('task-list');
    const titleInput = document.getElementById('new-task');
    const dateInput = document.getElementById('new-task-date');
    const hoursInput = document.getElementById('new-task-hours');
    const message = document.getElementById('planner-message');
    const completedCount = document.getElementById('planner-completed');
    const totalCount = document.getElementById('planner-total');
    const plannerProgress = document.getElementById('planner-progress');
    const studyHours = document.getElementById('study-hours');
    const hoursProgress = document.getElementById('hours-progress');
    const dailyGoalHours = 5;
    let tasks = [];
    let loadFailed = false;

    const isValidDate = value => {
      const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
      if (!match) return false;

      const year = Number(match[1]);
      const month = Number(match[2]) - 1;
      const day = Number(match[3]);
      const date = new Date(year, month, day);

      return date.getFullYear() === year
        && date.getMonth() === month
        && date.getDate() === day;
    };

    const showMessage = (text, type) => {
      message.textContent = text;
      message.className = `alert alert-${type} mt-3 mb-0`;
    };

    const normalizeTask = task => {
      if (!task || typeof task.title !== 'string') {
        throw new Error('A study task received from the server is invalid.');
      }

      const title = task.title.trim();
      const hours = Number(task.hours);
      const id = task.id === undefined ? null : Number(task.id);

      if (
        (id !== null && (!Number.isSafeInteger(id) || id < 1)) ||
        !title ||
        title.length > 100 ||
        !isValidDate(task.date) ||
        !Number.isFinite(hours) ||
        hours < 0.25 ||
        hours > 12 ||
        Math.round(hours * 4) !== hours * 4
      ) {
        throw new Error('A study task received from the server is invalid.');
      }

      return {
        id,
        title,
        subject: typeof task.subject === 'string' ? task.subject.trim() : '',
        date: task.date,
        hours,
        completed: task.completed === true
      };
    };

    const readTasks = rawTasks => {
      if (!Array.isArray(rawTasks)) {
        throw new Error('The study tasks response is invalid.');
      }

      return rawTasks.map(task => {
        const normalized = normalizeTask(task);
        if (normalized.id === null) {
          throw new Error('A study task received from the server has no ID.');
        }
        return normalized;
      });
    };

    const requestApi = async (path, options) => {
      const response = await CivilPrepApi.request(path, options);
      const result = await CivilPrepApi.readJson(response);

      if (!response.ok) {
        if (response.status === 401) {
          throw new Error('Your session has expired. Sign in again to manage study tasks.');
        }
        throw new Error(result.message || `Unable to save study tasks (HTTP ${response.status}).`);
      }

      return result;
    };

    const formatDate = value => new Date(`${value}T12:00:00`).toLocaleDateString(
      undefined,
      { day: 'numeric', month: 'short', year: 'numeric' }
    );

    const formatHours = value => Number.isInteger(value)
      ? String(value)
      : String(Number(value.toFixed(2)));

    const renderTasks = () => {
      taskList.replaceChildren();

      if (tasks.length === 0) {
        const emptyMessage = document.createElement('p');
        emptyMessage.className = 'text-secondary mb-0 py-3';
        emptyMessage.textContent = loadFailed
          ? 'Study tasks could not be loaded. Please try again later.'
          : 'No study tasks added yet.';
        taskList.appendChild(emptyMessage);
      }

      tasks.forEach(task => {
        const row = document.createElement('div');
        row.className = `planner-task${task.completed ? ' completed' : ''}`;

        const checkbox = document.createElement('input');
        checkbox.className = 'form-check-input task-toggle';
        checkbox.type = 'checkbox';
        checkbox.checked = task.completed;
        checkbox.dataset.taskId = task.id;
        checkbox.setAttribute('aria-label', `Mark ${task.title} complete`);

        const details = document.createElement('span');
        const title = document.createElement('strong');
        title.textContent = task.title;

        const subtitle = document.createElement('small');
        const subject = task.subject ? `${task.subject} · ` : '';
        const hourLabel = task.hours === 1 ? 'hour' : 'hours';
        subtitle.textContent =
          `${subject}${formatDate(task.date)} · ${formatHours(task.hours)} ${hourLabel}`;

        details.append(title, subtitle);

        const removeButton = document.createElement('button');
        removeButton.className = 'btn btn-sm btn-link text-danger delete-task';
        removeButton.type = 'button';
        removeButton.dataset.removeTask = task.id;
        removeButton.setAttribute('aria-label', `Remove ${task.title}`);
        removeButton.innerHTML = '<i class="bi bi-trash3"></i>';

        row.append(checkbox, details, removeButton);
        taskList.appendChild(row);
      });

      const completed = tasks.filter(task => task.completed).length;
      completedCount.textContent = completed;
      totalCount.textContent = tasks.length;

      const completionPercent = tasks.length
        ? (completed / tasks.length) * 100
        : 0;
      plannerProgress.style.width = `${completionPercent}%`;
      plannerProgress.setAttribute('aria-valuenow', String(completionPercent));

      const todayHours = tasks
        .filter(task => task.completed && task.date === todayISO())
        .reduce((total, task) => total + task.hours, 0);
      studyHours.textContent = formatHours(todayHours);
      hoursProgress.style.width =
        `${Math.min((todayHours / dailyGoalHours) * 100, 100)}%`;
    };

    dateInput.value = todayISO();

    titleInput.addEventListener('input', () => {
      titleInput.setCustomValidity(
        titleInput.value.trim() ? '' : 'Enter a study task.'
      );
    });

    dateInput.addEventListener('input', () => {
      dateInput.setCustomValidity(
        isValidDate(dateInput.value) ? '' : 'Choose a valid task date.'
      );
    });

    hoursInput.addEventListener('input', () => {
      hoursInput.setCustomValidity('');
    });

    plannerForm.addEventListener('submit', async event => {
      event.preventDefault();

      titleInput.setCustomValidity(
        titleInput.value.trim() ? '' : 'Enter a study task.'
      );
      dateInput.setCustomValidity(
        isValidDate(dateInput.value) ? '' : 'Choose a valid task date.'
      );

      if (!plannerForm.reportValidity()) return;

      const task = {
        title: titleInput.value.trim(),
        subject: '',
        date: dateInput.value,
        hours: Number(hoursInput.value),
        completed: false
      };

      try {
        normalizeTask(task);
      } catch {
        hoursInput.setCustomValidity('Enter between 0.25 and 12 hours.');
        plannerForm.reportValidity();
        return;
      }

      hoursInput.setCustomValidity('');
      const submitButton = plannerForm.querySelector('[type="submit"]');
      submitButton.disabled = true;

      try {
        const createdTask = normalizeTask(await requestApi('/api/study-tasks', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(task)
        }));

        if (createdTask.id === null) {
          throw new Error('The server did not return the saved study task.');
        }

        tasks = [...tasks, createdTask].sort((first, second) =>
          first.date.localeCompare(second.date) || first.id - second.id
        );
        loadFailed = false;
        renderTasks();
        plannerForm.reset();
        dateInput.value = todayISO();
        showMessage('Task added and saved to your account.', 'success');
      } catch (error) {
        console.error('Unable to add study task:', error);
        showMessage(error.message, 'danger');
      } finally {
        submitButton.disabled = false;
      }
    });

    taskList.addEventListener('change', async event => {
      const checkbox = event.target.closest('.task-toggle');
      if (!checkbox) return;

      const taskId = Number(checkbox.dataset.taskId);
      if (!Number.isSafeInteger(taskId) || !tasks.some(task => task.id === taskId)) return;

      checkbox.disabled = true;
      try {
        const updatedTask = normalizeTask(await requestApi(
          `/api/study-tasks/${taskId}/completion`,
          {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ completed: checkbox.checked })
          }
        ));

        tasks = tasks.map(task => task.id === taskId ? updatedTask : task);
        renderTasks();
        showMessage('Task completion updated.', 'success');
      } catch (error) {
        console.error('Unable to update study task:', error);
        renderTasks();
        showMessage(error.message, 'danger');
      }
    });

    taskList.addEventListener('click', async event => {
      const removeButton = event.target.closest('[data-remove-task]');
      if (!removeButton) return;

      const taskId = Number(removeButton.dataset.removeTask);
      if (!Number.isSafeInteger(taskId) || !tasks.some(task => task.id === taskId)) return;

      removeButton.disabled = true;
      try {
        await requestApi(`/api/study-tasks/${taskId}`, { method: 'DELETE' });
        tasks = tasks.filter(task => task.id !== taskId);
        renderTasks();
        showMessage('Task removed from your account.', 'success');
      } catch (error) {
        console.error('Unable to remove study task:', error);
        renderTasks();
        showMessage(error.message, 'danger');
      }
    });

    const loadTasks = async () => {
      try {
        tasks = readTasks(await requestApi('/api/study-tasks'));
      } catch (error) {
        loadFailed = true;
        console.error('Unable to load study tasks:', error);
        showMessage(error.message, 'danger');
      }

      renderTasks();
    };

    renderTasks();
    loadTasks();
  }
    // ==============================
  // STUDY CHAT
  // ==============================

  const chatForm = document.getElementById('chat-form');

  if (chatForm) {

    const messages = document.getElementById('chat-messages');
    const input = document.getElementById('chat-input');
    const language = document.getElementById('chat-language');

    const appendMessage = (text, isUser) => {

      const row = document.createElement('div');

      row.className =
        `chat-message ${isUser ? 'user-message' : 'assistant-message'}`;

      if (!isUser) {

        const avatar = document.createElement('span');

        avatar.className = 'chat-avatar';

        avatar.innerHTML = '<i class="bi bi-stars"></i>';

        row.appendChild(avatar);
      }

      const content = document.createElement('div');
      const bubble = document.createElement('div');

      bubble.className = 'message-bubble';
      bubble.textContent = text;

      const note = document.createElement('small');

      note.textContent = isUser
        ? 'You'
        : 'Sample response · not AI-generated';

      content.append(bubble, note);
      row.appendChild(content);

      messages.appendChild(row);
      messages.scrollTop = messages.scrollHeight;
    };

    const sendMessage = text => {

      const question = text.trim();

      if (!question) return;

      appendMessage(question, true);

      const response = language.value === 'mr'
        ? 'हा नमुना प्रतिसाद आहे. एका छोट्या विषयावर लक्ष केंद्रित करा, थोडा विराम घ्या आणि नंतर स्वतःची उजळणी तपासा. हा AI-निर्मित सल्ला नाही.'
        : 'Here is a sample study prompt: focus on one small topic, take a short break, then check your recall with a few questions. This is not an AI-generated answer.';

      window.setTimeout(() => appendMessage(response, false), 350);
    };

    chatForm.addEventListener('submit', event => {

      event.preventDefault();

      if (!chatForm.reportValidity()) return;

      sendMessage(input.value);
      input.value = '';
    });

    document.querySelectorAll('[data-chat-suggestion]').forEach(button => {

      button.addEventListener('click', () => {

        sendMessage(button.dataset.chatSuggestion);
      });
    });
  }


  // ==============================
  // ATTENDANCE CHECK-IN
  // ==============================

  const checkinForm = document.getElementById('checkin-form');

  if (checkinForm) {

    checkinForm.addEventListener('submit', event => {

      event.preventDefault();

      if (!checkinForm.reportValidity()) return;

      const id = document.getElementById('membership-id').value.trim();
      const action = document.getElementById('checkin-action').value;

      const actionLabel =
        action === 'check-out' ? 'check-out' : 'check-in';

      showAlert(
        document.getElementById('checkin-message'),
        `Demo ${actionLabel} preview for ${id}: no membership was verified and no attendance record was changed.`
      );
    });
  }


  // ==============================
  // BOOK ISSUE / RETURN
  // ==============================

  const bookForm = document.getElementById('book-form');

  if (bookForm) {

    bookForm.addEventListener('submit', event => {

      event.preventDefault();

      if (!bookForm.reportValidity()) return;

      const id = document.getElementById('book-id').value.trim();
      const action = document.getElementById('book-action').value;

      const actionLabel =
        action === 'issue'
          ? 'issue'
          : action === 'return'
            ? 'return'
            : 'membership verification';

      showAlert(
        document.getElementById('book-message'),
        `Demo ${actionLabel} preview for ${id}: no inventory or membership record was changed.`
      );
    });
  }

})();