/* 管理端：原生 JS，无框架。所有请求带 Authorization，401 统一回登录页。 */

const API = '';
const TOKEN_KEY = 'admin_token';
const NAME_KEY = 'admin_name';

const state = {
    userPage: 1,
    userSize: 10,
    userTotal: 0,
    userKeyword: '',
    recordType: 'translate',
    recordPage: 1,
    recordSize: 10,
    recordTotal: 0,
    recordKeyword: ''
};

// ---------------- 基础 ----------------

function $(id) { return document.getElementById(id); }

function token() { return localStorage.getItem(TOKEN_KEY) || ''; }

async function api(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    if (token()) headers['Authorization'] = 'Bearer ' + token();

    const res = await fetch(API + path, Object.assign({}, options, { headers }));
    let body = null;
    try { body = await res.json(); } catch (e) { /* 空响应 */ }

    if (res.status === 401 || (body && body.code === 401)) {
        logout(true);
        throw new Error(body && body.msg ? body.msg : '登录已过期');
    }
    if (!res.ok) {
        throw new Error((body && body.msg) || ('请求失败 ' + res.status));
    }
    if (body && body.code !== 0) {
        throw new Error(body.msg || '操作失败');
    }
    return body ? body.data : null;
}

function toast(msg, bad) {
    const el = document.createElement('div');
    el.textContent = msg;
    el.style.cssText = 'position:fixed;left:50%;top:24px;transform:translateX(-50%);' +
        'background:' + (bad ? '#C0563F' : '#7BA05B') + ';color:#fff;padding:10px 18px;' +
        'border-radius:12px;font-size:13px;z-index:99;box-shadow:0 8px 24px rgba(62,50,38,.2)';
    document.body.appendChild(el);
    setTimeout(() => el.remove(), 2200);
}

function fmt(n) { return (n === null || n === undefined) ? '-' : n; }

// ---------------- 登录 ----------------

$('loginBtn').onclick = async () => {
    const username = $('adminUser').value.trim();
    const password = $('adminPass').value;
    $('loginMsg').textContent = '';
    if (!username || !password) { $('loginMsg').textContent = '账号和密码都要填'; return; }

    try {
        const data = await api('/api/admin/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password })
        });
        localStorage.setItem(TOKEN_KEY, data.token);
        localStorage.setItem(NAME_KEY, data.name || data.username);
        enterApp();
    } catch (e) {
        $('loginMsg').textContent = e.message;
    }
};

$('adminPass').addEventListener('keydown', e => { if (e.key === 'Enter') $('loginBtn').click(); });

function logout(silent) {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(NAME_KEY);
    $('appView').classList.add('hidden');
    $('loginView').classList.remove('hidden');
    if (!silent) $('loginMsg').textContent = '';
}

$('logoutBtn').onclick = () => logout(false);

function enterApp() {
    $('loginView').classList.add('hidden');
    $('appView').classList.remove('hidden');
    $('adminName').textContent = localStorage.getItem(NAME_KEY) || '';
    switchTab('overview');
}

// ---------------- 导航 ----------------

document.querySelectorAll('.nav-item').forEach(btn => {
    btn.onclick = () => switchTab(btn.dataset.tab);
});

function switchTab(tab) {
    document.querySelectorAll('.nav-item').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
    document.querySelectorAll('.tab').forEach(t => t.classList.add('hidden'));
    $('tab-' + tab).classList.remove('hidden');

    if (tab === 'overview') loadStats();
    if (tab === 'users') loadUsers();
    if (tab === 'records') loadRecords();
}

// ---------------- 概览 ----------------

async function loadStats() {
    try {
        const s = await api('/api/admin/stats');
        const cards = [
            ['用户总数', s.userTotal, '人'],
            ['今日新增', s.userToday, '人'],
            ['今日活跃', s.activeToday, '人'],
            ['今日答题', s.answersToday, '次'],
            ['翻译记录', s.translateTotal, '条'],
            ['作文批改', s.essayTotal, '条'],
            ['作文生成', s.generateTotal, '条']
        ];
        $('statCards').innerHTML = cards.map(([label, value, unit]) =>
            `<div class="stat"><div class="label">${label}</div>
             <div class="value">${fmt(value)}<small>${unit}</small></div></div>`).join('');

        renderTrend(s.trend || []);
        $('refreshHint').textContent = '更新于 ' + new Date().toLocaleTimeString();
    } catch (e) {
        toast(e.message, true);
    }
}

