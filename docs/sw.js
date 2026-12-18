// Keeps the page openable without internet, so the code can always be read.
const FILES = ['./', 'index.html', 'style.css', 'app.js', 'code.js', 'icons.js', 'manifest.json',
  'figtree_regular.ttf', 'figtree_medium.ttf', 'figtree_semibold.ttf', 'figtree_bold.ttf']

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open('v2').then((cache) => cache.addAll(FILES)))
  self.skipWaiting()
})

// Fresh from the network when there is one, saved copy when there is not.
self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET' || new URL(event.request.url).origin !== location.origin) return
  event.respondWith(
    fetch(event.request)
      .then((response) => {
        const copy = response.clone()
        caches.open('v2').then((cache) => cache.put(event.request, copy))
        return response
      })
      .catch(() => caches.match(event.request, { ignoreSearch: true })),
  )
})
