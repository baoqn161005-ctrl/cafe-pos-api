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
function openPrintModal(html, showLogout = false) {
  document.getElementById('receiptPreview').innerHTML = html;
  document.getElementById('print-area').innerHTML = html;
  document.getElementById('logoutAfterCloseBtn').classList.toggle('hidden', !showLogout);
  document.getElementById('receiptModal').classList.remove('hidden');
}
