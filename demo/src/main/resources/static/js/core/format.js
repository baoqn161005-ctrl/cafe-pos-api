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

function auditActionMeta(action) {
  const map = {
    CATEGORY_CREATE: { label: 'Thêm nhóm món', cls: 'ok' },
    CATEGORY_UPDATE: { label: 'Sửa nhóm món', cls: '' },
    DRINK_CREATE: { label: 'Thêm món', cls: 'ok' },
    DRINK_UPDATE: { label: 'Sửa món / giá', cls: 'warn' },
    DRINK_SIZE_CREATE: { label: 'Thêm size', cls: 'ok' },
    DRINK_SIZE_UPDATE: { label: 'Sửa size / giá', cls: 'warn' },
    TOPPING_CREATE: { label: 'Thêm topping', cls: 'ok' },
    TOPPING_UPDATE: { label: 'Sửa topping / giá', cls: 'warn' },
    ORDER_CANCEL: { label: 'Hủy hóa đơn', cls: 'danger' },
    ORDER_HIGH_DISCOUNT: { label: 'Giảm giá cao', cls: 'warn' },
    SHIFT_REOPEN: { label: 'Mở lại ca', cls: 'warn' },
    SHIFT_CLOSE_MISMATCH: { label: 'Chốt ca lệch két', cls: 'danger' },
    USER_CREATE: { label: 'Tạo tài khoản', cls: 'ok' },
    USER_UPDATE: { label: 'Sửa tài khoản', cls: '' },
    USER_LOCK: { label: 'Khóa tài khoản', cls: 'danger' },
    USER_UNLOCK: { label: 'Mở khóa tài khoản', cls: 'ok' },
    USER_RESET_PASSWORD: { label: 'Reset mật khẩu', cls: 'warn' }
  };
  return map[action] || { label: action || '-', cls: '' };
}

function formatDateTimeVN(iso) {
  if (!iso) return '-';
  return new Date(iso).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' });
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

