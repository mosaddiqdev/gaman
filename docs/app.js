// The key holder's side of Study Lock. Friends use it in a browser, no install.
const API = 'https://rihaynfoonfxbmdbovfk.supabase.co'
const KEY = 'sb_publishable_1n2DlGAMT2HFerwnRVEo8g_3sk25RZT'
const app = document.getElementById('app')

const read = (name) => { try { return JSON.parse(localStorage.getItem(name)) } catch { return null } }
const write = (name, value) => { try { localStorage.setItem(name, JSON.stringify(value)) } catch {} }

let session = read('session')
let data = read('friends') || { holding: [] }
let invite = new URLSearchParams(location.hash.slice(1)).get('invite')
let inviter = null
let view = { name: 'home' }
let offline = false

class ApiError extends Error {}

async function post(path, body, token) {
  const headers = { apikey: KEY, 'content-type': 'application/json' }
  if (token) headers.authorization = 'Bearer ' + token
  const response = await fetch(API + path, { method: 'POST', headers, body: JSON.stringify(body) })
  const text = await response.text()
  const value = text ? JSON.parse(text) : null
  if (!response.ok) throw new ApiError(value?.message || value?.msg || String(response.status))
  return value
}

function keep(value) {
  session = { access: value.access_token, refresh: value.refresh_token, expires: Date.now() + value.expires_in * 1000 }
  write('session', session)
}

async function token() {
  if (!session) keep(await post('/auth/v1/signup', { data: {} }))
  else if (Date.now() > session.expires - 60000) {
    keep(await post('/auth/v1/token?grant_type=refresh_token', { refresh_token: session.refresh }))
  }
  return session.access
}

const rpc = async (name, args = {}) => post('/rest/v1/rpc/' + name, args, await token())

const MESSAGES = {
  name_taken: 'That name is taken. Try another.',
  bad_invite: 'This link has expired or was already used. Ask your friend for a new one.',
  own_invite: 'This is your own link. Send it to a friend.',
  has_holder: 'Someone already holds this key.',
  gone: 'That request is no longer waiting.',
}
const explain = (error) =>
  error instanceof ApiError ? MESSAGES[error.message] || 'Something went wrong. Try again.' : 'No internet. Try again.'

// Text only ever goes in through textContent, so nothing a friend types can run here.
function el(tag, props = {}, ...children) {
  const node = document.createElement(tag)
  Object.assign(node, props)
  node.append(...children.filter(Boolean))
  return node
}

function button(label, onClick, className = 'key') {
  const node = el('button', { type: 'button', className, textContent: label })
  node.onclick = async () => {
    node.disabled = true
    await onClick()
    node.disabled = false
  }
  return node
}

const problem = (text) => text && el('p', { textContent: text, role: 'alert' })
const title = (text) => el('h1', { textContent: text })
const note = (text) => el('p', { textContent: text })
const bottom = (...children) => el('div', { className: 'bottom' }, ...children)
const row = (name, detail, onClick) => {
  const node = el(onClick ? 'button' : 'div', { className: 'row', textContent: name }, el('small', { textContent: detail }))
  if (onClick) node.onclick = onClick
  return node
}

function show(...children) {
  app.replaceChildren(...children.filter(Boolean))
}

function go(next) {
  view = next
  render()
}

const time = (millis) => new Date(millis).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })
const clock = (minute) => time(new Date().setHours(Math.floor(minute / 60), minute % 60))
const locked = (person) => person.status?.locked && person.status.ends > Date.now()
const wanted = (request) => (request.everything ? 'everything' : request.apps.join(', '))

function nameScreen() {
  const input = el('input', { autocomplete: 'nickname', maxLength: 20, placeholder: 'your name' })
  input.setAttribute('aria-label', 'Your name')
  input.oninput = () => { input.value = input.value.toLowerCase().replace(/[^a-z0-9_]/g, '') }
  const save = async () => {
    if (input.value.length < 3) return showError('Use at least 3 characters.')
    try {
      await rpc('claim_username', { name: input.value })
      write('name', input.value)
      await openInvite()
    } catch (error) { showError(explain(error)) }
  }
  const error = el('p', { role: 'alert' })
  const showError = (text) => { error.textContent = text }
  show(
    title('What should your friend call you?'),
    note('No email or password. Just a name.'),
    input,
    error,
    bottom(button('Continue', save)),
  )
}

async function openInvite() {
  if (!invite) return refresh()
  try {
    inviter = await rpc('peek_invite', { invite })
    go({ name: 'invite' })
  } catch (error) {
    dropInvite()
    go({ name: 'home', error: explain(error) })
  }
}

function dropInvite() {
  invite = null
  history.replaceState(null, '', location.pathname)
}

function inviteScreen() {
  show(
    el('div', { className: 'center' },
      title(`Hold ${inviter}’s key?`),
      note('You’ll see their sessions and answer their unlock requests. You won’t see anything else on their phone.'),
      note('Open this in your usual browser, not a private tab. The key stays in this browser.'),
      problem(view.error),
    ),
    bottom(
      button('Hold the key', async () => {
        try {
          await rpc('accept_invite', { invite })
          dropInvite()
          view = { name: 'home' }
          await refresh()
        } catch (error) { go({ name: 'invite', error: explain(error) }) }
      }),
      button('No thanks', async () => { dropInvite(); go({ name: 'home' }) }, 'key dim'),
    ),
  )
}

