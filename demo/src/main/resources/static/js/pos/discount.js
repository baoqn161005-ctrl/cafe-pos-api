let selectedSalesChannel = 'DINE_IN';
let selectedDiscountType = null;
let selectedDiscountValue = 0;

function getCartSubtotal() {
  return cart.reduce((sum, item) => sum + item.price * item.quantity, 0);
}

function getDiscountCalculation(subtotal = getCartSubtotal()) {
  if (subtotal <= 0 || !selectedDiscountType || !selectedDiscountValue) {
    return { discountAmount: 0, netTotal: subtotal, error: null };
  }
  const value = Number(selectedDiscountValue);
  if (Number.isNaN(value) || value <= 0) {
    return { discountAmount: 0, netTotal: subtotal, error: 'Gi\u00e1 tr\u1ecb gi\u1ea3m gi\u00e1 ph\u1ea3i l\u1edbn h\u01a1n 0' };
  }
  if (selectedDiscountType === 'PERCENT') {
    if (value > 100) {
      return { discountAmount: 0, netTotal: subtotal, error: 'Ph\u1ea7n tr\u0103m gi\u1ea3m t\u1ed1i \u0111a 100%' };
    }
    const amount = Math.round((subtotal * value) / 100);
    return { discountAmount: amount, netTotal: subtotal - amount, error: null };
  }
  if (value > subtotal) {
    return { discountAmount: 0, netTotal: subtotal, error: 'Ti\u1ec1n gi\u1ea3m kh\u00f4ng \u0111\u01b0\u1ee3c l\u1edbn h\u01a1n t\u1ea1m t\u00ednh' };
  }
  const amount = Math.round(value);
  return { discountAmount: amount, netTotal: subtotal - amount, error: null };
}

function getCartNetTotal() {
  return getDiscountCalculation(getCartSubtotal()).netTotal;
}

function getOrderDiscountPayload() {
  const hasDiscount = selectedDiscountType && Number(selectedDiscountValue) > 0;
  return {
    salesChannel: selectedSalesChannel,
    discountType: hasDiscount ? selectedDiscountType : null,
    discountValue: hasDiscount ? Number(selectedDiscountValue) : null
  };
}

function setSalesChannel(channel) {
  selectedSalesChannel = channel;
  document.querySelectorAll('[data-channel]').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.channel === channel);
  });
  if (typeof resetCheckoutState === 'function') resetCheckoutState();
}

function setDiscountType(type) {
  selectedDiscountType = type;
  selectedDiscountValue = 0;

  document.querySelectorAll('[data-disc-type]').forEach(btn => {
    const buttonType = btn.dataset.discType || null;
    btn.className = 'btn btn-sm ' + (buttonType === type ? 'btn-primary' : 'btn-outline');
    btn.style.justifyContent = 'center';
  });

  const inputWrap = document.getElementById('discountInputWrap');
  const input = document.getElementById('discountValueInput');
  const unit = document.getElementById('discountUnitLabel');
  const presets = document.getElementById('discountPresets');

  if (!type) {
    inputWrap.classList.add('hidden');
    presets.innerHTML = '';
    input.value = '';
  } else {
    inputWrap.classList.remove('hidden');
    input.value = '';
    if (type === 'PERCENT') {
      input.placeholder = 'VD: 10';
      input.max = '100';
      input.step = '1';
      unit.textContent = '%';
      presets.innerHTML = [5, 10, 15, 20].map(value =>
        `<button type="button" class="note-chip" onclick="applyDiscountPreset(${value})">${value}%</button>`
      ).join('');
    } else {
      input.placeholder = 'VD: 10000';
      input.removeAttribute('max');
      input.step = '1000';
      unit.textContent = 'đ';
      presets.innerHTML = [5000, 10000, 15000, 20000].map(value =>
        `<button type="button" class="note-chip" onclick="applyDiscountPreset(${value})">${value / 1000}k</button>`
      ).join('');
    }
    input.focus();
  }

  if (typeof resetCheckoutState === 'function') resetCheckoutState();
  updateOrderTotalsUI();
}

function applyDiscountPreset(value) {
  selectedDiscountValue = value;
  document.getElementById('discountValueInput').value = value;
  if (typeof resetCheckoutState === 'function') resetCheckoutState();
  updateOrderTotalsUI();
}

function resetOrderDiscountState() {
  setSalesChannel('DINE_IN');
  setDiscountType(null);
}

function updateOrderTotalsUI() {
  const subtotal = getCartSubtotal();
  const calculation = getDiscountCalculation(subtotal);
  const subtotalEl = document.getElementById('cartSubtotal');
  const discountRow = document.getElementById('cartDiscountRow');
  const discountValue = document.getElementById('cartDiscountValue');
  const errorEl = document.getElementById('discountError');
  const totalEl = document.getElementById('cartTotal');

  if (subtotalEl) subtotalEl.textContent = formatVnd(subtotal);
  if (discountRow && discountValue) {
    discountRow.classList.toggle('hidden', calculation.discountAmount <= 0);
    discountValue.textContent = '-' + formatVnd(calculation.discountAmount);
  }
  if (errorEl) {
    errorEl.classList.toggle('hidden', !calculation.error);
    errorEl.textContent = calculation.error || '';
  }
  if (totalEl) totalEl.textContent = formatVnd(calculation.netTotal);

  if (typeof updateCashChangeUI === 'function') updateCashChangeUI();
}

function bindDiscountEvents() {
  document.querySelectorAll('[data-channel]').forEach(btn => {
    btn.onclick = () => setSalesChannel(btn.dataset.channel);
  });
  document.querySelectorAll('[data-disc-type]').forEach(btn => {
    btn.onclick = () => setDiscountType(btn.dataset.discType || null);
  });
  const input = document.getElementById('discountValueInput');
  if (input) {
    input.addEventListener('input', event => {
      selectedDiscountValue = Number(event.target.value || 0);
      if (typeof resetCheckoutState === 'function') resetCheckoutState();
      updateOrderTotalsUI();
    });
  }
}

bindDiscountEvents();
