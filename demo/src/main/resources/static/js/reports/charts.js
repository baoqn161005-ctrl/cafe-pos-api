function formatVndCompact(value) {
  const number = Number(value || 0);
  if (number >= 1000000) return (number / 1000000).toFixed(number % 1000000 === 0 ? 0 : 1).replace('.', ',') + 'tr';
  if (number >= 1000) return Math.round(number / 1000) + 'k';
  return number > 0 ? String(number) : '';
}

function renderHourlyChart(containerId, hourlySales, peakHour) {
  const element = document.getElementById(containerId);
  if (!element) return;
  const points = hourlySales || [];
  const hasEarlyOrders = points.some(point => point.hour < 6 && Number(point.revenue) > 0);
  const visible = hasEarlyOrders ? points : points.filter(point => point.hour >= 6);
  const maxRevenue = Math.max(0, ...visible.map(point => Number(point.revenue || 0)));
  if (maxRevenue === 0) {
    element.innerHTML = '<div class="report-empty">Chưa có doanh thu trong khoảng ngày đã chọn</div>';
    return;
  }
  const columns = visible.map(point => {
    const revenue = Number(point.revenue || 0);
    const height = revenue > 0 ? Math.max(4, Math.round(revenue / maxRevenue * 100)) : 0;
    const isPeak = peakHour !== null && point.hour === peakHour && revenue > 0;
    const label = `${String(point.hour).padStart(2, '0')}h: ${formatVnd(revenue)} (${point.orderCount} đơn)`;
    return `<div class="bar-col" title="${escapeHtml(label)}">
      <div class="bar-val">${revenue > 0 ? escapeHtml(formatVndCompact(revenue)) : ''}</div>
      <div class="bar-fill ${isPeak ? 'peak' : (revenue === 0 ? 'zero' : '')}" style="height:${height}%"></div>
      <div class="bar-lbl">${String(point.hour).padStart(2, '0')}h</div>
    </div>`;
  }).join('');
  element.innerHTML = `<div class="bar-chart-scroll"><div class="bar-chart">${columns}</div></div>`;
}

function renderDailyChart(containerId, dailySales) {
  const element = document.getElementById(containerId);
  if (!element) return;
  const points = dailySales || [];
  const maxRevenue = Math.max(0, ...points.map(point => Number(point.totalRevenue || 0)));
  if (points.length === 0 || maxRevenue === 0) {
    element.innerHTML = '<div class="report-empty">Chưa có doanh thu trong khoảng ngày đã chọn</div>';
    return;
  }
  const columns = points.map(point => {
    const revenue = Number(point.totalRevenue || 0);
    const height = revenue > 0 ? Math.max(4, Math.round(revenue / maxRevenue * 100)) : 0;
    const shortDate = String(point.date).slice(5).split('-').reverse().join('/');
    const label = `${point.date}: ${formatVnd(revenue)} (${point.orderCount} đơn)`;
    return `<div class="bar-col" title="${escapeHtml(label)}">
      <div class="bar-val">${revenue > 0 ? escapeHtml(formatVndCompact(revenue)) : ''}</div>
      <div class="bar-fill ${revenue === maxRevenue && revenue > 0 ? 'peak' : (revenue === 0 ? 'zero' : '')}" style="height:${height}%"></div>
      <div class="bar-lbl">${escapeHtml(shortDate)}</div>
    </div>`;
  }).join('');
  element.innerHTML = `<div class="bar-chart-scroll"><div class="bar-chart" style="min-width:${Math.max(420, points.length * 42)}px">${columns}</div></div>`;
}

function renderRankBars(containerId, rows, altColor = false) {
  const element = document.getElementById(containerId);
  if (!element) return;
  if (!rows || rows.length === 0) {
    element.innerHTML = '<div class="report-empty">Chưa có dữ liệu</div>';
    return;
  }
  const maxValue = Math.max(1, ...rows.map(row => Number(row.value || 0)));
  element.innerHTML = `<div class="rank-list">${rows.map((row, index) => {
    const width = Math.max(3, Math.round(Number(row.value || 0) / maxValue * 100));
    return `<div class="rank-item">
      <div class="rank-top"><span><strong>${index + 1}. ${escapeHtml(row.label)}</strong></span><span>${escapeHtml(row.rightText)}</span></div>
      <div class="rank-track"><div class="rank-fill ${altColor ? 'alt' : ''}" style="width:${width}%"></div></div>
    </div>`;
  }).join('')}</div>`;
}
