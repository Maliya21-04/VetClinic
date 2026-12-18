const ROLE_LABELS = {
    SUPERADMIN: 'Суперадмин',
    ADMIN: 'Админ',
    VET: 'Врач',
    USER: 'Пользователь'
};

const MENU = {
    profile: { href: 'profile.html', label: 'Профиль',
               icon: 'profile-icon-light.svg', iconActive: 'profile-icon.svg' },
    users: { href: 'users.html', label: 'Пользователи',
               icon: 'users-icon.svg', iconActive: 'users-icon-dark.svg' },
    appointments: { href: 'appointments.html', label: 'Мои записи',
               icon: 'book-icon.svg', iconActive: 'book-icon-dark.svg' },
    pets: { href: 'pets.html', label: 'Питомцы',
               icon: 'pets-icon.svg', iconActive: 'pets-icon-dark.svg' },
    managePets: { href: 'manage-pets.html', label: 'Питомцы',
                   icon: 'pets-icon.svg', iconActive: 'pets-icon-dark.svg' },
    doctors: { href: 'doctors.html', label: 'Врачи',
                      icon: 'doctors-icon.svg', iconActive: 'doctors-icon-dark.svg' },
    schedule: { href: 'schedule.html', label: 'Расписание',
                    icon: 'book-icon.svg', iconActive: 'book-icon-dark.svg' },
    clients:  { href: 'clients.html', label: 'Клиенты',
                    icon: 'users-icon.svg', iconActive: 'users-icon-dark.svg' },
    myAppointments: { href: 'my-appointments.html', label: 'Мои записи',
                          icon: 'book-icon.svg', iconActive: 'book-icon-dark.svg' },
    myPets: { href: 'my-pets.html', label: 'Мои питомцы',
                  icon: 'pets-icon.svg', iconActive: 'pets-icon-dark.svg' }
};

const ROLE_MENU = {
    VET: ['profile', 'appointments', 'pets'],
    SUPERADMIN: ['profile', 'users'],
    ADMIN: ['profile', 'managePets', 'schedule', 'doctors', 'clients'],
    USER: ['profile', 'myAppointments', 'myPets']
};

function renderSidebar(page) {
    Auth.requireLogin();
    if (!Auth.token()) return;

    const role = Auth.role();
    const items = ROLE_MENU[role] || ['profile'];
    if (!items.includes(page)) {
        location.href = 'profile.html';
        return;
    }

    const links = items.map(key => {
        const m = MENU[key];
        const active = key === page;
        return `<li><a href="${m.href}" class="nav-item${active ? ' active' : ''}">
                    <img src="img/${active ? m.iconActive : m.icon}" alt="">${m.label}
                </a></li>`;
    }).join('');

    document.getElementById('sidebar').innerHTML = `
        <div class="logo">
            <div class="logo-icon-box">🐾</div>
            <div class="logo-text">Кабинет<strong>${ROLE_LABELS[role] || ''}</strong></div>
        </div>
        <ul class="nav-menu">${links}</ul>
        <a href="#" class="logout-btn" id="logout-link">
            <img src="img/exit-icon.svg" alt="">Выйти
        </a>`;

    document.getElementById('logout-link').addEventListener('click', (e) => {
        e.preventDefault();
        Auth.logout();
    });
}