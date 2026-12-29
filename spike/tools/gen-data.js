// Generates spike data from Natural Earth 110m land (public domain).
// usage: node gen-data.js <ne_110m_land.geojson> <out-dir-a> <out-dir-b>
const fs = require('fs');
const [src, outA, outB] = process.argv.slice(2);
const gj = JSON.parse(fs.readFileSync(src, 'utf8'));
const rings = [];
for (const f of gj.features) {
  const g = f.geometry;
  const polys = g.type === 'Polygon' ? [g.coordinates] : g.coordinates;
  for (const p of polys) rings.push(p[0]); // exterior ring only
}
let bytes = 2;
for (const r of rings) bytes += 2 + r.length * 4;
const buf = Buffer.alloc(bytes);
let o = 0;
buf.writeUInt16LE(rings.length, o); o += 2;
let pts = 0;
for (const r of rings) {
  buf.writeUInt16LE(r.length, o); o += 2;
  for (const [lon, lat] of r) {
    buf.writeInt16LE(Math.round(lon * 100), o); o += 2;
    buf.writeInt16LE(Math.round(lat * 100), o); o += 2;
    pts++;
  }
}
fs.writeFileSync(outA + '/land110.bin', buf);
fs.copyFileSync(src, outB + '/land110.geojson');
console.log('rings', rings.length, 'points', pts, 'bytes', bytes);

// 40-point ascent path: great circle from LC-39A heading 50 degrees (ENE) over 0..1800 km.
const R = 6371, d2r = Math.PI / 180, r2d = 180 / Math.PI;
const lat1 = 28.6084 * d2r, lon1 = -80.6043 * d2r, brg = 50 * d2r;
const out = [];
for (let i = 0; i < 40; i++) {
  const dist = (Math.pow(i / 39, 1.6) * 1800) / R;
  const lat2 = Math.asin(Math.sin(lat1) * Math.cos(dist) + Math.cos(lat1) * Math.sin(dist) * Math.cos(brg));
  const lon2 = lon1 + Math.atan2(Math.sin(brg) * Math.sin(dist) * Math.cos(lat1), Math.cos(dist) - Math.sin(lat1) * Math.sin(lat2));
  out.push([+(lat2 * r2d).toFixed(4), +(lon2 * r2d).toFixed(4)]);
}
console.log(out.map(p => `${p[0]}, ${p[1]}`).join(',\n'));
