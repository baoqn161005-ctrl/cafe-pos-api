    function resetCatForm() {
      document.getElementById('catId').value = '';
      document.getElementById('catName').value = '';
      document.getElementById('catOrder').value = '1';
      document.getElementById('catSaveBtn').textContent = 'Thêm';
      document.getElementById('catCancelBtn').classList.add('hidden');
    }

    function editCat(id) {
      const c = categories.find(x => x.id === id);
      if (!c) return;
      document.getElementById('catId').value = c.id;
      document.getElementById('catName').value = c.name;
      document.getElementById('catOrder').value = c.sortOrder ?? 0;
      document.getElementById('catSaveBtn').textContent = 'Lưu';
      document.getElementById('catCancelBtn').classList.remove('hidden');
    }


function bindCategoryEvents() {
    document.getElementById('catForm').onsubmit = async (e) => {
      e.preventDefault();
      const id = document.getElementById('catId').value;
      const body = {
        name: document.getElementById('catName').value.trim(),
        sortOrder: Number(document.getElementById('catOrder').value || 0)
      };
      try {
        await apiFetch(id ? `/api/categories/${id}` : '/api/categories', {
          method: id ? 'PATCH' : 'POST',
          body: JSON.stringify(body)
        });
        showToast(id ? 'Đã cập nhật nhóm món' : 'Đã thêm nhóm món');
        resetCatForm();
        await loadData();
      } catch (err) {
        showToast(err.message, 'err');
      }
    };

    async function toggleCat(id, active) {
      try {
        await apiFetch(`/api/categories/${id}`, { method: 'PATCH', body: JSON.stringify({ active }) });
        showToast(active ? 'Đã hiện lại nhóm món' : 'Đã ẩn nhóm món');
        await loadData();
      } catch (err) { showToast(err.message, 'err'); }
    }

}
