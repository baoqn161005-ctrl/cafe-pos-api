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

