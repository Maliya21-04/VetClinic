const errorBox = document.getElementById('form-error');

document.getElementById('register-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    errorBox.textContent = '';

    const value = (id) => document.getElementById(id).value.trim();
    const name = value('name');
    const surname = value('surname');
    const login = value('login');
    const email = value('email');
    const password = document.getElementById('password').value;
    const password2 = document.getElementById('password2').value;

    if (!name || !surname || !login || !email || !password) {
        errorBox.textContent = 'Заполните все поля';
        return;
    }
    if (login.length < 3) {
        errorBox.textContent = 'Логин должен быть не короче 3 символов';
        return;
    }
    if (password.length < 8) {
        errorBox.textContent = 'Пароль должен быть не короче 8 символов';
        return;
    }
    if (password !== password2) {
        errorBox.textContent = 'Пароли не совпадают';
        return;
    }

    try {
        const data = await api('/auth/register', {
            method: 'POST',
            body: JSON.stringify({ login, password, email, name, surname })
        });
        Auth.save(data);
        location.href = 'profile.html';
    } catch (err) {
        errorBox.textContent = err.message;
    }
});