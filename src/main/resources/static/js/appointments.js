renderSidebar(document.body.dataset.page || 'appointments');
const SHOW_DOCTOR = document.body.dataset.showDoctor === 'true';

const byId = (id) => document.getElementById(id);

const MONTHS = ['Январь', 'Февраль', 'Март', 'Апрель', 'Май', 'Июнь',
    'Июль', 'Август', 'Сентябрь', 'Октябрь', 'Ноябрь', 'Декабрь'];
const MONTHS_GEN = ['января', 'февраля', 'марта', 'апреля', 'мая', 'июня',
    'июля', 'августа', 'сентября', 'октября', 'ноября', 'декабря'];
const WEEKDAYS = ['ВС', 'ПН', 'ВТ', 'СР', 'ЧТ', 'ПТ', 'СБ'];
const DAY_NAMES = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];
const STATUS = { NEW: 'Ожидает', CONFIRMED: 'Подтвержден', DONE: 'Завершен', CANCELLED: 'Отменен' };

const pad = (n) => String(n).padStart(2, '0');
const iso = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, (c) => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
}

const today = new Date();
let viewYear = today.getFullYear();
let viewMonth = today.getMonth();
let selectedDate = iso(today);
let items = [];
let selectedId = null;

function gridRange() {
    const first = new Date(viewYear, viewMonth, 1);
    const offset = (first.getDay() + 6) % 7;
    const start = new Date(viewYear, viewMonth, 1 - offset);
    const days = new Date(viewYear, viewMonth + 1, 0).getDate();
    const weeks = Math.ceil((offset + days) / 7);
    const end = new Date(start);
    end.setDate(start.getDate() + weeks * 7);
    return { start, end, weeks };
}

async function load() {
    const { start, end } = gridRange();
    try {
        const data = await api(`/appointments?from=${iso(start)}&to=${iso(end)}`);
        items = data.response;
    } catch (err) {
        items = [];
        showToast(err.message);
    }
    renderCalendar();
    renderList();
}

function renderCalendar() {
    byId('calendar-month').textContent = `${MONTHS[viewMonth]} ${viewYear}`;
    const { start, weeks } = gridRange();
    const eventDays = new Set(
        items.filter((a) => a.status !== 'CANCELLED').map((a) => a.start_time.slice(0, 10)));

    let html = DAY_NAMES.map((n) => `<div class="calendar-day-name">${n}</div>`).join('');
    for (let i = 0; i < weeks * 7; i++) {
        const d = new Date(start);
        d.setDate(start.getDate() + i);
        const key = iso(d);
        const cls = ['calendar-cell'];
        if (d.getMonth() !== viewMonth) cls.push('muted');
        if (eventDays.has(key)) cls.push('has-event');
        if (key === selectedDate) cls.push('active');
        if (key === iso(today)) cls.push('today');
        html += `<div class="${cls.join(' ')}" data-date="${key}">${d.getDate()}</div>`;
    }
    byId('calendar-grid').innerHTML = html;
}

function renderList() {
    const [y, m, d] = selectedDate.split('-').map(Number);
    const day = new Date(y, m - 1, d);
    byId('day-badge').textContent = `${WEEKDAYS[day.getDay()]} · ${d} ${MONTHS_GEN[m - 1].toUpperCase()}`;

    const q = byId('search').value.trim().toLowerCase();
    const list = items.filter((a) => a.start_time.slice(0, 10) === selectedDate
        && (!q || a.pet_name.toLowerCase().includes(q) || a.owner_name.toLowerCase().includes(q)
            || (a.doctor_name || '').toLowerCase().includes(q)));

    if (!list.some((a) => a.id === selectedId)) selectedId = null;

    byId('appointment-list').innerHTML = list.length
        ? list.map((a) => `
            <div class="appointment-item ${a.id === selectedId ? 'active' : ''} ${a.status === 'CANCELLED' ? 'appt-cancelled' : ''}"
                 data-id="${a.id}">
                <div class="appt-time">${a.start_time.slice(11, 16)}</div>
                 <div class="appt-info">
                    <h4>${esc(a.pet_name)}</h4>
                    <p>${esc(a.owner_name)} · ${STATUS[a.status] || ''}</p>
                    ${SHOW_DOCTOR ? `<p>Врач: ${esc(a.doctor_name)}</p>` : ''}
                 </div>
            </div>`).join('')
        : '<p class="appt-empty">На этот день записей нет</p>';
}

byId('calendar-grid').addEventListener('click', (e) => {
    const cell = e.target.closest('.calendar-cell');
    if (!cell) return;
    selectedDate = cell.dataset.date;
    selectedId = null;
    const [y, m] = selectedDate.split('-').map(Number);
    if (m - 1 !== viewMonth || y !== viewYear) {
        viewYear = y;
        viewMonth = m - 1;
        load();
    } else {
        renderCalendar();
        renderList();
    }
});

function shiftMonth(delta) {
    const d = new Date(viewYear, viewMonth + delta, 1);
    viewYear = d.getFullYear();
    viewMonth = d.getMonth();
    const sameAsToday = viewYear === today.getFullYear() && viewMonth === today.getMonth();
    selectedDate = sameAsToday ? iso(today) : iso(d);
    selectedId = null;
    load();
}
byId('cal-prev').addEventListener('click', () => shiftMonth(-1));
byId('cal-next').addEventListener('click', () => shiftMonth(1));

byId('appointment-list').addEventListener('click', (e) => {
    const row = e.target.closest('.appointment-item');
    if (!row) return;
    selectedId = Number(row.dataset.id);
    renderList();
});

byId('search').addEventListener('input', renderList);

function selectedAppointment() {
    const a = items.find((x) => x.id === selectedId);
    if (!a) showToast('Сначала выберите запись в списке');
    return a;
}

async function setStatus(status, message) {
    const a = selectedAppointment();
    if (!a) return;
    try {
        await api(`/appointments/${a.id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
        showToast(message, 'success');
        load();
    } catch (err) {
        showToast(err.message);
    }
}

function on(id, handler) {
    const el = byId(id);
    if (el) el.addEventListener('click', handler);
}

on('btn-done', () => setStatus('DONE', 'Прием завершен'));

on('btn-restore', () => {
    const a = selectedAppointment();
    if (!a) return;
    if (a.status === 'NEW' || a.status === 'CONFIRMED') {
        showToast('Запись уже активна');
        return;
    }
    setStatus('CONFIRMED', 'Запись возвращена в активные');
});

on('btn-cancel', () => {
    const a = selectedAppointment();
    if (a && confirm(`Отменить запись: ${a.pet_name}, ${a.start_time.slice(11, 16)}?`)) {
        setStatus('CANCELLED', 'Запись отменена');
    }
});

load();