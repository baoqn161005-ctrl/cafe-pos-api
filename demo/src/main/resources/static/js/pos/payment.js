function setPayment(method) {
  paymentMethod = method;
  document.getElementById('payCash').className = 'btn btn-sm ' + (method === 'CASH' ? 'btn-primary' : 'btn-outline');
  document.getElementById('payTransfer').className = 'btn btn-sm ' + (method === 'TRANSFER' ? 'btn-primary' : 'btn-outline');
  document.getElementById('checkoutBtn').textContent =
    method === 'TRANSFER' ? 'Hiện mã QR & Thu tiền' : 'Thanh toán & In hóa đơn';
  resetCheckoutState();
  renderCart();
}

function openVietQrModal() {
  const cfg = getVietQrConfig();
  if (!cfg) {
    showToast('Chưa cấu hình tài khoản ngân hàng VietQR. Nhờ Quản lý thiết lập trong trang Quản lý menu.', 'warn');
    return;
  }

  if (!pendingTransferRef) {
    pendingTransferRef = 'CF' + String(Date.now()).slice(-6);
  }
  const total = getCartNetTotal();
  try {
    const payload = buildVietQrPayload({
      bankBin: cfg.bankBin,
      accountNo: cfg.accountNo,
      amount: total,
      addInfo: pendingTransferRef
    });
    renderVietQr(document.getElementById('qrCanvas'), payload);
    document.getElementById('qrAccName').textContent = cfg.accountName || '—';
    document.getElementById('qrAccNo').textContent = cfg.accountNo;
    document.getElementById('qrAmount').textContent = formatVnd(total);
    document.getElementById('qrMemo').textContent = pendingTransferRef;
    document.getElementById('qrModal').classList.remove('hidden');
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function copyQrMemo() {
  const text = document.getElementById('qrMemo').textContent;
  if (navigator.clipboard && text && text !== '—') {
    navigator.clipboard.writeText(text).then(() => showToast('Đã chép nội dung CK'));
  }
}

async function handleCheckoutClick() {
  if (cart.length === 0 || !canOperateShift()) return;

  const discountError = getDiscountCalculation().error;
  if (discountError) {
    showToast(discountError, 'warn');
    return;
  }

  const total = getCartNetTotal();
  if (paymentMethod === 'TRANSFER') {
    if (total === 0) {
      await submitOrder('Gi\u1ea3m 100%', null);
    } else {
      openVietQrModal();
    }
    return;
  }
  const rawCash = document.getElementById('cashReceived').value.trim();
  let cashMeta = null;
  if (rawCash) {
    const received = Number(rawCash);
    if (received < total) {
      showToast('Tiền khách đưa chưa đủ tổng hóa đơn', 'warn');
      return;
    }
    cashMeta = { cashReceived: received, change: received - total };
  }

  await submitOrder(null, cashMeta);
}

async function submitOrder(orderNote, cashMeta) {
  const discountError = getDiscountCalculation().error;
  if (discountError) {
    showToast(discountError, 'warn');
    return;
  }
  if (isSubmitting) return;
  isSubmitting = true;
  const checkoutBtn = document.getElementById('checkoutBtn');
  const qrBtn = document.getElementById('qrConfirmBtn');
  checkoutBtn.disabled = true;
  qrBtn.disabled = true;

  if (!checkoutKey) checkoutKey = generateUuid();

  try {
    const order = await apiFetch('/api/orders', {
      method: 'POST',
      headers: { 'Idempotency-Key': checkoutKey },
      body: JSON.stringify({
        paymentMethod,
        note: orderNote || null,
        ...getOrderDiscountPayload(),
        items: cart.map(i => ({ drinkId: i.drinkId, quantity: i.quantity, note: i.note || null, sizeId: i.sizeId ?? null, toppingIds: i.toppingIds || [] }))
      })
    });
    cart = [];
    resetOrderDiscountState();
    resetCheckoutState();
    document.getElementById('qrModal').classList.add('hidden');
    document.getElementById('cashReceived').value = '';
    renderCart();
    showToast(`Đã tạo đơn ${order.orderCode}`);
    openPrintModal(buildOrderReceiptHtml(order, cashMeta), false);
    await loadShiftAndOrders();
  } catch (err) {
    showToast(err.message, 'error');
    checkoutBtn.disabled = !canOperateShift() || cart.length === 0;
  } finally {
    qrBtn.disabled = false;
    isSubmitting = false;
  }
}
