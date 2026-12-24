const TOKEN_KEY = 'cafepos_token';
const USER_KEY = 'cafepos_user';

function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

function getUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null');
  } catch {
    return null;
  }
}

function saveSession(auth) {
  localStorage.setItem(TOKEN_KEY, auth.accessToken);
  localStorage.setItem(USER_KEY, JSON.stringify({
    userId: auth.userId,
    username: auth.username,
    fullName: auth.fullName,
    role: auth.role,
    assignedShift: auth.assignedShift
  }));
}

function logout() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  window.location.href = '/login.html';
}

function requireAuth() {
  const token = getToken();
  const user = getUser();
  if (!token || !user) {
    window.location.href = '/login.html';
    return null;
  }
  return user;
}

async function apiFetch(path, options = {}) {
  const headers = { ...(options.headers || {}) };
  const token = getToken();
  if (token) headers['Authorization'] = `Bearer ${token}`;
  if (options.body && !headers['Content-Type']) headers['Content-Type'] = 'application/json';

  const res = await fetch(path, { ...options, headers });

  if (res.status === 401 && !path.includes('/api/auth/login')) {
    logout();
    throw new Error('Phiên đăng nhập đã hết hạn');
  }

  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = null; }

  if (!res.ok) {
    const msg = (data && data.message)
      ? data.message
      : (res.status === 403 ? 'Bạn không có quyền thực hiện thao tác này' : `Lỗi HTTP ${res.status}`);
    const err = new Error(msg);
    err.status = res.status;
    throw err;
  }
  return data;
}

function formatVnd(value) {
  return Number(value || 0).toLocaleString('vi-VN') + 'đ';
}

function formatDateTime(iso) {
  return iso ? new Date(iso).toLocaleString('vi-VN') : '—';
}

function shiftLabel(type) {
  return { MORNING: 'Ca sáng', AFTERNOON: 'Ca trưa', EVENING: 'Ca tối' }[type] || type || '';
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

function buildShiftReceiptHtml(report) {
  const s = report.shift;
  const rows = (report.drinkSummaries || []).map(d => `
    <div class="row">
      <span>${escapeHtml(d.drinkName)} (${formatVnd(d.unitPrice)}) x${d.quantitySold}</span>
      <span>${formatVnd(d.totalAmount)}</span>
    </div>
  `).join('');

  return `
    <div class="receipt">
      <h3>PHIẾU CHỐT CA</h3>
      <div class="sub">${escapeHtml(shiftLabel(s.shiftType))} · Ngày ${escapeHtml(s.shiftDate)}</div>
      <div class="row"><span>Nhân viên:</span><span>${escapeHtml(s.staffName)}</span></div>
      <div class="row"><span>Mở ca:</span><span>${escapeHtml(formatDateTime(s.openedAt))}</span></div>
      <div class="row"><span>Đóng ca:</span><span>${escapeHtml(formatDateTime(s.closedAt))}</span></div>
      <div class="row"><span>Trạng thái:</span><span>${s.status === 'CLOSED' ? 'ĐÃ CHỐT' : 'TẠM TÍNH'}</span></div>
      <hr>
      <div class="bold" style="margin-bottom:4px">SỐ LƯỢNG TỪNG MÓN (${report.totalCups} ly)</div>
      ${rows || '<div>Chưa có món nào bán ra</div>'}
      <hr>
      <div class="row"><span>Đơn thanh toán:</span><span>${s.totalOrders}</span></div>
      <div class="row"><span>Đơn đã hủy:</span><span>${s.cancelledOrders}</span></div>
      <div class="row"><span>Tiền mặt:</span><span>${formatVnd(s.cashRevenue)}</span></div>
      <div class="row"><span>Chuyển khoản:</span><span>${formatVnd(s.transferRevenue)}</span></div>
      <div class="row bold" style="font-size:14px;margin-top:4px"><span>TỔNG DOANH THU:</span><span>${formatVnd(s.totalRevenue)}</span></div>
      ${s.note ? `<hr><div>Ghi chú: ${escapeHtml(s.note)}</div>` : ''}
      <hr>
      <div class="sub">In lúc: ${escapeHtml(new Date().toLocaleString('vi-VN'))}</div>
    </div>
  `;
}

function buildOrderReceiptHtml(order, cashMeta = null) {
  const rows = (order.items || []).map(it => `
    <div>
      <div class="row">
        <span>${escapeHtml(it.drinkName)} x${it.quantity}</span>
        <span>${formatVnd(it.lineTotal)}</span>
      </div>
      ${it.note ? `<div style="font-size:11px;padding-left:8px">- ${escapeHtml(it.note)}</div>` : ''}
    </div>
  `).join('');

  const cashLines = (order.paymentMethod === 'CASH' && cashMeta && cashMeta.cashReceived > 0)
    ? `
      <div class="row"><span>Khách đưa:</span><span>${formatVnd(cashMeta.cashReceived)}</span></div>
      <div class="row"><span>Tiền thối:</span><span>${formatVnd(cashMeta.change)}</span></div>
    `
    : '';

  return `
    <div class="receipt">
      <h3>CAFE POS - HÓA ĐƠN</h3>
      <div class="sub">${escapeHtml(order.orderCode)}</div>
      <div class="row"><span>Ca:</span><span>${escapeHtml(shiftLabel(order.shiftType))} (${escapeHtml(order.shiftDate)})</span></div>
      <div class="row"><span>Thu ngân:</span><span>${escapeHtml(order.createdByName)}</span></div>
      <div class="row"><span>Thời gian:</span><span>${escapeHtml(formatDateTime(order.createdAt))}</span></div>
      <hr>
      ${rows}
      <hr>
      <div class="row bold" style="font-size:14px"><span>TỔNG CỘNG:</span><span>${formatVnd(order.totalAmount)}</span></div>
      <div class="row"><span>Thanh toán:</span><span>${escapeHtml(paymentLabel(order.paymentMethod))}</span></div>
      ${cashLines}
      <hr>
      <div class="sub">Cảm ơn quý khách!</div>
    </div>
  `;
}

function normalizeVi(str) {
  return String(str ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase();
}

function showToast(message, type = 'ok') {
  let wrap = document.getElementById('toast-wrap');
  if (!wrap) {
    wrap = document.createElement('div');
    wrap.id = 'toast-wrap';
    wrap.className = 'toast-wrap';
    document.body.appendChild(wrap);
  }
  const el = document.createElement('div');
  el.className = 'toast ' + (type === 'err' ? 'toast-err' : type === 'warn' ? 'toast-warn' : 'toast-ok');
  el.textContent = message;
  wrap.appendChild(el);
  setTimeout(() => el.remove(), 3200);
}

function confirmModal(message, title = 'Xác nhận thao tác') {
  return new Promise((resolve) => {
    const backdrop = document.createElement('div');
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal" style="max-width:380px">
        <h3 style="margin:0 0 8px">${escapeHtml(title)}</h3>
        <p style="margin:0;font-size:14px;color:#374151">${escapeHtml(message)}</p>
        <div class="modal-actions">
          <button type="button" class="btn btn-outline" data-act="cancel">Hủy</button>
          <button type="button" class="btn btn-danger" data-act="ok">Đồng ý</button>
        </div>
      </div>
    `;
    const finish = (val) => {
      backdrop.remove();
      resolve(val);
    };
    backdrop.querySelector('[data-act="cancel"]').onclick = () => finish(false);
    backdrop.querySelector('[data-act="ok"]').onclick = () => finish(true);
    backdrop.onclick = (e) => { if (e.target === backdrop) finish(false); };
    document.body.appendChild(backdrop);
  });
}