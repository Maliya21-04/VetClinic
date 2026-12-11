const API = '/api/v1';

const Auth = {
    save(data) {
        localStorage.setItem('token', data.token);
        localStorage.setItem('login', data.login);
        localStorage.setItem('role', data.role);
    },
    token() { return localStorage.getItem('token'); },
    role() { return localStorage.getItem('role'); },
    logout() {
        localStorage.clear();
        location.href = 'login.html';
    },
    requireLogin() {
        if (!Auth.token()) location.href = 'login.html';
    }
};

function showToast(message, type = 'error') {
    const toast = document.createElement('div');
    toast.className = 'toast toast-' + type;
    toast.textContent = message;
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 4000);
}

async function api(path, options = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (Auth.token()) headers['Authorization'] = 'Bearer ' + Auth.token();

    let response;
    try {
        response = await fetch(API + path, { ...options, headers });
    } catch (e) {
        showToast('Нет связи с сервером. Попробуйте позже.');
        throw new Error('Нет связи с сервером');
    }

    if (response.status === 401 && !path.startsWith('/auth/')) {
        Auth.logout();
        throw new Error('Сессия истекла. Войдите заново.');
    }
    if (response.status >= 500) {
        location.href = 'error.html';
        throw new Error('Ошибка сервера');
    }

    let body = null;
    const text = await response.text();
    if (text) {
        try { body = JSON.parse(text); } catch (e) { body = null; }
    }

    if (!response.ok) {
        const message = (body && body.message)
            || (response.status === 403 ? 'Недостаточно прав для этого действия' : 'Произошла ошибка');
        throw new Error(message);
    }
    return body;
}