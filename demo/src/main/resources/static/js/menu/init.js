const user = requireAuth();
    let categories = [];
    let drinks = [];

    async function loadData() {
      try {
        [categories, drinks] = await Promise.all([
          apiFetch('/api/categories'),
          apiFetch('/api/drinks')
        ]);
        render();
      } catch (err) {
        showToast(err.message, 'err');
      }
    }

    function render() {
      document.getElementById('drinkCat').innerHTML = categories.map(c =>
        `<option value="${c.id}">${escapeHtml(c.name)}</option>`
      ).join('');

      document.getElementById('catBody').innerHTML = categories.map(c => `
        <tr>
          <td>${escapeHtml(c.name)}</td>
          <td>${c.sortOrder ?? 0}</td>
          <td><span class="${c.active ? 'pill-on' : 'pill-off'}">${c.active ? 'Đang hiện' : 'Đang ẩn'}</span></td>
          <td style="white-space:nowrap">
            <button class="btn btn-outline btn-sm" onclick="editCat(${c.id})">Sửa</button>
            <button class="btn btn-outline btn-sm" onclick="toggleCat(${c.id}, ${!c.active})">${c.active ? 'Ẩn' : 'Hiện'}</button>
          </td>
        </tr>
      `).join('');

      document.getElementById('drinkBody').innerHTML = drinks.map(d => `
        <tr>
          <td><strong>${escapeHtml(d.name)}</strong></td>
          <td>${escapeHtml(d.categoryName)}</td>
          <td class="text-right">${formatVnd(d.price)}</td>
          <td><span class="${d.active ? 'pill-on' : 'pill-off'}">${d.active ? 'Đang bán' : 'Tạm ẩn'}</span></td>
          <td style="white-space:nowrap">
            <button class="btn btn-outline btn-sm" onclick="editDrink(${d.id})">Sửa</button>
            <button class="btn btn-outline btn-sm" onclick="toggleDrink(${d.id}, ${!d.active})">${d.active ? 'Tạm ẩn' : 'Mở bán'}</button>
          </td>
        </tr>
      `).join('');
    }

    bindCategoryEvents();
    bindDrinkEvents();
    bindVietQrSettings();

    if (user) {
      document.getElementById('userBadge').textContent = `${user.fullName} (${user.role})`;
      if (user.role !== 'ADMIN') {
        document.getElementById('deniedBox').classList.remove('hidden');
      } else {
        document.getElementById('adminWrap').classList.remove('hidden');
        document.getElementById('reportsNavLink').classList.remove('hidden');
        document.getElementById('usersNavLink').classList.remove('hidden');
        document.getElementById('auditNavLink').classList.remove('hidden');
        const cfg = getVietQrConfig();
        if (cfg) {
          document.getElementById('qrBin').value = cfg.bankBin;
          document.getElementById('qrAcc').value = cfg.accountNo;
          document.getElementById('qrName').value = cfg.accountName || '';
        }
        loadData();
        initSizesAndToppings();
      }
    }
