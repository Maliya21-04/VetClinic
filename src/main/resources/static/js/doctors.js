renderSidebar('doctors');

const byId = (id) => document.getElementById(id);

let sortBy = 'name';
let direction = 'asc';

async function loadDoctors() {
    const params = new URLSearchParams({ sortBy, direction });
    const search = byId('search').value.trim();
    if (search) params.set('search', search);
    try {
        const data = await api('/doctors?' + params.toString());
        const doctors = data.response;
        byId('doctors-body').innerHTML = doctors.length
            ? doctors.map((d) => `
                <tr>
                    <td><strong>${esc(d.name)} ${esc(d.surname)}</strong></td>
                    <td>${esc(d.login)}</td>
                    <td>${esc(d.phone) || '—'}</td>
                    <td>${esc(d.email) || '—'}</td>
                </tr>`).join('')
            : '<tr><td colspan="4">Ничего не найдено</td></tr>';
        byId('table-count').textContent = 'Найдено: ' + data.totalCount;
    } catch (err) {
        showToast(err.message);
    }
}

document.querySelectorAll('th[data-sort]').forEach((th) => {
    th.addEventListener('click', () => {
        const field = th.dataset.sort;
        direction = (sortBy === field && direction === 'asc') ? 'desc' : 'asc';
        sortBy = field;
        loadDoctors();
    });
});

let searchTimer;
byId('search').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(loadDoctors, 300);
});

loadDoctors();