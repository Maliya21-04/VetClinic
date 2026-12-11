renderSidebar('profile');

const errorBox = document.getElementById('form-error');
const byId = (id) => document.getElementById(id);

function fillProfile(u) {
    byId('name').value = u.name || '';
    byId('surname').value = u.surname || '';
    byId('email').value = u.email || '';
    byId('phone').value = u.phone || '';
    byId('birth-date').value = u.birth_date || '';

    document.querySelectorAll('input[name="gender"]').forEach(r => {
        r.checked = r.value === u.gender;
    });

    byId('profile-name').textContent = u.name + ' ' + u.surname;
    byId('profile-role').textContent = ROLE_LABELS[u.role] || '';
    if (u.role === 'VET') {
        byId('profile-avatar').src = 'img/doctor.svg';
    } else {
        byId('profile-avatar').src = 'img/user-avatar.svg';
    }
}

async function loadProfile() {
    try {
        fillProfile(await api('/profile'));
    } catch (err) {
        showToast(err.message);
    }
}

byId('profile-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    errorBox.textContent = '';

    const name = byId('name').value.trim();
    const surname = byId('surname').value.trim();
    const email = byId('email').value.trim();

    if (!name || !surname || !email) {
        errorBox.textContent = 'Имя, фамилия и почта обязательны';
        return;
    }

    const gender = document.querySelector('input[name="gender"]:checked');
    const body = {
        name,
        surname,
        email,
        phone: byId('phone').value.trim() || null,
        birth_date: byId('birth-date').value || null,
        gender: gender ? gender.value : null
    };

    try {
        fillProfile(await api('/profile', { method: 'PUT', body: JSON.stringify(body) }));
        showToast('Данные сохранены', 'success');
    } catch (err) {
        errorBox.textContent = err.message;
    }
});

byId('logout-btn').addEventListener('click', () => Auth.logout());

loadProfile();