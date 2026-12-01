/*
 * Task Manager - oddiy (vanilla) JavaScript frontend.
 * Backend bilan fetch() orqali gaplashadi, JWT token localStorage'da saqlanadi.
 */

const TOKEN_KEY = 'tm_token';

const state = {
    token: localStorage.getItem(TOKEN_KEY),
    user: null,            // { email, role } - token payload'idan olinadi
    tasksPage: 0,
    usersPage: 0,
    allTasksPage: 0,
    pageSize: 9,
};

const STATUS_LABELS = { TODO: 'To Do', IN_PROGRESS: 'In Progress', DONE: 'Done' };
const PRIORITY_LABELS = { HIGH: 'High', MEDIUM: 'Medium', LOW: 'Low' };

const $ = (sel) => document.querySelector(sel);
const $$ = (sel) => document.querySelectorAll(sel);

/* =========================================================
 * API helper
 * ========================================================= */
class ApiError extends Error {
    constructor(status, body) {
        super(body?.message || `Xato: HTTP ${status}`);
        this.status = status;
        this.body = body;
    }
}

async function api(path, { method = 'GET', body } = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (state.token) headers['Authorization'] = `Bearer ${state.token}`;

    const res = await fetch(path, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined,
    });

    // Token muddati o'tgan yoki yaroqsiz -> qaytadan login
    if (res.status === 401 && state.token && !path.startsWith('/api/auth')) {
        logout();
        toast('Sessiya tugadi, qaytadan kiring', 'error');
        throw new ApiError(401, null);
    }

    if (res.status === 204) return null;

    const text = await res.text();
    const data = text ? JSON.parse(text) : null;
    if (!res.ok) throw new ApiError(res.status, data);
    return data;
}

/* =========================================================
 * Utils
 * ========================================================= */
