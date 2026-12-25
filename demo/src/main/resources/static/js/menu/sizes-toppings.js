let stDrinks = [];
let stSizes = [];
let stToppings = [];

function resetSizeForm() {
  document.getElementById('sizeId').value = '';
  document.getElementById('sizeName').value = '';
  document.getElementById('sizePrice').value = '';
  document.getElementById('sizeOrder').value = '1';
  document.getElementById('sizeSaveBtn').textContent = 'Thêm';
  document.getElementById('sizeCancelBtn').classList.add('hidden');
}

function resetToppingForm() {
  document.getElementById('toppingId').value = '';
  document.getElementById('toppingName').value = '';
  document.getElementById('toppingPrice').value = '';
  document.getElementById('toppingSaveBtn').textContent = 'Thêm';
  document.getElementById('toppingCancelBtn').classList.add('hidden');
}

async function initSizesAndToppings() {
  if (!user || user.role !== 'ADMIN') return;
  try {
    stDrinks = await apiFetch('/api/drinks');
    const select = document.getElementById('sizeDrinkSelect');
    select.innerHTML = stDrinks.map(drink => `<option value="${drink.id}">${escapeHtml(drink.name)}</option>`).join('');
    await Promise.all([loadDrinkSizes(), loadToppings()]);
  } catch (err) { showToast(err.message, 'err'); }
}

async function loadDrinkSizes() {
  const drinkId = document.getElementById('sizeDrinkSelect').value;
  if (!drinkId) { document.getElementById('sizeBody').innerHTML = ''; return; }
  stSizes = await apiFetch(`/api/drink-sizes?drinkId=${encodeURIComponent(drinkId)}`);
  document.getElementById('sizeBody').innerHTML = stSizes.map(size => `
    <tr>
      <td><strong>${escapeHtml(size.name)}</strong></td><td class="text-right">${formatVnd(size.price)}</td><td>${size.sortOrder}</td>
      <td><span class="${size.active ? 'pill-on' : 'pill-off'}">${size.active ? 'Đang bán' : 'Tạm ẩn'}</span></td>
      <td style="white-space:nowrap"><button class="btn btn-outline btn-sm" onclick="editSize(${size.id})">Sửa</button>
      <button class="btn btn-outline btn-sm" onclick="toggleSize(${size.id}, ${!size.active})">${size.active ? 'Ẩn' : 'Mở'}</button></td>
    </tr>`
  ).join('') || '<tr><td colspan="5" style="color:#6b7280">Món này chưa có size (bán theo giá gốc)</td></tr>';
}

async function loadToppings() {
  stToppings = await apiFetch('/api/toppings');
  document.getElementById('toppingBody').innerHTML = stToppings.map(topping => `
    <tr>
      <td><strong>${escapeHtml(topping.name)}</strong></td><td class="text-right">${formatVnd(topping.price)}</td>
      <td><span class="${topping.active ? 'pill-on' : 'pill-off'}">${topping.active ? 'Đang bán' : 'Tạm ẩn'}</span></td>
      <td style="white-space:nowrap"><button class="btn btn-outline btn-sm" onclick="editTopping(${topping.id})">Sửa</button>
      <button class="btn btn-outline btn-sm" onclick="toggleTopping(${topping.id}, ${!topping.active})">${topping.active ? 'Ẩn' : 'Mở'}</button></td>
    </tr>`
  ).join('') || '<tr><td colspan="4" style="color:#6b7280">Chưa có topping nào</td></tr>';
}

function editSize(id) {
  const size = stSizes.find(item => item.id === id);
  if (!size) return;
  document.getElementById('sizeId').value = size.id;
  document.getElementById('sizeName').value = size.name;
  document.getElementById('sizePrice').value = Number(size.price);
  document.getElementById('sizeOrder').value = size.sortOrder;
  document.getElementById('sizeSaveBtn').textContent = 'Lưu';
  document.getElementById('sizeCancelBtn').classList.remove('hidden');
}

function editTopping(id) {
  const topping = stToppings.find(item => item.id === id);
  if (!topping) return;
  document.getElementById('toppingId').value = topping.id;
  document.getElementById('toppingName').value = topping.name;
  document.getElementById('toppingPrice').value = Number(topping.price);
  document.getElementById('toppingSaveBtn').textContent = 'Lưu';
  document.getElementById('toppingCancelBtn').classList.remove('hidden');
}

async function toggleSize(id, active) {
  try {
    await apiFetch(`/api/drink-sizes/${id}`, { method: 'PATCH', body: JSON.stringify({ active }) });
    showToast(active ? 'Đã mở lại size' : 'Đã tạm ẩn size');
    await loadDrinkSizes();
  } catch (err) { showToast(err.message, 'err'); }
}

async function toggleTopping(id, active) {
  try {
    await apiFetch(`/api/toppings/${id}`, { method: 'PATCH', body: JSON.stringify({ active }) });
    showToast(active ? 'Đã mở lại topping' : 'Đã tạm ẩn topping');
    await loadToppings();
  } catch (err) { showToast(err.message, 'err'); }
}

document.getElementById('sizeDrinkSelect').onchange = () => { resetSizeForm(); loadDrinkSizes(); };
document.getElementById('sizeForm').onsubmit = async event => {
  event.preventDefault();
  const id = document.getElementById('sizeId').value;
  const body = {
    name: document.getElementById('sizeName').value.trim(),
    price: Number(document.getElementById('sizePrice').value),
    sortOrder: Number(document.getElementById('sizeOrder').value || 0)
  };
  if (!id) body.drinkId = Number(document.getElementById('sizeDrinkSelect').value);
  try {
    await apiFetch(id ? `/api/drink-sizes/${id}` : '/api/drink-sizes', { method: id ? 'PATCH' : 'POST', body: JSON.stringify(body) });
    showToast(id ? 'Đã cập nhật size' : 'Đã thêm size');
    resetSizeForm();
    await loadDrinkSizes();
  } catch (err) { showToast(err.message, 'err'); }
};

document.getElementById('toppingForm').onsubmit = async event => {
  event.preventDefault();
  const id = document.getElementById('toppingId').value;
  const body = { name: document.getElementById('toppingName').value.trim(), price: Number(document.getElementById('toppingPrice').value) };
  try {
    await apiFetch(id ? `/api/toppings/${id}` : '/api/toppings', { method: id ? 'PATCH' : 'POST', body: JSON.stringify(body) });
    showToast(id ? 'Đã cập nhật topping' : 'Đã thêm topping');
    resetToppingForm();
    await loadToppings();
  } catch (err) { showToast(err.message, 'err'); }
};
