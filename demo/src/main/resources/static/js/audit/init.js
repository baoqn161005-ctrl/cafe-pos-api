const user = requireAuth();
let auditPage = 0;
let auditTotalPages = 0;
let auditRows = [];

function showAuditErr(message) {
  const element = document.getElementById('auditErr');
  if (!message) {
    element.classList.add('hidden');
    return;
  }
  element.textContent = message;
  element.classList.remove('hidden');
}

function prettyJson(raw) {
  if (!raw) return '(không có)';
  try { return JSON.stringify(JSON.parse(raw), null, 2); } catch { return raw; }
}

function openAuditDetail(id) {
  const row = auditRows.find(item => item.id === id);
  if (!row) return;
  const meta = auditActionMeta(row.action);
  document.getElementById('detailTitle').textContent = `${meta.label} — ${row.entityLabel || ''}`;
  document.getElementById('detailMeta').textContent =
    `${formatDateTimeVN(row.createdAt)} · Người thao tác: ${row.actorName || row.actorUsername || 'Hệ thống'} · ${row.summary}`;
  document.getElementById('detailOld').textContent = prettyJson(row.oldValue);
  document.getElementById('detailNew').textContent = prettyJson(row.newValue);
  document.getElementById('auditDetailModal').classList.remove('hidden');
}

async function loadActorsFilter() {
  const users = await apiFetch('/api/users');
  const select = document.getElementById('auditActor');
  select.innerHTML = '<option value="">Tất cả người thao tác</option>' +
    users.map(item => `<option value="${item.id}">${escapeHtml(item.fullName)} (${escapeHtml(item.username)})</option>`).join('');
}

async function loadAuditLogs(page = 0) {
  auditPage = page;
  showAuditErr('');
  const params = new URLSearchParams({ page: String(auditPage), size: '30' });
  const from = document.getElementById('auditFrom').value;
  const to = document.getElementById('auditTo').value;
  const actorId = document.getElementById('auditActor').value;
  const action = document.getElementById('auditAction').value;
  const keyword = document.getElementById('auditKeyword').value.trim();
  if (from) params.set('from', from);
  if (to) params.set('to', to);
  if (actorId) params.set('actorId', actorId);
  if (action) params.set('action', action);
  if (keyword) params.set('q', keyword);

  try {
    const response = await apiFetch(`/api/audit-logs?${params.toString()}`);
    auditRows = response.content || [];
    auditTotalPages = response.totalPages || 0;
    document.getElementById('auditSummary').textContent = `Tìm thấy ${response.totalElements} bản ghi nhật ký`;
    document.getElementById('auditBody').innerHTML = auditRows.map(row => {
      const meta = auditActionMeta(row.action);
      const entity = row.entityLabel || `${row.entityType} #${row.entityId ?? ''}`;
      return `<tr>
        <td style="white-space:nowrap">${escapeHtml(formatDateTimeVN(row.createdAt))}</td>
        <td><strong>${escapeHtml(row.actorName || row.actorUsername || 'Hệ thống')}</strong><div style="font-size:11px;color:#6b7280">${escapeHtml(row.actorUsername || '')}</div></td>
        <td><span class="action-pill ${meta.cls}">${escapeHtml(meta.label)}</span></td>
        <td>${escapeHtml(entity)}</td><td>${escapeHtml(row.summary)}</td>
        <td><button class="btn btn-outline btn-sm" onclick="openAuditDetail(${row.id})">Chi tiết</button></td>
      </tr>`;
    }).join('') || '<tr><td colspan="6" style="color:#6b7280">Chưa có nhật ký phù hợp bộ lọc</td></tr>';
    document.getElementById('auditPageInfo').textContent =
      `Trang ${auditTotalPages === 0 ? 0 : response.page + 1} / ${auditTotalPages}`;
    document.getElementById('auditPrevBtn').disabled = response.page <= 0;
    document.getElementById('auditNextBtn').disabled = response.page + 1 >= auditTotalPages;
  } catch (error) {
    showAuditErr(error.message);
  }
}

function resetAuditFilters() {
  document.getElementById('auditFrom').value = '';
  document.getElementById('auditTo').value = '';
  document.getElementById('auditActor').value = '';
  document.getElementById('auditAction').value = '';
  document.getElementById('auditKeyword').value = '';
  loadAuditLogs(0);
}

if (user) {
  document.getElementById('userBadge').textContent = `${user.fullName} (${user.role})`;
  if (user.role !== 'ADMIN') {
    document.getElementById('deniedBox').classList.remove('hidden');
  } else {
    document.getElementById('adminWrap').classList.remove('hidden');
    document.getElementById('auditApplyBtn').onclick = () => loadAuditLogs(0);
    document.getElementById('auditResetBtn').onclick = resetAuditFilters;
    document.getElementById('auditPrevBtn').onclick = () => { if (auditPage > 0) loadAuditLogs(auditPage - 1); };
    document.getElementById('auditNextBtn').onclick = () => {
      if (auditPage + 1 < auditTotalPages) loadAuditLogs(auditPage + 1);
    };
    document.getElementById('detailCloseBtn').onclick = () =>
      document.getElementById('auditDetailModal').classList.add('hidden');
    loadActorsFilter().then(() => loadAuditLogs(0)).catch(error => showAuditErr(error.message));
  }
}
