// The film's look, set before the book's scene kit loads: physically based materials and a linear colour workflow, so
// real light levels, bloom and a filmic curve can work on them. Loaded only by film.html; the book is untouched.
{
const T = window.THREE;
// every colour written as a hex or CSS string is sRGB; keep it linear inside, and hand it back as sRGB
const P = T.Color.prototype, set0 = P.setHex, sty0 = P.setStyle, get0 = P.getHex; let busy = 0;
const lin = c => c < .04045 ? c*.0773993808 : Math.pow(c*.9478672986 + .0521327014, 2.4), srgb = c => c < .0031308 ? c*12.92 : 1.055*Math.pow(c, .41666) - .055;
P.setHex = function(h){ set0.call(this, h); if (!busy){ this.r = lin(this.r); this.g = lin(this.g); this.b = lin(this.b); } return this; };
P.setStyle = function(s){ busy++; sty0.call(this, s); busy--; if (!busy){ this.r = lin(this.r); this.g = lin(this.g); this.b = lin(this.b); } return this; };
P.getHex = function(){ const c = v => Math.max(0, Math.min(255, srgb(v)*255)); return (c(this.r) << 16) ^ (c(this.g) << 8) ^ c(this.b); };
P.getStyle = function(){ return '#' + this.getHexString(); };
// Lambert (lit per corner) becomes standard (lit per pixel, a little sheen)
T.MeshLambertMaterial = class extends T.MeshStandardMaterial { constructor(p){ super(Object.assign({roughness:.86, metalness:0}, p)); } };
// colour textures are sRGB; seen far off they blend instead of sparkling
const fix = t => { t.encoding = T.sRGBEncoding; return t; };
T.CanvasTexture = class extends T.CanvasTexture { constructor(...a){ super(...a); fix(this); } };
const L0 = T.TextureLoader.prototype.load; T.TextureLoader.prototype.load = function(...a){ return fix(L0.apply(this, a)); };
}
