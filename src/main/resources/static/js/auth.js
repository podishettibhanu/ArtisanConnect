/**
 * Auth module.
 * Uses real API endpoints and JWT token storage.
 */
(function () {
  function getVal(id) { const el = document.getElementById(id); return el ? el.value.trim() : ''; }

  window.handleAuthButtonClick = function () {
    if (!state.currentUser) {
      openAuthModal('customer');
    } else if (state.currentUser.role === 'ARTISAN') {
      navigateTo('artisan-dashboard');
    } else if (state.currentUser.role === 'ADMIN') {
      navigateTo('admin');
    } else {
      logoutUser();
    }
  };

  window.openAuthModal = function (defaultRole) {
    switchAuthRole(defaultRole || 'customer');
    switchAuthMode('login');
    openModal('authModal');
  };

  window.switchAuthRole = function (role) {
    state.authRole = role === 'artisan' ? 'artisan' : (role === 'admin' ? 'admin' : 'customer');
    const custBtn = document.getElementById('roleTabCustomer');
    const artBtn = document.getElementById('roleTabArtisan');
    const adminBtn = document.getElementById('roleTabAdmin');
    const setActive = function (btn, active) {
      if (!btn) return;
      btn.style.background = active ? 'var(--terracotta)' : 'transparent';
      btn.style.color = active ? '#FFF' : 'var(--brown-deep)';
    };
    setActive(custBtn, state.authRole === 'customer');
    setActive(artBtn, state.authRole === 'artisan');
    setActive(adminBtn, state.authRole === 'admin');

    // Admin accounts are pre-created; hide registration mode.
    const modeSwitch = document.getElementById('authModeSwitch');
    if (modeSwitch) modeSwitch.style.display = state.authRole === 'admin' ? 'none' : 'flex';
    if (state.authRole === 'admin') state.authMode = 'login';

    updateAuthFormVisibility();
    // refresh button label
    switchAuthMode(state.authMode || 'login');
  };

  window.switchAuthMode = function (mode) {
    if (state.authRole === 'admin') mode = 'login';
    state.authMode = mode === 'register' ? 'register' : 'login';
    const loginBtn = document.getElementById('modeLoginBtn');
    const regBtn = document.getElementById('modeRegisterBtn');
    if (loginBtn) { loginBtn.style.color = state.authMode === 'login' ? 'var(--terracotta)' : 'var(--brown-medium)'; loginBtn.style.fontWeight = state.authMode === 'login' ? '700' : '500'; }
    if (regBtn) { regBtn.style.color = state.authMode === 'register' ? 'var(--terracotta)' : 'var(--brown-medium)'; regBtn.style.fontWeight = state.authMode === 'register' ? '700' : '500'; }
    const submitBtn = document.getElementById('authSubmitBtn');
    if (submitBtn) {
      const roleLabel = state.authRole === 'artisan' ? 'Artisan' : (state.authRole === 'admin' ? 'Admin' : 'Customer');
      submitBtn.textContent = state.authMode === 'login' ? ('Sign In as ' + roleLabel) : ('Register as ' + roleLabel);
    }
    updateAuthFormVisibility();
  };

  window.updateAuthFormVisibility = function () {
    const regFields = document.getElementById('registerFields');
    const artFields = document.getElementById('artisanExtraFields');
    if (regFields) regFields.style.display = state.authMode === 'register' ? 'block' : 'none';
    if (artFields) artFields.style.display = (state.authMode === 'register' && state.authRole === 'artisan') ? 'block' : 'none';
  };

  function normalizeUser(user) {
    if (!user) return null;
    return {
      id: user.id,
      name: user.name,
      email: user.email,
      role: user.role, // CUSTOMER | ARTISAN | ADMIN
      artisanProfile: user.artisanProfile || null
    };
  }

  window.applyAuthUI = function () {
    const authBtn = document.getElementById('authNavBtn');
    const adminNav = document.getElementById('adminNavLink');
    const adminMobile = document.getElementById('adminMobileNavLink');
    const footerReset = document.getElementById('footerResetDemoBtn');
    const ordersLi = document.getElementById('navOrdersLi');
    const ordersMobile = document.getElementById('mobileOrdersLink');

    if (authBtn) {
      if (!state.currentUser) authBtn.textContent = 'Login';
      else if (state.currentUser.role === 'ARTISAN') authBtn.textContent = 'Artisan ' + (state.currentUser.name || '').split(' ')[0];
      else if (state.currentUser.role === 'ADMIN') authBtn.textContent = 'Admin ' + (state.currentUser.name || '').split(' ')[0];
      else authBtn.textContent = (state.currentUser.name || 'User').split(' ')[0] + ' (Logout)';
    }

    const isAdmin = !!(state.currentUser && state.currentUser.role === 'ADMIN');
    const isCustomer = !!(state.currentUser && state.currentUser.role === 'CUSTOMER');
    if (adminNav) adminNav.style.display = isAdmin ? '' : 'none';
    if (adminMobile) adminMobile.style.display = isAdmin ? 'block' : 'none';
    if (footerReset) footerReset.style.display = isAdmin ? '' : 'none';
    if (ordersLi) ordersLi.style.display = isCustomer ? '' : 'none';
    if (ordersMobile) ordersMobile.style.display = isCustomer ? 'block' : 'none';
  };

  window.handleAuthSubmit = async function (e) {
    e.preventDefault();
    const email = getVal('authEmailInput');
    const password = getVal('authPasswordInput');
    const name = getVal('authNameInput');

    try {
      let res;
      if (state.authMode === 'register') {
        const payload = {
          name,
          email,
          password,
          role: state.authRole === 'artisan' ? 'ARTISAN' : 'CUSTOMER'
        };
        if (state.authRole === 'artisan') {
          payload.studio = getVal('authStudioInput');
          payload.location = getVal('authLocationInput');
          payload.specialty = getVal('authSpecialtyInput');
        }
        res = await API.post('/auth/register', payload, { auth: false });
      } else {
        res = await API.post('/auth/login', { email, password }, { auth: false });
      }

      if (!res || !res.token || !res.user) throw new Error('Invalid server response.');
      API.setToken(res.token);
      state.currentUser = normalizeUser(res.user);
      applyAuthUI();
      closeModal('authModal');
      showToast(state.authMode === 'register' ? 'Account created successfully!' : ('Welcome back, ' + state.currentUser.name + '!'));

      // Load user-specific data after auth
      await refreshUserState();

      if (state.currentUser.role === 'ADMIN') {
        navigateTo('admin');
      } else if (state.currentUser.role === 'ARTISAN') {
        navigateTo('artisan-dashboard');
      } else {
        // stay on current page; refresh views
        renderAllViews();
      }
    } catch (err) {
      showToast(err.message || 'Authentication failed.');
    }
  };

  window.demoLogin = async function (role) {
    try {
      const creds = role === 'artisan'
        ? { email: 'rameshwar@artisanconnect.in', password: 'Artisan@123' }
        : (role === 'admin'
          ? { email: 'admin@artisanconnect.in', password: 'Admin@123' }
          : { email: 'ananya@example.com', password: 'Customer@123' });
      const res = await API.post('/auth/login', creds, { auth: false });
      API.setToken(res.token);
      state.currentUser = normalizeUser(res.user);
      applyAuthUI();
      closeModal('authModal');
      await refreshUserState();
      if (state.currentUser.role === 'ARTISAN') navigateTo('artisan-dashboard');
      else if (state.currentUser.role === 'ADMIN') navigateTo('admin');
      else { renderAllViews(); showToast('Logged in as ' + state.currentUser.name); }
      if (state.currentUser.role !== 'CUSTOMER') showToast('Logged in as ' + state.currentUser.name);
    } catch (err) {
      // Helpful fallback for demo environments
      showToast((err && err.message) ? err.message : 'Demo login failed. Ensure backend is running.');
    }
  };

  window.logoutUser = async function () {
    try { await API.post('/auth/logout', {}); } catch (e) { /* ignore */ }
    API.clearToken();
    state.currentUser = null;
    state.cart = { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 };
    state.wishlistIds = [];
    state.adminData = null;
    applyAuthUI();
    updateHeaderBadges();
    renderAllViews();
    navigateTo('home');
    showToast('You have been logged out.');
  };

  window.restoreSession = async function () {
    if (!API.token()) return;
    try {
      const user = await API.get('/auth/me');
      state.currentUser = normalizeUser(user);
    } catch (err) {
      // Invalid/expired token
      if (err && err.status === 401) {
        API.clearToken();
        state.currentUser = null;
      }
    }
  };
})();
