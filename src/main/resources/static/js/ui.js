/**
 * UI helpers: modals, toasts, badges, contact.
 */
(function () {
  window.openModal = function (id) {
    const el = document.getElementById(id);
    if (el) el.classList.add('open');
  };

  window.closeModal = function (id) {
    const el = document.getElementById(id);
    if (el) el.classList.remove('open');
  };

  window.showToast = function (message) {
    const container = document.getElementById('toastContainer');
    if (!container) return;
    const toast = document.createElement('div');
    toast.className = 'toast';
    toast.innerHTML = '<span>&#10022;</span> <span>' + escapeHtml(String(message || '')) + '</span>';
    container.appendChild(toast);
    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transform = 'translateY(8px)';
      setTimeout(() => toast.remove(), 300);
    }, 3200);
  };

  window.escapeHtml = function (str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  };

  window.formatINR = function (amount) {
    const n = Number(amount || 0);
    return '' + n.toLocaleString('en-IN');
  };

  window.updateHeaderBadges = function () {
    const cartCount = (state.cart && typeof state.cart.itemCount === 'number')
      ? state.cart.itemCount
      : (state.cart && Array.isArray(state.cart.items) ? state.cart.items.reduce((s, i) => s + Number(i.quantity || 0), 0) : 0);
    const wishlistCount = Array.isArray(state.wishlistIds) ? state.wishlistIds.length : 0;

    const cartBadge = document.getElementById('cartBadge');
    const wishlistBadge = document.getElementById('wishlistBadge');
    if (cartBadge) cartBadge.textContent = String(cartCount);
    if (wishlistBadge) wishlistBadge.textContent = String(wishlistCount);
  };

  // Cart and wishlist are customer-only. Admin/artisan sessions must not call them.
  window.refreshUserState = async function () {
    const role = state.currentUser && state.currentUser.role;
    if (role === 'CUSTOMER') {
      if (typeof refreshCart === 'function') await refreshCart();
      if (typeof refreshWishlist === 'function') await refreshWishlist();
    } else {
      state.cart = { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 };
      state.wishlistIds = [];
    }
    updateHeaderBadges();
  };

  window.handleContactSubmit = async function (e) {
    e.preventDefault();
    const name = document.getElementById('contactName').value.trim();
    const email = document.getElementById('contactEmail').value.trim();
    const subject = document.getElementById('contactSubject').value;
    const message = document.getElementById('contactMsg').value.trim();
    const fullMessage = subject ? subject + ': ' + message : message;
    try {
      await API.post('/contact', { name, email, message: fullMessage }, { auth: false });
      e.target.reset();
      showToast('Thank you! Our craft support team will contact you within 24 hours.');
    } catch (err) {
      showToast(err.message || 'Could not send message. Please try again.');
    }
  };

  // Backdrop/escape handling (safe to add; does not break existing inline handlers)
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') {
      document.querySelectorAll('.modal-backdrop.open').forEach(m => m.classList.remove('open'));
    }
  });
})();
