(() => {
    'use strict';

    const list = document.getElementById('material-list');
    const search = document.getElementById('material-search');
    const category = document.getElementById('material-category');
    const message = document.getElementById('digital-library-message');
    const previewFrame = document.getElementById('material-preview-frame');
    const previewTitle = document.getElementById('material-preview-title');
    const previewModal = bootstrap.Modal.getOrCreateInstance(
        document.getElementById('material-preview-modal')
    );
    let requestNumber = 0;
    let debounceTimer;
    let previewObjectUrl;

    const escapeHTML = value => String(value ?? '').replace(/[&<>"']/g, char => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[char]));

    async function loadMaterials() {
        const currentRequest = ++requestNumber;
        const params = new URLSearchParams();
        if (search.value.trim()) params.set('query', search.value.trim());
        if (category.value) params.set('category', category.value);
        list.innerHTML = '<div class="col-12 text-secondary">Loading study materials…</div>';

        try {
            const response = await CivilPrepApi.request(
                `/api/study-materials?${params.toString()}`
            );
            const materials = await CivilPrepApi.readJson(response);
            if (response.status === 401 || response.status === 403) {
                window.location.replace('login.html');
                return;
            }
            if (!response.ok) {
                throw new Error(materials.message || 'Unable to load study materials.');
            }
            if (currentRequest !== requestNumber) return;
            if (!Array.isArray(materials)) {
                throw new Error('The study-material response is invalid.');
            }
            message.className = 'alert d-none';
            message.textContent = '';
            list.innerHTML = materials.length
                ? materials.map(material => `
                    <div class="col-md-6 col-xl-4">
                        <article class="book-card h-100">
                            <div class="book-cover book-cover-blue">
                                <i class="bi bi-file-earmark-pdf"></i>
                                <small>${escapeHTML(material.category)}</small>
                            </div>
                            <div class="p-3">
                                <span class="category-label">${escapeHTML(material.subject)}</span>
                                <h2 class="h6 fw-bold mt-2">${escapeHTML(material.title)}</h2>
                                <p class="small text-secondary">${escapeHTML(material.topic || material.description || '')}</p>
                                <div class="d-flex gap-2">
                                    <button class="btn btn-outline-navy btn-sm"
                                        data-preview-id="${escapeHTML(material.id)}"
                                        data-preview-title="${escapeHTML(material.title)}">Preview PDF</button>
                                    <button class="btn btn-link btn-sm text-link"
                                        data-download-id="${escapeHTML(material.id)}"
                                        data-download-title="${escapeHTML(material.title)}">Download</button>
                                </div>
                            </div>
                        </article>
                    </div>`).join('')
                : '<div class="col-12"><div class="empty-state"><h2 class="h5">No materials found</h2><p>Try a different search or category.</p></div></div>';
        } catch (error) {
            if (currentRequest !== requestNumber) return;
            console.error('Digital library request failed:', error);
            list.innerHTML = '';
            message.className = 'alert alert-danger';
            message.textContent = error.message || 'Unable to load study materials.';
        }
    }

    search.addEventListener('input', () => {
        window.clearTimeout(debounceTimer);
        debounceTimer = window.setTimeout(loadMaterials, 250);
    });
    category.addEventListener('change', loadMaterials);

    list.addEventListener('click', async event => {
        const previewButton = event.target.closest('[data-preview-id]');
        if (previewButton) {
            previewButton.disabled = true;
            try {
                const response = await CivilPrepApi.request(
                    `/api/study-materials/${encodeURIComponent(previewButton.dataset.previewId)}/content`
                );
                if (!response.ok) {
                    const result = await CivilPrepApi.readJson(response);
                    throw new Error(result.message || 'Unable to preview the PDF.');
                }
                previewObjectUrl = URL.createObjectURL(await response.blob());
                previewTitle.textContent = previewButton.dataset.previewTitle;
                previewFrame.src = previewObjectUrl;
                previewModal.show();
            } catch (error) {
                console.error('Study material preview failed:', error);
                message.className = 'alert alert-danger';
                message.textContent = error.message || 'Unable to preview the PDF.';
            } finally {
                previewButton.disabled = false;
            }
            return;
        }

        const downloadButton = event.target.closest('[data-download-id]');
        if (!downloadButton) return;
        downloadButton.disabled = true;
        try {
            const response = await CivilPrepApi.request(
                `/api/study-materials/${encodeURIComponent(downloadButton.dataset.downloadId)}/download`
            );
            if (!response.ok) {
                const result = await CivilPrepApi.readJson(response);
                throw new Error(result.message || 'Unable to download the PDF.');
            }
            const objectUrl = URL.createObjectURL(await response.blob());
            const anchor = document.createElement('a');
            anchor.href = objectUrl;
            anchor.download = `${downloadButton.dataset.downloadTitle.replace(/[\\/:*?"<>|]/g, '_')}.pdf`;
            anchor.click();
            window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000);
        } catch (error) {
            console.error('Study material download failed:', error);
            message.className = 'alert alert-danger';
            message.textContent = error.message || 'Unable to download the PDF.';
        } finally {
            downloadButton.disabled = false;
        }
    });

    document.getElementById('material-preview-modal').addEventListener('hidden.bs.modal', () => {
        previewFrame.src = 'about:blank';
        if (previewObjectUrl) {
            URL.revokeObjectURL(previewObjectUrl);
            previewObjectUrl = null;
        }
    });

    loadMaterials();
})();
