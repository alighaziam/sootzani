(() => {
  'use strict';
  const API = '/api/users';
  const $ = (id) => document.getElementById(id);
  const state = { page: 0, size: 20, q: '', status: '', view: 'table', sortBy: 'username', asc: true, total: null, items: [], loading: false };
  const labels = { ACTIVE: 'فعال', INACTIVE: 'غیرفعال', PENDING: 'در انتظار', UNKNOWN: 'نامشخص' };

  function readUrl() {
    const p = new URLSearchParams(location.search);
    state.page = Math.max(0, Number.parseInt(p.get('page') || '0', 10) || 0);
    state.size = [10, 20, 50].includes(Number(p.get('size'))) ? Number(p.get('size')) : 20;
    state.q = p.get('q') || '';
    state.status = ['ACTIVE', 'INACTIVE', 'PENDING'].includes(p.get('status')) ? p.get('status') : '';
    state.view = p.get('view') === 'cards' ? 'cards' : 'table';
    state.sortBy = p.get('sortBy') || 'username';
    state.asc = p.get('asc') !== 'false';
  }
  function writeUrl() {
    const p = new URLSearchParams();
    if (state.page) p.set('page', String(state.page));
    if (state.size !== 20) p.set('size', String(state.size));
    if (state.q) p.set('q', state.q);
    if (state.status) p.set('status', state.status);
    if (state.view !== 'table') p.set('view', state.view);
    if (state.sortBy !== 'username') p.set('sortBy', state.sortBy);
    if (!state.asc) p.set('asc', 'false');
    history.pushState(null, '', location.pathname + (p.size ? '?' + p.toString() : ''));
  }
  function filters() {
    const result = [];
    if (state.q.trim()) {
      result.push({ key: 'username', operand: 'LIKE', value: state.q.trim() });
      // The backend accepts a list of AND criteria. Search is therefore deliberately
      // scoped to username until the API exposes an OR-capable search contract.
    }
    if (state.status) result.push({ key: 'status', operand: '=', value: state.status });
    return result;
  }
  function escapeText(value) {
    return String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  }
  function statusPill(status) {
    const key = labels[status] ? status : 'UNKNOWN';
    return '<span class="pill ' + key.toLowerCase() + '">' + labels[key] + '</span>';
  }
  function setFeedback(message, error = false) {
    $('feedback').textContent = message;
    $('feedback').classList.toggle('error', error);
  }
  function normalizeResponse(data) {
    if (Array.isArray(data)) return { items: data, total: null, page: state.page, size: state.size };
    if (data && Array.isArray(data.items)) return data;
    throw new Error('ساختار پاسخ سرویس کاربران قابل شناسایی نیست.');
  }
  async function loadUsers() {
    if (state.loading) return;
    state.loading = true;
    setFeedback('در حال دریافت کاربران…');
    $('user-rows').innerHTML = '<tr><td colspan="5" class="empty-state">در حال بارگذاری…</td></tr>';
    try {
      const url = API + '/search?page=' + state.page + '&size=' + state.size + '&sortBy=' + encodeURIComponent(state.sortBy) + '&asc=' + state.asc;
      const response = await fetch(url, { method: 'POST', credentials: 'same-origin', headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' }, body: JSON.stringify(filters()) });
      if (response.status === 401) throw new Error('برای مشاهده کاربران وارد سامانه شوید (401).');
      if (response.status === 403) throw new Error('دسترسی به مدیریت کاربران برای حساب شما مجاز نیست (403).');
      if (!response.ok) throw new Error('دریافت کاربران ناموفق بود. کد پاسخ: ' + response.status);
      const data = normalizeResponse(await response.json());
      state.items = data.items;
      state.total = Number.isFinite(Number(data.total)) ? Number(data.total) : null;
      render();
      setFeedback(state.items.length ? 'اطلاعات کاربران با موفقیت دریافت شد.' : 'کاربری با این مشخصات پیدا نشد.');
    } catch (error) {
      state.items = [];
      state.total = null;
      render();
      setFeedback(error.message || 'ارتباط با سرویس کاربران برقرار نشد.', true);
    } finally { state.loading = false; }
  }
  function render() {
    $('search').value = state.q;
    $('status').value = state.status;
    $('size').value = String(state.size);
    document.querySelectorAll('[data-view]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.view === state.view)));
    $('table-view').hidden = state.view !== 'table';
    $('card-view').hidden = state.view !== 'cards';
    $('result-count').textContent = state.total === null ? '' : state.total.toLocaleString('fa-IR') + ' نتیجه';
    const rows = state.items.map(u => '<tr><td class="user-name">' + escapeText(u.username) + '</td><td><bdi class="email">' + escapeText(u.email) + '</bdi></td><td>' + statusPill(u.status) + '</td><td>' + (u.active ? '<span class="pill active">فعال</span>' : '<span class="pill inactive">غیرفعال</span>') + '</td><td><button class="link-button" data-detail="' + escapeText(u.id) + '">مشاهده جزئیات</button></td></tr>').join('');
    $('user-rows').innerHTML = rows || '<tr><td colspan="5" class="empty-state">نتیجه‌ای برای نمایش وجود ندارد.</td></tr>';
    $('card-view').innerHTML = state.items.map(u => '<article class="user-card"><div><h3>' + escapeText(u.username) + '</h3><p><bdi class="email">' + escapeText(u.email) + '</bdi></p></div><div class="card-foot">' + statusPill(u.status) + '<button class="link-button" data-detail="' + escapeText(u.id) + '">جزئیات</button></div></article>').join('') || '<div class="empty-state">نتیجه‌ای برای نمایش وجود ندارد.</div>';
    const pageCount = state.total === null ? null : Math.max(1, Math.ceil(state.total / state.size));
    $('previous').disabled = state.page <= 0;
    $('next').disabled = pageCount === null ? state.items.length < state.size : state.page + 1 >= pageCount;
    const last = pageCount === null ? state.page + (state.items.length === state.size ? 1 : 0) : pageCount - 1;
    const start = Math.max(0, Math.min(state.page - 2, last - 4));
    $('page-numbers').innerHTML = Array.from({length: Math.max(1, Math.min(5, last + 1))}, (_, i) => start + i).map(n => '<button class="page-number" type="button" data-page="' + n + '"' + (n === state.page ? ' aria-current="page"' : '') + '>' + (n + 1).toLocaleString('fa-IR') + '</button>').join('');
    $('page-summary').textContent = state.total === null ? 'تعداد کل از سرویس گزارش نشده است' : ((state.page * state.size + (state.items.length ? 1 : 0)).toLocaleString('fa-IR') + ' تا ' + Math.min((state.page + 1) * state.size, state.total).toLocaleString('fa-IR') + ' از ' + state.total.toLocaleString('fa-IR'));
  }
  async function showDetail(id) {
    $('detail-panel').hidden = false;
    $('detail-content').textContent = 'در حال دریافت اطلاعات…';
    $('detail-panel').scrollIntoView({ behavior: 'smooth', block: 'start' });
    try {
      const response = await fetch(API + '/' + encodeURIComponent(id), { credentials: 'same-origin', headers: { 'Accept': 'application/json' } });
      if (!response.ok) throw new Error(response.status === 403 ? 'اجازه مشاهده این کاربر را ندارید.' : 'دریافت جزئیات ناموفق بود (' + response.status + ').');
      const u = await response.json();
      const fields = [['شناسه', u.id], ['نام کاربری', u.username], ['ایمیل', u.email], ['وضعیت', labels[u.status] || u.status || 'نامشخص'], ['حساب کاربری', u.active ? 'فعال' : 'غیرفعال']];
      $('detail-content').innerHTML = fields.map(([name, value]) => '<div class="detail-item"><span>' + escapeText(name) + '</span><strong>' + escapeText(value) + '</strong></div>').join('');
      $('detail-title').textContent = 'جزئیات ' + (u.username || 'کاربر');
    } catch (e) { $('detail-content').textContent = e.message; }
  }
  function change(patch, resetPage = true) {
    Object.assign(state, patch);
    if (resetPage) state.page = 0;
    writeUrl();
    loadUsers();
  }
  document.addEventListener('click', e => {
    const detail = e.target.closest('[data-detail]');
    if (detail) showDetail(detail.dataset.detail);
    const page = e.target.closest('[data-page]');
    if (page) change({ page: Number(page.dataset.page) }, false);
  });
  document.querySelectorAll('[data-view]').forEach(b => b.addEventListener('click', () => change({ view: b.dataset.view }, false)));
  $('search').addEventListener('input', e => { clearTimeout(window.__aaSearchDelay); window.__aaSearchDelay = setTimeout(() => change({ q: e.target.value }), 350); });
  $('status').addEventListener('change', e => change({ status: e.target.value }));
  $('size').addEventListener('change', e => change({ size: Number(e.target.value) }));
  $('reset').addEventListener('click', () => change({ q: '', status: '', size: 20 }));
  $('previous').addEventListener('click', () => { if (state.page > 0) change({ page: state.page - 1 }, false); });
  $('next').addEventListener('click', () => { if (!$('next').disabled) change({ page: state.page + 1 }, false); });
  $('close-detail').addEventListener('click', () => { $('detail-panel').hidden = true; });
  window.addEventListener('popstate', () => { readUrl(); loadUsers(); });
  readUrl();
  loadUsers();
})();