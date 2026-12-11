const errorBox = document.getElementById('form-error');

document.getElementById('login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    errorBox.textContent = '';

    const login = document.getElementById('login').value.trim();
    const password = document.getElementById('password').value;

    if (!login || !password) {
        errorBox.textContent = 'Введите логин и пароль';
        return;
    }

    try {
        const data = await api('/auth/login', {
            method: 'POST',
            body: JSON.stringify({ login, password })
        });
        Auth.save(data);
        location.href = 'profile.html';
    } catch (err) {
        errorBox.textContent = err.message;
    }
});