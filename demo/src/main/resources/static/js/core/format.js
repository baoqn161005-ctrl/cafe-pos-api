function formatVnd(value) {
  return Number(value || 0).toLocaleString('vi-VN') + 'đ';
}

function formatDateTime(iso) {
  return iso ? new Date(iso).toLocaleString('vi-VN') : '—';
}

function shiftLabel(type) {
  return { MORNING: 'Ca sáng', AFTERNOON: 'Ca trưa', EVENING: 'Ca tối' }[type] || type || '';
}

function shiftDisplayLabel(type, sessionNumber) {
  const label = shiftLabel(type);
  return Number(sessionNumber) > 1 ? `${label} (Lần ${Number(sessionNumber)})` : label;
}

function paymentLabel(method) {
  return { CASH: 'Tiền mặt', TRANSFER: 'Chuyển khoản' }[method] || method || '';
}

function escapeHtml(str) {
  return String(str ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function generateUuid() {
  if (window.crypto && crypto.randomUUID) return crypto.randomUUID();
  return 'idem-' + Date.now() + '-' + Math.random().toString(16).slice(2);
}

function normalizeVi(str) {
  return String(str ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase();
}

