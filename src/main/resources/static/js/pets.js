renderSidebar('pets');

const byId = (id) => document.getElementById(id);

let pets = [];
let selectedIndex = null;
let sortBy = 'name';
let direction = 'asc';
let currentPet = null;
let records = [];
let recDirection = 'desc';

const GENDER = { MALE: 'самец', FEMALE: 'самка' };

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

function plural(n, forms) {
    const m10 = n % 10, m100 = n % 100;
    if (m10 === 1 && m100 !== 11) return forms[0];
    if (m10 >= 2 && m10 <= 4 && (m100 < 10 || m100 >= 20)) return forms[1];
    return forms[2];
}

function ageText(iso) {
    if (!iso) return '';
    const b = new Date(iso);
    const now = new Date();
    let months = (now.getFullYear() - b.getFullYear()) * 12 + now.getMonth() - b.getMonth();
    if (now.getDate() < b.getDate()) months--;
    if (months < 0) return '';
    if (months < 12) return months + ' мес.';
    const years = Math.floor(months / 12);
    return years + ' ' + plural(years, ['год', 'года', 'лет']);
}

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
    if (!pets.length) {
        body.innerHTML = '<tr><td colspan="5">Ничего не найдено</td></tr>';
    } else {
        body.innerHTML = pets.map((p, i) => `
            <tr data-index="${i}" class="${i === selectedIndex ? 'active-row' : ''}">
                <td><strong>${esc(p.name)}</strong></td>
                <td>${esc(p.species)}</td>
                <td>${esc(p.breed) || '—'}</td>
                <td>${esc(ageText(p.birth_date)) || '—'}</td>
                <td>${esc(p.owner_name)}</td>
            </tr>`).join('');
    }
    byId('table-count').textContent = 'Найдено: ' + total;
}

byId('pets-body').addEventListener('click', (e) => {
    const row = e.target.closest('tr[data-index]');
    if (!row) return;
    selectedIndex = Number(row.dataset.index);
    document.querySelectorAll('#pets-body tr').forEach((r) => r.classList.remove('active-row'));
    row.classList.add('active-row');
});

byId('pets-body').addEventListener('dblclick', (e) => {
    if (e.target.closest('tr[data-index]')) openMedcard();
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

function selectedPet() {
    const pet = selectedIndex === null ? null : pets[selectedIndex];
    if (!pet) showToast('Сначала выберите питомца в таблице');
    return pet;
}

async function openMedcard() {
    const pet = selectedPet();
    if (!pet) return;
    currentPet = pet;
    recDirection = 'desc';

    byId('mc-name').textContent = pet.name;
    const meta = [pet.species, pet.breed, GENDER[pet.gender] || pet.gender, ageText(pet.birth_date)].filter(Boolean);
    byId('mc-meta').textContent = meta.join(' · ');
    byId('mc-owner').textContent = 'Владелец: ' + pet.owner_name;

    byId('medcard-modal').classList.add('open');
    await loadRecords();
}

async function loadRecords() {
    try {
        const data = await api(`/pets/${currentPet.id}/records?direction=${recDirection}`);
        records = data.response;
        renderRecords();
    } catch (err) {
        showToast(err.message);
    }
}

function renderRecords() {
    const body = byId('mc-body');
    if (!records.length) {
        body.innerHTML = '<tr><td colspan="3">Записей пока нет</td></tr>';
        return;
    }
    body.innerHTML = records.map((r) => `
        <tr>
            <td>${formatDate(r.visit_date)}</td>
            <td>${esc(r.conclusion)}</td>
            <td>${esc(r.recommendations) || '—'}</td>
        </tr>`).join('');
}

function closeMedcard() {
    byId('medcard-modal').classList.remove('open');
}

byId('btn-medcard').addEventListener('click', openMedcard);
byId('mc-close').addEventListener('click', closeMedcard);
byId('mc-close-x').addEventListener('click', closeMedcard);
byId('medcard-modal').addEventListener('click', (e) => {
    if (e.target.id === 'medcard-modal') closeMedcard();
});
byId('mc-sort-date').addEventListener('click', () => {
    recDirection = recDirection === 'desc' ? 'asc' : 'desc';
    loadRecords();
});

function openRecordDialog() {
    byId('record-error').textContent = '';
    byId('r-date').value = new Date().toISOString().slice(0, 10);
    byId('r-date').max = new Date().toISOString().slice(0, 10);
    byId('r-conclusion').value = '';
    byId('r-recommendations').value = '';
    byId('record-modal').classList.add('active');
}

function closeRecordDialog() {
    byId('record-modal').classList.remove('active');
}

byId('mc-add').addEventListener('click', openRecordDialog);
byId('record-cancel').addEventListener('click', closeRecordDialog);
byId('record-close-x').addEventListener('click', closeRecordDialog);
byId('record-modal').addEventListener('click', (e) => {
    if (e.target.id === 'record-modal') closeRecordDialog();
});

byId('record-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errorBox = byId('record-error');
    errorBox.textContent = '';

    const conclusion = byId('r-conclusion').value.trim();
    if (!conclusion) {
        errorBox.textContent = 'Укажите заключение';
        return;
    }

    try {
        await api(`/pets/${currentPet.id}/records`, {
            method: 'POST',
            body: JSON.stringify({
                visit_date: byId('r-date').value || null,
                conclusion,
                recommendations: byId('r-recommendations').value.trim() || null
            })
        });
        closeRecordDialog();
        showToast('Запись добавлена', 'success');
        loadRecords();
    } catch (err) {
        errorBox.textContent = err.message;
    }
});

loadPets()