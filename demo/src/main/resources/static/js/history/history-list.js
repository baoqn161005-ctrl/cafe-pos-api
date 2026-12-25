    async function loadShifts() {
      showError('');
      const params = new URLSearchParams();
      const d = document.getElementById('filterDate').value;
      const t = document.getElementById('filterType').value;
      if (d) params.set('date', d);
      if (t) params.set('shiftType', t);

      try {
        const list = await apiFetch('/api/shifts' + (params.toString() ? '?' + params : ''));
        document.getElementById('shiftsBody').innerHTML = list.map(s => `
          <tr>
            <td>${escapeHtml(s.shiftDate)}</td>
            <td>${escapeHtml(shiftDisplayLabel(s.shiftType, s.sessionNumber))}</td>
            <td>${escapeHtml(s.staffName)}</td>
            <td>${s.status === 'CLOSED' ? 'Đã chốt' : 'Đang mở'}</td>
            <td class="text-right">${s.totalOrders} / ${s.cancelledOrders}</td>
            <td class="text-right">${formatVnd(s.cashRevenue)}</td>
            ${user && user.role === 'ADMIN' ? `<td class="text-right">${formatCashDiff(s.cashDiff)}</td>` : ''}
            <td class="text-right">${formatVnd(s.transferRevenue)}</td>
            <td class="text-right"><strong>${formatVnd(s.totalRevenue)}</strong></td>
            <td><button class="btn btn-outline btn-sm" onclick="viewReport(${s.id})">Xem / In lại</button></td>
          </tr>
        `).join('') || `<tr><td colspan="${user && user.role === 'ADMIN' ? 10 : 9}" style="color:#6b7280">Khong co ca nao khop bo loc</td></tr>`;
      } catch (err) {
        showError(err.message);
      }
    }

    async function viewReport(shiftId) {
      showError('');
      try {
        const report = await apiFetch(`/api/shifts/${shiftId}/report`);
        const html = buildShiftReceiptHtml(report);
        document.getElementById('reportPreview').innerHTML = html;
        document.getElementById('print-area').innerHTML = html;
        document.getElementById('reportModal').classList.remove('hidden');
      } catch (err) {
        showError(err.message);
      }
    }


function formatCashDiff(value) {
  if (value === null || value === undefined) return '?';
  const diff = Number(value);
  if (diff === 0) return 'Khớp';
  return diff > 0 ? `Thừa ${formatVnd(diff)}` : `Thiếu ${formatVnd(Math.abs(diff))}`;
}

function bindHistoryList() {
  document.getElementById('filterBtn').onclick = loadShifts;
  document.getElementById('clearBtn').onclick = () => {
    document.getElementById('filterDate').value = '';
    document.getElementById('filterType').value = '';
    loadShifts();
  };
}
