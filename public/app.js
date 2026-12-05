const API_BASE = '/api/notes';
const THEME_KEY = 'buku_catatan_theme';

const els = {
  sidebar: document.getElementById('sidebar'),
  sidebarOverlay: document.getElementById('sidebarOverlay'),
  menuToggle: document.getElementById('menuToggle'),
  themeToggle: document.getElementById('themeToggle'),
  searchInput: document.getElementById('searchInput'),
  newNoteBtn: document.getElementById('newNoteBtn'),
  emptyNewBtn: document.getElementById('emptyNewBtn'),
  notesCount: document.getElementById('notesCount'),
  notesList: document.getElementById('notesList'),
  editorContainer: document.getElementById('editorContainer'),
  emptyState: document.getElementById('emptyState'),
  noteTitle: document.getElementById('noteTitle'),
  noteBody: document.getElementById('noteBody'),
  updatedAt: document.getElementById('updatedAt'),
  wordCount: document.getElementById('wordCount'),
  saveStatus: document.getElementById('saveStatus'),
  pinBtn: document.getElementById('pinBtn'),
  exportBtn: document.getElementById('exportBtn'),
  deleteBtn: document.getElementById('deleteBtn'),
  colorDots: document.querySelectorAll('.color-dot'),
};

let notes = [];
let activeId = null;
let searchQuery = '';
let saveTimer = null;

async function init() {
  loadTheme();
  bindEvents();
  await fetchNotes();
  if (notes.length > 0) {
    activeId = notes[0].id;
  }
  renderAll();
}

async function fetchNotes() {
  try {
    const res = await fetch(API_BASE);
    if (!res.ok) throw new Error('Gagal memuat catatan');
    notes = await res.json();
  } catch (err) {
    console.error(err);
    els.saveStatus.textContent = 'Gagal terhubung ke server Java';
  }
}

function loadTheme() {
  const saved = localStorage.getItem(THEME_KEY) || 'light';
  document.documentElement.setAttribute('data-theme', saved);
  els.themeToggle.textContent = saved === 'dark' ? '☀️' : '🌙';
}

function toggleTheme() {
  const current = document.documentElement.getAttribute('data-theme');
  const next = current === 'dark' ? 'light' : 'dark';
  document.documentElement.setAttribute('data-theme', next);
  localStorage.setItem(THEME_KEY, next);
  els.themeToggle.textContent = next === 'dark' ? '☀️' : '🌙';
}

function getActiveNote() {
  return notes.find((n) => n.id === activeId) || null;
}

function formatDate(ts) {
  return new Intl.DateTimeFormat('id-ID', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(ts));
}

function updateStats(text) {
  const trimmed = text.trim();
  const words = trimmed ? trimmed.split(/\s+/).length : 0;
  els.wordCount.textContent = `${words} kata · ${text.length} karakter`;
}

function renderList() {
  const q = searchQuery.trim().toLowerCase();
  const filtered = notes
    .filter((n) => {
      if (!q) return true;
      return (
        (n.title || '').toLowerCase().includes(q) ||
        (n.body || '').toLowerCase().includes(q)
      );
    })
    .sort((a, b) => {
      if (a.pinned !== b.pinned) return a.pinned ? -1 : 1;
      return b.updatedAt - a.updatedAt;
    });

  els.notesCount.textContent = `${filtered.length} catatan`;
  els.notesList.innerHTML = '';

  if (filtered.length === 0) {
    const li = document.createElement('li');
    li.className = 'note-item-preview';
    li.style.padding = '12px';
    li.textContent = q ? 'Tidak ada catatan yang cocok.' : 'Belum ada catatan.';
    els.notesList.appendChild(li);
    return;
  }

  for (const note of filtered) {
    const li = document.createElement('li');
    li.className = `note-item${note.id === activeId ? ' active' : ''}`;
    li.dataset.color = note.color || 'default';
    li.innerHTML = `
      <div class="note-item-head">
        <span class="note-item-title">${escapeHtml(note.title || 'Tanpa Judul')}</span>
        ${note.pinned ? '<span class="note-item-pin" title="Disematkan">📌</span>' : ''}
      </div>
      <div class="note-item-preview">${escapeHtml((note.body || '').replace(/\s+/g, ' ').trim() || 'Catatan kosong...')}</div>
      <div class="note-item-date">${formatDate(note.updatedAt)}</div>
    `;
    li.addEventListener('click', () => {
      activeId = note.id;
      renderAll();
      closeMobileSidebar();
    });
    els.notesList.appendChild(li);
  }
}

