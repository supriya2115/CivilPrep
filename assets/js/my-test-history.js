(() => {
    'use strict';

    const loading = document.getElementById('history-loading');
    const errorPanel = document.getElementById('history-error');
    const errorMessage = document.getElementById('history-error-message');
    const emptyState = document.getElementById('history-empty');
    const historyList = document.getElementById('history-list');
    const retryButton = document.getElementById('history-retry');

    const formatDate = value => {
        const date = new Date(value);
        if (!value || Number.isNaN(date.getTime())) {
            return 'Date unavailable';
        }

        return date.toLocaleString(undefined, {
            day: 'numeric',
            month: 'short',
            year: 'numeric',
            hour: 'numeric',
            minute: '2-digit'
        });
    };

    const displayValue = value =>
        value !== null && value !== undefined && value !== ''
            && Number.isFinite(Number(value))
            ? String(Number(value))
            : '—';

    const createMetric = (label, value, emphasis = false) => {
        const column = document.createElement('div');
        column.className = 'col-6 col-md-4';

        const metric = document.createElement('div');
        metric.className = 'border rounded p-3 h-100';

        const metricLabel = document.createElement('span');
        metricLabel.className = 'small text-secondary d-block';
        metricLabel.textContent = label;

        const metricValue = document.createElement('strong');
        metricValue.className = emphasis ? 'fs-5 text-teal' : 'fs-5';
        metricValue.textContent = value;

        metric.append(metricLabel, metricValue);
        column.appendChild(metric);
        return column;
    };

    const renderAttempt = attempt => {
        const column = document.createElement('div');
        column.className = 'col-12 col-xl-6';

        const card = document.createElement('article');
        card.className = 'panel-card h-100';

        const header = document.createElement('div');
        header.className = 'd-flex flex-wrap justify-content-between align-items-start gap-2 mb-3';

        const details = document.createElement('div');
        const title = document.createElement('h3');
        title.className = 'h6 fw-bold mb-1';
        title.textContent = typeof attempt.testTitle === 'string'
            ? attempt.testTitle
            : 'Mock test';

        const date = document.createElement('p');
        date.className = 'small text-secondary mb-0';
        date.textContent = formatDate(attempt.submittedAt);
        details.append(title, date);

        const percentage = document.createElement('span');
        percentage.className = 'badge rounded-pill text-bg-light border';
        percentage.textContent = `${displayValue(attempt.percentage)}%`;
        header.append(details, percentage);

        const metrics = document.createElement('div');
        metrics.className = 'row g-2';
        metrics.append(
            createMetric(
                'Score',
                `${displayValue(attempt.score)} / ${displayValue(attempt.totalQuestions)}`,
                true
            ),
            createMetric('Total questions', displayValue(attempt.totalQuestions)),
            createMetric('Correct', displayValue(attempt.correctAnswers)),
            createMetric('Wrong', displayValue(attempt.wrongAnswers)),
            createMetric('Unanswered', displayValue(attempt.unanswered))
        );

        card.append(header, metrics);
        column.appendChild(card);
        return column;
    };

    const loadHistory = async () => {
        loading.classList.remove('d-none');
        errorPanel.classList.add('d-none');
        emptyState.classList.add('d-none');
        historyList.replaceChildren();

        try {
            const response = await CivilPrepApi.request('/api/mock-test-attempts/mine');

            if (response.status === 401) {
                window.location.href = 'login.html';
                return;
            }

            const attempts = await CivilPrepApi.readJson(response);
            if (!response.ok) {
                throw new Error(attempts.message || 'Unable to load your test history.');
            }
            if (!Array.isArray(attempts)) {
                throw new Error('The test history response is invalid.');
            }

            if (attempts.length === 0) {
                emptyState.classList.remove('d-none');
                return;
            }

            attempts.forEach(attempt => {
                historyList.appendChild(renderAttempt(attempt));
            });
        } catch (error) {
            errorMessage.textContent = error.message || 'Unable to load your test history.';
            errorPanel.classList.remove('d-none');
            console.error('Test history loading failed:', error);
        } finally {
            loading.classList.add('d-none');
        }
    };

    retryButton.addEventListener('click', loadHistory);
    loadHistory();
})();
