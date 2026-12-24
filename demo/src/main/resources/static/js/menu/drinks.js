    function resetDrinkForm() {
      document.getElementById('drinkId').value = '';
      document.getElementById('drinkName').value = '';
      document.getElementById('drinkPrice').value = '';
      document.getElementById('drinkSaveBtn').textContent = 'Thêm';
      document.getElementById('drinkCancelBtn').classList.add('hidden');
    }

    function editDrink(id) {
      const d = drinks.find(x => x.id === id);
      if (!d) return;
      document.getElementById('drinkId').value = d.id;
      document.getElementById('drinkCat').value = d.categoryId;
      document.getElementById('drinkName').value = d.name;
      document.getElementById('drinkPrice').value = Number(d.price);
      document.getElementById('drinkSaveBtn').textContent = 'Lưu';
      document.getElementById('drinkCancelBtn').classList.remove('hidden');
    }


function bindDrinkEvents() {
    document.getElementById('drinkForm').onsubmit = async (e) => {
      e.preventDefault();
      const id = document.getElementById('drinkId').value;
      const body = {
        categoryId: Number(document.getElementById('drinkCat').value),
        name: document.getElementById('drinkName').value.trim(),
        price: Number(document.getElementById('drinkPrice').value)
      };
      try {
        await apiFetch(id ? `/api/drinks/${id}` : '/api/drinks', {
          method: id ? 'PATCH' : 'POST',
          body: JSON.stringify(body)
        });
        showToast(id ? 'Đã cập nhật món' : 'Đã thêm món mới');
        resetDrinkForm();
        await loadData();
      } catch (err) {
        showToast(err.message, 'err');
      }
    };

    async function toggleDrink(id, active) {
      try {
        await apiFetch(`/api/drinks/${id}`, { method: 'PATCH', body: JSON.stringify({ active }) });
        showToast(active ? 'Đã mở bán lại' : 'Đã tạm ẩn món');
        await loadData();
      } catch (err) { showToast(err.message, 'err'); }
    }

}
