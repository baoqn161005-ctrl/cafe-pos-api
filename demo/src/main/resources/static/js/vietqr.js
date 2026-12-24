const VIETQR_CFG_KEY = 'cafepos_vietqr_cfg';

function getVietQrConfig() {
  try {
    const raw = JSON.parse(localStorage.getItem(VIETQR_CFG_KEY) || 'null');
    if (raw && raw.bankBin && raw.accountNo) return raw;
  } catch {}
  return null;
}

function saveVietQrConfig(cfg) {
  localStorage.setItem(VIETQR_CFG_KEY, JSON.stringify({
    bankBin: String(cfg.bankBin || '').replace(/\D/g, ''),
    accountNo: String(cfg.accountNo || '').trim(),
    accountName: String(cfg.accountName || '').trim().toUpperCase()
  }));
}

function _tlv(id, value) {
  const str = String(value);
  return id + String(str.length).padStart(2, '0') + str;
}

function _crc16CcittFalse(str) {
  let crc = 0xFFFF;
  for (let i = 0; i < str.length; i++) {
    crc ^= str.charCodeAt(i) << 8;
    for (let j = 0; j < 8; j++) {
      crc = (crc & 0x8000) !== 0 ? ((crc << 1) ^ 0x1021) & 0xFFFF : (crc << 1) & 0xFFFF;
    }
  }
  return crc.toString(16).toUpperCase().padStart(4, '0');
}

function buildVietQrPayload({ bankBin, accountNo, amount, addInfo }) {
  const cleanBin = String(bankBin || '').replace(/\D/g, '');
  const cleanAcc = String(accountNo || '').trim();
  const cleanAmount = Math.round(Number(amount || 0));
  const cleanInfo = normalizeVi(addInfo || '')
    .toUpperCase()
    .replace(/[^A-Z0-9 ]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, 25); // giữ ngắn để tương thích tốt trên mọi app ngân hàng

  if (cleanBin.length !== 6) throw new Error('Mã BIN ngân hàng phải gồm đúng 6 chữ số');
  if (!cleanAcc) throw new Error('Chưa nhập số tài khoản nhận tiền');

  const beneficiary = _tlv('00', cleanBin) + _tlv('01', cleanAcc);
  const merchantInfo = _tlv('00', 'A000000727') + _tlv('01', beneficiary) + _tlv('02', 'QRIBFTTA');

  let payload =
    _tlv('00', '01') +
    _tlv('01', cleanAmount > 0 ? '12' : '11') + // 12 = QR động (khóa/điền sẵn số tiền)
    _tlv('38', merchantInfo) +
    _tlv('53', '704'); // VND

  if (cleanAmount > 0) payload += _tlv('54', String(cleanAmount));
  payload += _tlv('58', 'VN');
  if (cleanInfo) payload += _tlv('62', _tlv('08', cleanInfo));

  payload += '6304';
  return payload + _crc16CcittFalse(payload);
}

function renderVietQr(containerEl, payload) {
  containerEl.innerHTML = '';
  if (typeof window.QRCode !== 'function') {
    containerEl.innerHTML = '<div style="font-size:12px;color:#b91c1c;padding:12px">Thiếu file /js/qrcode.min.js để vẽ ảnh QR.</div>';
    return false;
  }
  new window.QRCode(containerEl, {
    text: payload,
    width: 220,
    height: 220,
    colorDark: '#000000',
    colorLight: '#ffffff',
    correctLevel: window.QRCode.CorrectLevel.M
  });
  return true;
}