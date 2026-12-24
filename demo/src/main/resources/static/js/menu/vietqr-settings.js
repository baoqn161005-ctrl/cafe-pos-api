function bindVietQrSettings() {
    document.getElementById('saveQrBtn').onclick = () => {
      const bin = document.getElementById('qrBin').value.replace(/\D/g, '');
      const acc = document.getElementById('qrAcc').value.trim();
      const name = document.getElementById('qrName').value.trim();
      if (bin.length !== 6 || !acc) {
        showToast('Nhập đúng mã BIN 6 chữ số và số tài khoản', 'warn');
        return;
      }
      saveVietQrConfig({ bankBin: bin, accountNo: acc, accountName: name });
      showToast('Đã lưu cấu hình VietQR trên trình duyệt này');
    };

}