function describe(person) {
  if (person.request) return 'Asking to unlock'
  if (!locked(person)) return 'Not locked'
  return `Locked, ${Math.ceil((person.status.ends - Date.now()) / 60000)} min left`
}

function homeScreen() {
  const list = el('div', { className: 'rows' },
    ...data.holding.map((person) => row(person.name, describe(person), () => go({ name: 'person', id: person.id }))),
  )
  show(
    title('Keys you hold'),
    offline && note('No internet. Codes still work.'),
    problem(view.error),
    data.holding.length ? list : note('None yet. When a friend sends you their link, open it here.'),
  )
}

function personScreen(person) {
  if (person.request) return requestScreen(person)
  const status = person.status
  const rows = locked(person) && el('div', { className: 'rows' },
    row('Ends', time(status.ends)),
    row('Allowed apps', status.apps.join(', ') || 'Only phone and clock'),
    row('Emergency passes', `${status.passesUsed} of 2 used today`),
    ...(status.reasons || []).map((reason) => row('Pass reason', reason)),
  )
  show(
    title(person.name),
    note(locked(person) ? `Locked for ${status.name}, since ${time(status.since)}.` : 'Not locked right now.'),
    offline && note('No internet, so this may be out of date.'),
    rows,
    bottom(
      button('Show unlock code', async () => go({ name: 'code', id: person.id })),
      button('Back', async () => go({ name: 'home' }), 'key dim'),
      button('Stop holding this key', async () => {
        if (!confirm(`Stop holding ${person.name}’s key?`)) return
        try {
          await rpc('stop_holding', { owner_id: person.id })
          view = { name: 'home' }
          await refresh()
        } catch (error) { go({ name: 'home', error: explain(error) }) }
      }, 'chip'),
    ),
  )
}

function requestScreen(person) {
  const request = person.request
  if (view.requestId !== request.id) view = { ...view, requestId: request.id, give: request.minutes }
  const options = [...new Set([5, 15, 30, request.minutes])].filter((m) => m <= request.minutes).sort((a, b) => a - b)
  const chips = el('div', { className: 'chips' }, ...options.map((minutes) => {
    const chip = button(`${minutes} min`, async () => go({ ...view, give: minutes }), 'chip')
    chip.setAttribute('aria-pressed', String(view.give === minutes))
    return chip
  }))
  const answer = async (accept) => {
    try {
      await rpc('answer_request', { request: request.id, accept, give_minutes: view.give })
      view = { name: 'person', id: person.id }
      await refresh()
    } catch (error) { go({ ...view, error: explain(error) }) }
  }
  const when = request.from == null ? '' : ` from ${clock(request.from)}`
  show(
    title(`${person.name} asks for ${wanted(request)}`),
    request.reason && note(`“${request.reason}”`),
    el('p', { className: 'label', textContent: `Asked for ${request.minutes} minutes${when}. Give` }),
    chips,
    problem(view.error),
    bottom(
      button('Accept', () => answer(true)),
      button('Decline', () => answer(false), 'key dim'),
      button('Show unlock code', async () => go({ name: 'code', id: person.id }), 'chip'),
    ),
  )
}

async function codeScreen(person) {
  const now = Date.now() / 1000
  const code = await unlockCode(person.secret, Math.floor(now / STEP_SECONDS))
  if (view.name !== 'code') return
  const minutes = Math.ceil((STEP_SECONDS - (now % STEP_SECONDS)) / 60)
  show(
    el('p', { textContent: `${person.name}’s unlock code` }),
    el('div', { className: 'center' },
      el('div', { className: 'code', textContent: `${code.slice(0, 3)} ${code.slice(3)}` }),
      note(`Changes in ${minutes} min. Works without internet.`),
    ),
    note('Only share it if you want them unlocked.'),
    bottom(button('Done', async () => go({ name: 'person', id: person.id }), 'key dim')),
  )
}

function render() {
  if (view.name === 'invite') return inviteScreen()
  const person = data.holding.find((p) => p.id === view.id)
  if (view.name === 'code' && person) return codeScreen(person)
  if (view.name === 'person' && person) return personScreen(person)
  homeScreen()
}

// Redraw only on a change, so a tap or focus is not lost every few seconds.
let drawn = ''
async function refresh() {
  try {
    data = await rpc('friends')
    offline = false
    write('friends', data)
  } catch (error) {
    offline = !(error instanceof ApiError)
  }
  const now = JSON.stringify([data, offline, view, Math.floor(Date.now() / 60000)])
  if (now !== drawn) {
    drawn = now
    render()
  }
}

async function start() {
  if (!read('name')) {
    // Without a link there is nothing to sign up for yet.
    return invite ? nameScreen() : render()
  }
  if (invite) return openInvite()
  render()
  await refresh()
}

start()
setInterval(() => {
  if (!document.hidden && read('name') && view.name !== 'invite') refresh()
}, 5000)
window.addEventListener('hashchange', () => location.reload())
if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js')
