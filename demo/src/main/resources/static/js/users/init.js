const user = requireAuth();
let managedUsers = [];

function showUsersErr(message) {
  const element = document.getElementById('usersErr');
  if (!message) { element.classList.add('hidden'); return; }
  element.textContent = message;
  element.classList.remove('hidden');
}

function syncShiftVisibility(roleSelectId, wrapId) {
  document.getElementById(wrapId).classList.toggle('hidden', document.getElementById(roleSelectId).value === 'ADMIN');
}

async function loadUsers() {
  showUsersErr('');
  try {
    managedUsers = await apiFetch('/api/users');
    document.getElementById('usersBody').innerHTML = managedUsers.map(item => {
      const isSelf = item.username === user.username;
      const shift = item.role === 'ADMIN' ? '—' : shiftLabel(item.defaultShiftType);
      return `<tr>
        <td><strong>${escapeHtml(item.username)}</strong>${isSelf ? ' <span class="action-pill ok">Bạn</span>' : ''}</td>
        <td>${escapeHtml(item.fullName)}</td>
        <td><span class="action-pill ${item.role === 'ADMIN' ? 'warn' : ''}">${escapeHtml(item.role)}</span></td>
        <td>${escapeHtml(shift)}</td>
        <td><span class="${item.active ? 'pill-on' : 'pill-off'}">${item.active ? 'Hoạt động' : 'Đã khóa'}</span></td>
        <td><span class="jwt-ver">v${item.tokenVersion}</span></td>
        <td style="white-space:nowrap">
          <button class="btn btn-outline btn-sm" onclick="openEditUser(${item.id})">Sửa</button>
          <button class="btn btn-outline btn-sm" onclick="openResetPwd(${item.id})">Reset pass</button>
          ${isSelf ? '' : `<button class="btn btn-outline btn-sm" onclick="openToggleActive(${item.id}, ${!item.active})">${item.active ? 'Khóa' : 'Mở khóa'}</button>`}
        </td>
      </tr>`;
    }).join('');
  } catch (error) { showUsersErr(error.message); }
}

function openEditUser(id) {
  const target = managedUsers.find(item => item.id === id);
  if (!target) return;
  document.getElementById('editUserId').value = target.id;
  document.getElementById('editFullName').value = target.fullName;
  document.getElementById('editRole').value = target.role;
  document.getElementById('editShiftType').value = target.defaultShiftType || 'MORNING';
  syncShiftVisibility('editRole', 'editShiftWrap');
  document.getElementById('editUserModal').classList.remove('hidden');
}

function openResetPwd(id) {
  const target = managedUsers.find(item => item.id === id);
  if (!target) return;
  document.getElementById('resetPwdUserId').value = target.id;
  document.getElementById('resetPwdLabel').textContent =
    `Tài khoản: ${target.fullName} (${target.username}). Các phiên JWT cũ sẽ bị thu hồi ngay.`;
  document.getElementById('resetPwdInput').value = '';
  document.getElementById('resetPwdModal').classList.remove('hidden');
}

function openToggleActive(id, nextActive) {
  const target = managedUsers.find(item => item.id === id);
  if (!target) return;
  document.getElementById('lockUserId').value = target.id;
  document.getElementById('lockUserTargetActive').value = nextActive ? 'true' : 'false';
  document.getElementById('lockUserTitle').textContent = `${nextActive ? 'Mở khóa' : 'Khóa'} tài khoản ${target.username}`;
  document.getElementById('lockUserWarn').textContent = nextActive
    ? 'Sau khi mở khóa, nhân viên đăng nhập bằng mật khẩu hiện tại. Token cũ trước lúc khóa vẫn vô hiệu.'
    : 'Nhân viên sẽ bị văng khỏi app ngay lập tức ở lần gọi API kế tiếp.';
  document.getElementById('lockReasonInput').value = '';
  document.getElementById('lockUserModal').classList.remove('hidden');
}

function bindEvents() {
  document.getElementById('newRole').onchange = () => syncShiftVisibility('newRole', 'newShiftWrap');
  document.getElementById('editRole').onchange = () => syncShiftVisibility('editRole', 'editShiftWrap');
  document.getElementById('createUserForm').onsubmit = async event => {
    event.preventDefault();
    const role = document.getElementById('newRole').value;
    const body = {
      username: document.getElementById('newUsername').value.trim(),
      fullName: document.getElementById('newFullName').value.trim(),
      password: document.getElementById('newPassword').value,
      role,
      defaultShiftType: role === 'ADMIN' ? null : document.getElementById('newShiftType').value
    };
    try {
      await apiFetch('/api/users', { method: 'POST', body: JSON.stringify(body) });
      event.target.reset();
      syncShiftVisibility('newRole', 'newShiftWrap');
      showToast('Đã tạo tài khoản mới');
      await loadUsers();
    } catch (error) { showToast(error.message, 'err'); }
  };

  document.getElementById('editCancelBtn').onclick = () => document.getElementById('editUserModal').classList.add('hidden');
  document.getElementById('editSaveBtn').onclick = async () => {
    const id = document.getElementById('editUserId').value;
    const role = document.getElementById('editRole').value;
    const body = {
      fullName: document.getElementById('editFullName').value.trim(),
      role,
      defaultShiftType: role === 'ADMIN' ? null : document.getElementById('editShiftType').value
    };
    try {
      await apiFetch(`/api/users/${id}`, { method: 'PATCH', body: JSON.stringify(body) });
      document.getElementById('editUserModal').classList.add('hidden');
      showToast('Đã cập nhật tài khoản');
      await loadUsers();
    } catch (error) { showToast(error.message, 'err'); }
  };

  document.getElementById('resetPwdCancelBtn').onclick = () => document.getElementById('resetPwdModal').classList.add('hidden');
  document.getElementById('resetPwdConfirmBtn').onclick = async () => {
    const id = document.getElementById('resetPwdUserId').value;
    const newPassword = document.getElementById('resetPwdInput').value;
    try {
      await apiFetch(`/api/users/${id}/reset-password`, { method: 'POST', body: JSON.stringify({ newPassword }) });
      document.getElementById('resetPwdModal').classList.add('hidden');
      showToast('Đã reset mật khẩu và thu hồi JWT cũ');
      await loadUsers();
    } catch (error) { showToast(error.message, 'err'); }
  };

  document.getElementById('lockCancelBtn').onclick = () => document.getElementById('lockUserModal').classList.add('hidden');
  document.getElementById('lockConfirmBtn').onclick = async () => {
    const id = document.getElementById('lockUserId').value;
    const active = document.getElementById('lockUserTargetActive').value === 'true';
    const reason = document.getElementById('lockReasonInput').value.trim();
    try {
      await apiFetch(`/api/users/${id}/active`, {
        method: 'PATCH', body: JSON.stringify({ active, reason: reason || null })
      });
      document.getElementById('lockUserModal').classList.add('hidden');
      showToast(active ? 'Đã mở khóa tài khoản' : 'Đã khóa tài khoản và thu hồi JWT cũ');
      await loadUsers();
    } catch (error) { showToast(error.message, 'err'); }
  };
}

if (user) {
  document.getElementById('userBadge').textContent = `${user.fullName} (${user.role})`;
  if (user.role !== 'ADMIN') {
    document.getElementById('deniedBox').classList.remove('hidden');
  } else {
    document.getElementById('adminWrap').classList.remove('hidden');
    bindEvents();
    syncShiftVisibility('newRole', 'newShiftWrap');
    loadUsers();
  }
}
