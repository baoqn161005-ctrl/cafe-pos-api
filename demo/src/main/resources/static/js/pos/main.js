async function loadShiftAndOrders() {
  const badge = document.getElementById('shiftBadge');
  const openBtn = document.getElementById('openShiftBtn');
  const closeBtn = document.getElementById('closeShiftBtn');

  try {
    currentShift = await apiFetch('/api/shifts/current');
  } catch (err) {
    if (err.status === 404) currentShift = null;
    else { showBanner(err.message); return; }
  }

  if (!currentShift) {
    badge.className = 'badge badge-closed';
    badge.textContent = 'Chưa mở ca';
    openBtn.classList.remove('hidden');
    closeBtn.classList.add('hidden');
    document.getElementById('ordersBody').innerHTML = '';
    showBanner('Chưa có ca nào đang mở. Bấm "Mở ca" để bắt đầu bán hàng.', 'warn');
  } else {
    badge.className = 'badge badge-open';
    const expectedCash = currentShift.expectedCash ?? (Number(currentShift.openingCash || 0) + Number(currentShift.cashRevenue || 0));
    badge.textContent = `${shiftDisplayLabel(currentShift.shiftType, currentShift.sessionNumber)} · ${currentShift.staffName} · ${formatVnd(currentShift.totalRevenue)}`;
    openBtn.classList.add('hidden');
    closeBtn.classList.toggle('hidden', !canOperateShift());
    if (!canOperateShift()) {
      showBanner(`Đang mở ${shiftDisplayLabel(currentShift.shiftType, currentShift.sessionNumber)} của ${currentShift.staffName}. Hãy đóng ca trước rồi mới giao ca.`, 'warn');
    } else {
      showBanner('');
    }
    await loadOrders(currentShift.id);
  }
  renderCart();
}

async function loadOrders(shiftId) {
  const orders = await apiFetch(`/api/orders?shiftId=${shiftId}`);
  document.getElementById('ordersBody').innerHTML = orders.map(o => {
    const summary = o.items.map(i => {
      const details = [i.sizeName, (i.toppings || []).map(t => t.toppingName).join(', ')].filter(Boolean);
      return `${escapeHtml(i.drinkName)}${details.length ? ` (${escapeHtml(details.join(', '))})` : ''} x${i.quantity}`;
    }).join(', ');
    const action = (o.status === 'PAID' && canOperateShift())
      ? `<button class="btn btn-outline btn-sm" onclick="cancelOrder(${o.id})">Hủy</button>`
      : '';
    return `
      <tr>
        <td><strong>${escapeHtml(o.orderCode)}</strong> <span class="channel-tag">${escapeHtml(channelLabel(o.salesChannel))}</span></td>
        <td>${escapeHtml(formatDateTime(o.createdAt))}</td>
        <td>${escapeHtml(paymentLabel(o.paymentMethod))}</td>
        <td>${summary}</td>
        <td class="text-right">${formatVnd(o.totalAmount)}</td>
        <td>${o.status === 'PAID' ? 'Đã thanh toán' : '<span style="color:#dc2626">Đã hủy</span>'}</td>
        <td>${action}</td>
      </tr>
    `;
  }).join('') || '<tr><td colspan="7" style="color:#6b7280">Chưa có hóa đơn nào trong ca</td></tr>';
}

async function cancelOrder(id) {
  if (!confirm('Xác nhận hủy hóa đơn này?')) return;
  try {
    await apiFetch(`/api/orders/${id}/cancel`, { method: 'PATCH' });
    await loadShiftAndOrders();
  } catch (err) {
    showBanner(err.message, 'error');
  }
}

function bindEvents() {
  bindShiftEvents();
  document.getElementById('printBtn').onclick = () => window.print();
  document.getElementById('logoutAfterCloseBtn').onclick = () => logout();
  document.getElementById('closeModalBtn').onclick = () => {
    document.getElementById('receiptModal').classList.add('hidden');
  };
  document.getElementById('qrCancelBtn').onclick = () => {
    document.getElementById('qrModal').classList.add('hidden');
  };
  document.getElementById('qrConfirmBtn').onclick = async () => {
    await submitOrder('CK ' + pendingTransferRef, null);
  };

  document.getElementById('payCash').onclick = () => setPayment('CASH');
  document.getElementById('payTransfer').onclick = () => setPayment('TRANSFER');
  document.getElementById('checkoutBtn').onclick = handleCheckoutClick;
  document.getElementById('cashReceived').addEventListener('input', updateCashChangeUI);

  const searchInput = document.getElementById('searchInput');
  if (searchInput) {
    searchInput.addEventListener('input', (e) => {
      searchTerm = normalizeSearchText(e.target.value.trim());
      renderDrinks();
    });
  }


}

(async () => {
  if (!user) return;
  bindEvents();

  document.getElementById('userBadge').textContent = `${user.fullName} (${user.role})`;
  const menuNavLink = document.getElementById('menuNavLink');
  if (user.role === 'ADMIN' && menuNavLink) {
    menuNavLink.classList.remove('hidden');
  }
  const reportsNavLink = document.getElementById('reportsNavLink');
  if (user.role === 'ADMIN' && reportsNavLink) {
    reportsNavLink.classList.remove('hidden');
  }
  for (const id of ['usersNavLink', 'auditNavLink']) {
    const link = document.getElementById(id);
    if (user.role === 'ADMIN' && link) link.classList.remove('hidden');
  }

  try {
    [categories, drinks] = await Promise.all([
      apiFetch('/api/categories?activeOnly=true'),
      apiFetch('/api/drinks?activeOnly=true'),
      loadPickerCatalog()
    ]);
    renderCategories();
    renderDrinks();
    await loadShiftAndOrders();
  } catch (err) {
    showBanner(err.message, 'error');
  }
})();
