// The key holder's side of Gaman. Friends use it in a browser, no install.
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
let loading = !read('friends')

class ApiError extends Error {}

async function post(path, body, token) {
  const headers = { apikey: KEY, 'content-type': 'application/json' }
  if (token) headers.authorization = 'Bearer ' + token
  // A connection that hangs counts as offline, so the screen (and the code on it) keeps redrawing.
  const signal = AbortSignal.timeout?.(10000)
  const response = await fetch(API + path, { method: 'POST', headers, body: JSON.stringify(body), signal })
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
  // Another tab may have renewed it, and an old refresh token can sign this browser out for good.
  session = read('session') || session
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

// What went wrong, in one word, for the full-screen explanations.
const reason = (error) =>
  !(error instanceof ApiError) ? 'offline' : ['bad_invite', 'own_invite', 'has_holder'].includes(error.message) ? error.message : 'other'

const PROBLEMS = {
  bad_invite: { icon: 'link', tone: 'wait', title: 'This link doesn’t work', text: 'It has expired or was already used. Ask your friend to share a new one from Gaman.', action: 'Back to your keys' },
  own_invite: { icon: 'key', tone: '', title: 'That’s your own link', text: 'Send it to a friend. When they open it, they can hold your key.', action: 'Back to your keys' },
  has_holder: { icon: 'lock-simple', tone: '', title: 'Someone already holds this key', text: 'A key has one holder at a time. Ask your friend who holds it now.', action: 'Back to your keys' },
  offline: { icon: 'wifi-slash', tone: 'wait', title: 'No internet', text: 'Connect to Wi-Fi or mobile data, then try again.', action: 'Try again', retry: true },
  other: { icon: 'warning-circle', tone: 'stop', title: 'Something went wrong', text: 'It’s on our side. Give it a moment, then try again.', action: 'Try again', retry: true },
}

// Text only ever goes in through textContent, so nothing a friend types can run here.
function el(tag, props = {}, ...children) {
  const node = document.createElement(tag)
  Object.assign(node, props)
  node.append(...children.filter(Boolean))
  return node
}

function icon(name) {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg')
  svg.setAttribute('viewBox', '0 0 256 256')
  svg.setAttribute('aria-hidden', 'true')
  svg.innerHTML = ICONS[name] || ''
  return svg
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

const tile = (name, tone = '', big = false) => el('div', { className: `tile ${tone} ${big ? 'big' : ''}`.trim() }, icon(name))
const avatar = (name, className = '') => el('div', { className: `avatar ${className}`.trim(), textContent: name.slice(0, 1).toUpperCase(), 'aria-hidden': 'true' })
const problem = (text) => text && el('div', { className: 'problem', role: 'alert' }, icon('warning-circle'), el('span', { textContent: text }))
const title = (text) => el('h1', { textContent: text })
const note = (text) => el('p', { className: 'note', textContent: text })
const label = (text) => el('p', { className: 'label', textContent: text })
const bottom = (...children) => el('div', { className: 'bottom' }, ...children)
const tray = (...children) => el('div', { className: 'tray' }, ...children)
const hero = (...children) => tray(el('div', { className: 'hero' }, ...children.filter(Boolean)))
const detail = (text) => el('small', { textContent: text })

// A whole screen for one thing: an icon, what happened, what to do about it.
function stateScreen({ icon: name, tone = '', title: heading, text }, ...actions) {
  show(
    el('div', { className: 'state' }, tile(name, tone, true), title(heading), el('p', { textContent: text })),
    actions.length ? bottom(...actions) : null,
  )
}

function skeleton() {
  const line = (width, height = 14) => { const node = el('i', { className: 'sk' }); node.style.width = width; node.style.height = height + 'px'; return node }
  const rows = [0, 1, 2].map(() => el('div', { className: 'row', ariaHidden: 'true' },
    el('i', { className: 'sk round' }),
    el('div', { className: 'text sks' }, line('38%', 16), line('58%')),
  ))
  return el('div', { className: 'tray', role: 'status', ariaLabel: 'Loading' }, ...rows)
}

const banner = (iconName, heading, text) =>
  el('div', { className: 'problem quiet', role: 'status' }, icon(iconName), el('div', { className: 'text' }, el('span', { textContent: heading }), detail(text)))

function row(lead, name, sub, { onClick, end } = {}) {
  const node = el(onClick ? 'button' : 'div', { className: 'row' },
    lead,
    el('div', { className: 'text' }, name, sub && detail(sub)),
    end,
  )
  if (onClick) { node.type = 'button'; node.onclick = onClick }
  return node
}

function bar(name, back) {
  const soft = el('button', { type: 'button', className: 'soft', ariaLabel: 'Back' }, icon('caret-left'))
  soft.onclick = back
  return el('div', { className: 'bar' }, soft, el('h2', { textContent: name }))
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
  const error = el('div')
  const showError = (text) => error.replaceChildren(problem(text))
  show(
    el('div', { className: 'fill' }),
    tile('keyhole', '', true),
    el('div', { className: 'head' }, title('What should your friend call you?'), el('p', { textContent: 'No email or password. Just a name.' })),
    el('label', { className: 'well' }, el('span', { textContent: '@' }), input),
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
    // No internet keeps the link, so Try again works. A dead link is dropped.
    if (reason(error) !== 'offline') dropInvite()
    go({ name: 'problem', why: reason(error) })
  }
}

function problemScreen() {
  const problem = PROBLEMS[view.why] || PROBLEMS.other
  const again = problem.retry && invite
  stateScreen(problem,
    button(problem.action, async () => {
      if (again) return openInvite()
      if (problem.retry) { loading = true; go({ name: 'home' }); return refresh() }
      go({ name: 'home' })
    }),
  )
}

function dropInvite() {
  invite = null
  history.replaceState(null, '', location.pathname)
}

function inviteScreen() {
  show(
    el('div', { className: 'fill' }),
    hero(avatar(inviter, 'big'), title(`Hold ${inviter}’s key?`), detail(`${inviter} sent you this link`)),
    tray(
      row(tile('eye'), 'You see their sessions', 'And answer unlock requests'),
      row(tile('eye-slash'), 'Nothing else on their phone', 'Not messages, photos or history'),
      row(tile('browser'), 'Use your usual browser', 'The key stays in it. Not a private tab'),
    ),
    problem(view.error),
    bottom(
      button('Hold the key', async () => {
        try {
          await rpc('accept_invite', { invite })
          dropInvite()
          view = { name: 'home' }
          await refresh()
        } catch (error) {
          const why = reason(error)
          if (why === 'offline') go({ name: 'invite', error: explain(error) })
          else { dropInvite(); go({ name: 'problem', why }) }
        }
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
  const rows = data.holding.map((person) => row(
    avatar(person.name),
    person.name,
    describe(person),
    { onClick: () => go({ name: 'person', id: person.id }), end: person.request ? el('span', { className: 'pill wait', textContent: 'Answer' }) : el('span', { className: 'end' }, icon('caret-right')) },
  ))
  show(
    el('div', { className: 'bar' }, el('h2', { textContent: 'Keys you hold' })),
    offline && banner('wifi-slash', 'No internet', 'Codes still work. The rest will catch up.'),
    problem(view.error),
    rows.length ? tray(...rows) : loading ? skeleton() : null,
    !rows.length && !loading && emptyHome(),
    rows.length ? el('div', { className: 'fill' }) : null,
    rows.length ? note('A new friend’s link opens here.') : null,
  )
}

function emptyHome() {
  const step = (name, text, sub) => row(tile(name), text, sub)
  return el('div', { className: 'fill empty' },
    el('div', { className: 'state' },
      tile('keyhole', '', true),
      title('No keys yet'),
      el('p', { textContent: 'A friend who wants you to hold their key sends you a link. Open it, and it shows up here.' }),
    ),
    tray(
      step('paper-plane-tilt', 'They share their link', 'From the Friends screen in Gaman'),
      step('hand-tap', 'You tap it', 'It opens in this browser, no app needed'),
      step('key', 'You hold their key', 'You see their sessions and answer unlock requests'),
    ),
  )
}

function personScreen(person) {
  if (person.request) return requestScreen(person)
  const status = person.status
  const on = locked(person)
  show(
    bar(person.name, () => go({ name: 'home' })),
    hero(
      avatar(person.name, 'big'),
      el('h1', { textContent: person.name }),
      detail(on ? `Locked for ${status.name}, since ${time(status.since)}` : 'Not locked right now'),
    ),
    offline && banner('wifi-slash', 'No internet', 'What you see may be out of date.'),
    !on && tray(row(tile('hourglass'), 'Nothing to do right now', 'If they ask to unlock, the request shows up here')),
    on && tray(
      row(tile('clock'), 'Ends', time(status.ends)),
      row(tile('squares-four'), 'Allowed apps', status.apps.join(', ') || 'Only phone and clock'),
      row(tile('first-aid'), 'Emergency passes', `${status.passesUsed} of 2 used today`),
      ...(status.reasons || []).map((reason) => row(tile('chat-text'), 'Pass reason', reason)),
    ),
    bottom(
      button('Show unlock code', async () => go({ name: 'code', id: person.id })),
      button('Stop holding this key', async () => {
        if (!confirm(`Stop holding ${person.name}’s key?`)) return
        try {
          await rpc('stop_holding', { owner_id: person.id })
          view = { name: 'home' }
          await refresh()
        } catch (error) { go({ name: 'home', error: explain(error) }) }
      }, 'plain stop'),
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
    bar('Request', () => go({ name: 'home' })),
    hero(
      avatar(request.everything ? '∞' : wanted(request), 'big square'),
      title(`${person.name} asks for ${wanted(request)}`),
      request.reason && detail(`“${request.reason}”`),
    ),
    label(`Asked for ${request.minutes} minutes${when}. Give`),
    chips,
    problem(view.error),
    bottom(
      button('Accept', () => answer(true)),
      button('Decline', () => answer(false), 'key dim'),
      button('Show unlock code', async () => go({ name: 'code', id: person.id }), 'plain'),
    ),
  )
}

async function codeScreen(person) {
  const now = Date.now() / 1000
  const code = await unlockCode(person.secret, Math.floor(now / STEP_SECONDS))
  if (view.name !== 'code') return
  const left = STEP_SECONDS - (now % STEP_SECONDS)
  const minutes = Math.ceil(left / 60)
  const lit = Math.ceil((left / STEP_SECONDS) * 36)
  const ticks = el('div', { className: 'ticks', ariaHidden: 'true' })
  for (let i = 1; i <= 36; i++) {
    const tick = el('i', { className: i <= lit ? 'on' : '' })
    tick.style.height = (i % 6 === 0 ? 100 : 55) + '%'
    ticks.append(tick)
  }
  show(
    bar('Unlock code', () => go({ name: 'person', id: person.id })),
    el('div', { className: 'fill' }),
    tray(el('div', { className: 'hero' },
      detail(`${person.name}’s unlock code`),
      el('div', { className: 'code', textContent: `${code.slice(0, 3)} ${code.slice(3)}` }),
      detail(`Changes in ${minutes} min`),
      ticks,
    )),
    tray(
      row(tile('wifi-slash'), 'Works without internet', 'Read it to them on a call'),
      row(tile('warning-circle', 'wait'), 'Only share it', 'if you want them unlocked'),
    ),
    el('div', { className: 'fill' }),
    bottom(button('Done', async () => go({ name: 'person', id: person.id }), 'key dim')),
  )
}

function render() {
  if (view.name === 'problem') return problemScreen()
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
  loading = false
  const now = JSON.stringify([data, offline, loading, view, Math.floor(Date.now() / 60000)])
  if (now !== drawn) {
    drawn = now
    render()
  }
}

async function start() {
  if (!read('name')) {
    // Without a link there is nothing to sign up for yet, and nothing to load.
    loading = false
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
