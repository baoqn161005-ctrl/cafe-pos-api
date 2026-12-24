if (getToken() && getUser()) window.location.href = '/pos.html';

    document.getElementById('loginForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const errBox = document.getElementById('err');
      const btn = document.getElementById('submitBtn');
      errBox.classList.add('hidden');
      btn.disabled = true;

      try {
        const auth = await apiFetch('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({
            username: document.getElementById('username').value,
            password: document.getElementById('password').value
          })
        });
        saveSession(auth);
        window.location.href = '/pos.html';
      } catch (err) {
        errBox.textContent = err.message;
        errBox.classList.remove('hidden');
      } finally {
        btn.disabled = false;
      }
    });
