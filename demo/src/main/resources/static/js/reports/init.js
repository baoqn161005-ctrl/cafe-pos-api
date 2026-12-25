const user = requireAuth();

function toIsoLocalDate(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function applyDatePreset(type) {
  const today = new Date();
  let from = new Date(today);
  if (type === '7d') from.setDate(today.getDate() - 6);
  else if (type === '30d') from.setDate(today.getDate() - 29);
  else if (type === 'month') from = new Date(today.getFullYear(), today.getMonth(), 1);
  document.getElementById('fromDate').value = toIsoLocalDate(from);
  document.getElementById('toDate').value = toIsoLocalDate(today);
  loadDashboard();
}

function getReportQueryParams() {
  return {
    from: document.getElementById('fromDate').value,
    to: document.getElementById('toDate').value,
    closedOnly: document.getElementById('closedOnlyToggle').checked,
    limit: document.getElementById('topLimitSelect').value
  };
}

function showReportError(message) {
  const box = document.getElementById('errBox');
  if (!message) {
    box.classList.add('hidden');
    return;
  }
  box.textContent = message;
  box.classList.remove('hidden');
}

async function loadDashboard() {
  const { from, to, closedOnly, limit } = getReportQueryParams();
  if (!from || !to) {
    showReportError('Vui lòng chọn đầy đủ Từ ngày và Đến ngày');
    return;
  }
  showReportError('');
  try {
    const data = await apiFetch(`/api/reports/dashboard?from=${from}&to=${to}&closedOnly=${closedOnly}&limit=${limit}`);
    renderDashboard(data);
  } catch (error) {
    showReportError(error.message);
  }
}

function renderDashboard(data) {
  document.getElementById('kpiGrid').innerHTML = `
    <div class="kpi"><div class="kpi-label">Thực thu</div><div class="kpi-value report-total">${formatVnd(data.totalRevenue)}</div></div>
    <div class="kpi"><div class="kpi-label">Tạm tính / Giảm giá</div><div class="kpi-value report-kpi-small">${formatVnd(data.subtotalRevenue)} / −${formatVnd(data.totalDiscount)}</div></div>
    <div class="kpi"><div class="kpi-label">Tiền mặt / Chuyển khoản</div><div class="kpi-value report-kpi-small">${formatVnd(data.cashRevenue)} / ${formatVnd(data.transferRevenue)}</div></div>
    <div class="kpi"><div class="kpi-label">Đơn bán / Hủy</div><div class="kpi-value">${data.totalOrders} / ${data.cancelledOrders}</div></div>
    <div class="kpi"><div class="kpi-label">Tổng ly / Topping</div><div class="kpi-value">${data.totalCups} / ${data.totalToppings}</div></div>
    <div class="kpi"><div class="kpi-label">Trung bình / đơn</div><div class="kpi-value">${formatVnd(data.averageOrderValue)}</div></div>`;

  const peakBadge = document.getElementById('peakHourBadge');
  if (data.peakHour !== null && data.peakHour !== undefined) {
    peakBadge.classList.remove('hidden');
    peakBadge.textContent = `Cao điểm: ${String(data.peakHour).padStart(2, '0')}h–${String(data.peakHour + 1).padStart(2, '0')}h (${formatVnd(data.peakHourRevenue)})`;
  } else {
    peakBadge.classList.add('hidden');
  }
  renderHourlyChart('hourlyChart', data.hourlySales, data.peakHour);
  renderDailyChart('dailyChart', data.dailySales);

  renderRankBars('channelBreakdown', (data.channelBreakdown || []).map(channel => ({
    label: channelLabel(channel.salesChannel),
    value: channel.totalRevenue,
    rightText: `${channel.orderCount} đơn · ${formatVnd(channel.totalRevenue)} (${channel.sharePercent}%)`
  })), true);
  renderRankBars('topDrinksList', (data.topDrinks || []).map(drink => ({
    label: `${drink.drinkName}${drink.sizeName ? ` (${drink.sizeName})` : ''}`,
    value: drink.quantitySold,
    rightText: `${drink.quantitySold} ly · ${formatVnd(drink.drinkRevenue)} (${drink.revenueSharePercent}%)`
  })));
  renderRankBars('topToppingsList', (data.topToppings || []).map(topping => ({
    label: topping.toppingName,
    value: topping.quantitySold,
    rightText: `${topping.quantitySold} phần · ${formatVnd(topping.toppingRevenue)}`
  })), true);

  const dailySales = data.dailySales || [];
  const dailyRows = dailySales.length > 31
    ? dailySales.filter(day => day.orderCount > 0 || day.cancelledOrders > 0)
    : dailySales;
  document.getElementById('dailyTableBody').innerHTML = dailyRows.map(day => `
    <tr>
      <td>${escapeHtml(day.date)}</td>
      <td class="text-right">${day.orderCount} / ${day.cancelledOrders}</td>
      <td class="text-right">${formatVnd(day.subtotalRevenue)}</td>
      <td class="text-right">${formatVnd(day.discountAmount)}</td>
      <td class="text-right">${formatVnd(day.cashRevenue)}</td>
      <td class="text-right">${formatVnd(day.transferRevenue)}</td>
      <td class="text-right"><strong>${formatVnd(day.totalRevenue)}</strong></td>
    </tr>`).join('') || '<tr><td colspan="7" class="report-empty-cell">Chưa có dữ liệu trong khoảng ngày này</td></tr>';
}

function bindEvents() {
  document.getElementById('applyFilterBtn').onclick = loadDashboard;
  document.getElementById('closedOnlyToggle').onchange = loadDashboard;
  document.getElementById('topLimitSelect').onchange = loadDashboard;
  document.getElementById('presetToday').onclick = () => applyDatePreset('today');
  document.getElementById('preset7d').onclick = () => applyDatePreset('7d');
  document.getElementById('preset30d').onclick = () => applyDatePreset('30d');
  document.getElementById('presetMonth').onclick = () => applyDatePreset('month');
  document.getElementById('exportOrdersBtn').onclick = () => {
    const { from, to, closedOnly } = getReportQueryParams();
    if (from && to) downloadAuthenticatedCsv(
      `/api/reports/export/orders.csv?from=${from}&to=${to}&closedOnly=${closedOnly}`,
      `orders-${from}_${to}.csv`
    );
  };
  document.getElementById('exportTopDrinksBtn').onclick = () => {
    const { from, to, closedOnly } = getReportQueryParams();
    if (from && to) downloadAuthenticatedCsv(
      `/api/reports/export/top-drinks.csv?from=${from}&to=${to}&closedOnly=${closedOnly}`,
      `top-drinks-${from}_${to}.csv`
    );
  };
}

if (user) {
  document.getElementById('userBadge').textContent = `${user.fullName} (${user.role})`;
  if (user.role !== 'ADMIN') {
    document.getElementById('deniedBox').classList.remove('hidden');
  } else {
    document.getElementById('usersNavLink').classList.remove('hidden');
    document.getElementById('auditNavLink').classList.remove('hidden');
    document.getElementById('adminWrap').classList.remove('hidden');
    bindEvents();
    applyDatePreset('7d');
  }
}
