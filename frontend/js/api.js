// Backend URL. Change it in production (or set window.CMS_API before this script).
const IS_LOCAL = ['localhost', '127.0.0.1'].includes(location.hostname);
// After deploying the backend on Render, replace the URL below with your Render backend URL (no trailing slash).
const API_BASE = window.CMS_API || (IS_LOCAL ? 'http://localhost:8080' : 'https://cms-backend-ol02.onrender.com');

const Auth = {
  get token() { return localStorage.getItem('cms_token'); },
  save(d) { localStorage.setItem('cms_token', d.token); localStorage.setItem('cms_user', JSON.stringify(d)); },
  user() { try { return JSON.parse(localStorage.getItem('cms_user')); } catch (e) { return null; } },
  logout() { localStorage.removeItem('cms_token'); localStorage.removeItem('cms_user'); location.href = 'login.html'; }
};

async function api(path, opt = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (Auth.token) headers.Authorization = 'Bearer ' + Auth.token;
  let res;
  try {
    res = await fetch(API_BASE + path, { method: opt.method || 'GET', headers, body: opt.body ? JSON.stringify(opt.body) : undefined });
  } catch (e) {
    throw { code: 'NETWORK', message: 'Could not connect to the server. Is the backend running?' };
  }
  let data = null;
  try { data = await res.json(); } catch (e) { /* empty body */ }
  if (!res.ok) {
    if (res.status === 401 && Auth.token) Auth.logout();
    throw { code: (data && data.code) || 'ERROR', message: (data && data.message) || 'Something went wrong' };
  }
  return data;
}

const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

// Page guard: redirect if not logged in or the role is wrong
function need(role) {
  const u = Auth.user();
  if (!u || !Auth.token) { location.href = 'login.html'; return null; }
  if (role && u.role !== role) { location.href = u.role === 'CMS_TEAM' ? 'cms-dashboard.html' : 'owner-dashboard.html'; return null; }
  return u;
}

// Styled confirm popup (replaces the browser's default confirm box). Returns a Promise<boolean>.
function askConfirm(title, message, okLabel) {
  return new Promise(resolve => {
    const old = document.getElementById('cfm'); if (old) old.remove();
    document.body.insertAdjacentHTML('beforeend', `<div class="ov" id="cfm"><div class="card shadow md cfm" role="dialog" aria-modal="true">
      <h3>${esc(title)}</h3><p>${esc(message)}</p>
      <div class="row" style="justify-content:flex-end;margin-top:16px"><button type="button" class="btn sm ghost" id="cfm-no">Cancel</button><button type="button" class="btn sm danger" id="cfm-ok">${esc(okLabel || 'Delete')}</button></div></div></div>`);
    const box = document.getElementById('cfm');
    const done = v => { document.removeEventListener('keydown', key); box.remove(); resolve(v); };
    const key = e => { if (e.key === 'Escape') done(false); };
    document.addEventListener('keydown', key);
    box.onclick = e => { if (e.target === box) done(false); };
    document.getElementById('cfm-no').onclick = () => done(false);
    document.getElementById('cfm-ok').onclick = () => done(true);
    document.getElementById('cfm-no').focus();
  });
}

const ICONS = {
  book: '<path d="M4 4h12a4 4 0 0 1 4 4v12H8a4 4 0 0 1-4-4z"/><circle cx="12" cy="10" r="2.5"/><path d="M8 17c.5-2 2-3 4-3s3.5 1 4 3"/>',
  check: '<path d="M20 6 9 17l-5-5"/>', x: '<path d="M18 6 6 18M6 6l12 12"/>',
  out: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  org: '<path d="M3 21h18M5 21V7l7-4 7 4v14M9 9h1M14 9h1M9 13h1M14 13h1M10 21v-4h4v4"/>',
  shield: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="m9 12 2 2 4-4"/>',
  eye: '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>',
  lock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  home: '<path d="M3 11 12 3l9 8M5 10v10h5v-6h4v6h5V10"/>',
  grid: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  login: '<path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4M10 17l5-5-5-5M15 12H3"/>',
  userplus: '<circle cx="9" cy="8" r="4"/><path d="M2 21c0-4 3-6 7-6s7 2 7 6M19 8v6M16 11h6"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7"/>',
  dash: '<rect x="3" y="3" width="8" height="10" rx="1.5"/><rect x="13" y="3" width="8" height="6" rx="1.5"/><rect x="13" y="11" width="8" height="10" rx="1.5"/><rect x="3" y="15" width="8" height="6" rx="1.5"/>'
};
const ic = n => `<svg class="i" viewBox="0 0 24 24">${ICONS[n] || ''}</svg>`;
let _lg = 0;
const LOGO = sub => `<div class="logo"><svg viewBox="0 0 36 36" aria-hidden="true"><defs><linearGradient id="lg${++_lg}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0f172a"/><stop offset="1" stop-color="#1e40af"/></linearGradient></defs><rect width="36" height="36" rx="10" fill="url(#lg${_lg})"/><circle cx="18" cy="18" r="14" fill="none" stroke="#fff" stroke-width="1.5" opacity=".4"/><circle cx="18" cy="14.5" r="4" fill="#fff"/><path d="M10.5 27c0-4.5 3.3-7 7.5-7s7.5 2.5 7.5 7z" fill="#fff"/><circle cx="27.5" cy="9.5" r="5.5" fill="#fbbf24"/><rect x="26.6" y="6.4" width="1.8" height="6.2" rx=".9" fill="#0f172a"/><rect x="24.4" y="8.6" width="6.2" height="1.8" rx=".9" fill="#0f172a"/></svg><span>CMS<small>${sub || 'Contact Management System'}</small></span></div>`;

