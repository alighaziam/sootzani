(() => {
  'use strict';
  const API = '/aa/api/users';
  const $ = id => document.getElementById(id);
  const state = { page: 0, size: 20, q: '', status: '', view: 'table', sortBy: 'username', asc: true, total: null, items: [], loading: false, userId: null, requestId: 0 };
  const labels = { ACTIVE: 'فعال', INACTIVE: 'غیرفعال', PENDING: 'در انتظار' };

  function readUrl() {
    const p = new URLSearchParams(location.search);
    const page = Number.parseInt(p.get('page') || '0', 10);
    state.page = Number.isInteger(page) && page >= 0 ? page : 0;
    const size = Number(p.get('size'));
    state.size = [10, 20, 50].includes(size) ? size : 20;
    state.q = p.get('q') || '';
    state.status = ['ACTIVE', 'INACTIVE', 'PENDING'].includes(p.get('status')) ? p.get('status') : '';
    state.view = p.get('view') === 'cards' ? 'cards' : 'table';
    state.sortBy = 'username';
    state.asc = p.get('asc') !== 'false';
    state.userId = p.get('userId') || null;
  }
  function writeUrl(replace = false) {
    const p = new URLSearchParams();
    if (state.page) p.set('page', String(state.page));
    if (state.size !== 20) p.set('size', String(state.size));
    if (state.q) p.set('q', state.q);
    if (state.status) p.set('status', state.status);
    if (state.view !== 'table') p.set('view', state.view);
    if (state.sortBy !== 'username') p.set('sortBy', state.sortBy);
    if (!state.asc) p.set('asc', 'false');
    if (state.userId) p.set('userId', state.userId);
    const next = location.pathname + (p.size ? '?' + p.toString() : '');
    history[replace ? 'replaceState' : 'pushState']({ aa: true }, '', next);
  }
  function criteria() {
    const result = [];
    const query = state.q.trim();
    if (query) {
      const isEmail = query.includes('@');
      result.push({ key: isEmail ? 'email' : 'username', operand: 'LIKE', value: query });
    }
    if (state.status) result.push({ key: 'status', operand: '=', value: state.status });
    return result;
  }
  function escapeText(value) {
    return String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  }
  function initials(username) {
    const parts = String(username || '?').trim().split(/[._\s-]+/).filter(Boolean);
    return (parts.length > 1 ? parts[0][0] + parts[1][0] : parts[0].slice(0, 2)).toUpperCase();
  }
  function avatar(username) {
    return '<span class="avatar" aria-hidden="true">' + escapeText(initials(username)) + '</span>';
  }
  function statusPill(status) {
    const known = Object.prototype.hasOwnProperty.call(labels, status);
    const key = known ? status : '';
    return '<span class="pill ' + key.toLowerCase() + '">' + escapeText(known ? labels[key] : (status || 'نامشخص')) + '</span>';
  }
  function accountPill(active) {
    return active ? '<span class="pill active">حساب فعال</span>' : '<span class="pill inactive">حساب غیرفعال</span>';
  }
  function setFeedback(message, type = '') {
    $('feedback').textContent = message;
    $('feedback').className = 'feedback' + (type ? ' ' + type : '');
  }
  function csrfToken() {
    const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return match ? decodeURIComponent(match[1]) : null;
  }
  async function ensureCsrfToken() {
    let token = csrfToken();
    if (token) return token;
    const response = await fetch('/aa/api/csrf', {
      credentials: 'same-origin',
      headers: { 'Accept': 'application/json' }
    });
    if (response.status === 404) return null;
    if (!response.ok) throw responseError(response);
    token = csrfToken();
    if (!token) throw new Error('توکن امنیتی CSRF از نشست دریافت نشد.');
    return token;
  }
  async function apiFetch(url, options = {}) {
    const headers = new Headers(options.headers || {});
    headers.set('Accept', 'application/json');
    const method = (options.method || 'GET').toUpperCase();
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
      const token = await ensureCsrfToken();
      if (token) headers.set('X-XSRF-TOKEN', token);
    }
    return fetch(url, { credentials: 'same-origin', ...options, headers });
  }
  async function loadSessionInfo() {
    try {
      const response = await fetch('/aa/api/session', {
        credentials: 'same-origin',
        headers: { 'Accept': 'application/json' }
      });
      if (!response.ok) return;
      const info = await response.json();
      $('logout').hidden = info.oidcEnabled !== true;
    } catch (_) {
      $('logout').hidden = true;
    }
  }
  async function logout() {
    try {
      const token = await ensureCsrfToken();
      if (!token) throw new Error('نشست OIDC برای خروج در دسترس نیست.');
      const form = document.createElement('form');
      form.method = 'post';
      form.action = '/logout';
      const input = document.createElement('input');
      input.type = 'hidden';
      input.name = '_csrf';
      input.value = token;
      form.appendChild(input);
      document.body.appendChild(form);
      form.submit();
    } catch (error) {
      setFeedback(error.message || 'خروج از سامانه ناموفق بود.', 'error');
    }
  }
  function responseError(response) {
    if (response.status === 401) return new Error('احراز هویت معتبر نیست یا توکن/نشست منقضی شده است (401).');
    if (response.status === 403) return new Error('احراز هویت انجام شده، اما مجوز ADMIN برای مدیریت کاربران وجود ندارد (403).');
    if (response.status === 404) return new Error('کاربر یا منبع درخواستی پیدا نشد (404).');
    if (response.redirected) return new Error('سرویس به مسیر ورود هدایت شد؛ نشست فعلی برای API معتبر نیست.');
    return new Error('درخواست سرویس ناموفق بود. کد پاسخ: ' + response.status);
  }
  function normalizeResponse(data) {
    if (!data || !Array.isArray(data.items)) throw new Error('ساختار پاسخ سرویس کاربران با قرارداد SearchResult سازگار نیست.');
    return data;
  }
  async function loadUsers() {
    if (state.userId) return;
    const requestId = ++state.requestId;
    state.loading = true;
    setFeedback('در حال دریافت کاربران…');
    $('user-rows').innerHTML = '<tr><td colspan="6" class="empty-state">در حال بارگذاری…</td></tr>';
    $('card-view').innerHTML = '<p class="empty-state">در حال بارگذاری…</p>';
    try {
      const query = new URLSearchParams({ page: String(state.page), size: String(state.size), sortBy: state.sortBy, asc: String(state.asc) });
      const response = await apiFetch(API + '/search?' + query.toString(), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(criteria())
      });
      if (response.redirected) throw new Error('نشست پنل منقضی شده است؛ برای ورود دوباره صفحه را تازه‌سازی کنید.');
      if (!response.ok) throw responseError(response);
      const contentType = response.headers.get('content-type') || '';
      if (!contentType.includes('application/json')) throw new Error('پاسخ سرویس JSON نیست؛ مسیر ورود یا نشست را بررسی کنید.');
      const data = normalizeResponse(await response.json());
      if (requestId !== state.requestId) return;
      state.items = data.items;
      state.total = data.total !== null && data.total !== undefined && Number.isFinite(Number(data.total)) ? Number(data.total) : null;
      if (Number.isInteger(Number(data.page)) && Number(data.page) >= 0) state.page = Number(data.page);
      if (Number.isInteger(Number(data.size)) && Number(data.size) > 0) state.size = Number(data.size);
      render();
      setFeedback(state.items.length ? 'اطلاعات کاربران دریافت شد.' : 'کاربری با این مشخصات پیدا نشد.', state.items.length ? 'success' : '');
    } catch (error) {
      if (requestId !== state.requestId) return;
      state.items = [];
      state.total = null;
      render();
      setFeedback(error.message || 'ارتباط با سرویس کاربران برقرار نشد.', 'error');
    } finally {
      if (requestId === state.requestId) state.loading = false;
    }
  }
  function render() {
    $('search').value = state.q;
    $('status').value = state.status;
    $('size').value = String(state.size);
    document.querySelectorAll('[data-view]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.view === state.view)));
    $('table-view').hidden = state.view !== 'table';
    $('card-view').hidden = state.view !== 'cards';
    $('result-count').textContent = state.total === null ? '' : state.total.toLocaleString('fa-IR') + ' کاربر';
    $('summary-total').textContent = state.total === null ? '—' : state.total.toLocaleString('fa-IR');
    $('summary-page').textContent = (state.page + 1).toLocaleString('fa-IR');
    $('summary-note').textContent = state.total === null ? 'تعداد کل از API دریافت نشده است.' : 'تعداد کل بر اساس پاسخ سرور';
    const rows = state.items.map(user => '<tr><td><div class="user-cell">' + avatar(user.username) + '<span class="user-name">' + escapeText(user.username || '—') + '</span></div></td><td><bdi class="email">' + escapeText(user.email || '—') + '</bdi></td><td>' + statusPill(user.status) + '</td><td>' + accountPill(Boolean(user.active)) + '</td><td><bdi class="id-value">' + escapeText(user.id || '—') + '</bdi></td><td><button class="link-button" type="button" data-detail="' + escapeText(user.id) + '">مشاهده جزئیات</button></td></tr>').join('');
    $('user-rows').innerHTML = rows || '<tr><td colspan="6" class="empty-state">نتیجه‌ای برای نمایش وجود ندارد.</td></tr>';
    $('card-view').innerHTML = state.items.map(user => '<article class="user-card"><div class="card-user">' + avatar(user.username) + '<div><h3>' + escapeText(user.username || '—') + '</h3><p><bdi class="email">' + escapeText(user.email || '—') + '</bdi></p></div></div><div class="card-foot">' + statusPill(user.status) + '<button class="link-button" type="button" data-detail="' + escapeText(user.id) + '">مشاهده جزئیات</button></div></article>').join('') || '<p class="empty-state">نتیجه‌ای برای نمایش وجود ندارد.</p>';
    const pageCount = state.total === null ? null : Math.max(1, Math.ceil(state.total / state.size));
    $('previous').disabled = state.page <= 0;
    $('next').disabled = pageCount === null ? state.items.length < state.size : state.page + 1 >= pageCount;
    const lastPage = pageCount === null ? state.page + (state.items.length === state.size ? 1 : 0) : pageCount - 1;
    const firstPage = Math.max(0, Math.min(state.page - 2, lastPage - 4));
    const visiblePages = Math.max(1, Math.min(5, lastPage + 1));
    $('page-numbers').innerHTML = Array.from({ length: visiblePages }, (_, index) => firstPage + index).map(page => '<button class="page-number" type="button" data-page="' + page + '"' + (page === state.page ? ' aria-current="page"' : '') + '>' + (page + 1).toLocaleString('fa-IR') + '</button>').join('');
    $('page-summary').textContent = state.total === null ? 'تعداد کل از سرویس گزارش نشده است' : ((state.page * state.size + (state.items.length ? 1 : 0)).toLocaleString('fa-IR') + ' تا ' + Math.min((state.page + 1) * state.size, state.total).toLocaleString('fa-IR') + ' از ' + state.total.toLocaleString('fa-IR'));
  }
  async function showDetail(id) {
    if (!id) return;
    state.userId = id;
    writeUrl();
    await loadDetail(id);
  }
  async function loadDetail(id) {
    $('list-page').hidden = true;
    $('detail-page').hidden = false;
    $('detail-title').textContent = 'جزئیات کاربر';
    $('detail-summary').innerHTML = '<p class="empty-state">در حال دریافت اطلاعات…</p>';
    $('detail-fields').innerHTML = '<p class="empty-state">در حال دریافت اطلاعات…</p>';
    try {
      const response = await apiFetch(API + '/' + encodeURIComponent(id));
      if (response.redirected) throw new Error('نشست پنل منقضی شده است؛ برای ورود دوباره صفحه را تازه‌سازی کنید.');
      if (!response.ok) throw responseError(response);
      const user = await response.json();
      const name = user.username || 'کاربر';
      $('detail-title').textContent = 'جزئیات ' + name;
      $('detail-summary').innerHTML = avatar(name) + '<div class="summary-user"><strong>' + escapeText(name) + '</strong><span>شناسه: <bdi>' + escapeText(user.id || id) + '</bdi></span></div><div class="summary-meta"><span>ایمیل</span><strong><bdi>' + escapeText(user.email || 'ثبت نشده') + '</bdi></strong></div><div class="summary-meta"><span>وضعیت</span><strong>' + statusPill(user.status) + '</strong></div><div class="summary-meta"><span>حساب</span><strong>' + accountPill(Boolean(user.active)) + '</strong></div>';
      const fields = [['شناسه کاربر', user.id], ['نام کاربری', user.username], ['ایمیل', user.email], ['وضعیت کاربر', labels[user.status] || user.status], ['وضعیت حساب', user.active ? 'فعال' : 'غیرفعال']];
      $('detail-fields').innerHTML = fields.map(([label, value]) => '<div class="readonly-field"><span>' + escapeText(label) + '</span><strong>' + escapeText(value || 'ثبت نشده') + '</strong></div>').join('');
    } catch (error) {
      $('detail-summary').innerHTML = '<p class="empty-state">' + escapeText(error.message || 'دریافت جزئیات ناموفق بود.') + '</p>';
      $('detail-fields').innerHTML = '<p class="empty-state">اطلاعات قابل نمایش نیست.</p>';
    }
  }
  function change(patch, resetPage = true, reload = true) {
    Object.assign(state, patch);
    if (resetPage) state.page = 0;
    writeUrl();
    if (reload) loadUsers();
    else render();
  }
  function showListFromHistory() {
    state.userId = null;
    $('detail-page').hidden = true;
    $('list-page').hidden = false;
    loadUsers();
  }
  document.addEventListener('click', event => {
    const detail = event.target.closest('[data-detail]');
    if (detail) showDetail(detail.dataset.detail);
    const page = event.target.closest('[data-page]');
    if (page) change({ page: Number(page.dataset.page) }, false);
  });
  document.querySelectorAll('[data-view]').forEach(button => button.addEventListener('click', () => change({ view: button.dataset.view }, false, false)));
  let searchTimer;
  $('search').addEventListener('input', event => {
    clearTimeout(searchTimer);
    const value = event.target.value;
    searchTimer = setTimeout(() => change({ q: value }), 300);
  });
  $('status').addEventListener('change', event => change({ status: event.target.value }));
  $('size').addEventListener('change', event => change({ size: Number(event.target.value) }));
  $('reset').addEventListener('click', () => change({ q: '', status: '', size: 20 }));
  $('logout').addEventListener('click', logout);
  $('previous').addEventListener('click', () => { if (state.page > 0) change({ page: state.page - 1 }, false); });
  $('next').addEventListener('click', () => { if (!$('next').disabled) change({ page: state.page + 1 }, false); });
  $('back-to-list').addEventListener('click', () => {
    if (history.state && history.state.aa) history.back();
    else {
      state.userId = null;
      writeUrl(true);
      showListFromHistory();
    }
  });
  window.addEventListener('popstate', () => {
    readUrl();
    if (state.userId) loadDetail(state.userId);
    else showListFromHistory();
  });
  readUrl();
  loadSessionInfo();
  render();
  if (state.userId) loadDetail(state.userId);
  else loadUsers();
})();