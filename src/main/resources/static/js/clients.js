renderSidebar('clients');

const byId = (id) => document.getElementById(id);

let clients = [];
let selectedIndex = null;
let editingId = null;
let sortBy = 'name';
let direction = 'asc';

async function loadClients() {
    const params = new URLSearchParams({ sortBy, direction });
    const search = byId('search').value.trim();
    if (search) params.set('search', search);
    try {
        const data = await api('/clients?' + params.toString());
        clients = data.response;
        selectedIndex = null;
        renderTable(data.totalCount);
    } catch (err) {
        showToast(err.message);
    }
}

function renderTable(total) {
    const body = byId('clients-body');
    body.innerHTML = clients.length
        ? clients.map((c, i) => `
            <tr data-index="${i}" class="${i === selectedIndex ? 'active-row' : ''}">
                <td><strong>${esc(c.name)} ${esc(c.surname)}</strong></td>
                <td>${esc(c.login)}</td>
                <td>${esc(c.phone) || '—'}</td>
                <td>${esc(c.email) || '—'}</td>
            </tr>`).join('')
        : '<tr><td colspan="4">Ничего не найдено</td></tr>';
    byId('table-count').textContent = 'Найдено: ' + total;
}

byId('clients-body').addEventListener('click', (e) => {
    const row = e.target.closest('tr[data-index]');
    if (!row) return;
    selectedIndex = Number(row.dataset.index);
    document.querySelectorAll('#clients-body tr').forEach((r) => r.classList.remove('active-row'));
    row.classList.add('active-row');
});

document.querySelectorAll('th[data-sort]').forEach((th) => {
    th.addEventListener('click', () => {
        const field = th.dataset.sort;
        direction = (sortBy === field && direction === 'asc') ? 'desc' : 'asc';
        sortBy = field;
        loadClients();
    });
});

let searchTimer;
byId('search').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(loadClients, 300);
});

function openDialog(client) {
    editingId = client ? client.id : null;
    byId('dialog-title').textContent = client ? 'Изменить клиента' : 'Добавить клиента';
    byId('dialog-subtitle').textContent = client
        ? 'Измените контактные данные клиента.'
        : 'Создайте учетную запись клиента.';
    byId('dialog-error').textContent = '';
    byId('credentials').classList.toggle('hidden', !!client);

    byId('c-name').value = client ? client.name : '';
    byId('c-surname').value = client ? client.surname : '';
    byId('c-login').value = '';
    byId('c-password').value = '';
    byId('c-phone').value = client && client.phone ? client.phone : '';
    byId('c-email').value = client && client.email ? client.email : '';
    byId('client-dialog').classList.add('active');
}

function closeDialog() {
    byId('client-dialog').classList.remove('active');
}

function selectedClient() {
    const client = selectedIndex === null ? null : clients[selectedIndex];
    if (!client) showToast('Сначала выберите клиента в таблице');
    return client;
}

byId('btn-add').addEventListener('click', () => openDialog(null));
byId('btn-edit').addEventListener('click', () => {
    const client = selectedClient();
    if (client) openDialog(client);
});
byId('dialog-close-x').addEventListener('click', closeDialog);
byId('client-dialog').addEventListener('click', (e) => {
    if (e.target.id === 'client-dialog') closeDialog();
});

byId('client-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errorBox = byId('dialog-error');
    errorBox.textContent = '';

    const name = byId('c-name').value.trim();
    const surname = byId('c-surname').value.trim();
    const phone = byId('c-phone').value.trim() || null;
    const email = byId('c-email').value.trim() || null;

    if (!name || !surname) {
        errorBox.textContent = 'Укажите имя и фамилию';
        return;
    }

    try {
        if (editingId === null) {
            const login = byId('c-login').value.trim();
            const password = byId('c-password').value;
            if (login.length < 3) {
                errorBox.textContent = 'Логин должен быть не короче 3 символов';
                return;
            }
            if (password.length < 8) {
                errorBox.textContent = 'Пароль должен быть не короче 8 символов';
                return;
            }
            await api('/clients', {
                method: 'POST',
                body: JSON.stringify({ login, password, name, surname, phone, email })
            });
            showToast('Клиент добавлен', 'success');
        } else {
            await api('/clients/' + editingId, {
                method: 'PUT',
                body: JSON.stringify({ name, surname, phone, email })
            });
            showToast('Изменения сохранены', 'success');
        }
        closeDialog();
        loadClients();
    } catch (err) {
        errorBox.textContent = err.message;
    }
});

byId('btn-delete').addEventListener('click', async () => {
    const client = selectedClient();
    if (!client) return;
    if (!confirm(`Удалить клиента ${client.name} ${client.surname}?`)) return;
    try {
        await api('/clients/' + client.id, { method: 'DELETE' });
        showToast('Клиент удален', 'success');
        loadClients();
    } catch (err) {
        showToast(err.message);
    }
});

loadClients();