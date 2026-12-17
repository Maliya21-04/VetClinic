(function () {
    const AUTHOR = {
        name: 'Иванова Мария Юрьевна',
        group: 'ТРПО24-3',
        university: 'Федеральное государственное образовательное бюджетное учреждение высшего образования «Финансовый университет при Правительстве Российской Федерации» (Финансовый университет)',
        faculty: 'Факультет информационных технологий и анализа больших данных',
        email: '242123@edu.fa.ru',
        phone: '8 977 969-31-04',
        experience: 'Серверная часть проекта написана на Java 21 с использованием Spring Boot, Spring Data JPA и Hibernate. Для аутентификации применены Spring Security и JWT, данные хранятся в PostgreSQL. Клиентская часть выполнена на HTML, CSS и JavaScript и работает с сервером через REST API.',
        start: '[дата начала]',
        end: '[дата завершения]'
    };

    const row = (label, value) =>
        `<div class="about-row"><span>${label}</span><p>${value}</p></div>`;

    const overlay = document.createElement('div');
    overlay.className = 'modal-overlay';
    overlay.id = 'about-modal';
        overlay.innerHTML = `
            <div class="modal-window" style="max-width: 640px; padding: 32px 22px 32px 32px; overflow: hidden;">
                <div class="about-scroll">
                    <div class="modal-header">
                        <div class="modal-header-top">
                            <div class="modal-badge">ОБ АВТОРЕ<div class="modal-badge-line"></div></div>
                            <button type="button" class="modal-close" id="about-close-x">
                                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M18 6L6 18M6 6l12 12"/></svg>
                            </button>
                        </div>
                        <h2 class="modal-title">Об авторе</h2>
                        <p class="modal-subtitle">Информационная система ветеринарной клиники «Мурчатели»</p>
                    </div>
                    ${row('ФИО', AUTHOR.name)}
                    ${row('Группа', AUTHOR.group)}
                    ${row('Учебное заведение', AUTHOR.university + '<br>' + AUTHOR.faculty)}
                    ${row('Контакты', 'Корпоративная почта: <a href="mailto:' + AUTHOR.email + '">' + AUTHOR.email + '</a><br>Телефон: ' + AUTHOR.phone)}
                    ${row('Опыт работы с технологиями проекта', AUTHOR.experience)}
                    ${row('Сроки работы над проектом', 'Начало: ' + AUTHOR.start + '<br>Завершение: ' + AUTHOR.end)}
                    <div class="modal-footer-buttons">
                        <button type="button" class="btn-modal-close" id="about-close">Закрыть</button>
                    </div>
                </div>
            </div>`;
    document.body.appendChild(overlay);

    const open = () => overlay.classList.add('active');
    const close = () => overlay.classList.remove('active');

    document.querySelectorAll('.help-btn').forEach((btn) => btn.addEventListener('click', open));
    overlay.querySelector('#about-close').addEventListener('click', close);
    overlay.querySelector('#about-close-x').addEventListener('click', close);
    overlay.addEventListener('click', (e) => { if (e.target === overlay) close(); });
    document.addEventListener('keydown', (e) => { if (e.key === 'Escape') close(); });
})();