function escapeHtml(value) {
    if (value === null || value === undefined) return '';
    return String(value)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

// JWT = header.payload.signature; payload Base64Url formatida
function decodeJwt(token) {
    try {
        const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        const json = decodeURIComponent(
            atob(payload).split('').map(c => '%' + c.charCodeAt(0).toString(16).padStart(2, '0')).join('')
        );
        return JSON.parse(json);
    } catch {
        return null;
    }
}

function formatDate(value) {
    if (!value) return '—';
    const d = new Date(value);
    return d.toLocaleDateString('uz-UZ', { day: '2-digit', month: '2-digit', year: 'numeric' });
}

function isOverdue(task) {
    if (!task.dueDate || task.status === 'DONE') return false;
    const today = new Date().toISOString().slice(0, 10);
    return task.dueDate < today;
}

function toast(message, type = 'info') {
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    $('#toasts').appendChild(el);
    setTimeout(() => el.remove(), 3500);
}

function showError(err) {
    if (err instanceof ApiError && err.status === 401 && !err.body) return; // allaqachon ko'rsatildi
    toast(err.message || 'Kutilmagan xato', 'error');
}

function showFieldErrors(form, err) {
    form.querySelectorAll('.field-error').forEach(e => (e.textContent = ''));
    const fieldErrors = err?.body?.fieldErrors;
    if (!fieldErrors) return false;
    Object.entries(fieldErrors).forEach(([field, msg]) => {
        const el = form.querySelector(`.field-error[data-field="${field}"]`);
        if (el) el.textContent = msg;
    });
    return true;
}

function confirmDialog(text) {
    return new Promise(resolve => {
        $('#confirm-text').textContent = text;
        $('#confirm-modal').classList.remove('hidden');
        const close = (answer) => {
            $('#confirm-modal').classList.add('hidden');
            $('#confirm-yes').onclick = null;
            $('#confirm-no').onclick = null;
            resolve(answer);
        };
        $('#confirm-yes').onclick = () => close(true);
        $('#confirm-no').onclick = () => close(false);
    });
}

function renderPagination(container, page, onChange) {
    if (!page || page.totalPages <= 1) {
        container.innerHTML = '';
        return;
    }
    container.innerHTML = `
        <button class="btn btn-ghost btn-sm" ${page.page === 0 ? 'disabled' : ''} data-p="prev">← Oldingi</button>
        <span>${page.page + 1} / ${page.totalPages}</span>
        <button class="btn btn-ghost btn-sm" ${page.page + 1 >= page.totalPages ? 'disabled' : ''} data-p="next">Keyingi →</button>
    `;
    container.querySelector('[data-p="prev"]').onclick = () => onChange(page.page - 1);
    container.querySelector('[data-p="next"]').onclick = () => onChange(page.page + 1);
}

/* =========================================================
 * Auth
 * ========================================================= */
function setToken(token) {
    state.token = token;
    localStorage.setItem(TOKEN_KEY, token);
}

function logout() {
    state.token = null;
    state.user = null;
    localStorage.removeItem(TOKEN_KEY);
    showAuth();
}

function showAuth() {
    $('#app-view').classList.add('hidden');
    $('#auth-view').classList.remove('hidden');
    $('[data-auth-tab="login"]').click(); // doim "Kirish" tabidan boshlansin
}

function showApp() {
    const payload = decodeJwt(state.token);
    if (!payload || payload.exp * 1000 < Date.now()) {
        logout();
        return;
    }
    state.user = { email: payload.sub, role: payload.role };

    $('#auth-view').classList.add('hidden');
    $('#app-view').classList.remove('hidden');
    $('#user-email').textContent = state.user.email;
    $('#user-role').textContent = state.user.role;
    $('#user-role').className = `badge ${state.user.role}`;
    $('#admin-nav').classList.toggle('hidden', state.user.role !== 'ADMIN');

    switchView('tasks');
}

function initAuth() {
    $$('.auth-tab').forEach(tab => {
        tab.onclick = () => {
            $$('.auth-tab').forEach(t => t.classList.remove('active'));
            tab.classList.add('active');
            const isLogin = tab.dataset.authTab === 'login';
            $('#login-form').classList.toggle('hidden', !isLogin);
            $('#register-form').classList.toggle('hidden', isLogin);
        };
    });

    $('#login-form').onsubmit = async (e) => {
        e.preventDefault();
        const form = e.target;
        try {
            const res = await api('/api/auth/login', {
                method: 'POST',
                body: { email: form.email.value.trim(), password: form.password.value },
            });
            setToken(res.accessToken);
            form.reset();
            toast('Xush kelibsiz!', 'success');
            showApp();
        } catch (err) {
            showError(err);
        }
    };

    $('#register-form').onsubmit = async (e) => {
        e.preventDefault();
        const form = e.target;
        try {
            const res = await api('/api/auth/register', {
                method: 'POST',
                body: {
                    fullName: form.fullName.value.trim(),
                    email: form.email.value.trim(),
                    password: form.password.value,
                },
            });
            setToken(res.accessToken);
            form.reset();
            toast("Ro'yxatdan o'tdingiz!", 'success');
            showApp();
        } catch (err) {
            if (!showFieldErrors(form, err)) showError(err);
        }
    };

    $('#logout-btn').onclick = logout;
}

/* =========================================================
 * Navigation
 * ========================================================= */
function switchView(view) {
    $$('.nav-link').forEach(l => l.classList.toggle('active', l.dataset.view === view));
    $('#tasks-view').classList.toggle('hidden', view !== 'tasks');
    $('#admin-view').classList.toggle('hidden', view !== 'admin');

    if (view === 'tasks') {
        loadTasks();
        loadStats();
    } else {
        switchAdminTab('users');
    }
}

function initNav() {
    $$('.nav-link').forEach(l => (l.onclick = () => switchView(l.dataset.view)));
}

/* =========================================================
 * My tasks
 * ========================================================= */
async function loadStats() {
    try {
        // Har status uchun size=1 bilan so'rov -> totalElements'dan sonini olamiz
        const [all, todo, progress, done] = await Promise.all([
            api('/api/tasks?size=1'),
            api('/api/tasks?size=1&status=TODO'),
            api('/api/tasks?size=1&status=IN_PROGRESS'),
            api('/api/tasks?size=1&status=DONE'),
        ]);
        $('#stats').innerHTML = `
            <div class="stat"><div class="label">Jami</div><div class="value">${all.totalElements}</div></div>
            <div class="stat todo"><div class="label">To Do</div><div class="value">${todo.totalElements}</div></div>
            <div class="stat progress"><div class="label">In Progress</div><div class="value">${progress.totalElements}</div></div>
            <div class="stat done"><div class="label">Done</div><div class="value">${done.totalElements}</div></div>
        `;
    } catch (err) {
        showError(err);
    }
}

async function loadTasks() {
    const params = new URLSearchParams({
        page: state.tasksPage,
        size: state.pageSize,
        sort: $('#f-sort').value,
    });
    if ($('#f-status').value) params.set('status', $('#f-status').value);
    if ($('#f-priority').value) params.set('priority', $('#f-priority').value);

    try {
        const page = await api(`/api/tasks?${params}`);
        renderTasks(page);
    } catch (err) {
        showError(err);
    }
}

function renderTasks(page) {
    const list = $('#task-list');

    if (page.content.length === 0) {
        list.innerHTML = `
            <div class="empty">
                <div class="big">📋</div>
                <p>Hozircha task yo'q. <b>"+ Yangi task"</b> tugmasi orqali birinchisini yarating.</p>
            </div>`;
        renderPagination($('#task-pagination'), null);
        return;
    }

    list.innerHTML = page.content.map(t => `
        <article class="task ${t.status}" data-id="${t.id}">
            <div class="task-head">
                <h4 class="task-title">${escapeHtml(t.title)}</h4>
                <div>
                    <button class="icon-btn" data-action="edit" title="Tahrirlash">✎</button>
                    <button class="icon-btn danger" data-action="delete" title="O'chirish">🗑</button>
                </div>
            </div>
            ${t.description ? `<p class="task-desc">${escapeHtml(t.description)}</p>` : ''}
            <div class="task-meta">
                <span class="badge ${t.priority}">${PRIORITY_LABELS[t.priority]}</span>
                <span class="${isOverdue(t) ? 'overdue' : ''}">
                    📅 ${t.dueDate ? formatDate(t.dueDate) : 'Muddatsiz'}${isOverdue(t) ? ' (kechikkan)' : ''}
                </span>
            </div>
            <div class="task-foot">
                <select data-action="status">
                    ${Object.entries(STATUS_LABELS).map(([k, v]) =>
                        `<option value="${k}" ${k === t.status ? 'selected' : ''}>${v}</option>`).join('')}
                </select>
                <span class="muted" style="font-size:12px">Yaratilgan: ${formatDate(t.createdAt)}</span>
            </div>
        </article>
    `).join('');

    // Har bir kartadagi tugmalar uchun event'lar
    const byId = Object.fromEntries(page.content.map(t => [t.id, t]));
    list.querySelectorAll('.task').forEach(card => {
        const task = byId[card.dataset.id];
        card.querySelector('[data-action="edit"]').onclick = () => openTaskModal(task);
        card.querySelector('[data-action="delete"]').onclick = () => deleteTask(task);
        card.querySelector('[data-action="status"]').onchange = (e) => changeStatus(task, e.target.value);
    });

    renderPagination($('#task-pagination'), page, (p) => {
        state.tasksPage = p;
        loadTasks();
    });
}

async function changeStatus(task, status) {
    try {
        await api(`/api/tasks/${task.id}/status?status=${status}`, { method: 'PATCH' });
        toast(`Status: ${STATUS_LABELS[status]}`, 'success');
        loadTasks();
        loadStats();
    } catch (err) {
        showError(err);
        loadTasks();
    }
}

async function deleteTask(task) {
    if (!(await confirmDialog(`"${task.title}" o'chiriladi.`))) return;
    try {
        await api(`/api/tasks/${task.id}`, { method: 'DELETE' });
        toast("Task o'chirildi", 'success');
        loadTasks();
        loadStats();
    } catch (err) {
        showError(err);
    }
}

function openTaskModal(task = null) {
    const form = $('#task-form');
    form.reset();
    form.querySelectorAll('.field-error').forEach(e => (e.textContent = ''));

    $('#modal-title').textContent = task ? 'Taskni tahrirlash' : 'Yangi task';
    form.elements.id.value = task?.id ?? '';
    form.elements.title.value = task?.title ?? '';
    form.elements.description.value = task?.description ?? '';
    form.elements.status.value = task?.status ?? 'TODO';
    form.elements.priority.value = task?.priority ?? 'MEDIUM';
    form.elements.dueDate.value = task?.dueDate ?? '';

    $('#task-modal').classList.remove('hidden');
    form.elements.title.focus();
}

function closeTaskModal() {
    $('#task-modal').classList.add('hidden');
}

function initTasks() {
    $('#new-task-btn').onclick = () => openTaskModal();
    $$('[data-close-modal]').forEach(b => (b.onclick = closeTaskModal));
    $('#task-modal').onclick = (e) => { if (e.target.id === 'task-modal') closeTaskModal(); };
    document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeTaskModal(); });

    ['#f-status', '#f-priority', '#f-sort'].forEach(sel => {
        $(sel).onchange = () => {
            state.tasksPage = 0;
            loadTasks();
        };
    });

    $('#task-form').onsubmit = async (e) => {
        e.preventDefault();
        const form = e.target;
        const id = form.elements.id.value;
        const body = {
            title: form.elements.title.value.trim(),
            description: form.elements.description.value.trim() || null,
            status: form.elements.status.value,
            priority: form.elements.priority.value,
            dueDate: form.elements.dueDate.value || null,
        };
        try {
            if (id) {
                await api(`/api/tasks/${id}`, { method: 'PUT', body });
                toast('Task yangilandi', 'success');
            } else {
                await api('/api/tasks', { method: 'POST', body });
                toast('Task yaratildi', 'success');
            }
            closeTaskModal();
            loadTasks();
            loadStats();
        } catch (err) {
            if (!showFieldErrors(form, err)) showError(err);
        }
    };
}

