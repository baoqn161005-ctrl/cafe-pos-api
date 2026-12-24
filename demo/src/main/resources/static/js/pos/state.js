const QUICK_NOTES = ['Ít đá', 'Ít đường', 'Không đá', 'Đá riêng'];

const user = requireAuth();
let categories = [];
let drinks = [];
let selectedCatId = null;
let searchTerm = '';
let currentShift = null;
let cart = [];
let paymentMethod = 'CASH';
let checkoutKey = null;
let pendingTransferRef = null;
let isSubmitting = false;

function normalizeSearchText(str) {
  if (typeof normalizeVi === 'function') return normalizeVi(str);
  return String(str || '')
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd');
}

function showBanner(msg, type = 'error') {
  const b = document.getElementById('banner');
  if (!b) return;
  if (!msg) { b.classList.add('hidden'); return; }
  b.className = 'alert ' + (type === 'warn' ? 'alert-warn' : type === 'ok' ? 'alert-ok' : '');
  b.textContent = msg;
}

function getCartTotal() {
  return cart.reduce((sum, item) => sum + item.price * item.quantity, 0);
}

function resetCheckoutState() {
  checkoutKey = null;
  pendingTransferRef = null;
}

function canOperateShift() {
  return Boolean(currentShift && user && (user.role === 'ADMIN' || currentShift.userId === user.userId));
}