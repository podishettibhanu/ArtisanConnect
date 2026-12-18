/**
 * Customer "My Orders" module.
 */
(function () {
  function statusBadge(status) {
    const s = String(status || 'PENDING').toUpperCase();
    const cls = s === 'PENDING' ? 'badge-pending' : (s === 'SHIPPED' ? 'badge-shipped' : (s === 'DELIVERED' ? 'badge-delivered' : 'badge-cancelled'));
    return '<span class="status-badge ' + cls + '">' + escapeHtml(s) + '</span>';
  }

  function step(done, label) {
    return '<div style="flex:1;text-align:center;min-width:70px;">'
      + '<div style="width:12px;height:12px;border-radius:50%;margin:0 auto 6px;background:' + (done ? 'var(--forest-green)' : '#d8d0c4') + ';"></div>'
      + '<div style="font-size:0.72rem;color:' + (done ? 'var(--forest-green)' : 'var(--brown-medium)') + ';font-weight:' + (done ? '700' : '500') + ';">' + label + '</div>'
      + '</div>';
  }

  function track(status) {
    const s = String(status || 'PENDING').toUpperCase();
    if (s === 'CANCELLED') {
      return '<div style="margin-top:0.75rem;padding:0.6rem 0.75rem;background:#fff5f5;border:1px solid #f2d6d6;border-radius:8px;color:#a33;font-size:0.82rem;font-weight:600;">Order cancelled.</div>';
    }
    const placed = true;
    const shipped = (s === 'SHIPPED' || s === 'DELIVERED');
    const delivered = (s === 'DELIVERED');
    return '<div style="margin-top:0.9rem;">'
      + '<div style="font-size:0.78rem;color:var(--brown-medium);margin-bottom:0.45rem;font-weight:600;">Track order</div>'
      + '<div style="display:flex;align-items:flex-start;gap:0.25rem;">'
      + step(placed, 'Placed')
      + '<div style="flex:1;height:3px;background:' + (shipped ? 'var(--forest-green)' : '#d8d0c4') + ';margin-top:5px;"></div>'
      + step(shipped, 'Shipped')
      + '<div style="flex:1;height:3px;background:' + (delivered ? 'var(--forest-green)' : '#d8d0c4') + ';margin-top:5px;"></div>'
      + step(delivered, 'Delivered')
      + '</div></div>';
  }

  window.renderMyOrders = async function () {
    const box = document.getElementById('myOrdersContent');
    if (!box) return;

    if (!state.currentUser) {
      box.innerHTML = '<div class="panel-box" style="text-align:center;padding:2.5rem 1rem;">'
        + '<h3>Login to see your orders</h3>'
        + '<p style="color:var(--brown-medium);margin:0.6rem 0 1rem;">Your order history and tracking will appear here.</p>'
        + '<button class="btn btn-primary" onclick="openAuthModal(\'customer\')">Login / Register</button></div>';
      return;
    }
    if (state.currentUser.role !== 'CUSTOMER') {
      box.innerHTML = '<div class="panel-box" style="text-align:center;padding:2rem 1rem;"><p>Orders are available for customer accounts.</p></div>';
      return;
    }

    box.innerHTML = '<div class="panel-box">Loading your orders...</div>';
    try {
      const orders = await API.get('/customers/me/orders');
      if (!Array.isArray(orders) || orders.length === 0) {
        box.innerHTML = '<div class="panel-box" style="text-align:center;padding:2.5rem 1rem;">'
          + '<h3>No orders yet</h3>'
          + '<p style="color:var(--brown-medium);margin:0.6rem 0 1rem;">When you place an order, you can track it here.</p>'
          + '<button class="btn btn-primary" onclick="navigateTo(\'products\')">Shop products</button></div>';
        return;
      }

      box.innerHTML = orders.map(function (o) {
        const items = (o.items || []).map(function (it) {
          return '<div style="display:flex;justify-content:space-between;gap:1rem;padding:0.35rem 0;border-bottom:1px dashed #eee;font-size:0.86rem;">'
            + '<span>' + escapeHtml(it.productName || 'Product') + ' <span style="color:var(--brown-medium);">x ' + Number(it.quantity || 0) + '</span></span>'
            + '<span>' + formatINR(it.lineTotal || (Number(it.unitPrice||0)*Number(it.quantity||0))) + '</span>'
            + '</div>';
        }).join('');

        return '<div class="panel-box" style="margin-bottom:1rem;">'
          + '<div style="display:flex;justify-content:space-between;gap:1rem;flex-wrap:wrap;align-items:flex-start;">'
          + '<div><div style="font-weight:700;font-size:1rem;">' + escapeHtml(o.orderNumber || ('Order #' + o.id)) + '</div>'
          + '<div style="font-size:0.8rem;color:var(--brown-medium);margin-top:0.2rem;">' + escapeHtml(o.date || '') + '</div></div>'
          + '<div style="text-align:right;">' + statusBadge(o.status) + '<div style="font-weight:700;margin-top:0.35rem;">' + formatINR(o.total || 0) + '</div></div>'
          + '</div>'
          + track(o.status)
          + '<div style="margin-top:1rem;">' + (items || '<div style="font-size:0.85rem;color:var(--brown-medium);">No items</div>') + '</div>'
          + '<div style="margin-top:0.75rem;font-size:0.8rem;color:var(--brown-medium);">Ship to: ' + escapeHtml([o.address, o.city, o.state, o.pincode].filter(Boolean).join(', ') || 'N/A') + '</div>'
          + '</div>';
      }).join('');
    } catch (err) {
      box.innerHTML = '<div class="panel-box" style="color:#a33;">Could not load orders. ' + escapeHtml(err.message || '') + '</div>';
    }
  };
})();
