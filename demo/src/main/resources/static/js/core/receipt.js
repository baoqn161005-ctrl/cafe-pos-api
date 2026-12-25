function buildShiftReceiptHtml(report) {
  const s = report.shift;
  const rows = (report.drinkSummaries || []).map(d => `
    <div class="row">
      <span>${escapeHtml(d.drinkName)}${d.sizeName ? ` (${escapeHtml(d.sizeName)})` : ''} (${formatVnd(d.unitPrice)}) x${d.quantitySold}</span>
      <span>${formatVnd(d.totalAmount)}</span>
    </div>
  `).join('');
  const topRows = (report.toppingSummaries || []).map(t => `
    <div class="row">
      <span>+ ${escapeHtml(t.toppingName)} (${formatVnd(t.unitPrice)}) x${t.quantitySold}</span>
      <span>${formatVnd(t.totalAmount)}</span>
    </div>
  `).join('');

  const hasCount = s.actualCash !== null && s.actualCash !== undefined;
  const openingCash = Number(s.openingCash || 0);
  const expectedCash = s.expectedCash !== null && s.expectedCash !== undefined
    ? Number(s.expectedCash)
    : openingCash + Number(s.cashRevenue || 0);

  let auditHtml = '';
  if (hasCount) {
    const diff = Number(s.cashDiff ?? (Number(s.actualCash) - expectedCash));
    const diffLabel = diff === 0
      ? 'Khớp (0đ)'
      : diff > 0
        ? `Thừa ${formatVnd(diff)}`
        : `Thiếu ${formatVnd(Math.abs(diff))}`;

    auditHtml = `
      <hr>
      <div class="bold" style="margin-bottom:4px">ĐỐI SOÁT KÉT TIỀN MẶT</div>
      <div class="row"><span>Tiền lẻ đầu ca:</span><span>${formatVnd(openingCash)}</span></div>
      <div class="row"><span>Tiền mặt bán ra:</span><span>${formatVnd(s.cashRevenue)}</span></div>
      <div class="row"><span>Cần có trong két:</span><span>${formatVnd(expectedCash)}</span></div>
      <div class="row"><span>Thực đếm cuối ca:</span><span>${formatVnd(s.actualCash)}</span></div>
      <div class="row bold"><span>Chênh lệch:</span><span>${escapeHtml(diffLabel)}</span></div>
    `;
  } else if (s.status === 'CLOSED') {
    auditHtml = `
      <hr>
      <div class="row"><span>Tiền lẻ đầu ca:</span><span>${formatVnd(openingCash)}</span></div>
      <div class="sub" style="text-align:left">Chưa ghi nhận kiểm két thực tế (phiếu cũ)</div>
    `;
  }

  return `
    <div class="receipt">
      <h3>PHIẾU CHỐT CA</h3>
      <div class="sub">${escapeHtml(shiftDisplayLabel(s.shiftType, s.sessionNumber))} · Ngày ${escapeHtml(s.shiftDate)}</div>
      <div class="row"><span>Nhân viên:</span><span>${escapeHtml(s.staffName)}</span></div>
      <div class="row"><span>Mở ca:</span><span>${escapeHtml(formatDateTime(s.openedAt))}</span></div>
      <div class="row"><span>Đóng ca:</span><span>${escapeHtml(formatDateTime(s.closedAt))}</span></div>
      <div class="row"><span>Trạng thái:</span><span>${s.status === 'CLOSED' ? 'ĐÃ CHỐT' : 'TẠM TÍNH'}</span></div>
      <hr>
      <div class="bold" style="margin-bottom:4px">SỐ LƯỢNG TỪNG MÓN (${report.totalCups} ly)</div>
      ${rows || '<div>Chưa có món nào bán ra</div>'}
      ${topRows ? `<hr><div class="bold" style="margin-bottom:4px">TOPPING ĐÃ BÁN (${report.totalToppings} phần)</div>${topRows}` : ''}
      <hr>
      <div class="row"><span>Đơn thanh toán:</span><span>${s.totalOrders}</span></div>
      <div class="row"><span>Đơn đã hủy:</span><span>${s.cancelledOrders}</span></div>
      <div class="row"><span>Tiền mặt:</span><span>${formatVnd(s.cashRevenue)}</span></div>
      <div class="row"><span>Chuyển khoản:</span><span>${formatVnd(s.transferRevenue)}</span></div>
      <div class="row bold" style="font-size:14px;margin-top:4px"><span>TỔNG DOANH THU:</span><span>${formatVnd(s.totalRevenue)}</span></div>
      ${auditHtml}
      ${s.note ? `<hr><div>Ghi chú: ${escapeHtml(s.note)}</div>` : ''}
      <hr>
      <div class="sub">In lúc: ${escapeHtml(new Date().toLocaleString('vi-VN'))}</div>
    </div>
  `;
}

function buildOrderReceiptHtml(order, cashMeta = null) {
  const rows = (order.items || []).map(it => {
    const sizeText = it.sizeName ? ` (${escapeHtml(it.sizeName)})` : '';
    const topLines = (it.toppings || []).map(t => `<div style="font-size:11px;padding-left:8px">+ ${escapeHtml(t.toppingName)} (${formatVnd(t.unitPrice)})</div>`).join('');
    return `<div>
      <div class="row">
        <span>${escapeHtml(it.drinkName)}${sizeText} x${it.quantity}</span>
        <span>${formatVnd(it.lineTotal)}</span>
      </div>
      ${topLines}
      ${it.note ? `<div style="font-size:11px;padding-left:8px">- ${escapeHtml(it.note)}</div>` : ''}
    </div>`;
  }).join('');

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
      <div class="row"><span>Ca:</span><span>${escapeHtml(shiftDisplayLabel(order.shiftType, order.shiftSessionNumber))} (${escapeHtml(order.shiftDate)})</span></div>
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
