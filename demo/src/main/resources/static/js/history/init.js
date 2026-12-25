const user = requireAuth();
    const errBox = document.getElementById('err');

    function showError(msg) {
      if (!msg) { errBox.classList.add('hidden'); return; }
      errBox.textContent = msg;
      errBox.classList.remove('hidden');
    }

    document.getElementById('printBtn').onclick = () => window.print();
    document.getElementById('closeBtn').onclick = () => document.getElementById('reportModal').classList.add('hidden');

    bindHistoryList();

    bindAdminSummary();

    if (user) {
      document.getElementById('userBadge').textContent = `${user.fullName} (${user.role})`;
      if (user.role === 'ADMIN') {
        document.getElementById('adminSummary').classList.remove('hidden');
        document.getElementById('cashDiffHead').classList.remove('hidden');
        const today = new Date().toISOString().slice(0, 10);
        document.getElementById('fromDate').value = today;
        document.getElementById('toDate').value = today;
        document.getElementById('menuNavLink').classList.remove('hidden');
        document.getElementById('reportsNavLink').classList.remove('hidden');
        document.getElementById('usersNavLink').classList.remove('hidden');
        document.getElementById('auditNavLink').classList.remove('hidden');
      }
      loadShifts();
    }
