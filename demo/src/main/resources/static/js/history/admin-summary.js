function bindAdminSummary() {
    document.getElementById('summaryBtn').onclick = async () => {
      showError('');
      const from = document.getElementById('fromDate').value;
      const to = document.getElementById('toDate').value;
      if (!from || !to) { showError('Vui lòng chọn đầy đủ Từ ngày và Đến ngày'); return; }
      try {
        const sum = await apiFetch(`/api/shifts/summary?from=${from}&to=${to}`);
        document.getElementById('summaryResult').innerHTML = `
          <div class="kpi-grid">
            <div class="kpi"><div class="kpi-label">Số ca đã chốt</div><div class="kpi-value">${sum.totalShifts}</div></div>
            <div class="kpi"><div class="kpi-label">Đơn bán / Hủy</div><div class="kpi-value">${sum.totalOrders} / ${sum.cancelledOrders}</div></div>
            <div class="kpi"><div class="kpi-label">Tiền mặt</div><div class="kpi-value">${formatVnd(sum.cashRevenue)}</div></div>
            <div class="kpi"><div class="kpi-label">Chuyển khoản</div><div class="kpi-value">${formatVnd(sum.transferRevenue)}</div></div>
            <div class="kpi"><div class="kpi-label">Tổng doanh thu</div><div class="kpi-value" style="color:#0f766e">${formatVnd(sum.totalRevenue)}</div></div>
          </div>
        `;
      } catch (err) {
        showError(err.message);
      }
    };

}
