/**
 * Wishlist module (API-backed).
 */
(function () {
  window.refreshWishlist = async function () {
    if (!state.currentUser) {
      state.wishlistIds = [];
      return state.wishlistIds;
    }
    try {
      const res = await API.get('/wishlist');
      const ids = (res && Array.isArray(res.productIds)) ? res.productIds : [];
      state.wishlistIds = ids.map(id => String(id));
    } catch (err) {
      if (err && err.status === 401) state.wishlistIds = [];
    }
    return state.wishlistIds;
  };

  window.toggleWishlist = async function (productId, btnEl) {
    if (!state.currentUser) {
      showToast('Please login to use wishlist.');
      openAuthModal('customer');
      return;
    }
    if (btnEl) {
      btnEl.classList.remove('heart-pop');
      void btnEl.offsetWidth;
      btnEl.classList.add('heart-pop');
    }
    const pid = String(productId);
    const isSaved = (state.wishlistIds || []).includes(pid);
    try {
      if (isSaved) {
        await API.del(`/wishlist/${encodeURIComponent(pid)}`);
        state.wishlistIds = (state.wishlistIds || []).filter(id => id !== pid);
        showToast('Removed from your wishlist.');
      } else {
        await API.post('/wishlist', { productId: Number(productId) });
        if (!state.wishlistIds.includes(pid)) state.wishlistIds.push(pid);
        showToast('Saved to your wishlist.');
      }
      updateHeaderBadges();
      renderFeaturedProducts();
      applyProductFilters();
      if (document.getElementById('view-wishlist').classList.contains('active')) renderWishlistView();
    } catch (err) {
      if (err && err.status === 401) { showToast('Session expired. Please login again.'); openAuthModal('customer'); return; }
      showToast(err.message || 'Could not update wishlist.');
    }
  };

  window.renderWishlistView = function () {
    const grid = document.getElementById('wishlistGrid');
    if (!grid) return;
    const ids = new Set((state.wishlistIds || []).map(String));
    const items = (state.products || []).filter(p => ids.has(String(p.id)));

    if (!items.length) {
      grid.innerHTML = `
        <div class="panel-box" style="grid-column:1/-1; text-align:center; padding:3rem 1rem;">
          <h3>Your wishlist is currently empty</h3>
          <p style="color:var(--brown-medium); margin:0.5rem 0 1.25rem;">Tap the heart icon on any handmade item to save it here.</p>
          <button class="btn btn-primary" onclick="navigateTo('products')">Browse Handmade Products</button>
        </div>`;
      return;
    }
    grid.innerHTML = items.map(createProductCardHTML).join('');
    initScrollReveal();
  };
})();