function renderTrend(trend) {
    const map = new Map(trend.map(t => [t.date, t.count]));
    const days = [];
    for (let i = 6; i >= 0; i--) {
        const d = new Date();
        d.setDate(d.getDate() - i);
        const key = String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
        days.push({ label: key, count: map.get(key) || 0 });
    }
    const max = Math.max(1, ...days.map(d => d.count));
    $('trend').innerHTML = days.map(d => `
        <div class="bar-wrap">
            <div class="num">${d.count}</div>
            <div class="bar ${d.count === 0 ? 'zero' : ''}" style="height:${Math.round(d.count / max * 84) + 6}px"></div>
            <div class="cap">${d.label}</div>
        </div>`).join('');
}

// ---------------- 账号 ----------------

async function loadUsers() {
    try {
        const q = `?page=${state.userPage}&size=${state.userSize}` +
            (state.userKeyword ? `&keyword=${encodeURIComponent(state.userKeyword)}` : '');
        const page = await api('/api/admin/users' + q);
        state.userTotal = page.total;

        if (!page.items.length) {
            $('userRows').innerHTML = '<tr><td colspan="12" class="empty">没有匹配的账号</td></tr>';
        } else {
            $('userRows').innerHTML = page.items.map(u => `
                <tr>
                    <td>${u.id}</td>
                    <td><strong>${esc(u.username)}</strong></td>
                    <td>${esc(u.nickname || '-')}</td>
                    <td>🪙 ${u.coin}</td>
                    <td>Lv.${u.level}</td>
                    <td>${u.hunger}</td>
                    <td>${u.learned}</td>
                    <td>${u.accuracy}%</td>
                    <td>${u.streak}</td>
                    <td>${u.status === 1 ? '<span class="tag">正常</span>' : '<span class="tag off">已禁用</span>'}</td>
                    <td class="muted">${u.createdAt}</td>
                    <td>
                        <div class="row-actions">
                            <button class="mini" onclick="coinDialog(${u.id},'${esc(u.username)}',${u.coin})">金币</button>
                            <button class="mini" onclick="passwordDialog(${u.id},'${esc(u.username)}')">改密</button>
                            <button class="mini" onclick="toggleStatus(${u.id},${u.status})">${u.status === 1 ? '禁用' : '启用'}</button>
                            <button class="mini" onclick="resetUser(${u.id},'${esc(u.username)}')">重置进度</button>
                            <button class="mini danger" onclick="deleteUser(${u.id},'${esc(u.username)}')">删除</button>
                        </div>
                    </td>
                </tr>`).join('');
        }

        const pages = Math.max(1, Math.ceil(state.userTotal / state.userSize));
        $('userPageInfo').textContent = `第 ${state.userPage} / ${pages} 页 · 共 ${state.userTotal} 个账号`;
        $('userPrev').disabled = state.userPage <= 1;
        $('userNext').disabled = state.userPage >= pages;
    } catch (e) {
        toast(e.message, true);
    }
}

$('userSearchBtn').onclick = () => {
    state.userKeyword = $('userSearch').value.trim();
    state.userPage = 1;
    loadUsers();
};
$('userSearch').addEventListener('keydown', e => { if (e.key === 'Enter') $('userSearchBtn').click(); });
$('userPrev').onclick = () => { if (state.userPage > 1) { state.userPage--; loadUsers(); } };
$('userNext').onclick = () => { state.userPage++; loadUsers(); };

// ---------------- 账号操作 ----------------

let modalAction = null;

function openModal(title, desc, inputType, placeholder, onOk) {
    $('modalTitle').textContent = title;
    $('modalDesc').textContent = desc;
    const input = $('modalInput');
    input.type = inputType;
    input.value = '';
    input.placeholder = placeholder || '';
    $('modal').classList.remove('hidden');
    input.focus();
    modalAction = onOk;
}

function closeModal() {
    $('modal').classList.add('hidden');
    modalAction = null;
}

$('modalCancel').onclick = closeModal;
$('modal').onclick = e => { if (e.target.id === 'modal') closeModal(); };
$('modalOk').onclick = async () => {
    if (!modalAction) return;
    const value = $('modalInput').value.trim();
    const action = modalAction;
    closeModal();
    try { await action(value); } catch (e) { toast(e.message, true); }
};

function coinDialog(id, name, coin) {
    openModal('调整金币', `${name} 当前 ${coin} 金币。填正数增加，负数扣减。`, 'number', '例如 50 或 -20', async v => {
        const delta = parseInt(v, 10);
        if (!delta) throw new Error('请填写非 0 的整数');
        const r = await api(`/api/admin/users/${id}/coin`, { method: 'POST', body: JSON.stringify({ delta }) });
        toast(`${name} 金币已更新为 ${r.coin}`);
        loadUsers();
    });
}

