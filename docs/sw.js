// Keeps the page openable without internet, so the code can always be read.
const FILES = ['./', 'index.html', 'style.css', 'app.js', 'code.js', 'icons.js', 'manifest.json', 'privacy.html',
  'figtree_regular.ttf', 'figtree_medium.ttf', 'figtree_semibold.ttf', 'figtree_bold.ttf']

const CACHE = 'v6'

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(FILES)))
  self.skipWaiting()
})

// Older copies go, so an old page is never the one saved for offline.
self.addEventListener('activate', (event) => {
  event.waitUntil(caches.keys().then((names) => Promise.all(names.filter((name) => name !== CACHE).map((name) => caches.delete(name)))))
})

// Fresh from the network when there is one, saved copy when there is not.
self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET' || new URL(event.request.url).origin !== location.origin) return
  const saved = () => caches.open(CACHE).then((cache) => cache.match(event.request, { ignoreSearch: true }))
  event.respondWith(
    fetch(event.request)
      .then(async (response) => {
        // An error page must neither replace the saved copy nor be shown instead of it.
        if (!response.ok) return (await saved()) || response
        const copy = response.clone()
        caches.open(CACHE).then((cache) => cache.put(event.request, copy))
        return response
      })
      .catch(saved),
  )
})
