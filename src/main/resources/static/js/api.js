/**
 * API helper for Artisan Connect.
 * Plain fetch wrapper with JWT token handling.
 */
(function () {
  const API = {
    base: '/api/v1',

    token() {
      return localStorage.getItem('ac_token');
    },
    setToken(token) {
      if (token) localStorage.setItem('ac_token', token);
    },
    clearToken() {
      localStorage.removeItem('ac_token');
    },

    async request(path, options) {
      const opts = options || {};
      const method = (opts.method || 'GET').toUpperCase();
      const headers = opts.headers ? { ...opts.headers } : {};
      const useAuth = opts.auth !== false;
      const isMultipart = !!opts.multipart;

      if (useAuth && this.token()) {
        headers['Authorization'] = 'Bearer ' + this.token();
      }

      const fetchOptions = { method, headers };

      if (opts.body !== undefined && opts.body !== null) {
        if (isMultipart) {
          // body is FormData; let browser set content-type boundary
          fetchOptions.body = opts.body;
        } else {
          headers['Content-Type'] = headers['Content-Type'] || 'application/json';
          fetchOptions.body = typeof opts.body === 'string' ? opts.body : JSON.stringify(opts.body);
        }
      }

      const response = await fetch(this.base + path, fetchOptions);

      // Handle no-content
      if (response.status === 204) return null;

      let data = null;
      const contentType = response.headers.get('content-type') || '';
      if (contentType.includes('application/json')) {
        try { data = await response.json(); } catch (e) { data = null; }
      } else {
        const text = await response.text();
        try { data = text ? JSON.parse(text) : null; } catch (e) { data = text; }
      }

      if (!response.ok) {
        // Auto-clear invalid token on 401 (except auth endpoints where caller handles)
        if (response.status === 401 && !path.startsWith('/auth/login') && !path.startsWith('/auth/register')) {
          // keep token clearing decision to caller in some cases, but make safe default
          // (app.js/auth.js can also handle)
        }
        const message = (data && (data.message || data.error)) || ('Request failed (' + response.status + ')');
        const err = new Error(message);
        err.status = response.status;
        err.data = data;
        throw err;
      }

      return data;
    },

    get(path, opts) {
      return this.request(path, { ...(opts || {}), method: 'GET' });
    },
    post(path, body, opts) {
      return this.request(path, { ...(opts || {}), method: 'POST', body });
    },
    put(path, body, opts) {
      return this.request(path, { ...(opts || {}), method: 'PUT', body });
    },
    del(path, opts) {
      return this.request(path, { ...(opts || {}), method: 'DELETE' });
    },
    upload(path, file, fieldName) {
      const form = new FormData();
      form.append(fieldName || 'file', file);
      return this.request(path, { method: 'POST', body: form, multipart: true });
    }
  };

  window.API = API;
})();
