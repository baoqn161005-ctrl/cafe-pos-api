async function downloadAuthenticatedCsv(url, fallbackFilename) {
  const token = getToken();
  const response = await fetch(url, {
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  });
  if (response.status === 401) {
    logout();
    return;
  }
  if (!response.ok) {
    let message = `Lỗi xuất CSV (HTTP ${response.status})`;
    try {
      const data = await response.json();
      if (data && data.message) message = data.message;
    } catch {}
    showToast(message, 'err');
    return;
  }
  let filename = fallbackFilename;
  const disposition = response.headers.get('Content-Disposition') || '';
  const match = disposition.match(/filename="?([^";]+)"?/i);
  if (match && match[1]) filename = match[1];
  const blob = await response.blob();
  const objectUrl = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = objectUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(objectUrl);
  showToast(`Đã tải xuống ${filename}`);
}
