renderSidebar('users');

const byId = (id) => document.getElementById(id);
const ROLE_CLASS = {
    SUPERADMIN: 'role-admin',
    ADMIN: 'role-admin',
    VET: 'role-doctor',
    USER: 'role-user'
};

let users = [];
let selectedId = null;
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
    const role = byId('role-filter').value;
    if (search) params.set('search', search);
    if (role) params.set('role', role);

    try {
        const data = await api('/users?' + params.toString());
        users = data.response;
        if (!users.some((u) => u.id === selectedId)) selectedId = null;
        renderTable(data.totalCount);
    } catch (err) {
        showToast(err.message);
    }
}

function renderTable(total) {
    const body = byId('users-body');
    if (!users.length) {
        body.innerHTML = '<tr><td colspan="4">Ничего не найдено</td></tr>';
    } else {
        body.innerHTML = users.map((u) => `
            <tr data-id="${u.id}" class="${u.id === selectedId ? 'active-row' : ''}">
                <td><strong>${esc(u.name)} ${esc(u.surname)}</strong></td>
                <td>${esc(u.login)}</td>
                <td>${formatDate(u.birth_date)}</td>
                <td><span class="role-badge ${ROLE_CLASS[u.role] || ''}">${ROLE_LABELS[u.role] || ''}</span></td>
            </tr>`).join('');
    }
    byId('table-count').textContent = 'Найдено: ' + total;
}

byId('users-body').addEventListener('click', (e) => {
    const row = e.target.closest('tr[data-id]');
    if (!row) return;
    selectedId = Number(row.dataset.id);
    document.querySelectorAll('#users-body tr').forEach((r) => r.classList.remove('active-row'));
    row.classList.add('active-row');
});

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
byId('role-filter').addEventListener('change', loadUsers);

function openDialog(user) {
    editingId = user ? user.id : null;
    byId('dialog-title').textContent = user ? 'Изменение пользователя' : 'Новый пользователь';
    byId('dialog-error').textContent = '';

    byId('login-group').classList.toggle('hidden', !!user);
    byId('password-group').classList.toggle('hidden', !!user);

    byId('f-name').value = user ? user.name : '';
    byId('f-surname').value = user ? user.surname : '';
    byId('f-login').value = '';
    byId('f-password').value = '';
    byId('f-email').value = user ? user.email : '';
    byId('f-role').value = user ? user.role : 'USER';
    byId('f-birth').value = user && user.birth_date ? user.birth_date : '';
    byId('f-gender').value = user && user.gender ? user.gender : '';
    byId('f-phone').value = user && user.phone ? user.phone : '';

    byId('user-dialog').classList.add('open');
}

function closeDialog() {
    byId('user-dialog').classList.remove('open');
}

function selectedUser() {
    const user = users.find((u) => u.id === selectedId);
    if (!user) showToast('Сначала выберите пользователя в таблице');
    return user;
}

byId('btn-add').addEventListener('click', () => openDialog(null));
byId('btn-edit').addEventListener('click', () => {
    const user = selectedUser();
    if (user) openDialog(user);
});
byId('dialog-cancel').addEventListener('click', closeDialog);
byId('user-dialog').addEventListener('click', (e) => {
    if (e.target.id === 'user-dialog') closeDialog();
});

byId('user-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errorBox = byId('dialog-error');
    errorBox.textContent = '';

    const v = (id) => byId(id).value.trim();
    const common = {
        name: v('f-name'),
        surname: v('f-surname'),
        email: v('f-email'),
        phone: v('f-phone') || null,
        birth_date: byId('f-birth').value || null,
        gender: byId('f-gender').value || null
    };

    if (!common.name || !common.surname || !common.email) {
        errorBox.textContent = 'Имя, фамилия и почта обязательны';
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
            if (password.length < 8) {
                errorBox.textContent = 'Пароль должен быть не короче 8 символов';
                return;
            }
            await api('/users', {
                method: 'POST',
                body: JSON.stringify({ ...common, login, password, role: byId('f-role').value })
            });
            showToast('Пользователь добавлен', 'success');
        } else {
            const current = users.find((u) => u.id === editingId);
            await api('/users/' + editingId, { method: 'PUT', body: JSON.stringify(common) });
            const newRole = byId('f-role').value;
            if (current && current.role !== newRole) {
                await api('/users/' + editingId + '/role', {
                    method: 'PATCH',
                    body: JSON.stringify({ role: newRole })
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
        selectedId = null;
        showToast('Пользователь удалён', 'success');
        loadUsers();
    } catch (err) {
        showToast(err.message);
    }
});

loadUsers();