function renderEditor() {
  const note = getActiveNote();
  if (!note) {
    els.editorContainer.classList.add('hidden');
    els.emptyState.classList.remove('hidden');
    return;
  }

  els.editorContainer.classList.remove('hidden');
  els.emptyState.classList.add('hidden');

  els.noteTitle.value = note.title || '';
  els.noteBody.value = note.body || '';
  els.updatedAt.textContent = `Diperbarui: ${formatDate(note.updatedAt)}`;
  updateStats(note.body || '');

  els.pinBtn.classList.toggle('active-pin', Boolean(note.pinned));
  els.colorDots.forEach((dot) => {
    dot.classList.toggle('active', dot.dataset.color === (note.color || 'default'));
  });
}

function renderAll() {
  renderList();
  renderEditor();
}

async function syncNote(note) {
  try {
    const res = await fetch(`${API_BASE}/${encodeURIComponent(note.id)}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        title: note.title,
        body: note.body,
        color: note.color,
        pinned: note.pinned,
      }),
    });
    if (res.ok) {
      const updated = await res.json();
      note.updatedAt = updated.updatedAt;
      els.updatedAt.textContent = `Diperbarui: ${formatDate(note.updatedAt)}`;
      els.saveStatus.textContent = 'Tersimpan';
      renderList();
    } else {
      els.saveStatus.textContent = 'Gagal menyimpan';
    }
  } catch {
    els.saveStatus.textContent = 'Gagal menyimpan';
  }
}

function handleEditorInput() {
  const note = getActiveNote();
  if (!note) return;

  note.title = els.noteTitle.value;
  note.body = els.noteBody.value;
  note.updatedAt = Date.now();

  els.saveStatus.textContent = 'Menyimpan...';
  updateStats(note.body);
  renderList();

  clearTimeout(saveTimer);
  saveTimer = setTimeout(() => syncNote(note), 300);
}

async function addNewNote() {
  try {
    const res = await fetch(API_BASE, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: '', body: '', color: 'default', pinned: false }),
    });
    if (!res.ok) return;
    const created = await res.json();
    notes.unshift(created);
    activeId = created.id;
    renderAll();
    closeMobileSidebar();
    els.noteTitle.focus();
  } catch (err) {
    console.error(err);
  }
}

async function togglePin() {
  const note = getActiveNote();
  if (!note) return;
  note.pinned = !note.pinned;
  renderAll();
  await syncNote(note);
}

async function setColor(color) {
  const note = getActiveNote();
  if (!note) return;
  note.color = color;
  renderAll();
  await syncNote(note);
}

function exportActiveNote() {
  const note = getActiveNote();
  if (!note) return;
  const filename = `${(note.title || 'catatan').replace(/[^a-z0-9\-_]+/gi, '-').toLowerCase()}.txt`;
  const content = `${note.title || 'Tanpa Judul'}\n${'='.repeat(30)}\n\n${note.body}\n`;
  const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

async function deleteActiveNote() {
  const note = getActiveNote();
  if (!note) return;
  const label = note.title ? `"${note.title}"` : 'catatan ini';
  if (!confirm(`Hapus ${label}?`)) return;

  try {
    const res = await fetch(`${API_BASE}/${encodeURIComponent(note.id)}`, {
      method: 'DELETE',
    });
    if (!res.ok) return;
    notes = notes.filter((n) => n.id !== note.id);
    activeId = notes.length > 0 ? notes[0].id : null;
    renderAll();
  } catch (err) {
    console.error(err);
  }
}

function openMobileSidebar() {
  els.sidebar.classList.add('open');
  els.sidebarOverlay.classList.remove('hidden');
}

function closeMobileSidebar() {
  els.sidebar.classList.remove('open');
  els.sidebarOverlay.classList.add('hidden');
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function bindEvents() {
  els.newNoteBtn.addEventListener('click', addNewNote);
  els.emptyNewBtn.addEventListener('click', addNewNote);
  els.noteTitle.addEventListener('input', handleEditorInput);
  els.noteBody.addEventListener('input', handleEditorInput);
  els.pinBtn.addEventListener('click', togglePin);
  els.exportBtn.addEventListener('click', exportActiveNote);
  els.deleteBtn.addEventListener('click', deleteActiveNote);
  els.themeToggle.addEventListener('click', toggleTheme);

  els.searchInput.addEventListener('input', (e) => {
    searchQuery = e.target.value;
    renderList();
  });

  els.colorDots.forEach((dot) => {
    dot.addEventListener('click', () => setColor(dot.dataset.color));
  });

  els.menuToggle.addEventListener('click', openMobileSidebar);
  els.sidebarOverlay.addEventListener('click', closeMobileSidebar);
}

init();
