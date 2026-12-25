let drinkSizesByDrinkId = {};
let activeToppings = [];
let pickerState = { drink: null, sizeId: null, toppingIds: [], quantity: 1, note: '' };

const PICKER_QUICK_NOTES = ['Ít đá', 'Ít đường', 'Không đá', 'Đá riêng'];

async function loadPickerCatalog() {
  const [sizes, toppings] = await Promise.all([
    apiFetch('/api/drink-sizes?activeOnly=true'),
    apiFetch('/api/toppings?activeOnly=true')
  ]);
  drinkSizesByDrinkId = {};
  (sizes || []).forEach(size => {
    const key = String(size.drinkId);
    if (!drinkSizesByDrinkId[key]) drinkSizesByDrinkId[key] = [];
    drinkSizesByDrinkId[key].push(size);
  });
  activeToppings = toppings || [];
}

function buildCartLineKey(drinkId, sizeId, toppingIds, note) {
  const sortedTop = [...(toppingIds || [])].map(Number).sort((a, b) => a - b).join(',');
  return `${drinkId}|${sizeId ?? ''}|${sortedTop}|${String(note || '').trim().toLowerCase()}`;
}

function handleDrinkClick(drinkId) {
  if (!canOperateShift()) {
    showToast('Vui lòng mở ca trước khi bấm món', 'warn');
    return;
  }
  const drink = drinks.find(item => item.id === drinkId);
  if (!drink) return;

  const sizes = drinkSizesByDrinkId[String(drinkId)] || [];
  if (sizes.length === 0 && activeToppings.length === 0) {
    pushConfiguredCartItem({
      drinkId: drink.id, name: drink.name, sizeId: null, sizeName: null,
      unitPrice: Number(drink.price), toppingIds: [], toppings: [],
      toppingUnitTotal: 0, quantity: 1, note: ''
    });
    return;
  }

  pickerState = { drink, sizeId: sizes.length ? sizes[0].id : null, toppingIds: [], quantity: 1, note: '' };
  renderDrinkPickerModal();
  document.getElementById('drinkPickerModal').classList.remove('hidden');
}

function renderDrinkPickerModal() {
  const drink = pickerState.drink;
  const sizes = drinkSizesByDrinkId[String(drink.id)] || [];
  document.getElementById('pickerDrinkTitle').textContent = drink.name;

  const sizeWrap = document.getElementById('pickerSizeSection');
  sizeWrap.classList.toggle('hidden', sizes.length === 0);
  if (sizes.length) {
    document.getElementById('pickerSizeGrid').innerHTML = sizes.map(size => `
      <button type="button" class="picker-option ${Number(pickerState.sizeId) === Number(size.id) ? 'active' : ''}"
              onclick="selectPickerSize(${size.id})">
        <strong>Size ${escapeHtml(size.name)}</strong>
        <span style="color:#0f766e">${formatVnd(size.price)}</span>
      </button>
    `).join('');
  }

  const topWrap = document.getElementById('pickerToppingSection');
  topWrap.classList.toggle('hidden', activeToppings.length === 0);
  if (activeToppings.length) {
    document.getElementById('pickerToppingList').innerHTML = activeToppings.map(topping => {
      const checked = pickerState.toppingIds.includes(Number(topping.id));
      return `<label class="picker-topping-row">
        <span><input type="checkbox" ${checked ? 'checked' : ''} onchange="togglePickerTopping(${topping.id})">${escapeHtml(topping.name)}</span>
        <strong>+${formatVnd(topping.price)}</strong>
      </label>`;
    }).join('');
  }

  const activeParts = (pickerState.note || '').split(',').map(part => part.trim());
  document.getElementById('pickerQuickNotes').innerHTML = PICKER_QUICK_NOTES.map(tag =>
    `<button type="button" class="note-chip ${activeParts.includes(tag) ? 'active' : ''}" onclick="togglePickerNote('${tag}')">${tag}</button>`
  ).join('');
  document.getElementById('pickerNoteInput').value = pickerState.note;
  document.getElementById('pickerQty').textContent = pickerState.quantity;
  updatePickerTotalPreview();
}

