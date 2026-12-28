
(() => {
  'use strict';

  const fileName = window.location.pathname.split('/').pop().toLowerCase();
  const page = (document.body.dataset.page || fileName.replace(/\.html$/, '')).toLowerCase();
  const pageRoles = {
    'student-dashboard': 'student',
    'study-planner': 'student',
    'seat-booking': 'student',
    'my-bookings': 'student',
    'mock-tests': 'student',
    'my-test-history': 'student',
    'digital-library': 'student',
    'student-profile': 'student',
    'change-password': 'student',
    'ai-assistant': 'student',
    'admin-dashboard': 'admin',
    'owner-dashboard': 'owner',
    'staff-dashboard': 'staff'
  };
  const sessionRoles = {
    STUDENT: 'student',
    ADMIN: 'admin',
    SUPER_ADMIN: 'admin',
    OWNER: 'owner',
    STAFF: 'staff'
  };
  const routeRole = pageRoles[page] || pageRoles[fileName.replace(/\.html$/, '')];
  const role = routeRole || sessionRoles[window.sessionStorage.getItem('civilprep.role')] || 'guest';

  const navigation = {
    guest: [
      { href: 'index.html', label: 'Home' },
      { href: 'libraries.html', label: 'Libraries' },
      { href: 'about.html', label: 'About' },
      { href: 'contact.html', label: 'Contact' }
    ],
    student: [
      { href: 'student-dashboard.html', label: 'Dashboard' },
      { href: 'study-planner.html', label: 'Study Planner' },
      { href: 'libraries.html', label: 'Libraries' },
      { href: 'my-bookings.html', label: 'Bookings' },
      { href: 'mock-tests.html', label: 'Mock Tests' },
      { href: 'digital-library.html', label: 'Study Materials' },
      { href: 'profile.html', label: 'Profile' }
    ],
    admin: [
      { href: 'admin-dashboard.html', label: 'Admin Dashboard' },
      { href: 'libraries.html', label: 'Public Libraries' },
      { href: 'index.html', label: 'Public Site' }
    ],
    owner: [
      { href: 'owner-dashboard.html', label: 'Owner Dashboard' },
      { href: 'libraries.html', label: 'Public Libraries' },
      { href: 'library-owner-register.html', label: 'Register a Library' }
    ],
    staff: [
      { href: 'staff-dashboard.html', label: 'Staff Dashboard' },
      { href: 'libraries.html', label: 'Public Libraries' }
    ]
  };

  function renderHeader() {
    let placeholder = document.getElementById('site-header');
    if (!placeholder) {
      placeholder = document.createElement('div');
      placeholder.id = 'site-header';
      document.body.insertBefore(placeholder, document.body.firstChild);
    }

    if (placeholder.dataset.rendered === 'true') return;

    const currentFile = fileName || 'index.html';
    const links = navigation[role].map(item => {
      const active = item.href === currentFile
        || (item.href === 'libraries.html' && page === 'library-details');
      return `<a class="nav-link${active ? ' active' : ''}" href="${item.href}"${active ? ' aria-current="page"' : ''}>${item.label}</a>`;
    }).join('');
    const actions = role === 'guest'
      ? `<a class="nav-link nav-login" href="login.html">Sign in</a>
         <a class="btn btn-teal btn-sm" href="register.html">Create account</a>
         <a class="nav-link" href="admin-login.html">Staff login</a>`
      : '<button class="btn btn-outline-secondary btn-sm" type="button" data-logout>Sign out</button>';

    placeholder.innerHTML = `
      <nav class="navbar navbar-expand-lg">
        <div class="container">
          <a class="navbar-brand" href="index.html">
            <span class="brand-mark"><i class="bi bi-journal-check" aria-hidden="true"></i></span>
            <span>CivilPrep</span>
          </a>
          <button class="navbar-toggler d-lg-none" type="button"
                  aria-controls="site-primary-navigation" aria-expanded="false"
                  aria-label="Toggle navigation" data-site-nav-toggle>
            <span class="navbar-toggler-icon"></span>
          </button>
          <div class="site-header-menu d-lg-flex site-nav-collapsed" id="site-primary-navigation">
            <div class="navbar-nav me-lg-auto">${links}</div>
            <div class="d-flex flex-wrap align-items-center gap-2">${actions}</div>
          </div>
        </div>
      </nav>`;
    placeholder.dataset.rendered = 'true';

    const toggle = placeholder.querySelector('[data-site-nav-toggle]');
    const menu = placeholder.querySelector('#site-primary-navigation');
    toggle.addEventListener('click', () => {
      const collapsed = menu.classList.toggle('site-nav-collapsed');
      toggle.setAttribute('aria-expanded', String(!collapsed));
    });
    menu.querySelectorAll('a').forEach(link => {
      link.addEventListener('click', () => {
        menu.classList.add('site-nav-collapsed');
        toggle.setAttribute('aria-expanded', 'false');
      });
    });
  }

  function renderStudentSidebar() {
    const sidebar = document.getElementById('dashboard-sidebar');
    if (!sidebar || role !== 'student') return;

    const links = [
      ['student-dashboard.html', 'Dashboard', 'bi-house'],
      ['study-planner.html', 'Study Planner', 'bi-calendar2-check'],
      ['libraries.html', 'Find Libraries', 'bi-geo-alt'],
      ['my-bookings.html', 'My Bookings', 'bi-ticket-perforated'],
      ['mock-tests.html', 'Mock Tests', 'bi-journal-text'],
      ['my-test-history.html', 'Test History', 'bi-clock-history'],
      ['digital-library.html', 'Digital Library', 'bi-book-half'],
      ['profile.html', 'Profile', 'bi-person']
    ];

    sidebar.classList.add('dashboard-sidebar');
    sidebar.setAttribute('aria-label', 'Student navigation');
    sidebar.innerHTML = `
      <div class="sidebar-caption">Student workspace</div>
      <nav class="sidebar-nav">
        ${links.map(([href, label, icon]) => {
          const active = href === fileName;
          return `<a class="sidebar-link${active ? ' active' : ''}" href="${href}"${active ? ' aria-current="page"' : ''}>
            <i class="bi ${icon}" aria-hidden="true"></i>${label}
          </a>`;
        }).join('')}
      </nav>`;
  }

  function renderFooter() {
    let placeholder = document.getElementById('site-footer');
    if (!placeholder) {
      placeholder = document.createElement('div');
      placeholder.id = 'site-footer';
      const firstScript = document.body.querySelector('script');
      document.body.insertBefore(placeholder, firstScript);
    }

    if (placeholder.dataset.rendered === 'true') return;
    placeholder.innerHTML = `
      <footer class="site-footer">
        <div class="container">
          <div class="row g-4">
            <div class="col-md-6">
              <h2 class="h5 footer-brand">CivilPrep</h2>
              <p class="small mb-0">A learning project for civil services students and local libraries.</p>
            </div>
            <div class="col-6 col-md-3">
              <h3 class="h6">Explore</h3>
              <a href="index.html">Home</a>
              <a href="libraries.html">Libraries</a>
              <a href="about.html">About</a>
            </div>
            <div class="col-6 col-md-3">
              <h3 class="h6">Accounts</h3>
              <a href="login.html">Student sign in</a>
              <a href="register.html">Student registration</a>
              <a href="admin-login.html">Admin / staff sign in</a>
              <a href="library-owner-register.html">Register a library</a>
            </div>
          </div>
          <div class="footer-bottom">
            <span>&copy; ${new Date().getFullYear()} CivilPrep</span>
            <span>AI chat and contact forms are sample-only features.</span>
          </div>
        </div>
      </footer>`;
    placeholder.dataset.rendered = 'true';
  }

  renderHeader();
  renderStudentSidebar();
  renderFooter();

  document.querySelectorAll('[data-logout], [data-demo-logout]').forEach(button => {
    button.addEventListener('click', event => {
      event.preventDefault();
      button.disabled = true;

      CivilPrepApi.request('/api/auth/logout', { method: 'POST' })
        .then(response => {
          if (!response.ok) {
            throw new Error('The server could not end your session.');
          }

          window.sessionStorage.removeItem('civilprep.role');
          window.location.href = 'index.html';
        })
        .catch(error => {
          console.error('Logout error:', error);
          button.disabled = false;
          window.alert(error.message || 'Unable to securely sign out. Please try again.');
        });
    });
  });

  document.querySelectorAll('[data-demo-form]').forEach(form => {
    form.addEventListener('submit', event => {
      event.preventDefault();
      if (!form.reportValidity()) return;

      const message = form.querySelector('[data-form-message]');
      if (message) {
        message.className = 'alert alert-info';
        message.textContent = 'Demo only: no message was sent or saved.';
      }
    });
  });

  // ==============================
  // LIBRARY SEARCH AND DISPLAY
  // ==============================

  const librarySearch = document.getElementById('library-search');

  if (librarySearch) {
    const queryInput = document.getElementById('library-query');
    const list = document.getElementById('library-list');
    const count = document.getElementById('library-result-count');
    const noLibraries = document.getElementById('no-libraries');

    let libraries = [];

    const escapeHTML = value =>
      String(value ?? '').replace(/[&<>"']/g, char => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
      }[char]));

    function displayLibraries(data) {
      const query = queryInput.value.trim().toLowerCase();

      const filtered = data.filter(library =>
        `${library.libraryName} ${library.city} ${library.state} ${library.address}`
          .toLowerCase()
          .includes(query)
      );

      list.innerHTML = filtered.map(library => `
        <div class="col-md-6 col-xl-4 library-item">
          <article class="library-card">

            <div class="library-cover cover-pune">
              <span class="cover-label">
                <i class="bi bi-geo-alt"></i>
                ${escapeHTML(library.city)}, ${escapeHTML(library.state)}
              </span>

              <span class="library-logo">
                <i class="bi bi-building"></i>
              </span>
            </div>

            <div class="p-4">

              <h2 class="h5 fw-bold">
                ${escapeHTML(library.libraryName)}
              </h2>

              <p class="text-secondary small">
                <i class="bi bi-pin-map me-1"></i>
                ${escapeHTML(library.address)}
              </p>

              <div class="library-meta">
                <span>
                  <i class="bi bi-geo-alt"></i>
                  ${escapeHTML(library.pincode || 'N/A')}
                </span>

                <span>
                  <i class="bi bi-telephone"></i>
                  ${escapeHTML(library.contactNumber || 'N/A')}
                </span>
              </div>

              <p class="small mt-3">
                ${escapeHTML(library.description || 'No description available.')}
              </p>

              <div class="d-flex gap-2 mt-4">

                <a href="library-details.html?id=${encodeURIComponent(library.id)}"
                   class="btn btn-outline-navy flex-grow-1">
                  View details
                </a>

                <a href="register.html"
                   class="btn btn-teal flex-grow-1">
                  Join library
                </a>

              </div>
            </div>

          </article>
        </div>
      `).join('');

      count.textContent = filtered.length;

      noLibraries.classList.toggle(
        'd-none',
        filtered.length > 0
      );
    }

    async function loadLibraries() {
      list.innerHTML =
        '<p class="text-secondary">Loading libraries...</p>';

      try {
        const response = await fetch(
          'http://localhost:8080/api/libraries'
        );

        if (!response.ok) {
          throw new Error('Unable to load libraries.');
        }

        libraries = await response.json();

        displayLibraries(libraries);

      } catch (error) {
        console.error('Library loading error:', error);

        list.innerHTML = `
          <p class="text-danger">
            Unable to load libraries. Please check the backend server.
          </p>
        `;

        count.textContent = '0';
        noLibraries.classList.add('d-none');
      }
    }

    librarySearch.addEventListener('submit', event => {
      event.preventDefault();
      displayLibraries(libraries);
    });

    queryInput.addEventListener('input', () => {
      displayLibraries(libraries);
    });

    loadLibraries();
  }

  // ==============================
  // LIBRARY DETAILS
  // ==============================

  if (page === 'library-details') {
    const params = new URLSearchParams(window.location.search);
    const libraryId = params.get('id');

    const name = document.getElementById('detail-name');
    const location = document.getElementById('detail-location');
    const description = document.getElementById('detail-description');

    async function loadLibraryDetails() {
      if (!libraryId) {
        name.textContent = 'Library ID not found';
        description.textContent = 'Please select a library from Find Libraries.';
        return;
      }

      try {
        const response = await fetch(
          `http://localhost:8080/api/libraries/${encodeURIComponent(libraryId)}`
        );

        if (response.status === 404) {
          name.textContent = 'Library not found';
          description.textContent = 'This library does not exist.';
          return;
        }

        if (!response.ok) {
          throw new Error('Unable to load library details.');
        }

        const library = await response.json();
        
// Update Book a Seat link with selected Library ID
const bookSeatButton = document.querySelector(
    'a[href="seat-booking.html"]'
);

if (bookSeatButton) {
    bookSeatButton.href =
        `seat-booking.html?libraryId=${encodeURIComponent(library.id)}`;
}

        name.textContent = library.libraryName || 'Library name unavailable';

        location.textContent = [
          library.address,
          library.city,
          library.state,
          library.pincode
        ].filter(Boolean).join(', ');

        description.textContent =
          library.description || 'No description available.';

        // Update page title
        document.title = `${library.libraryName} — CivilPrep`;

      } catch (error) {
        console.error('Library details error:', error);
        name.textContent = 'Unable to load library';
        description.textContent =
          'Please check that the backend server is running.';
      }
    }

    loadLibraryDetails();
  }

  // ==============================
  // ADMIN - ADD NEW LIBRARY
  // ==============================

  const addLibraryForm = document.getElementById('add-library-form');

  if (addLibraryForm) {

    const message = document.getElementById('library-form-message');

    addLibraryForm.addEventListener('submit', async event => {
      event.preventDefault();

      const libraryData = {
        libraryName: document.getElementById('library-name').value.trim(),
        address: document.getElementById('library-address').value.trim(),
        city: document.getElementById('library-city').value.trim(),
        state: document.getElementById('library-state').value.trim(),
        pincode: document.getElementById('library-pincode').value.trim(),
        contactNumber: document.getElementById('library-contact').value.trim(),
        description: document.getElementById('library-description').value.trim()
      };

      message.textContent = 'Adding library...';
      message.className = 'mt-3 text-secondary';

      try {
        const response = await CivilPrepApi.request('/api/libraries', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify(libraryData)
        });

        const result = await CivilPrepApi.readJson(response);

        if (!response.ok) {
          throw new Error(
            result.message || 'Unable to add library.'
          );
        }

        message.textContent =
          `Library added successfully! Library ID: ${result.id}`;

        message.className = 'mt-3 text-success fw-bold';

        addLibraryForm.reset();
        window.dispatchEvent(new Event('civilprep:library-added'));

      } catch (error) {
        console.error('Add library error:', error);

        message.textContent =
          error.message || 'Something went wrong.';

        message.className = 'mt-3 text-danger fw-bold';
      }
    });
  }


  // ==============================
  // NOTIFICATION TOGGLE
  // ==============================

  const notificationToggle =
    document.getElementById('notification-toggle');

  if (notificationToggle) {
    notificationToggle.addEventListener('change', () => {
      const message = document.getElementById('notification-message');

      if (message) {
        message.textContent = notificationToggle.checked
          ? 'Notifications enabled.'
          : 'Notifications disabled.';
      }
    });
  }

})();
