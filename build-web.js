// takvim.html -> www/index.html (iskelet eklenir, yazı tipleri pakete gömülür)
const fs = require('fs'), path = require('path');
let html = fs.readFileSync('src/takvim.html', 'utf8');

// Google Fonts bağlantılarını çıkar
html = html.replace(/<link[^>]*fonts\.(googleapis|gstatic)\.com[^>]*>\s*/g, '');

// Yazı tiplerini www/fonts içine kopyala
fs.rmSync('www', { recursive: true, force: true });
fs.mkdirSync('www/fonts', { recursive: true });
const links = [];
const fams = { figtree: [400, 500, 600, 700], outfit: [500, 600] };
for (const [pkg, weights] of Object.entries(fams)) {
  const src = path.join('node_modules', '@fontsource', pkg);
  const dst = path.join('www', 'fonts', pkg);
  fs.mkdirSync(path.join(dst, 'files'), { recursive: true });
  for (const f of fs.readdirSync(path.join(src, 'files'))) {
    if (/-(latin|latin-ext)-\d+-normal\.woff2$/.test(f)) fs.copyFileSync(path.join(src, 'files', f), path.join(dst, 'files', f));
  }
  for (const w of weights) {
    // yalnızca latin ve latin-ext (Türkçe harfler için gerekli) parçalarını kullan
    const css = fs.readFileSync(path.join(src, `${w}.css`), 'utf8');
    const keep = css.split('/*').filter(b => /^\s*\S*-(latin|latin-ext)-\d+-normal\s*\*\//.test(b)).map(b => '/*' + b).join('');
    fs.writeFileSync(path.join(dst, `${w}.css`), keep);
    links.push(`<link rel="stylesheet" href="fonts/${pkg}/${w}.css">`);
  }
}

const head = '<!doctype html><html lang="tr"><head><meta charset="utf-8">' +
  '<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">' +
  links.join('') +
  '<style>:root{color-scheme:light;padding-block:env(safe-area-inset-top,0px) env(safe-area-inset-bottom,0px)} body{margin:0;font:14px system-ui} img{max-width:100%} [hidden]{display:none!important}</style>' +
  '</head><body>';
fs.writeFileSync('www/index.html', head + html + '</body></html>');
console.log('www/index.html hazır,', Math.round(fs.statSync('www/index.html').size / 1024), 'KB');
