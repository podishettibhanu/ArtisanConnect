/**
 * Artisan dashboard module.
 */
(function () {
  function ensureArtisan() {
    return state.currentUser && state.currentUser.role === 'ARTISAN';
  }

  window.openArtisanStudio = function () {
    if (!state.currentUser || state.currentUser.role !== 'ARTISAN') {
      // per spec: if no user or wrong role call demoLogin('artisan')
      demoLogin('artisan');
      return;
    }
    navigateTo('artisan-dashboard');
  };

  window.switchDashboardTab = function (tabName, btnEl) {
    ['listings', 'add-product', 'orders', 'profile'].forEach(t => {
      const el = document.getElementById('dash-tab-' + t);
      if (el) el.style.display = t === tabName ? 'block' : 'none';
    });
    document.querySelectorAll('#view-artisan-dashboard .dash-tab').forEach(b => b.classList.remove('active'));
    if (btnEl) btnEl.classList.add('active');
  };

  async function safeGet(path) {
    try { return await API.get(path); } catch (e) { return null; }
  }

  window.renderArtisanDashboard = async function () {
    if (!ensureArtisan()) return;
    const u = state.currentUser;
    const welcome = document.getElementById('artisanWelcomeText');
    const profile = u.artisanProfile || {};
    const studio = profile.studioName || profile.studio || 'Artisan Studio';
    const location = profile.location || 'India';
    if (welcome) welcome.textContent = `${u.name} - ${studio} (${location})`;

    // Populate profile form
    const setVal = (id, val) => { const el = document.getElementById(id); if (el) el.value = val || ''; };
    setVal('profNameInput', u.name);
    setVal('profStudioInput', profile.studioName || profile.studio || '');
    setVal('profLocationInput', profile.location || '');
    setVal('profSpecialtyInput', profile.specialty || '');
    setVal('profBioInput', profile.bio || '');

    // Load data in parallel
    const [productsRes, statsRes, ordersRes, meArtisan] = await Promise.all([
      safeGet('/artisans/me/products'),
      safeGet('/artisans/me/stats'),
      safeGet('/artisans/me/orders'),
      safeGet('/artisans/me')
    ]);

    const myProducts = Array.isArray(productsRes) ? productsRes : [];
    const stats = statsRes || {};
    const myOrders = Array.isArray(ordersRes) ? ordersRes : [];

    // If artisan profile endpoint returns richer profile, use it
    if (meArtisan) {
      setVal('profNameInput', meArtisan.name || u.name);
      setVal('profStudioInput', meArtisan.studioName || meArtisan.studio || profile.studioName || '');
      setVal('profLocationInput', meArtisan.location || profile.location || '');
      setVal('profSpecialtyInput', meArtisan.specialty || profile.specialty || '');
      setVal('profBioInput', meArtisan.bio || profile.bio || '');
      // keep in state for convenience
      state.currentUser.artisanProfile = {
        ...(state.currentUser.artisanProfile || {}),
        studio: meArtisan.studio || meArtisan.studioName || profile.studio || profile.studioName,
        location: meArtisan.location || profile.location,
        specialty: meArtisan.specialty || profile.specialty,
        bio: meArtisan.bio || profile.bio
      };
    }

    const revenue = Number(stats.revenue || 0);
    const pending = Number(stats.pendingOrders != null ? stats.pendingOrders : myOrders.filter(o => String(o.status || '').toUpperCase() === 'PENDING').length);
    const productCount = Number(stats.productCount != null ? stats.productCount : myProducts.length);
    const rating = stats.rating != null ? Number(stats.rating).toFixed(1) : '4.9';

    const kpi = document.getElementById('artisanKpiGrid');
    if (kpi) {
      kpi.innerHTML = `
        <div class="kpi-card">
          <span>Direct Store Revenue</span>
          <h4 style="color:var(--terracotta);">${formatINR(revenue)}</h4>
        </div>
        <div class="kpi-card" style="border-left-color:var(--gold);">
          <span>Active Craft Listings</span>
          <h4>${productCount}</h4>
        </div>
        <div class="kpi-card" style="border-left-color:var(--saffron);">
          <span>Pending Orders</span>
          <h4>${pending}</h4>
        </div>
        <div class="kpi-card" style="border-left-color:var(--success);">
          <span>Artisan Store Rating</span>
          <h4>${rating} &#9733;</h4>
        </div>`;
    }

    const tableWrap = document.getElementById('artisanProductsTableWrap');
    if (tableWrap) {
      if (!myProducts.length) {
        tableWrap.innerHTML = `<p style="color:var(--brown-medium);">You haven't uploaded any products yet. Click "+ Add New Product" to list your craft.</p>`;
      } else {
        tableWrap.innerHTML = `
          <table class="data-table">
            <thead>
              <tr>
                <th>Product</th>
                <th>Category</th>
                <th>Price</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${myProducts.map(p => `
                <tr>
                  <td style="display:flex; align-items:center; gap:0.75rem;">
                    <img src="${escapeHtml(p.image || '')}" alt="${escapeHtml(p.name || '')}" style="width:48px; height:48px; object-fit:cover; border-radius:6px;" onerror="this.src='https://placehold.co/80x80/FAF6F0/3E2723?text=Art'">
                    <strong>${escapeHtml(p.name || '')}</strong>
                  </td>
                  <td>${escapeHtml(p.category || '')}</td>
                  <td><strong>${formatINR(p.price || 0)}</strong></td>
                  <td>
                    <div style="display:flex; gap:0.45rem;">
                      <button class="btn btn-secondary btn-sm" onclick="editArtisanProduct('${escapeHtml(String(p.id))}')">Edit</button>
                      <button class="btn btn-danger btn-sm" onclick="deleteArtisanProduct('${escapeHtml(String(p.id))}')">Delete</button>
                    </div>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>`;
      }
    }

    const ordersWrap = document.getElementById('artisanOrdersTableWrap');
    if (ordersWrap) {
      if (!myOrders.length) {
        ordersWrap.innerHTML = `<p style="color:var(--brown-medium);">No customer orders yet.</p>`;
      } else {
        ordersWrap.innerHTML = `
          <table class="data-table">
            <thead>
              <tr>
                <th>Order ID</th>
                <th>Customer & Address</th>
                <th>Items Ordered</th>
                <th>Total</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              ${myOrders.map(ord => `
                <tr>
                  <td><strong>${escapeHtml(ord.orderNumber || ('#' + ord.id))}</strong><br><span style="font-size:0.75rem; color:var(--brown-light);">${escapeHtml(ord.date || '')}</span></td>
                  <td><strong>${escapeHtml(ord.customerName || '')}</strong><br><span style="font-size:0.78rem; color:var(--brown-medium);">${escapeHtml([ord.address, ord.city, ord.state, ord.pincode].filter(Boolean).join(', '))}</span></td>
                  <td>${(ord.items || []).map(i => `${escapeHtml(i.productName || i.name || 'Item')} (x${Number(i.quantity || i.qty || 0)})`).join('<br>')}</td>
                  <td><strong>${formatINR(ord.total || 0)}</strong></td>
                  <td>
                    <select style="padding:0.35rem 0.6rem; font-size:0.8rem;" onchange="updateOrderStatus('${escapeHtml(String(ord.id))}', this.value)">
                      ${['PENDING','SHIPPED','DELIVERED','CANCELLED'].map(s => `<option value="${s}" ${String(ord.status || '').toUpperCase() === s ? 'selected' : ''}>${s.charAt(0) + s.slice(1).toLowerCase()}</option>`).join('')}
                    </select>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>`;
      }
    }
  };

  window.prepareNewProductForm = function () {
    const idEl = document.getElementById('editProductId');
    const heading = document.getElementById('productFormHeading');
    const form = document.getElementById('artisanProductForm');
    if (idEl) idEl.value = '';
    if (heading) heading.textContent = 'Upload New Handmade Product';
    if (form) form.reset();
    const imgUrl = document.getElementById('prodImageUrlInput');
    if (imgUrl) imgUrl.value = 'https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80';
    updateProductPreview();
    switchDashboardTab('add-product', document.querySelectorAll('#view-artisan-dashboard .dash-tab')[1]);
  };

  window.handleProductImageUpload = function (event) {
    const file = event.target.files && event.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = function (e) {
      const urlInput = document.getElementById('prodImageUrlInput');
      if (urlInput) urlInput.value = e.target.result; // base64 data URL
      updateProductPreview();
    };
    reader.readAsDataURL(file);
  };

  window.updateProductPreview = function () {
    const url = document.getElementById('prodImageUrlInput');
    const preview = document.getElementById('prodImagePreview');
    if (url && preview && url.value.trim()) preview.src = url.value.trim();
  };

  window.saveArtisanProduct = async function (e) {
    e.preventDefault();
    if (!ensureArtisan()) { showToast('Please login as an artisan.'); openAuthModal('customer'); return; }

    const editId = document.getElementById('editProductId').value.trim();
    const name = document.getElementById('prodNameInput').value.trim();
    const category = document.getElementById('prodCategoryInput').value;
    const price = Number(document.getElementById('prodPriceInput').value);
    const image = document.getElementById('prodImageUrlInput').value.trim();
    const description = document.getElementById('prodDescInput').value.trim();
    const fileInput = document.getElementById('prodImageFile');
    const file = fileInput && fileInput.files && fileInput.files[0] ? fileInput.files[0] : null;

    const payload = { name, category, price, image, description, stock: 10, featured: true };
    try {
      let saved;
      if (editId) {
        saved = await API.put(`/products/${encodeURIComponent(editId)}`, payload);
        showToast('Product listing updated!');
      } else {
        saved = await API.post('/products', payload);
        showToast('New handmade product published to marketplace!');
      }

      const productId = saved && (saved.id || saved.productId) ? (saved.id || saved.productId) : editId;
      if (file && productId) {
        try {
          await API.upload(`/products/${encodeURIComponent(productId)}/images`, file, 'file');
        } catch (uploadErr) {
          // Non-fatal: product was saved; image URL/data may already be set
          console.warn('Image upload failed:', uploadErr);
        }
      }

      if (fileInput) fileInput.value = '';
      await loadCatalog();
      renderAllViews();
      await renderArtisanDashboard();
      switchDashboardTab('listings', document.querySelectorAll('#view-artisan-dashboard .dash-tab')[0]);
    } catch (err) {
      showToast(err.message || 'Could not save product.');
    }
  };

  window.editArtisanProduct = async function (productId) {
    // Prefer local loaded product; fallback to API
    let p = (state.products || []).find(item => String(item.id) === String(productId));
    if (!p) {
      try { p = await API.get(`/products/${encodeURIComponent(productId)}`); } catch (e) { p = null; }
    }
    if (!p) { showToast('Product not found.'); return; }

    document.getElementById('editProductId').value = p.id;
    document.getElementById('productFormHeading').textContent = 'Edit Handmade Product';
    document.getElementById('prodNameInput').value = p.name || '';
    document.getElementById('prodCategoryInput').value = p.category || 'Handicrafts';
    document.getElementById('prodPriceInput').value = p.price || 0;
    document.getElementById('prodImageUrlInput').value = p.image || '';
    document.getElementById('prodDescInput').value = p.description || '';
    updateProductPreview();
    switchDashboardTab('add-product', document.querySelectorAll('#view-artisan-dashboard .dash-tab')[1]);
  };

  window.deleteArtisanProduct = async function (productId) {
    if (!confirm('Delete this product listing?')) return;
    try {
      await API.del(`/products/${encodeURIComponent(productId)}`);
      showToast('Product removed from marketplace.');
      await loadCatalog();
      renderAllViews();
      await renderArtisanDashboard();
    } catch (err) {
      showToast(err.message || 'Could not delete product.');
    }
  };

  window.updateOrderStatus = async function (orderId, newStatus) {
    try {
      await API.put(`/orders/${encodeURIComponent(orderId)}/status`, { status: newStatus });
      showToast(`Order ${orderId} marked as ${newStatus}.`);
      // refresh artisan/admin views if visible
      if (state.currentUser && state.currentUser.role === 'ARTISAN' && document.getElementById('view-artisan-dashboard').classList.contains('active')) {
        await renderArtisanDashboard();
      }
      if (state.currentUser && state.currentUser.role === 'ADMIN' && document.getElementById('view-admin').classList.contains('active')) {
        await renderAdminDashboard();
      }
    } catch (err) {
      showToast(err.message || 'Could not update order status.');
    }
  };

  window.saveArtisanProfile = async function (e) {
    e.preventDefault();
    if (!ensureArtisan()) return;
    const payload = {
      name: document.getElementById('profNameInput').value.trim(),
      studio: document.getElementById('profStudioInput').value.trim(),
      location: document.getElementById('profLocationInput').value.trim(),
      specialty: document.getElementById('profSpecialtyInput').value.trim(),
      bio: document.getElementById('profBioInput').value.trim()
    };
    try {
      const updated = await API.put('/artisans/profile', payload);
      // Update local session user
      state.currentUser.name = payload.name || state.currentUser.name;
      state.currentUser.artisanProfile = {
        ...(state.currentUser.artisanProfile || {}),
        studio: (updated && (updated.studio || updated.studioName)) || payload.studio,
        location: (updated && updated.location) || payload.location,
        specialty: (updated && updated.specialty) || payload.specialty,
        bio: (updated && updated.bio) || payload.bio
      };
      applyAuthUI();
      await renderArtisanDashboard();
      showToast('Artisan profile updated successfully!');
    } catch (err) {
      showToast(err.message || 'Could not update profile.');
    }
  };
})();
