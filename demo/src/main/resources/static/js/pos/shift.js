let closeExpectedCash = 0;
let isShiftSubmitting = false;

function openOpenShiftModal() {
  const isAdmin = user && user.role === 'ADMIN';
  document.getElementById('modalAdminShiftWrap').classList.toggle('hidden', !isAdmin);
  document.getElementById('openingCashInput').value = '';
  document.getElementById('openShiftNoteInput').value = '';
  document.getElementById('openShiftModal').classList.remove('hidden');
  document.getElementById('openingCashInput').focus();
}

async function openCloseShiftModal() {
  if (!currentShift) return;
  try {
    currentShift = await apiFetch('/api/shifts/current');
  } catch (err) {
    showToast(err.message, 'err');
    return;
  }

  const opening = Number(currentShift.openingCash || 0);
  const cashRev = Number(currentShift.cashRevenue || 0);
  const expected = currentShift.expectedCash !== null && currentShift.expectedCash !== undefined
    ? Number(currentShift.expectedCash)
    : opening + cashRev;

  closeExpectedCash = expected;
  document.getElementById('closeOpeningCash').textContent = formatVnd(opening);
  document.getElementById('closeCashRevenue').textContent = formatVnd(cashRev);
  document.getElementById('closeExpectedCash').textContent = formatVnd(expected);
  document.getElementById('actualCashInput').value = '';
  document.getElementById('closeShiftNoteInput').value = '';
  document.getElementById('closeDiffRow').className = 'diff-row hidden';
  document.getElementById('closeShiftModal').classList.remove('hidden');
  document.getElementById('actualCashInput').focus();
}

function updateCloseCashDiffUI() {
  const raw = document.getElementById('actualCashInput').value.trim();
  const row = document.getElementById('closeDiffRow');
  const label = document.getElementById('closeDiffLabel');
  const value = document.getElementById('closeDiffValue');

  if (raw === '') {
    row.className = 'diff-row hidden';
    return;
  }
  const actual = Number(raw);
  if (!Number.isFinite(actual) || actual < 0) {
    row.className = 'diff-row hidden';
    return;
  }

  const diff = actual - closeExpectedCash;
  row.className = 'diff-row ' + (diff === 0 ? 'diff-ok' : diff > 0 ? 'diff-warn' : 'diff-err');
  if (diff === 0) {
    label.textContent = 'Kh?p k?t';
    value.textContent = '0?';
  } else if (diff > 0) {
    label.textContent = 'Th?a ti?n';
    value.textContent = '+' + formatVnd(diff);
  } else {
    label.textContent = 'Thi?u ti?n';
    value.textContent = '-' + formatVnd(Math.abs(diff));
  }
}

async function submitOpenShift() {
  if (isShiftSubmitting) return;
  const rawOpening = document.getElementById('openingCashInput').value.trim();
  const openingCash = rawOpening === '' ? 0 : Number(rawOpening);
  if (!Number.isFinite(openingCash) || openingCash < 0) {
    showToast('Ti?n l? ??u ca kh?ng h?p l?', 'warn');
    return;
  }

  const btn = document.getElementById('confirmOpenShiftBtn');
  const body = {
    openingCash,
    note: document.getElementById('openShiftNoteInput').value.trim() || null
  };
  if (user && user.role === 'ADMIN') {
    body.shiftType = document.getElementById('modalShiftType').value;
  }

  isShiftSubmitting = true;
  btn.disabled = true;
  try {
    await apiFetch('/api/shifts/open', { method: 'POST', body: JSON.stringify(body) });
    document.getElementById('openShiftModal').classList.add('hidden');
    showToast('?? m? ca th?nh c?ng');
    await loadShiftAndOrders();
  } catch (err) {
    showToast(err.message, 'err');
  } finally {
    btn.disabled = false;
    isShiftSubmitting = false;
  }
}

async function submitCloseShift() {
  if (!currentShift || isShiftSubmitting) return;
  const rawActual = document.getElementById('actualCashInput').value.trim();
  if (rawActual === '') {
    showToast('Vui l?ng nh?p s? ti?n m?t th?c ??m trong k?t', 'warn');
    return;
  }
  const actualCash = Number(rawActual);
  if (!Number.isFinite(actualCash) || actualCash < 0) {
    showToast('S? ti?n th?c ??m kh?ng h?p l?', 'warn');
    return;
  }

  const btn = document.getElementById('confirmCloseShiftBtn');
  isShiftSubmitting = true;
  btn.disabled = true;
  try {
    const report = await apiFetch(`/api/shifts/${currentShift.id}/close`, {
      method: 'POST',
      body: JSON.stringify({
        actualCash,
        note: document.getElementById('closeShiftNoteInput').value.trim() || null
      })
    });
    document.getElementById('closeShiftModal').classList.add('hidden');
    showToast('?? ch?t ca v? ??i so?t k?t');
    openPrintModal(buildShiftReceiptHtml(report), true);
    await loadShiftAndOrders();
  } catch (err) {
    showToast(err.message, 'err');
  } finally {
    btn.disabled = false;
    isShiftSubmitting = false;
  }
}

function bindShiftEvents() {
  const openBtn = document.getElementById('openShiftBtn');
  const closeBtn = document.getElementById('closeShiftBtn');
  if (openBtn) openBtn.onclick = openOpenShiftModal;
  if (closeBtn) closeBtn.onclick = openCloseShiftModal;

  document.getElementById('cancelOpenShiftBtn').onclick = () =>
    document.getElementById('openShiftModal').classList.add('hidden');
  document.getElementById('confirmOpenShiftBtn').onclick = submitOpenShift;
  document.getElementById('cancelCloseShiftBtn').onclick = () =>
    document.getElementById('closeShiftModal').classList.add('hidden');
  document.getElementById('confirmCloseShiftBtn').onclick = submitCloseShift;
  document.getElementById('actualCashInput').addEventListener('input', updateCloseCashDiffUI);
}
