/**
 * App bootstrap + shared global state.
 */
(function () {
  // Global app state (shared by all plain scripts)
  window.state = {
    products: [],
    categories: [],
    cart: { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 },
    wishlistIds: [],
    reviewsByProduct: {},
    currentUser: null,
    selectedCategory: 'All',
    authRole: 'customer', // 'customer' | 'artisan' (UI role selector)
    authMode: 'login',    // 'login' | 'register'
    adminData: null
  };

  window.navigateTo = function (viewName) {
    document.querySelectorAll('.view-section').forEach(sec => sec.classList.remove('active'));
    const target = document.getElementById('view-' + viewName);
    if (target) target.classList.add('active');

    // update desktop nav active state
    document.querySelectorAll('.nav-link[data-view]').forEach(link => {
      link.classList.toggle('active', link.dataset.view === viewName);
    });

    // view-specific rendering
    if (viewName === 'products') {
      renderCategoryPills();
      applyProductFilters();
    }
    if (viewName === 'wishlist') renderWishlistView();
    if (viewName === 'cart') renderCartView();
    if (viewName === 'my-orders') {
      if (!state.currentUser) {
        showToast('Please login to view your orders.');
        openAuthModal('customer');
        return;
      }
      if (typeof renderMyOrders === 'function') renderMyOrders();
    }
    if (viewName === 'artisan-dashboard') {
      if (!state.currentUser || state.currentUser.role !== 'ARTISAN') {
        showToast('Please login as an artisan to access the dashboard.');
        openAuthModal('customer');
        // show artisan role by default for convenience
        switchAuthRole('artisan');
        return;
      }
      renderArtisanDashboard();
    }
    if (viewName === 'admin') {
      if (!state.currentUser || state.currentUser.role !== 'ADMIN') {
        showToast('Admin access required.');
        navigateTo('home');
        return;
      }
      renderAdminDashboard();
    }

    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  window.toggleMobileMenu = function () {
    const menu = document.getElementById('mobileMenu');
    if (menu) menu.classList.toggle('open');
  };

  window.loadCatalog = async function () {
    // Load products and categories from API
    try {
      const [products, categories] = await Promise.all([
        API.get('/products', { auth: false }),
        API.get('/categories', { auth: false })
      ]);
      state.products = Array.isArray(products) ? products : [];
      state.categories = Array.isArray(categories) ? categories : [];
    } catch (err) {
      console.error('Failed to load catalog', err);
      // Keep UI usable: show empty states rather than fake data
      state.products = Array.isArray(state.products) ? state.products : [];
      state.categories = Array.isArray(state.categories) ? state.categories : [];
      showToast('Could not load catalog from server. Please ensure the backend is running.');
    }
  };

  window.renderAllViews = function () {
    renderCategories();
    renderFeaturedProducts();
    renderCategoryPills();
    applyProductFilters();
    updateHeaderBadges();
    initScrollReveal();
  };

  // Expose helper used by auth/cart/wishlist bootstrap
  window.refreshCart = window.refreshCart || async function () {};
  window.refreshWishlist = window.refreshWishlist || async function () {};

  async function bootstrap() {
    applyAuthUI();
    await loadCatalog();
    renderAllViews();

    // Restore session if token exists
    if (API.token()) {
      try {
        await restoreSession();
        applyAuthUI();
        if (state.currentUser) {
          await refreshUserState();
          // If admin lands on page with token, keep them on home but UI shows admin link
        } else {
          // token invalid
          API.clearToken();
          applyAuthUI();
        }
      } catch (e) {
        // handled in restoreSession; be safe
        API.clearToken();
        state.currentUser = null;
        applyAuthUI();
      }
    }

    // Default landing view stays Home (matches original)
    updateHeaderBadges();
  }

  window.addEventListener('DOMContentLoaded', () => {
    bootstrap().catch(err => {
      console.error('Bootstrap error', err);
      showToast('App loaded with limited functionality. Check backend connection.');
    });
  });
})();