function selectPickerSize(sizeId) { pickerState.sizeId = sizeId; renderDrinkPickerModal(); }

function togglePickerTopping(toppingId) {
  const id = Number(toppingId);
  const pos = pickerState.toppingIds.indexOf(id);
  if (pos >= 0) pickerState.toppingIds.splice(pos, 1);
  else pickerState.toppingIds.push(id);
  updatePickerTotalPreview();
}

function togglePickerNote(tag) {
  const parts = (pickerState.note || '').split(',').map(part => part.trim()).filter(Boolean);
  const pos = parts.indexOf(tag);
  if (pos >= 0) parts.splice(pos, 1); else parts.push(tag);
  pickerState.note = parts.join(', ');
  renderDrinkPickerModal();
}

function changePickerQty(delta) {
  pickerState.quantity = Math.max(1, pickerState.quantity + delta);
  document.getElementById('pickerQty').textContent = pickerState.quantity;
  updatePickerTotalPreview();
}

function getPickerUnitTotals() {
  const sizes = drinkSizesByDrinkId[String(pickerState.drink.id)] || [];
  const chosenSize = sizes.find(size => Number(size.id) === Number(pickerState.sizeId)) || null;
  const basePrice = chosenSize ? Number(chosenSize.price) : Number(pickerState.drink.price);
  const toppings = activeToppings.filter(t => pickerState.toppingIds.includes(Number(t.id)))
    .map(t => ({ id: t.id, name: t.name, price: Number(t.price) }));
  const toppingUnitTotal = toppings.reduce((sum, topping) => sum + topping.price, 0);
  return { chosenSize, basePrice, toppings, toppingUnitTotal };
}

function updatePickerTotalPreview() {
  const { basePrice, toppingUnitTotal } = getPickerUnitTotals();
  document.getElementById('pickerLineTotal').textContent = formatVnd((basePrice + toppingUnitTotal) * pickerState.quantity);
}

function confirmDrinkPicker() {
  const sizes = drinkSizesByDrinkId[String(pickerState.drink.id)] || [];
  if (sizes.length && !pickerState.sizeId) {
    showToast('Vui lòng chọn size cho món này', 'warn');
    return;
  }
  const { chosenSize, basePrice, toppings, toppingUnitTotal } = getPickerUnitTotals();
  const note = document.getElementById('pickerNoteInput').value.trim();
  pushConfiguredCartItem({
    drinkId: pickerState.drink.id, name: pickerState.drink.name,
    sizeId: chosenSize ? chosenSize.id : null, sizeName: chosenSize ? chosenSize.name : null,
    unitPrice: basePrice, toppingIds: toppings.map(t => Number(t.id)).sort((a, b) => a - b),
    toppings, toppingUnitTotal, quantity: pickerState.quantity, note
  });
  document.getElementById('drinkPickerModal').classList.add('hidden');
}

function pushConfiguredCartItem(newItem) {
  const lineKey = buildCartLineKey(newItem.drinkId, newItem.sizeId, newItem.toppingIds, newItem.note);
  const found = cart.find(item => buildCartLineKey(item.drinkId, item.sizeId ?? null, item.toppingIds || [], item.note) === lineKey);
  if (found) found.quantity += newItem.quantity;
  else cart.push({ ...newItem, price: Number(newItem.unitPrice) + Number(newItem.toppingUnitTotal) });
  resetCheckoutState();
  renderCart();
}

function bindDrinkPickerEvents() {
  document.getElementById('pickerCancelBtn').onclick = () => document.getElementById('drinkPickerModal').classList.add('hidden');
  document.getElementById('pickerConfirmBtn').onclick = confirmDrinkPicker;
  document.getElementById('pickerNoteInput').addEventListener('input', event => { pickerState.note = event.target.value; });
}

bindDrinkPickerEvents();
