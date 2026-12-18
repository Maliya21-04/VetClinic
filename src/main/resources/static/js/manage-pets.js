renderSidebar(document.body.dataset.page || 'managePets');

const byId = (id) => document.getElementById(id);
const IS_ADMIN = document.body.dataset.role !== 'user';
const COLS = IS_ADMIN ? 5 : 4;

let pets = [];
let clients = [];
let selectedIndex = null;
let editingId = null;
let sortBy = 'name';
let direction = 'asc';

async function loadPets() {
    const params = new URLSearchParams({ sortBy, direction });
    const search = byId('search').value.trim();
    if (search) params.set('search', search);
    try {
        const data = await api('/pets?' + params.toString());
        pets = data.response;
        selectedIndex = null;
        renderTable(data.totalCount);
    } catch (err) {
        showToast(err.message);
    }
}

function renderTable(total) {
    const body = byId('pets-body');
    body.innerHTML = pets.length
        ? pets.map((p, i) => `
            <tr data-index="${i}" class="${i === selectedIndex ? 'active-row' : ''}">
                <td><strong>${esc(p.name)}</strong></td>
                <td>${esc(p.species)}</td>
                <td>${esc(p.breed) || '—'}</td>
                <td>${formatDate(p.birth_date)}</td>
                ${IS_ADMIN ? `<td>${esc(p.owner_name)}</td>` : ''}
            </tr>`).join('')
        : `<tr><td colspan="${COLS}">Ничего не найдено</td></tr>`;
    byId('table-count').textContent = 'Найдено: ' + total;
}

byId('pets-body').addEventListener('click', (e) => {
    const row = e.target.closest('tr[data-index]');
    if (!row) return;
    selectedIndex = Number(row.dataset.index);
    document.querySelectorAll('#pets-body tr').forEach((r) => r.classList.remove('active-row'));
    row.classList.add('active-row');
});

document.querySelectorAll('th[data-sort]').forEach((th) => {
    th.addEventListener('click', () => {
        const field = th.dataset.sort;
        direction = (sortBy === field && direction === 'asc') ? 'desc' : 'asc';
        sortBy = field;
        loadPets();
    });
});

let searchTimer;
byId('search').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(loadPets, 300);
});

async function loadClients() {
    try {
        const data = await api('/clients?sortBy=name&direction=asc');
        clients = data.response;
    } catch (err) {
        showToast(err.message);
    }
    byId('pet-owner').innerHTML = '<option value="">Выберите владельца</option>'
        + clients.map((c) => `<option value="${c.id}">${esc(c.surname)} ${esc(c.name)}</option>`).join('');
}

async function openDialog(pet) {
    if (IS_ADMIN) await loadClients();
    editingId = pet ? pet.id : null;
    byId('dialog-title').textContent = pet ? 'Изменить питомца' : 'Добавить питомца';
    byId('dialog-subtitle').textContent = pet ? 'Измените данные карточки.' : 'Заполните карточку животного.';
    byId('dialog-error').textContent = '';

    byId('pet-name').value = pet ? pet.name : '';
    byId('pet-species').value = pet ? pet.species : '';
    byId('pet-breed').value = pet && pet.breed ? pet.breed : '';
    byId('pet-birth').value = pet && pet.birth_date ? pet.birth_date : '';
    byId('pet-birth').max = new Date().toISOString().slice(0, 10);
    if (IS_ADMIN) byId('pet-owner').value = pet ? String(pet.owner_id) : '';
    document.querySelectorAll('input[name="pet-gender"]').forEach((r) => {
        r.checked = !!pet && r.value === pet.gender;
    });
    byId('pet-dialog').classList.add('active');
}

function closeDialog() {
    byId('pet-dialog').classList.remove('active');
}

function selectedPet() {
    const pet = selectedIndex === null ? null : pets[selectedIndex];
    if (!pet) showToast('Сначала выберите питомца в таблице');
    return pet;
}

function on(id, event, handler) {
    const el = byId(id);
    if (el) el.addEventListener(event, handler);
}

on('btn-add', 'click', () => openDialog(null));
on('btn-edit', 'click', () => {
    const pet = selectedPet();
    if (pet) openDialog(pet);
});
on('dialog-cancel', 'click', closeDialog);
on('dialog-close-x', 'click', closeDialog);
on('pet-dialog', 'click', (e) => {
    if (e.target.id === 'pet-dialog') closeDialog();
});

byId('pet-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errorBox = byId('dialog-error');
    errorBox.textContent = '';

    const name = byId('pet-name').value.trim();
    const species = byId('pet-species').value.trim();
    if (!name || !species) {
        errorBox.textContent = 'Укажите кличку и вид животного';
        return;
    }
    let ownerId = null;
    if (IS_ADMIN) {
        const owner = byId('pet-owner').value;
        if (!owner) {
            errorBox.textContent = 'Выберите владельца';
            return;
        }
        ownerId = Number(owner);
    }
    const gender = document.querySelector('input[name="pet-gender"]:checked');
    const body = {
        name,
        species,
        breed: byId('pet-breed').value.trim() || null,
        birth_date: byId('pet-birth').value || null,
        gender: gender ? gender.value : null,
        owner_id: ownerId
    };

    try {
        if (editingId === null) {
            await api('/pets', { method: 'POST', body: JSON.stringify(body) });
            showToast('Питомец добавлен', 'success');
        } else {
            await api('/pets/' + editingId, { method: 'PUT', body: JSON.stringify(body) });
            showToast('Изменения сохранены', 'success');
        }
        closeDialog();
        loadPets();
    } catch (err) {
        errorBox.textContent = err.message;
    }
});

byId('btn-delete').addEventListener('click', async () => {
    const pet = selectedPet();
    if (!pet) return;
    if (!confirm(`Удалить питомца ${pet.name}?`)) return;
    try {
        await api('/pets/' + pet.id, { method: 'DELETE' });
        showToast('Питомец удален', 'success');
        loadPets();
    } catch (err) {
        showToast(err.message);
    }
});

loadPets();