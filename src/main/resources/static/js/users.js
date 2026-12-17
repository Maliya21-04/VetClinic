renderSidebar('users');

const byId = (id) => document.getElementById(id);
const ROLE_CLASS = {
    SUPERADMIN: 'role-admin',
    ADMIN: 'role-admin',
    VET: 'role-doctor',
    USER: 'role-user'
};

let users = [];
let selectedIndex = null;
let editingId = null;
let sortBy = 'id';
let direction = 'asc';

function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, (c) => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
}

function formatDate(iso) {
    if (!iso) return '—';
    const [y, m, d] = iso.split('-');
    return `${d}.${m}.${y}`;
}

async function loadUsers() {
    const params = new URLSearchParams({ sortBy, direction });
    const search = byId('search').value.trim();
    if (search) params.set('search', search);

    try {
        const data = await api('/users?' + params.toString());
        users = data.response;
        selectedIndex = null;
        renderTable(data.totalCount)
    } catch (err) {
        showToast(err.message);
    }
}

document.querySelectorAll('th[data-sort]').forEach((th) => {
    th.addEventListener('click', () => {
        const field = th.dataset.sort;
        direction = (sortBy === field && direction === 'asc') ? 'desc' : 'asc';
        sortBy = field;
        loadUsers();
    });
});

let searchTimer;
byId('search').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(loadUsers, 300);
});

function openDialog(user) {
    editingId = user ? user.id : null;
    byId('dialog-title').textContent = user ? 'Изменить пользователя' : 'Добавить пользователя';
    byId('dialog-subtitle').textContent = user
        ? 'Измените имя, фамилию или роль.'
        : 'Создайте учётную запись и назначьте роль.';
    byId('dialog-error').textContent = '';

    byId('login-group').classList.toggle('hidden', !!user);
    byId('password-group').classList.toggle('hidden', !!user);

    byId('f-name').value = user ? user.name : '';
    byId('f-surname').value = user ? user.surname : '';
    byId('f-login').value = '';
    byId('f-password').value = '';

    const role = user ? user.role : 'USER';
    document.querySelectorAll('input[name="role"]').forEach((r) => {
        r.checked = r.value === role;
    });

    byId('user-dialog').classList.add('active');
}

function closeDialog() {
    byId('user-dialog').classList.remove('active');
}

function renderTable(total) {
    const body = byId('users-body');
    if (!users.length) {
        body.innerHTML = '<tr><td colspan="4">Ничего не найдено</td></tr>';
    } else {
        body.innerHTML = users.map((u, i) => `
            <tr data-index="${i}" class="${i === selectedIndex ? 'active-row' : ''}">
                <td><strong>${esc(u.name)} ${esc(u.surname)}</strong></td>
                <td>${esc(u.login)}</td>
                <td>${formatDate(u.birth_date)}</td>
                <td><span class="role-badge ${ROLE_CLASS[u.role] || ''}">${ROLE_LABELS[u.role] || ''}</span></td>
            </tr>`).join('');
    }
    byId('table-count').textContent = 'Найдено: ' + total;
}

byId('users-body').addEventListener('click', (e) => {
    const row = e.target.closest('tr[data-index]');
    if (!row) return;
    selectedIndex = Number(row.dataset.index);
    document.querySelectorAll('#users-body tr').forEach((r) => r.classList.remove('active-row'));
    row.classList.add('active-row');
});

function selectedUser() {
    const user = selectedIndex === null ? null : users[selectedIndex];
    if (!user) showToast('Сначала выберите пользователя в таблице');
    return user;
}

byId('btn-add').addEventListener('click', () => openDialog(null));
byId('btn-edit').addEventListener('click', () => {
    const user = selectedUser();
    if (user) openDialog(user);
});
byId('dialog-cancel').addEventListener('click', closeDialog);
byId('modal-close-x').addEventListener('click', closeDialog);
byId('user-dialog').addEventListener('click', (e) => {
    if (e.target.id === 'user-dialog') closeDialog();
});

byId('user-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errorBox = byId('dialog-error');
    errorBox.textContent = '';

    const v = (id) => byId(id).value.trim();
    const name = v('f-name');
    const surname = v('f-surname');
    const checked = document.querySelector('input[name="role"]:checked');
    const role = checked ? checked.value : null;

    if (!name || !surname) {
        errorBox.textContent = 'Укажите имя и фамилию';
        return;
    }

    try {
        if (editingId === null) {
            const login = v('f-login');
            const password = byId('f-password').value;
            if (login.length < 3) {
                errorBox.textContent = 'Логин должен быть не короче 3 символов';
                return;
            }
            if (password.length < 6) {
                errorBox.textContent = 'Пароль должен быть не короче 6 символов';
                return;
            }
            if (!role) {
                errorBox.textContent = 'Выберите роль';
                return;
            }
            await api('/users', {
                method: 'POST',
                body: JSON.stringify({ name, surname, login, password, role })
            });
            showToast('Пользователь добавлен', 'success');
        } else {
            const current = users.find((u) => u.id === editingId);
            await api('/users/' + editingId, {
                method: 'PUT',
                body: JSON.stringify({ name, surname })
            });
            if (role && current && current.role !== role) {
                await api('/users/' + editingId + '/role', {
                    method: 'PATCH',
                    body: JSON.stringify({ role })
                });
            }
            showToast('Изменения сохранены', 'success');
        }
        closeDialog();
        loadUsers();
    } catch (err) {
        errorBox.textContent = err.message;
    }
});

byId('btn-delete').addEventListener('click', async () => {
    const user = selectedUser();
    if (!user) return;
    if (!confirm(`Удалить пользователя ${user.name} ${user.surname}?`)) return;

    try {
        await api('/users/' + user.id, { method: 'DELETE' });
        selectedIndex = null;
        showToast('Пользователь удалён', 'success');
        loadUsers();
    } catch (err) {
        showToast(err.message);
    }
});

loadUsers();