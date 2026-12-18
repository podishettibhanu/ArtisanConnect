/**
 * Admin dashboard module.
 */
(function () {
  function ensureAdmin() {
    return state.currentUser && state.currentUser.role === 'ADMIN';
  }

  window.navigateToAdmin = function () {
    if (!ensureAdmin()) { showToast('Admin access required.'); return; }
    navigateTo('admin');
  };

  window.switchAdminTab = function (tabName, btnEl) {
    const tabs = ['overview','users','artisans','products','orders','categories','activity'];
    tabs.forEach(t => {
      const el = document.getElementById('admin-tab-' + t);
      if (el) el.style.display = (t === tabName) ? 'block' : 'none';
    });
    document.querySelectorAll('#view-admin .dash-tab').forEach(b => b.classList.remove('active'));
    if (btnEl) btnEl.classList.add('active');

    // lazy-load tab data
    if (!ensureAdmin()) return;
    if (tabName === 'users') loadAdminUsers();
    if (tabName === 'artisans') loadAdminArtisans();
    if (tabName === 'products') loadAdminProducts();
    if (tabName === 'orders') loadAdminOrders();
    if (tabName === 'categories') loadAdminCategories();
    if (tabName === 'activity') loadAdminActivity();
  };

  window.renderAdminDashboard = async function () {
    if (!ensureAdmin()) return;
    const welcome = document.getElementById('adminWelcomeText');
    if (welcome) welcome.textContent = `Signed in as ${state.currentUser.name} (${state.currentUser.email})`;

    try {
      const data = await API.get('/admin/dashboard');
      state.adminData = data || null;
      renderAdminKpis(data || {});
      renderAdminOverview(data || {});
    } catch (err) {
      showToast(err.message || 'Could not load admin dashboard.');
      state.adminData = state.adminData || null;
    }
  };

  function renderAdminKpis(data) {
    const grid = document.getElementById('adminKpiGrid');
    if (!grid) return;
    grid.innerHTML = `
      <div class="kpi-card"><span>Total Customers</span><h4>${Number(data.totalCustomers || 0)}</h4></div>
      <div class="kpi-card" style="border-left-color:var(--gold);"><span>Total Artisans</span><h4>${Number(data.totalArtisans || 0)}</h4></div>
      <div class="kpi-card" style="border-left-color:var(--saffron);"><span>Total Products</span><h4>${Number(data.totalProducts || 0)}</h4></div>
      <div class="kpi-card" style="border-left-color:#6D4C41;"><span>Total Orders</span><h4>${Number(data.totalOrders || 0)}</h4></div>
      <div class="kpi-card" style="border-left-color:var(--success);"><span>Total Sales</span><h4 style="color:var(--terracotta);">${formatINR(data.totalSales || 0)}</h4></div>
      <div class="kpi-card" style="border-left-color:#C62828;"><span>Pending Orders</span><h4>${Number(data.pendingOrders || 0)}</h4></div>`;
  }

  function renderAdminOverview(data) {
    const monthlyWrap = document.getElementById('adminMonthlySalesWrap');
    const recentWrap = document.getElementById('adminRecentOrdersWrap');
    const monthly = Array.isArray(data.monthlySales) ? data.monthlySales : [];
    const recent = Array.isArray(data.recentOrders) ? data.recentOrders : [];

    if (monthlyWrap) {
      monthlyWrap.innerHTML = monthly.length ? `
        <table class="data-table">
          <thead><tr><th>Month</th><th>Sales</th></tr></thead>
          <tbody>${monthly.map(m => `<tr><td>${escapeHtml(m.month || '')}</td><td>${formatINR(m.sales || 0)}</td></tr>`).join('')}</tbody>
        </table>` : '<p class="table-empty">No monthly sales data yet.</p>';
    }

    if (recentWrap) {
      recentWrap.innerHTML = recent.length ? `
        <table class="data-table">
          <thead><tr><th>Order</th><th>Customer</th><th>Total</th><th>Status</th><th>Date</th></tr></thead>
          <tbody>${recent.map(o => `
            <tr>
              <td><strong>${escapeHtml(o.orderNumber || ('#' + o.id))}</strong></td>
              <td>${escapeHtml(o.customerName || '')}</td>
              <td>${formatINR(o.total || 0)}</td>
              <td><span class="status-badge status-${escapeHtml(o.status || 'Pending')}">${escapeHtml(o.status || 'Pending')}</span></td>
              <td>${escapeHtml(o.date || '')}</td>
            </tr>`).join('')}</tbody>
        </table>` : '<p class="table-empty">No recent orders.</p>';
    }

    // Render activity preview too if present
    if (Array.isArray(data.activity)) renderActivityList(data.activity);
  }

  function renderActivityList(items) {
    const wrap = document.getElementById('adminActivityWrap');
    if (!wrap) return;
    if (!items.length) { wrap.innerHTML = '<p class="table-empty">No activity yet.</p>'; return; }
    wrap.innerHTML = `
      <table class="data-table">
        <thead><tr><th>Activity</th><th>Date</th></tr></thead>
        <tbody>${items.map(a => `<tr><td>${escapeHtml(a.message || a.action || '')}</td><td>${escapeHtml(a.date || a.createdAt || '')}</td></tr>`).join('')}</tbody>
      </table>`;
  }

  window.loadAdminUsers = async function () {
    if (!ensureAdmin()) return;
    const wrap = document.getElementById('adminUsersTableWrap');
    if (wrap) wrap.innerHTML = '<p class="loading-inline">Loading users...</p>';
    try {
      const users = await API.get('/admin/users');
      const list = Array.isArray(users) ? users : [];
      if (!wrap) return;
      if (!list.length) { wrap.innerHTML = '<p class="table-empty">No users found.</p>'; return; }
      wrap.innerHTML = `
        <table class="data-table">
          <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>${list.map(u => {
            const enabled = u.enabled !== false;
            return `<tr>
              <td><strong>${escapeHtml(u.name || '')}</strong></td>
              <td>${escapeHtml(u.email || '')}</td>
              <td><span class="admin-badge">${escapeHtml(u.role || '')}</span></td>
              <td><span class="status-badge ${enabled ? 'status-active' : 'status-disabled'}">${enabled ? 'Active' : 'Disabled'}</span></td>
              <td>
                ${u.role === 'ADMIN' ? '<span class="admin-note">Protected</span>' : `
                  <button class="btn btn-secondary btn-sm" onclick="toggleUserStatus('${escapeHtml(String(u.id))}', ${enabled ? 'false' : 'true'})">${enabled ? 'Disable' : 'Enable'}</button>
                `}
              </td>
            </tr>`;
          }).join('')}</tbody>
        </table>`;
    } catch (err) {
      if (wrap) wrap.innerHTML = `<p class="table-empty">${escapeHtml(err.message || 'Failed to load users.')}</p>`;
    }
  };

  window.loadAdminArtisans = async function () {
    if (!ensureAdmin()) return;
    const wrap = document.getElementById('adminArtisansTableWrap');
    if (wrap) wrap.innerHTML = '<p class="loading-inline">Loading artisans...</p>';
    try {
      const artisans = await API.get('/admin/artisans');
      const list = Array.isArray(artisans) ? artisans : [];
      if (!wrap) return;
      if (!list.length) { wrap.innerHTML = '<p class="table-empty">No artisans found.</p>'; return; }
      wrap.innerHTML = `
        <table class="data-table">
          <thead><tr><th>Name</th><th>Studio</th><th>Location</th><th>Specialty</th><th>Email</th></tr></thead>
          <tbody>${list.map(a => `
            <tr>
              <td><strong>${escapeHtml(a.name || a.artisanName || '')}</strong></td>
              <td>${escapeHtml(a.studioName || a.studio || '')}</td>
              <td>${escapeHtml(a.location || '')}</td>
              <td>${escapeHtml(a.specialty || '')}</td>
              <td>${escapeHtml(a.email || '')}</td>
            </tr>`).join('')}</tbody>
        </table>`;
    } catch (err) {
      if (wrap) wrap.innerHTML = `<p class="table-empty">${escapeHtml(err.message || 'Failed to load artisans.')}</p>`;
    }
  };

  window.loadAdminProducts = async function () {
    if (!ensureAdmin()) return;
    const wrap = document.getElementById('adminProductsTableWrap');
    if (wrap) wrap.innerHTML = '<p class="loading-inline">Loading products...</p>';
    try {
      // Use public products endpoint for full list (admin can still delete via admin action)
      const products = await API.get('/products');
      const list = Array.isArray(products) ? products : [];
      if (!wrap) return;
      if (!list.length) { wrap.innerHTML = '<p class="table-empty">No products found.</p>'; return; }
      wrap.innerHTML = `
        <table class="data-table">
          <thead><tr><th>Product</th><th>Category</th><th>Artisan</th><th>Price</th><th>Action</th></tr></thead>
          <tbody>${list.map(p => `
            <tr>
              <td style="display:flex; align-items:center; gap:0.6rem;">
                <img src="${escapeHtml(p.image || '')}" alt="" style="width:42px;height:42px;object-fit:cover;border-radius:6px;" onerror="this.src='https://placehold.co/60x60/FAF6F0/3E2723?text=Art'">
                <strong>${escapeHtml(p.name || '')}</strong>
              </td>
              <td>${escapeHtml(p.category || '')}</td>
              <td>${escapeHtml(p.artisanName || '')}</td>
              <td>${formatINR(p.price || 0)}</td>
              <td><button class="btn btn-danger btn-sm" onclick="deleteAdminProduct('${escapeHtml(String(p.id))}')">Delete</button></td>
            </tr>`).join('')}</tbody>
        </table>`;
    } catch (err) {
      if (wrap) wrap.innerHTML = `<p class="table-empty">${escapeHtml(err.message || 'Failed to load products.')}</p>`;
    }
  };

  window.loadAdminOrders = async function () {
    if (!ensureAdmin()) return;
    const wrap = document.getElementById('adminOrdersTableWrap');
    if (wrap) wrap.innerHTML = '<p class="loading-inline">Loading orders...</p>';
    try {
      const orders = await API.get('/admin/orders');
      const list = Array.isArray(orders) ? orders : [];
      if (!wrap) return;
      if (!list.length) { wrap.innerHTML = '<p class="table-empty">No orders found.</p>'; return; }
      wrap.innerHTML = `
        <table class="data-table">
          <thead><tr><th>Order</th><th>Customer</th><th>Items</th><th>Total</th><th>Status</th><th>Date</th></tr></thead>
          <tbody>${list.map(o => `
            <tr>
              <td><strong>${escapeHtml(o.orderNumber || ('#' + o.id))}</strong></td>
              <td>${escapeHtml(o.customerName || '')}<br><span style="font-size:0.75rem;color:var(--brown-light);">${escapeHtml(o.phone || '')}</span></td>
              <td>${(o.items || []).map(i => `${escapeHtml(i.productName || i.name || 'Item')} (x${Number(i.quantity || i.qty || 0)})`).join('<br>')}</td>
              <td>${formatINR(o.total || 0)}</td>
              <td><span class="status-badge status-${escapeHtml(o.status || 'Pending')}">${escapeHtml(o.status || 'Pending')}</span></td>
              <td>${escapeHtml(o.date || '')}</td>
            </tr>`).join('')}</tbody>
        </table>`;
    } catch (err) {
      if (wrap) wrap.innerHTML = `<p class="table-empty">${escapeHtml(err.message || 'Failed to load orders.')}</p>`;
    }
  };

  window.loadAdminCategories = async function () {
    if (!ensureAdmin()) return;
    const wrap = document.getElementById('adminCategoriesTableWrap');
    if (wrap) wrap.innerHTML = '<p class="loading-inline">Loading categories...</p>';
    try {
      const cats = await API.get('/categories', { auth: false });
      const list = Array.isArray(cats) ? cats : [];
      // also refresh global categories for UI consistency
      state.categories = list;
      renderCategories();
      renderCategoryPills();
      if (!wrap) return;
      if (!list.length) { wrap.innerHTML = '<p class="table-empty">No categories found.</p>'; return; }
      wrap.innerHTML = `
        <table class="data-table">
          <thead><tr><th>Name</th><th>Description</th><th>Actions</th></tr></thead>
          <tbody>${list.map(c => `
            <tr>
              <td><strong>${escapeHtml(c.name || '')}</strong></td>
              <td>${escapeHtml(c.description || '')}</td>
              <td>
                <div class="inline-actions">
                  <button class="btn btn-secondary btn-sm" onclick="prefillAdminCategory('${escapeHtml(String(c.id))}', '${escapeHtml(c.name || '').replace(/'/g, "\\'")}', '${escapeHtml(c.description || '').replace(/'/g, "\\'")}', '${escapeHtml(c.icon || '').replace(/'/g, "\\'")}')">Edit</button>
                  <button class="btn btn-danger btn-sm" onclick="deleteAdminCategory('${escapeHtml(String(c.id))}')">Delete</button>
                </div>
              </td>
            </tr>`).join('')}</tbody>
        </table>`;
    } catch (err) {
      if (wrap) wrap.innerHTML = `<p class="table-empty">${escapeHtml(err.message || 'Failed to load categories.')}</p>`;
    }
  };

  window.prefillAdminCategory = function (id, name, description, icon) {
    document.getElementById('adminCategoryId').value = id || '';
    document.getElementById('adminCategoryName').value = name || '';
    document.getElementById('adminCategoryDesc').value = description || '';
    document.getElementById('adminCategoryIcon').value = icon || '';
    document.getElementById('adminCategorySubmitBtn').textContent = id ? 'Update Category' : 'Save Category';
  };

  window.loadAdminActivity = async function () {
    if (!ensureAdmin()) return;
    const wrap = document.getElementById('adminActivityWrap');
    if (wrap) wrap.innerHTML = '<p class="loading-inline">Loading activity...</p>';
    try {
      const items = await API.get('/admin/activity');
      renderActivityList(Array.isArray(items) ? items : []);
    } catch (err) {
      if (wrap) wrap.innerHTML = `<p class="table-empty">${escapeHtml(err.message || 'Failed to load activity.')}</p>`;
    }
  };

  window.toggleUserStatus = async function (userId, enabled) {
    if (!ensureAdmin()) return;
    try {
      await API.put(`/admin/users/${encodeURIComponent(userId)}/status`, { enabled: !!enabled });
      showToast(`User ${enabled ? 'enabled' : 'disabled'}.`);
      await loadAdminUsers();
    } catch (err) {
      showToast(err.message || 'Could not update user status.');
    }
  };

  window.deleteAdminProduct = async function (productId) {
    if (!ensureAdmin()) return;
    if (!confirm('Delete this product?')) return;
    try {
      await API.del(`/products/${encodeURIComponent(productId)}`);
      showToast('Product deleted.');
      await loadCatalog();
      renderAllViews();
      await loadAdminProducts();
      await renderAdminDashboard();
    } catch (err) {
      showToast(err.message || 'Could not delete product.');
    }
  };

  window.saveAdminCategory = async function (e) {
    e.preventDefault();
    if (!ensureAdmin()) return;
    const id = document.getElementById('adminCategoryId').value.trim();
    const payload = {
      name: document.getElementById('adminCategoryName').value.trim(),
      description: document.getElementById('adminCategoryDesc').value.trim(),
      icon: document.getElementById('adminCategoryIcon').value.trim()
    };
    try {
      if (id) await API.put(`/categories/${encodeURIComponent(id)}`, payload);
      else await API.post('/categories', payload);
      showToast(id ? 'Category updated.' : 'Category created.');
      document.getElementById('adminCategoryForm').reset();
      document.getElementById('adminCategoryId').value = '';
      document.getElementById('adminCategorySubmitBtn').textContent = 'Save Category';
      await loadAdminCategories();
      await loadCatalog();
      renderCategories();
      renderCategoryPills();
      applyProductFilters();
    } catch (err) {
      showToast(err.message || 'Could not save category.');
    }
  };

  window.deleteAdminCategory = async function (categoryId) {
    if (!ensureAdmin()) return;
    if (!confirm('Delete this category?')) return;
    try {
      await API.del(`/categories/${encodeURIComponent(categoryId)}`);
      showToast('Category deleted.');
      await loadAdminCategories();
      await loadCatalog();
      renderAllViews();
    } catch (err) {
      showToast(err.message || 'Could not delete category.');
    }
  };

  window.resetDemoData = async function () {
    if (!ensureAdmin()) { showToast('Admin login required to reset demo data.'); return; }
    if (!confirm('Reset demo data on the server? This will restore seeded records.')) return;
    try {
      await API.post('/admin/reset-demo', {});
      showToast('Demo data reset successfully.');
      await loadCatalog();
      await refreshUserState();
      renderAllViews();
      if (ensureAdmin()) await renderAdminDashboard();
      if (state.currentUser && state.currentUser.role === 'ARTISAN') await renderArtisanDashboard();
    } catch (err) {
      showToast(err.message || 'Could not reset demo data. (Admin login may be required)');
    }
  };
})();
