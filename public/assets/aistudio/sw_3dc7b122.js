const CACHE_NAME = 'markoking-tv-v1';
const urlsToCache = [
    './',
    './index.html',
    './style.css',
    './app.js',
    './icon.png',
    './manifest.json',
    'https://cdn.plyr.io/3.7.8/plyr.css',
    'https://unpkg.com/boxicons@2.1.4/css/boxicons.min.css'
];

self.addEventListener('install', event => {
    self.skipWaiting();
    event.waitUntil(caches.open(CACHE_NAME).then(cache => { return cache.addAll(urlsToCache); }));
});

self.addEventListener('activate', event => {
    event.waitUntil(clients.claim());
});

self.addEventListener('fetch', event => {
    event.respondWith(
        caches.match(event.request).then(response => {
            return response || fetch(event.request);
        }).catch(() => {
            return caches.match('./index.html');
        })
    );
});