// Always-visible top navbar for login / signup / pending / owner pages
function NAVBAR() {
  const u = Auth.user();
  const here = location.pathname.split('/').pop() || 'index.html';
  const dash = u && u.role === 'CMS_TEAM' ? 'cms-dashboard.html' : 'owner-dashboard.html';
  const right = (u && Auth.token)
    ? `<a class="btn sm ghost" href="${dash}">${ic('dash')}Dashboard</a><button class="btn sm" type="button" onclick="Auth.logout()">${ic('out')}Log out</button>`
    : `<a class="btn sm ${here === 'login.html' ? '' : 'ghost'}" href="login.html">${ic('login')}Log in</a><a class="btn sm ${here === 'signup.html' ? '' : 'ghost'}" href="signup.html">${ic('userplus')}Sign up</a>`;
  return `<header class="topbar"><a href="index.html" class="tb-logo" aria-label="CMS home">${LOGO()}</a>
    <nav class="tb-links"><a href="index.html">${ic('home')}Home</a><a href="index.html#features">${ic('grid')}Features</a><a href="index.html#how">${ic('clock')}How it works</a></nav>
    <div class="tb-right">${right}</div></header>`;
}
if (document.querySelector('.auth') && !document.querySelector('.topbar')) {
  document.body.insertAdjacentHTML('afterbegin', NAVBAR());
}

// Decorative background for login / signup / pending / owner pages
(function () {
  const a = document.querySelector('.auth');
  if (!a || a.querySelector('.deco')) return;
  const card = (n, p, g, c, cls) => `<div class="dc ${cls}"><span class="dav" style="background:${c}">${ic('user')}</span><span><b>${n}</b><small>${p}</small></span><em>${g}</em></div>`;
  a.insertAdjacentHTML('afterbegin', `<div class="deco" aria-hidden="true">
    <i class="blob b1"></i><i class="blob b2"></i><i class="blob b3"></i>
    <div class="side-l">
      <p class="dtag">All your people,<br>one tidy list.</p>
      ${card('Priya Das', '98765 43210', 'Friends', '#1d4ed8', 'c1')}
      ${card('Rahul Verma', 'rahul@mail.com', 'Work', '#0d9488', 'c2')}
      ${card('Mom', '99887 76655', 'Family', '#7c3aed', 'c3')}
    </div>
    <div class="side-r">
      <div class="dc srch c4"><svg class="i" viewBox="0 0 24 24"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg><span>Search contacts</span></div>
      <div class="dc grp c5"><b>Groups</b>
        <div class="chips"><span style="background:#dbeafe;color:#1d4ed8">Friends <u>12</u></span><span style="background:#ccfbf1;color:#0f766e">Work <u>8</u></span><span style="background:#ede9fe;color:#6d28d9">Family <u>5</u></span><span style="background:#fef3c7;color:#b45309">Clients <u>3</u></span></div>
      </div>
      <div class="dc ok c6"><svg class="i" viewBox="0 0 24 24"><path d="M20 6 9 17l-5-5"/></svg><span>Contact saved</span></div>
    </div></div>`);
})();

// Show / hide password (eye button) on every password field
(function () {
  const EYE = '<svg class="i" viewBox="0 0 24 24"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>';
  const EYE_OFF = '<svg class="i" viewBox="0 0 24 24"><path d="M17.9 17.9A10.9 10.9 0 0 1 12 20C5 20 1 12 1 12a18.5 18.5 0 0 1 5.1-5.9M9.9 4.2A9.9 9.9 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.2 3.2M14.1 14.1a3 3 0 1 1-4.2-4.2M1 1l22 22"/></svg>';
  window.addEyes = function (root) {
  (root || document).querySelectorAll('input[type=password]').forEach(inp => {
    if (inp.parentNode.classList.contains('pwwrap')) return;
    const w = document.createElement('div'); w.className = 'pwwrap';
    inp.parentNode.insertBefore(w, inp); w.appendChild(inp);
    const b = document.createElement('button');
    b.type = 'button'; b.className = 'eye'; b.innerHTML = EYE;
    b.setAttribute('aria-label', 'Show password'); b.title = 'Show password';
    b.onclick = () => {
      const show = inp.type === 'password';
      inp.type = show ? 'text' : 'password';
      b.innerHTML = show ? EYE_OFF : EYE;
      const t = show ? 'Hide password' : 'Show password';
      b.setAttribute('aria-label', t); b.title = t;
    };
    w.appendChild(b);
  });
  };
  window.addEyes();
})();

// Mobile dashboard: logo + company name on top, all options inside a hamburger menu
(function () {
  const init = () => {
    const side = document.querySelector('.side');
    if (!side || side.querySelector('.mtog')) return;
    const MENU = '<path d="M4 7h16M4 12h16M4 17h16"/>';
    const CLOSE = '<path d="M18 6 6 18M6 6l12 12"/>';
    const b = document.createElement('button');
    b.type = 'button'; b.className = 'mtog'; b.setAttribute('aria-label', 'Open menu'); b.setAttribute('aria-expanded', 'false');
    const set = open => {
      side.classList.toggle('open', open);
      b.setAttribute('aria-expanded', open);
      b.setAttribute('aria-label', open ? 'Close menu' : 'Open menu');
      b.innerHTML = `<svg class="i" viewBox="0 0 24 24">${open ? CLOSE : MENU}</svg>`;
    };
    set(false);
    b.onclick = e => { e.stopPropagation(); set(!side.classList.contains('open')); };
    side.addEventListener('click', e => { if (e.target.closest('.nav')) set(false); });
    document.addEventListener('click', e => { if (!side.contains(e.target)) set(false); });
    document.addEventListener('keydown', e => { if (e.key === 'Escape') set(false); });
    side.appendChild(b);
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
