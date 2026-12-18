/**
 * Cart module (API-backed).
 */
(function () {
  function ensureCartShape() {
    if (!state.cart || !Array.isArray(state.cart.items)) {
      state.cart = { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 };
    }
  }

  window.refreshCart = async function () {
    if (!state.currentUser) {
      state.cart = { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 };
      return state.cart;
    }
    try {
      const cart = await API.get('/cart');
      state.cart = cart && Array.isArray(cart.items) ? cart : { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 };
    } catch (err) {
      if (err && err.status === 401) {
        state.cart = { items: [], subtotal: 0, shipping: 0, total: 0, itemCount: 0 };
      } else {
        // keep previous cart but don't crash UI
        ensureCartShape();
      }
    }
    return state.cart;
  };

  function findCartItemByProductId(productId) {
    ensureCartShape();
    return state.cart.items.find(i => String(i.productId) === String(productId));
  }

  window.addToCart = async function (productId) {
    if (!state.currentUser) {
      showToast('Please login to add items to cart.');
      openAuthModal('customer');
      return;
    }
    try {
      await API.post('/cart/items', { productId: Number(productId), quantity: 1 });
      await refreshCart();
      updateHeaderBadges();
      if (document.getElementById('view-cart') && document.getElementById('view-cart').classList.contains('active')) renderCartView();
      const product = (state.products || []).find(p => String(p.id) === String(productId));
      showToast(product ? `Added "${product.name}" to your cart!` : 'Added to cart.');
    } catch (err) {
      if (err && err.status === 401) { showToast('Session expired. Please login again.'); openAuthModal('customer'); return; }
      showToast(err.message || 'Could not add to cart.');
    }
  };

  window.updateCartQty = async function (productId, delta) {
    if (!state.currentUser) { openAuthModal('customer'); return; }
    const item = findCartItemByProductId(productId);
    if (!item) return;
    const newQty = Number(item.quantity || 0) + Number(delta || 0);
    try {
      if (newQty <= 0) {
        await API.del(`/cart/items/${encodeURIComponent(item.id)}`);
      } else {
        await API.put(`/cart/items/${encodeURIComponent(item.id)}`, { quantity: newQty });
      }
      await refreshCart();
      updateHeaderBadges();
      renderCartView();
    } catch (err) {
      showToast(err.message || 'Could not update cart.');
    }
  };

  window.removeFromCart = async function (productId) {
    if (!state.currentUser) { openAuthModal('customer'); return; }
    const item = findCartItemByProductId(productId);
    if (!item) return;
    try {
      await API.del(`/cart/items/${encodeURIComponent(item.id)}`);
      await refreshCart();
      updateHeaderBadges();
      renderCartView();
      showToast('Item removed from cart.');
    } catch (err) {
      showToast(err.message || 'Could not remove item.');
    }
  };

  window.renderCartView = function () {
    const container = document.getElementById('cartContentArea');
    if (!container) return;
    ensureCartShape();
    const items = state.cart.items || [];

    if (!items.length) {
      container.innerHTML = `
        <div class="panel-box" style="text-align:center; padding:3.5rem 1rem; max-width:580px; margin:0 auto;">
          <div style="font-size:2.5rem; margin-bottom:0.5rem;">&#128722;</div>
          <h3>Your Shopping Cart is Empty</h3>
          <p style="color:var(--brown-medium); margin:0.5rem 0 1.5rem;">
            Discover authentic pottery, handloom textiles, and handcrafted jewellery made by Indian artisans.
          </p>
          <button class="btn btn-primary" onclick="navigateTo('products')">Start Exploring Crafts</button>
        </div>`;
      return;
    }

    const itemsHTML = items.map(item => {
      const lineTotal = Number(item.lineTotal != null ? item.lineTotal : (Number(item.price || 0) * Number(item.quantity || 0)));
      return `
        <div class="cart-item">
          <img src="${escapeHtml(item.image || '')}" alt="${escapeHtml(item.productName || 'Product')}" onerror="this.src='https://placehold.co/150x150/FAF6F0/3E2723?text=Craft'">
          <div style="flex:1;">
            <span style="font-size:0.74rem; color:var(--terracotta); font-weight:600;">${escapeHtml(item.artisanName || 'Artisan')} &#8226; Direct Craft</span>
            <h4 style="font-size:1.05rem;">${escapeHtml(item.productName || '')}</h4>
            <div style="font-weight:600; color:var(--brown-medium);">${formatINR(item.price || 0)} each</div>
          </div>
          <div class="qty-control">
            <button onclick="updateCartQty('${escapeHtml(String(item.productId))}', -1)" aria-label="Decrease quantity">&#8722;</button>
            <span>${Number(item.quantity || 0)}</span>
            <button onclick="updateCartQty('${escapeHtml(String(item.productId))}', 1)" aria-label="Increase quantity">+</button>
          </div>
          <div style="min-width:95px; text-align:right; font-weight:700;">
            ${formatINR(lineTotal)}
          </div>
          <button class="btn btn-danger btn-sm" onclick="removeFromCart('${escapeHtml(String(item.productId))}')" title="Remove">&#10005;</button>
        </div>`;
    }).join('');

    const subtotal = Number(state.cart.subtotal || 0);
    const shipping = Number(state.cart.shipping || 0);
    const total = Number(state.cart.total || (subtotal + shipping));
    const count = Number(state.cart.itemCount || items.reduce((s, i) => s + Number(i.quantity || 0), 0));

    container.innerHTML = `
      <div class="split-layout">
        <div class="panel-box">
          <h3 style="margin-bottom:0.75rem;">Cart Items (${count})</h3>
          ${itemsHTML}
        </div>

        <div class="panel-box" style="background:var(--bg-sand);">
          <h3 style="margin-bottom:1rem;">Order Summary</h3>
          <div class="summary-row">
            <span>Artisan Subtotal</span>
            <span>${formatINR(subtotal)}</span>
          </div>
          <div class="summary-row">
            <span>Eco-Friendly Packaging & Delivery</span>
            <span>${shipping === 0 ? '<strong style="color:var(--success);">FREE</strong>' : formatINR(shipping)}</span>
          </div>
          <div class="summary-row">
            <span>Middleman Fee</span>
            <span style="color:var(--success); font-weight:600;">&#8377;0 (100% Direct)</span>
          </div>
          <div class="summary-total">
            <span>Total Amount</span>
            <span style="color:var(--terracotta);">${formatINR(total)}</span>
          </div>
          <button class="btn btn-primary" style="width:100%; margin-top:1.25rem;" onclick="openCheckoutModal(${total})">
            Place Order &#8594;
          </button>
        </div>
      </div>`;
  };

  window.openCheckoutModal = function (totalAmount) {
    if (!state.currentUser) {
      showToast('Please login to place an order.');
      openAuthModal('customer');
      return;
    }
    ensureCartShape();
    if (!state.cart.items.length) {
      showToast('Your cart is empty.');
      return;
    }
    const totalEl = document.getElementById('checkoutTotalDisplay');
    if (totalEl) totalEl.textContent = formatINR(totalAmount || state.cart.total || 0);
    const nameEl = document.getElementById('orderCustName');
    if (nameEl && state.currentUser && !nameEl.value) nameEl.value = state.currentUser.name || '';
    openModal('checkoutModal');
  };

  window.confirmPlaceOrder = async function (e) {
    e.preventDefault();
    if (!state.currentUser) {
      showToast('Please login to place an order.');
      openAuthModal('customer');
      return;
    }
    const customerName = document.getElementById('orderCustName').value.trim();
    const phone = document.getElementById('orderCustPhone').value.trim();
    const address = document.getElementById('orderCustAddress').value.trim();
    try {
      const res = await API.post('/orders', { customerName, phone, address });
      await refreshCart();
      updateHeaderBadges();
      closeModal('checkoutModal');
      renderCartView();
      renderAllViews();
      const orderNo = res && (res.orderNumber || res.id) ? (res.orderNumber || ('#' + res.id)) : '';
      showToast('Order ' + orderNo + ' placed! Sent directly to the artisans.');
      e.target.reset();
    } catch (err) {
      showToast(err.message || 'Could not place order.');
    }
  };
})();
