(function () {
    const $ = (id) => document.getElementById(id);
    const ROLE = document.body.dataset.role || 'admin';
    const INFO_DEFAULT = 'Время появится после выбора врача и даты.';
    let editing = null;

    const placeholder = (text) => `<option value="" disabled selected>${text}</option>`;
    const dateLabel = (iso) => iso.split('-').reverse().join('.');
    const origDate = () => (editing ? editing.start_time.slice(0, 10) : null);
    const origTime = () => (editing ? editing.start_time.slice(11, 16) : null);
    const sameDoctor = (id) => editing && String(editing.doctor_id) === String(id);

    async function loadLists() {
        const [pets, doctors] = await Promise.all([
            api('/pets?sortBy=name&direction=asc'),
            api('/doctors?sortBy=name&direction=asc')
        ]);
        $('ap-pet').innerHTML = placeholder('Выберите питомца') + pets.response
            .map((p) => `<option value="${p.id}">${esc(p.name)}${ROLE === 'admin' ? ' (' + esc(p.owner_name) + ')' : ''}</option>`)
            .join('');
        $('ap-doctor').innerHTML = placeholder('Выберите врача') + doctors.response
            .map((d) => `<option value="${d.id}">${esc(d.surname)} ${esc(d.name)}</option>`).join('');
        return pets.response.length;
    }

    function resetDateTime(info) {
        $('ap-date').innerHTML = placeholder('ДД.ММ.ГГГГ');
        $('ap-date').disabled = true;
        $('ap-time').innerHTML = placeholder('Выберите время');
        $('ap-time').disabled = true;
        $('ap-info-text').textContent = info || INFO_DEFAULT;
    }

    async function fillDays(doctorId, selected) {
        const data = await api('/schedule/days?doctor_id=' + doctorId);
        const days = data.response.slice();
        if (selected && !days.includes(selected)) {
            days.push(selected);
            days.sort();
        }
        if (!days.length) {
            resetDateTime('У врача нет свободного времени в ближайшие два месяца.');
            return false;
        }
        $('ap-date').innerHTML = placeholder('ДД.ММ.ГГГГ') + days
            .map((d) => `<option value="${d}">${dateLabel(d)}</option>`).join('');
        $('ap-date').disabled = false;
        if (selected) $('ap-date').value = selected;
        $('ap-info-text').textContent = 'Выберите дату, чтобы увидеть свободное время.';
        return true;
    }

    async function fillSlots(doctorId, date, selected) {
        $('ap-time').innerHTML = placeholder('Выберите время');
        $('ap-time').disabled = true;
        const data = await api(`/schedule/slots?doctor_id=${doctorId}&date=${date}`);
        const slots = data.response.slice();
        if (selected && !slots.includes(selected)) {
            slots.push(selected);
            slots.sort();
        }
        if (!slots.length) {
            $('ap-info-text').textContent = 'На эту дату свободного времени нет.';
            return;
        }
        $('ap-time').innerHTML = placeholder('Выберите время') + slots
            .map((t) => `<option value="${t}">${t}</option>`).join('');
        $('ap-time').disabled = false;
        if (selected) $('ap-time').value = selected;
        $('ap-info-text').textContent = 'Свободных окон: ' + data.response.length + '.';
    }

    async function openDialog(appointment) {
        let petCount;
        try {
            petCount = await loadLists();
        } catch (err) {
            showToast(err.message);
            return;
        }
        if (ROLE === 'user' && !petCount) {
            showToast('Сначала добавьте питомца во вкладке «Мои питомцы»');
            return;
        }

        editing = appointment || null;
        $('ap-title').textContent = editing ? 'Изменить запись' : 'Добавить запись';
        $('ap-subtitle').textContent = editing
            ? 'Измените питомца, врача или время приема.'
            : 'Выберите питомца, врача и удобное время.';
        $('ap-submit').textContent = editing ? 'Сохранить' : 'Добавить';
        $('ap-error').textContent = '';
        resetDateTime();

        if (editing) {
            $('ap-pet').value = String(editing.pet_id);
            $('ap-doctor').value = String(editing.doctor_id);
            try {
                if (await fillDays(editing.doctor_id, origDate())) {
                    await fillSlots(editing.doctor_id, origDate(), origTime());
                }
            } catch (err) {
                showToast(err.message);
            }
        }
        $('appt-modal').classList.add('open');
    }

    function closeDialog() {
        $('appt-modal').classList.remove('open');
    }

    $('btn-add').addEventListener('click', () => openDialog(null));
    $('ap-cancel').addEventListener('click', closeDialog);
    $('ap-close-x').addEventListener('click', closeDialog);
    $('appt-modal').addEventListener('click', (e) => {
        if (e.target.id === 'appt-modal') closeDialog();
    });

    $('ap-doctor').addEventListener('change', async () => {
        resetDateTime();
        const doctorId = $('ap-doctor').value;
        try {
            await fillDays(doctorId, sameDoctor(doctorId) ? origDate() : null);
        } catch (err) {
            showToast(err.message);
        }
    });

    $('ap-date').addEventListener('change', async () => {
        const doctorId = $('ap-doctor').value;
        const date = $('ap-date').value;
        const keep = sameDoctor(doctorId) && date === origDate() ? origTime() : null;
        try {
            await fillSlots(doctorId, date, keep);
        } catch (err) {
            showToast(err.message);
        }
    });

    $('ap-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const errorBox = $('ap-error');
        errorBox.textContent = '';

        const pet = $('ap-pet').value;
        const doctor = $('ap-doctor').value;
        const date = $('ap-date').value;
        const time = $('ap-time').value;
        if (!pet || !doctor || !date || !time) {
            errorBox.textContent = 'Заполните все поля';
            return;
        }

        const body = JSON.stringify({ pet_id: Number(pet), doctor_id: Number(doctor), date, time });
        try {
            if (editing) {
                await api('/appointments/' + editing.id, { method: 'PUT', body });
                showToast('Запись изменена', 'success');
            } else {
                await api('/appointments', { method: 'POST', body });
                showToast('Запись добавлена', 'success');
            }
            closeDialog();
            const [y, m] = date.split('-').map(Number);
            selectedDate = date;
            selectedId = null;
            viewYear = y;
            viewMonth = m - 1;
            load();
        } catch (err) {
            errorBox.textContent = err.message;
        }
    });

    if ($('btn-edit')) {
        $('btn-edit').addEventListener('click', () => {
            const a = items.find((x) => x.id === selectedId);
            if (!a) {
                showToast('Сначала выберите запись в списке');
                return;
            }
            openDialog(a);
        });
    }

    if ($('btn-delete')) {
        $('btn-delete').addEventListener('click', async () => {
            const a = items.find((x) => x.id === selectedId);
            if (!a) {
                showToast('Сначала выберите запись в списке');
                return;
            }
            if (!confirm(`Удалить запись: ${a.pet_name}, ${a.start_time.slice(11, 16)}?`)) return;
            try {
                await api('/appointments/' + a.id, { method: 'DELETE' });
                selectedId = null;
                showToast('Запись удалена', 'success');
                load();
            } catch (err) {
                showToast(err.message);
            }
        });
    }
})();