const API = '/api/v1';

function goError(code) {
    location.href = '/error.html?code=' + code;
}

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

    let res;
    try {
        res = await fetch(API + path, {
            ...options,
            headers: { ...headers, ...(options.headers || {}) }
        });
    } catch (e) {
        goError('offline');
        throw new Error('Нет связи с сервером');
    }

    if (res.status === 403 || res.status >= 500) {
        goError(res.status);
        throw new Error('Ошибка ' + res.status);
    }

    if (res.status === 401 && Auth.token()) {
        Auth.logout();
        throw new Error('Необходимо войти в систему');
    }

    let body = null;
    const text = await res.text();
    if (text) {
        try { body = JSON.parse(text); } catch (e) { body = null; }
    }

    if (!res.ok) {
        const message = (body && body.message) || 'Произошла ошибка';
        throw new Error(message);
    }
    return body;
}