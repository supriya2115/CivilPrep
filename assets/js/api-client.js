(() => {
    'use strict';

    const apiHost = window.location.hostname === '127.0.0.1'
        ? '127.0.0.1'
        : 'localhost';
    const apiBaseUrl = `http://${apiHost}:8080`;

    async function getCsrfToken() {
        let response;

        try {
            response = await fetch(`${apiBaseUrl}/api/auth/csrf`, {
                credentials: 'include',
                headers: { 'Accept': 'application/json' }
            });
        } catch {
            throw new Error('CivilPrep server is unavailable. Please start the backend and try again.');
        }

        const result = await response.json();

        if (!response.ok || !result.token) {
            throw new Error(result.message || 'Unable to start a secure request.');
        }

        return result.token;
    }

    async function request(path, options = {}) {
        const method = (options.method || 'GET').toUpperCase();
        const headers = new Headers(options.headers || {});
        const url = path.startsWith('http') ? path : `${apiBaseUrl}${path}`;

        if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
            headers.set('X-XSRF-TOKEN', await getCsrfToken());
        }

        try {
            return await fetch(url, {
                ...options,
                method,
                headers,
                credentials: 'include'
            });
        } catch {
            throw new Error('CivilPrep server is unavailable. Please start the backend and try again.');
        }
    }

    async function readJson(response) {
        const text = await response.text();

        if (!text) {
            return {};
        }

        try {
            return JSON.parse(text);
        } catch {
            return { message: text };
        }
    }

    function url(path) {
        return path.startsWith('http') ? path : `${apiBaseUrl}${path}`;
    }

    window.CivilPrepApi = { request, readJson, url };
})();
