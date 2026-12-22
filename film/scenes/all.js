for (const s of (new URLSearchParams(location.search).get('s') || 's01').split(',')) document.write(`<script src="../film/scenes/${s}.js"><\/script>`);