function passwordDialog(id, name) {
    openModal('重置密码', `给 ${name} 设置新密码，至少 6 位。`, 'text', '新密码', async v => {
        if (v.length < 6) throw new Error('密码至少 6 位');
        await api(`/api/admin/users/${id}/password`, { method: 'POST', body: JSON.stringify({ password: v }) });
        toast(`${name} 的密码已重置`);
    });
}

async function toggleStatus(id, status) {
    const next = status === 1 ? 0 : 1;
    try {
        await api(`/api/admin/users/${id}/status`, { method: 'POST', body: JSON.stringify({ status: next }) });
        toast(next === 1 ? '已恢复该账号' : '已禁用该账号');
        loadUsers();
    } catch (e) { toast(e.message, true); }
}

async function resetUser(id, name) {
    openModal('重置学习进度', `将清空 ${name} 的学习记录，宠物回到 Lv.1、饥饿 100。此操作不可撤销。`, 'text',
        `输入 ${name} 以确认`, async v => {
            if (v !== name) throw new Error('用户名不一致，已取消');
            await api(`/api/admin/users/${id}/reset`, { method: 'POST' });
            toast('学习进度已重置');
            loadUsers();
        });
}

async function deleteUser(id, name) {
    openModal('删除账号', `将删除 ${name} 及其宠物、学习进度、AI 记录。此操作不可撤销。`, 'text',
        `输入 ${name} 以确认`, async v => {
            if (v !== name) throw new Error('用户名不一致，已取消');
            await api(`/api/admin/users/${id}`, { method: 'DELETE' });
            toast('账号已删除');
            state.userPage = 1;
            loadUsers();
        });
}

// ---------------- AI 记录 ----------------

document.querySelectorAll('#recordSeg .seg-item').forEach(btn => {
    btn.onclick = () => {
        document.querySelectorAll('#recordSeg .seg-item').forEach(b => b.classList.toggle('active', b === btn));
        state.recordType = btn.dataset.type;
        state.recordPage = 1;
        loadRecords();
    };
});

$('recordSearchBtn').onclick = () => {
    state.recordKeyword = $('recordSearch').value.trim();
    state.recordPage = 1;
    loadRecords();
};
$('recordSearch').addEventListener('keydown', e => { if (e.key === 'Enter') $('recordSearchBtn').click(); });
$('recordPrev').onclick = () => { if (state.recordPage > 1) { state.recordPage--; loadRecords(); } };
$('recordNext').onclick = () => { state.recordPage++; loadRecords(); };

const TYPE_LABEL = { translate: '单词翻译', essay: '作文打分', generate: '作文生成' };

async function loadRecords() {
    try {
        const q = `?page=${state.recordPage}&size=${state.recordSize}` +
            (state.recordKeyword ? `&keyword=${encodeURIComponent(state.recordKeyword)}` : '');
        const page = await api('/api/admin/records/' + state.recordType + q);
        state.recordTotal = page.total;

        if (!page.items.length) {
            $('recordRows').innerHTML = '<tr><td colspan="4" class="empty">暂无记录</td></tr>';
        } else {
            $('recordRows').innerHTML = page.items.map(r => `
                <tr>
                    <td><span class="tag clay">${TYPE_LABEL[r.type] || r.type}</span></td>
                    <td>${esc(r.title)}</td>
                    <td class="muted">${esc(r.summary)}</td>
                    <td class="muted">${r.createdAt}</td>
                </tr>`).join('');
        }

        const pages = Math.max(1, Math.ceil(state.recordTotal / state.recordSize));
        $('recordPageInfo').textContent = `第 ${state.recordPage} / ${pages} 页 · 共 ${state.recordTotal} 条`;
        $('recordPrev').disabled = state.recordPage <= 1;
        $('recordNext').disabled = state.recordPage >= pages;
    } catch (e) {
        toast(e.message, true);
    }
}

// ---------------- 工具 ----------------

function esc(s) {
    return String(s === null || s === undefined ? '' : s)
        .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

// 已登录直接进；否则停在登录页
if (token()) {
    enterApp();
} else {
    $('loginView').classList.remove('hidden');
}

// 概览页 30 秒刷新一次
setInterval(() => {
    if (!$('appView').classList.contains('hidden') && !$('tab-overview').classList.contains('hidden')) {
        loadStats();
    }
}, 30000);
