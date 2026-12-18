/**
 * Products/catalog module.
 */
(function () {
  const DEFAULT_CATEGORY_ICONS = {
    'Handicrafts': '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 2L15 8L21 9L16.5 14L18 20L12 17L6 20L7.5 14L3 9L9 8L12 2Z"/></svg>',
    'Handmade Jewellery': '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="14" r="6"/><path d="M9 4h6l2 4H7l2-4z"/></svg>',
    'Pottery': '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M9 3h6v3c2.5 2 4 5 4 8.5A5.5 5.5 0 0 1 13.5 20h-3A5.5 5.5 0 0 1 5 14.5C5 11 6.5 8 9 6V3z"/></svg>',
    'Paintings': '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/></svg>',
    'Wooden Crafts': '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M12 22V8M12 8C12 5 9 3 6 4c0 3 2 5 6 4zm0 0c0-3 3-5 6-4 0 3-2 5-6 4z"/><path d="M5 22h14"/></svg>',
    'Handloom and Textiles': '<svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M4 4h16v16H4z"/><path d="M4 9h16M4 15h16M9 4v16M15 4v16"/></svg>'
  };

  function iconForCategory(cat) {
    if (!cat) return DEFAULT_CATEGORY_ICONS['Handicrafts'];
    if (cat.icon && String(cat.icon).trim().startsWith('<svg')) return cat.icon;
    return DEFAULT_CATEGORY_ICONS[cat.name] || DEFAULT_CATEGORY_ICONS['Handicrafts'];
  }

  window.renderCategories = function () {
    const cats = Array.isArray(state.categories) ? state.categories : [];
    const html = cats.map(cat => `
      <div class="category-card" onclick="filterByCategory('${escapeHtml(cat.name)}')">
        <div class="cat-icon-wrap">${iconForCategory(cat)}</div>
        <h3>${escapeHtml(cat.name)}</h3>
        <p>${escapeHtml(cat.description || 'Traditional handmade craft')}</p>
      </div>
    `).join('');

    const home = document.getElementById('homeCategoriesGrid');
    const dedicated = document.getElementById('dedicatedCategoriesGrid');
    if (home) home.innerHTML = html || '<p class="table-empty">No categories available.</p>';
    if (dedicated) dedicated.innerHTML = html || '<p class="table-empty">No categories available.</p>';

    // also keep artisan product category dropdown in sync
    const sel = document.getElementById('prodCategoryInput');
    if (sel && cats.length) {
      const current = sel.value;
      sel.innerHTML = cats.map(c => `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`).join('');
      if (current && cats.some(c => c.name === current)) sel.value = current;
    }
  };

  window.createProductCardHTML = function (product) {
    const pid = String(product.id);
    const isWishlisted = Array.isArray(state.wishlistIds) && state.wishlistIds.includes(pid);
    const avgRating = Number(product.rating || 0).toFixed(1);
    const reviewCount = Number(product.reviewCount || 0);
    const originCity = (product.location || 'India').split(',')[0].trim();
    const image = product.image || 'https://placehold.co/600x450/FAF6F0/3E2723?text=Handmade+Craft';
    const category = product.category || 'Handicrafts';
    const artisanName = product.artisanName || 'Artisan';
    const location = product.location || 'India';

    return `
      <article class="product-card reveal-item">
        <div class="product-img-box">
          <img src="${escapeHtml(image)}" alt="${escapeHtml(product.name || 'Product')}" loading="lazy"
               onerror="this.src='https://placehold.co/600x450/FAF6F0/3E2723?text=${encodeURIComponent(category)}'">
          <span class="product-cat-badge">${escapeHtml(category)}</span>
          <span class="gi-tag-pill">&#10022; ${escapeHtml(originCity)} Craft</span>
          <button class="wishlist-heart ${isWishlisted ? 'active' : ''}"
                  onclick="toggleWishlist('${escapeHtml(pid)}', this)"
                  title="${isWishlisted ? 'Remove from Wishlist' : 'Add to Wishlist'}"
                  aria-label="Toggle Wishlist">
            ${isWishlisted ? '&#10084;' : '&#9825;'}
          </button>
          <button class="quick-view-btn" onclick="openProductDetail('${escapeHtml(pid)}')">&#128065; Quick View</button>
        </div>

        <div class="product-body">
          <div class="artisan-meta">
            <span>&#127912; ${escapeHtml(artisanName)}</span> &#8226; <span>${escapeHtml(location)}</span>
          </div>
          <h3 class="product-title" onclick="openProductDetail('${escapeHtml(pid)}')">${escapeHtml(product.name || '')}</h3>
          <div class="rating-row">
            <span class="stars">&#9733;&#9733;&#9733;&#9733;&#9733;</span>
            <span><strong>${avgRating}</strong> (${reviewCount} reviews)</span>
          </div>

          <div class="product-footer">
            <div class="price-tag">${formatINR(product.price || 0)}</div>
            <div class="card-btns">
              <button class="btn btn-secondary btn-sm" onclick="openProductDetail('${escapeHtml(pid)}')">Details</button>
              <button class="btn btn-primary btn-sm" onclick="addToCart('${escapeHtml(pid)}')">+ Cart</button>
            </div>
          </div>
        </div>
      </article>
    `;
  };

  window.renderFeaturedProducts = function () {
    const grid = document.getElementById('featuredProductsGrid');
    if (!grid) return;
    const featured = (state.products || []).filter(p => p.featured).slice(0, 4);
    const list = featured.length ? featured : (state.products || []).slice(0, 4);
    grid.innerHTML = list.map(createProductCardHTML).join('') || '<p class="table-empty">No products available.</p>';
    initScrollReveal();
  };

  window.renderCategoryPills = function () {
    const pillsContainer = document.getElementById('marketplaceCategoryPills');
    if (!pillsContainer) return;
    const cats = (state.categories || []).map(c => c.name);
    const allCats = ['All', ...cats];
    pillsContainer.innerHTML = allCats.map(cat => `
      <button class="cat-pill ${state.selectedCategory === cat ? 'active' : ''}" onclick="selectMarketplaceCategory('${escapeHtml(cat)}')">
        ${escapeHtml(cat)}
      </button>
    `).join('');
  };

  window.selectMarketplaceCategory = function (cat) {
    state.selectedCategory = cat;
    renderCategoryPills();
    applyProductFilters();
  };

  window.updatePriceLabel = function () {
    const val = document.getElementById('priceRangeInput');
    const label = document.getElementById('priceRangeVal');
    if (val && label) label.textContent = Number(val.value).toLocaleString('en-IN');
  };

  window.resetFilters = function () {
    state.selectedCategory = 'All';
    const search = document.getElementById('searchInput');
    const price = document.getElementById('priceRangeInput');
    const sort = document.getElementById('sortSelect');
    if (search) search.value = '';
    if (price) price.value = 10000;
    if (sort) sort.value = 'featured';
    updatePriceLabel();
    renderCategoryPills();
    applyProductFilters();
  };

  window.applyProductFilters = function () {
    const searchEl = document.getElementById('searchInput');
    const priceEl = document.getElementById('priceRangeInput');
    const sortEl = document.getElementById('sortSelect');
    const grid = document.getElementById('marketplaceProductsGrid');
    const counter = document.getElementById('resultsCounter');
    if (!grid) return;

    const query = ((searchEl && searchEl.value) || '').trim().toLowerCase();
    const maxPrice = Number((priceEl && priceEl.value) || 10000);
    const sortBy = (sortEl && sortEl.value) || 'featured';

    let filtered = (state.products || []).filter(p => {
      const matchesCat = state.selectedCategory === 'All' || p.category === state.selectedCategory;
      const matchesPrice = Number(p.price || 0) <= maxPrice;
      const hay = [p.name, p.artisanName, p.location, p.category, p.description].join(' ').toLowerCase();
      const matchesQuery = !query || hay.includes(query);
      return matchesCat && matchesPrice && matchesQuery;
    });

    if (sortBy === 'price-asc') filtered.sort((a, b) => Number(a.price) - Number(b.price));
    else if (sortBy === 'price-desc') filtered.sort((a, b) => Number(b.price) - Number(a.price));
    else if (sortBy === 'rating') filtered.sort((a, b) => Number(b.rating || 0) - Number(a.rating || 0));
    else filtered.sort((a, b) => (b.featured === a.featured ? Number(b.id) - Number(a.id) : (b.featured ? 1 : -1)));

    if (counter) counter.textContent = `Showing ${filtered.length} authentic handmade product${filtered.length === 1 ? '' : 's'}`;

    if (!filtered.length) {
      grid.innerHTML = `
        <div class="panel-box" style="grid-column:1/-1; text-align:center; padding:3rem 1rem;">
          <h3>No handmade crafts match your current filters</h3>
          <p style="color:var(--brown-medium); margin:0.5rem 0 1.25rem;">Try increasing the maximum price range or clearing your search term.</p>
          <button class="btn btn-primary btn-sm" onclick="resetFilters()">Show All Products</button>
        </div>`;
      return;
    }

    grid.innerHTML = filtered.map(createProductCardHTML).join('');
    initScrollReveal();
  };

  window.filterByCategory = function (categoryName) {
    state.selectedCategory = categoryName || 'All';
    navigateTo('products');
    renderCategoryPills();
    applyProductFilters();
  };

  window.openProductDetail = async function (productId) {
    const product = (state.products || []).find(p => String(p.id) === String(productId));
    if (!product) return;

    let reviews = [];
    try {
      reviews = await API.get(`/products/${encodeURIComponent(productId)}/reviews`, { auth: false });
      if (!Array.isArray(reviews)) reviews = [];
    } catch (e) {
      reviews = [];
    }
    state.reviewsByProduct[String(productId)] = reviews;

    const isWishlisted = (state.wishlistIds || []).includes(String(product.id));
    const reviewsHTML = reviews.length
      ? reviews.map(r => `
          <div class="review-card">
            <div style="display:flex; justify-content:space-between; margin-bottom:0.25rem;">
              <strong>${escapeHtml(r.userName || 'Customer')}</strong>
              <span style="color:#F39C12;">${'&#9733;'.repeat(Math.max(0, Math.min(5, Number(r.rating || 0))))}${'&#9734;'.repeat(Math.max(0, 5 - Math.max(0, Math.min(5, Number(r.rating || 0)))))}</span>
            </div>
            <p style="font-size:0.86rem; color:var(--brown-medium);">${escapeHtml(r.comment || '')}</p>
            <span style="font-size:0.72rem; color:var(--brown-light);">${escapeHtml(r.date || '')}</span>
          </div>
        `).join('')
      : `<p style="font-size:0.88rem; color:var(--brown-light); margin-bottom:1rem;">No customer reviews yet. Be the first to review this craft!</p>`;

    const body = document.getElementById('productDetailBody');
    if (!body) return;
    body.innerHTML = `
      <div class="detail-grid">
        <div>
          <img class="detail-img" src="${escapeHtml(product.image || '')}" alt="${escapeHtml(product.name || '')}"
               onerror="this.src='https://placehold.co/600x450/FAF6F0/3E2723?text=Handmade+Craft'">
        </div>
        <div>
          <span class="section-tag">${escapeHtml(product.category || '')}</span>
          <h2 style="font-size:1.75rem; margin-bottom:0.5rem;">${escapeHtml(product.name || '')}</h2>
          <div style="font-size:1.5rem; font-weight:700; color:var(--terracotta); margin-bottom:0.85rem;">
            ${formatINR(product.price || 0)}
            <span style="font-size:0.78rem; font-weight:400; color:var(--brown-light);">(Inclusive of all taxes &#8226; Direct Artisan Price)</span>
          </div>

          <p style="font-size:0.94rem; color:var(--brown-medium); margin-bottom:1.15rem;">
            ${escapeHtml(product.description || '')}
          </p>

          <div style="background:var(--bg-sand); border:1px solid var(--border-sand); border-radius:var(--radius-sm); padding:0.9rem; margin-bottom:1.25rem;">
            <div style="font-size:0.75rem; text-transform:uppercase; letter-spacing:1px; color:var(--terracotta); font-weight:600;">Crafted By Master Artisan</div>
            <div style="font-weight:700; font-size:1.02rem;">${escapeHtml(product.artisanName || '')}</div>
            <div style="font-size:0.85rem; color:var(--brown-medium);">${escapeHtml(product.artisanStudio || 'Artisan Studio')} &#8226; ${escapeHtml(product.location || '')}</div>
          </div>

          <div style="display:flex; flex-wrap:wrap; gap:0.75rem;">
            <button class="btn btn-primary" onclick="addToCart('${escapeHtml(String(product.id))}'); closeModal('productDetailModal')">
              &#128722; Add to Cart
            </button>
            <button class="btn btn-secondary" onclick="toggleWishlist('${escapeHtml(String(product.id))}'); openProductDetail('${escapeHtml(String(product.id))}')">
              ${isWishlisted ? '&#10084; Saved in Wishlist' : '&#9825; Save to Wishlist'}
            </button>
          </div>
        </div>
      </div>

      <hr style="border:none; border-top:1px solid var(--border-sand); margin:1.5rem 0;">

      <div>
        <h3 style="margin-bottom:0.9rem;">Customer Reviews & Ratings</h3>
        ${reviewsHTML}

        <form onsubmit="submitProductReview(event, '${escapeHtml(String(product.id))}')" style="background:#FFF; border:1px solid var(--border-sand); padding:1rem; border-radius:var(--radius-sm); margin-top:1rem;">
          <h4 style="font-size:1rem; margin-bottom:0.65rem;">Write a Review</h4>
          <div style="display:grid; grid-template-columns:1fr 150px; gap:0.75rem; margin-bottom:0.75rem;">
            <input type="text" id="revUserName" required placeholder="Your Name" value="${escapeHtml(state.currentUser ? (state.currentUser.name || '') : '')}">
            <select id="revUserRating">
              <option value="5">&#9733;&#9733;&#9733;&#9733;&#9733; (5/5)</option>
              <option value="4">&#9733;&#9733;&#9733;&#9733;&#9734; (4/5)</option>
              <option value="3">&#9733;&#9733;&#9733;&#9734;&#9734; (3/5)</option>
              <option value="2">&#9733;&#9733;&#9734;&#9734;&#9734; (2/5)</option>
              <option value="1">&#9733;&#9734;&#9734;&#9734;&#9734; (1/5)</option>
            </select>
          </div>
          <textarea id="revUserComment" rows="2" required placeholder="Share your experience with the craftsmanship and quality..." style="margin-bottom:0.75rem;"></textarea>
          <button type="submit" class="btn btn-primary btn-sm">Submit Review</button>
        </form>
      </div>
    `;

    openModal('productDetailModal');
  };

  window.submitProductReview = async function (e, productId) {
    e.preventDefault();
    if (!state.currentUser) {
      showToast('Please login to submit a review.');
      openAuthModal('customer');
      return;
    }
    const rating = Number(document.getElementById('revUserRating').value);
    const comment = document.getElementById('revUserComment').value.trim();
    try {
      await API.post(`/products/${encodeURIComponent(productId)}/reviews`, { rating, comment });
      showToast('Thank you! Your review has been published.');
      // refresh product list (rating/count may change) and modal
      await loadCatalog();
      renderFeaturedProducts();
      applyProductFilters();
      await openProductDetail(productId);
    } catch (err) {
      showToast(err.message || 'Could not submit review.');
    }
  };

  window.initScrollReveal = function () {
    const items = document.querySelectorAll('.reveal-item');
    if (!('IntersectionObserver' in window)) {
      items.forEach(el => el.classList.add('revealed'));
      return;
    }
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry, index) => {
        if (entry.isIntersecting) {
          setTimeout(() => entry.target.classList.add('revealed'), index * 55);
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08 });

    items.forEach(el => {
      if (!el.classList.contains('revealed')) observer.observe(el);
    });
  };
})();
