(function () {
    const $ = (id) => document.getElementById(id);
    const modal = $('wd-modal');

    async function openDialog() {
        try {
            const data = await api('/doctors?sortBy=surname&direction=asc');
            $('wd-doctor').innerHTML = '<option value="" disabled selected>Выберите врача</option>'
                + data.response.map((d) => `<option value="${d.id}">${esc(d.surname)} ${esc(d.name)}</option>`).join('');
        } catch (err) {
            showToast(err.message);
            return;
        }
        const today = new Date();
        const iso = (d) => d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0')
            + '-' + String(d.getDate()).padStart(2, '0');
        const from = (typeof selectedDate === 'string' && selectedDate) ? selectedDate : iso(today);
        const to = new Date(from + 'T00:00:00');
        to.setDate(to.getDate() + 27);
        $('wd-from').value = from;
        $('wd-from').min = iso(today);
        $('wd-to').value = iso(to);
        $('wd-to').min = iso(today);
        $('wd-error').textContent = '';
        modal.classList.add('open');
    }

    function payload() {
        return {
            doctor_id: Number($('wd-doctor').value),
            date_from: $('wd-from').value,
            date_to: $('wd-to').value,
            weekdays: [...document.querySelectorAll('#wd-days input:checked')].map((i) => Number(i.value)),
            start_time: $('wd-start').value,
            end_time: $('wd-end').value
        };
    }

    function valid(p) {
        if (!p.doctor_id) return 'Выберите врача';
        if (!p.date_from || !p.date_to) return 'Укажите период';
        if (!p.weekdays.length) return 'Выберите хотя бы один день недели';
        return '';
    }

    async function send(path, successText) {
        const p = payload();
        const problem = valid(p);
        if (problem) {
            $('wd-error').textContent = problem;
            return;
        }
        try {
            const res = await api(path, { method: 'POST', body: JSON.stringify(p) });
            modal.classList.remove('open');
            showToast(`${successText}: ${res.count}`, 'success');
        } catch (err) {
            $('wd-error').textContent = err.message;
        }
    }

    $('btn-workdays').addEventListener('click', openDialog);
    $('wd-close').addEventListener('click', () => modal.classList.remove('open'));
    modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });
    $('wd-form').addEventListener('submit', (e) => {
        e.preventDefault();
        send('/schedule/work-days', 'Рабочих дней сохранено');
    });
    $('wd-clear').addEventListener('click', () => {
        if (confirm('Снять рабочие дни за выбранный период? Дни с записями останутся.')) {
            send('/schedule/work-days/clear', 'Рабочих дней снято');
        }
    });
})();