/* =========================================================
 * Admin
 * ========================================================= */
function switchAdminTab(tab) {
    $$('.sub-tab').forEach(t => t.classList.toggle('active', t.dataset.adminTab === tab));
    $('#admin-users').classList.toggle('hidden', tab !== 'users');
    $('#admin-tasks').classList.toggle('hidden', tab !== 'all-tasks');
    if (tab === 'users') loadUsers();
    else loadAllTasks();
}

async function loadUsers() {
    try {
        const page = await api(`/api/admin/users?page=${state.usersPage}&size=10`);
        const tbody = $('#users-tbody');
        tbody.innerHTML = page.content.map(u => {
            const isMe = u.email === state.user.email;
            return `
            <tr data-id="${u.id}">
                <td>${u.id}</td>
                <td>${escapeHtml(u.fullName)}</td>
                <td>${escapeHtml(u.email)} ${isMe ? '<span class="muted">(siz)</span>' : ''}</td>
                <td>
                    ${isMe
                        ? `<span class="badge ${u.role}">${u.role}</span>`
                        : `<select data-action="role">
                               <option value="USER" ${u.role === 'USER' ? 'selected' : ''}>USER</option>
                               <option value="ADMIN" ${u.role === 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                           </select>`}
                </td>
                <td>${formatDate(u.createdAt)}</td>
                <td class="actions">
                    ${isMe ? '' : '<button class="icon-btn danger" data-action="delete" title="O\'chirish">🗑</button>'}
                </td>
            </tr>`;
        }).join('');

        const byId = Object.fromEntries(page.content.map(u => [u.id, u]));
        tbody.querySelectorAll('tr').forEach(row => {
            const user = byId[row.dataset.id];
            row.querySelector('[data-action="role"]')?.addEventListener('change', (e) => changeRole(user, e.target.value));
            row.querySelector('[data-action="delete"]')?.addEventListener('click', () => deleteUser(user));
        });

        renderPagination($('#users-pagination'), page, (p) => {
            state.usersPage = p;
            loadUsers();
        });
    } catch (err) {
        showError(err);
    }
}

async function changeRole(user, role) {
    try {
        await api(`/api/admin/users/${user.id}/role?role=${role}`, { method: 'PATCH' });
        toast(`${user.email} endi ${role}`, 'success');
    } catch (err) {
        showError(err);
    }
    loadUsers();
}

async function deleteUser(user) {
    if (!(await confirmDialog(`${user.email} va uning barcha tasklari o'chiriladi.`))) return;
    try {
        await api(`/api/admin/users/${user.id}`, { method: 'DELETE' });
        toast("Foydalanuvchi o'chirildi", 'success');
        loadUsers();
    } catch (err) {
        showError(err);
    }
}

async function loadAllTasks() {
    const params = new URLSearchParams({ page: state.allTasksPage, size: 10 });
    if ($('#af-status').value) params.set('status', $('#af-status').value);
    if ($('#af-priority').value) params.set('priority', $('#af-priority').value);

    try {
        const page = await api(`/api/admin/tasks?${params}`);
        $('#all-tasks-tbody').innerHTML = page.content.length === 0
            ? `<tr><td colspan="6" class="muted center">Task topilmadi</td></tr>`
            : page.content.map(t => `
                <tr>
                    <td>${t.id}</td>
                    <td>${escapeHtml(t.title)}</td>
                    <td>${escapeHtml(t.ownerEmail)}</td>
                    <td><span class="badge ${t.status}">${STATUS_LABELS[t.status]}</span></td>
                    <td><span class="badge ${t.priority}">${PRIORITY_LABELS[t.priority]}</span></td>
                    <td class="${isOverdue(t) ? 'overdue' : ''}">${formatDate(t.dueDate)}</td>
                </tr>`).join('');

        renderPagination($('#all-tasks-pagination'), page, (p) => {
            state.allTasksPage = p;
            loadAllTasks();
        });
    } catch (err) {
        showError(err);
    }
}

function initAdmin() {
    $$('.sub-tab').forEach(t => (t.onclick = () => switchAdminTab(t.dataset.adminTab)));
    ['#af-status', '#af-priority'].forEach(sel => {
        $(sel).onchange = () => {
            state.allTasksPage = 0;
            loadAllTasks();
        };
    });
}

/* =========================================================
 * Start
 * ========================================================= */
initAuth();
initNav();
initTasks();
initAdmin();

if (state.token) showApp();
else showAuth();
