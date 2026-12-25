function renderCategories() {
  const wrap = document.getElementById('categoryTabs');
  const allTab = `<button class="tab ${selectedCatId === null ? 'active' : ''}" onclick="selectCat(null)">Tất cả</button>`;
  wrap.innerHTML = allTab + categories.map(c =>
    `<button class="tab ${selectedCatId === c.id ? 'active' : ''}" onclick="selectCat(${c.id})">${escapeHtml(c.name)}</button>`
  ).join('');
}

function selectCat(id) {
  selectedCatId = id;
  renderCategories();
  renderDrinks();
}

function renderDrinks() {
  const list = drinks.filter(d => {
    const matchCat = selectedCatId === null || d.categoryId === selectedCatId;
    const matchSearch = !searchTerm
      || normalizeSearchText(d.name).includes(searchTerm)
      || normalizeSearchText(d.categoryName).includes(searchTerm);
    return matchCat && matchSearch;
  });

  document.getElementById('drinkGrid').innerHTML = list.map(d => `
    <button class="drink-btn" onclick="handleDrinkClick(${d.id})">
      <div class="drink-name">${escapeHtml(d.name)}</div>
      <div class="drink-price">${formatVnd(d.price)}</div>
      <div class="drink-cat">${escapeHtml(d.categoryName)}</div>
    </button>
  `).join('') || '<div style="color:#6b7280;font-size:13px">Không tìm thấy món phù hợp</div>';
}

function addToCart(drinkId) {
  if (!canOperateShift()) {
    showBanner('Vui lòng mở ca của bạn trước khi bấm món', 'warn');
    return;
  }
  const drink = drinks.find(d => d.id === drinkId);
  if (!drink) return;
  const found = cart.find(i => i.drinkId === drinkId && !i.note);
  if (found) found.quantity++;
  else cart.push({ drinkId: drink.id, name: drink.name, price: Number(drink.price), quantity: 1, note: '' });
  resetCheckoutState();
  renderCart();
}

function changeQty(idx, delta) {
  cart[idx].quantity += delta;
  if (cart[idx].quantity <= 0) cart.splice(idx, 1);
  resetCheckoutState();
  renderCart();
}

function updateNote(idx, val) {
  cart[idx].note = val;
  resetCheckoutState();
}

function toggleQuickNote(idx, tag) {
  const parts = (cart[idx].note || '').split(',').map(s => s.trim()).filter(Boolean);
  const pos = parts.indexOf(tag);
  if (pos >= 0) parts.splice(pos, 1);
  else parts.push(tag);
  cart[idx].note = parts.join(', ');
  resetCheckoutState();
  renderCart();
}

function setCashExact() {
  document.getElementById('cashReceived').value = getCartTotal();
  updateCashChangeUI();
}

function setCashPreset(amount) {
  document.getElementById('cashReceived').value = amount;
  updateCashChangeUI();
}

function updateCashChangeUI() {
  const box = document.getElementById('cashBox');
  const row = document.getElementById('cashChangeRow');
  const label = document.getElementById('cashChangeLabel');
  const val = document.getElementById('cashChangeValue');

  const total = getCartTotal();
  const showBox = paymentMethod === 'CASH' && total > 0;
  box.classList.toggle('hidden', !showBox);
  if (!showBox) return;

  const raw = document.getElementById('cashReceived').value.trim();
  if (!raw) { row.classList.add('hidden'); return; }

  const received = Number(raw);
  const diff = received - total;
  row.classList.remove('hidden');
  if (diff >= 0) {
    label.textContent = 'Tiền thối lại';
    val.textContent = formatVnd(diff);
    val.className = 'change-ok';
  } else {
    label.textContent = 'Khách còn thiếu';
    val.textContent = formatVnd(Math.abs(diff));
    val.className = 'change-err';
  }
}

function renderCart() {
  const wrap = document.getElementById('cartList');
  if (cart.length === 0) {
    wrap.innerHTML = '<div style="color:#6b7280;padding:12px 0;font-size:14px">Chọn món bên trái để tạo đơn</div>';
    document.getElementById('cartTotal').textContent = '0đ';
    document.getElementById('cashReceived').value = '';
    document.getElementById('checkoutBtn').disabled = true;
    updateCashChangeUI();
    return;
  }

  wrap.innerHTML = cart.map((item, idx) => {
    const sub = item.price * item.quantity;
    const activeParts = (item.note || '').split(',').map(s => s.trim());
    const chips = QUICK_NOTES.map(tag =>
      `<button type="button" class="note-chip ${activeParts.includes(tag) ? 'active' : ''}" onclick="toggleQuickNote(${idx}, '${tag}')">${tag}</button>`
    ).join('');
    const configParts = [item.sizeName, (item.toppings || []).map(t => t.name || t.toppingName).join(', ')].filter(Boolean);
    return `
      <div class="cart-item">
        <div class="cart-item-top">
          <div>
            <div style="font-weight:600;font-size:14px">${escapeHtml(item.name)}</div>
            ${configParts.length ? `<div class="cart-submeta">${escapeHtml(configParts.join(' · '))}</div>` : ''}
            <div style="font-size:12px;color:#6b7280">${formatVnd(item.price)}</div>
          </div>
          <div class="qty-ctrl">
            <button class="qty-btn" onclick="changeQty(${idx}, -1)">-</button>
            <span style="min-width:20px;text-align:center">${item.quantity}</span>
            <button class="qty-btn" onclick="changeQty(${idx}, 1)">+</button>
          </div>
          <div style="font-weight:600;min-width:72px;text-align:right">${formatVnd(sub)}</div>
        </div>
        <div class="chip-row">${chips}</div>
        <input class="cart-note" placeholder="Ghi chú thêm..." value="${escapeHtml(item.note)}" oninput="updateNote(${idx}, this.value)">
      </div>
    `;
  }).join('');

  document.getElementById('cartTotal').textContent = formatVnd(getCartTotal());
  document.getElementById('checkoutBtn').disabled = !canOperateShift();
  updateCashChangeUI();
}
