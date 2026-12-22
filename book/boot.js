// Mounts every 3D view once the core and the extension scenes are loaded.
const start = () => window.WORLD && window.WORLD.mount();
// the trailers' players wear Fresh Moves; its skins are read first
window.FRESHRIG ? window.FRESHRIG.load().then(start, e => { console.error(e); start(); }) : start();
