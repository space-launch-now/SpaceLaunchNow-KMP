// Run: node --test scripts/aso/test
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync, verify } from 'node:crypto';
import { gzipSync } from 'node:zlib';
import { toCsv, fromCsv } from '../lib/csv.mjs';
import { createClient, tokenFromEnv } from '../../appstore-iap/asc.mjs';
import {
  parseReport,
  aggregateDaily,
  mergeDaily,
  normalizeDaily,
  weekStart,
  weeklyFromDaily,
  flagLines,
  dailyInstances,
  instanceRows,
  createOngoingRequest,
} from '../lib/analytics.mjs';
import { rankRow, mergeRanks, fetchRanks } from '../lib/rank.mjs';
import { liveListingFromAsc, liveListing, listingId } from '../lib/listing.mjs';

const HEADER =
  'Date\tApp Name\tApp Apple Identifier\tEvent\tPage Type\tSource Type\tEngagement Type\tDevice\tPlatform Version\tTerritory\tCounts\tUnique Counts';
const line = (date, event, source, engagement, territory, counts, unique = counts) =>
  [date, 'Space Launch Now', '1399715731', event, 'No page', source, engagement, 'iPhone', 'iOS 26.5', territory, counts, unique].join('\t');

test('csv round trip keeps commas, quotes and line breaks', () => {
  const cols = ['a', 'b'];
  const rows = [{ a: 'x,y', b: 'say "hi"\nnow' }, { a: '', b: '3' }];
  assert.deepEqual(fromCsv(toCsv(cols, rows)), rows);
});

test('parseReport reads tab text and gzip', () => {
  const text = `${HEADER}\n${line('2026-07-27', 'Impression', 'App Store search', '', 'US', 5)}\n`;
  assert.equal(parseReport(text)[0].Counts, '5');
  assert.equal(parseReport(gzipSync(Buffer.from(text)))[0]['Source Type'], 'App Store search');
});

test('aggregateDaily splits source and region, and finds Get taps', () => {
  const rows = parseReport(
    [
      HEADER,
      line('2026-07-27', 'Impression', 'App Store search', '', 'US', 10, 8),
      line('2026-07-27', 'Impression', 'App Store search', '', 'US', 5, 4),
      line('2026-07-27', 'Impression', 'App Store search', '', 'DE', 7),
      line('2026-07-27', 'Impression', 'App Store browse', '', 'US', 100),
      line('2026-07-27', 'Page view', 'App Store search', '', 'US', 3),
      line('2026-07-27', 'Tap', 'App Store search', 'Get', 'US', 2),
      line('2026-07-27', 'Tap', 'App Store search', 'Open', 'US', 4),
      line('2026-07-27', 'Tap', 'App Store search', 'Update', 'US', 1),
    ].join('\n'),
  );
  const daily = aggregateDaily(rows);
  const usSearch = daily.find((r) => r.source === 'search' && r.region === 'US');
  assert.deepEqual(
    { i: usSearch.impressions, u: usSearch.impressions_unique, p: usSearch.page_views, g: usSearch.get_taps, o: usSearch.open_taps, x: usSearch.other_taps },
    { i: 15, u: 12, p: 3, g: 2, o: 4, x: 1 },
  );
  assert.equal(daily.find((r) => r.source === 'search' && r.region === 'ROW').impressions, 7);
  assert.equal(daily.find((r) => r.source === 'browse').impressions, 100);
});

test('mergeDaily replaces the days it covers and sorts', () => {
  const row = (date, impressions) => ({ date, source: 'search', region: 'US', impressions, impressions_unique: 0, page_views: 0, get_taps: 0, open_taps: 0, other_taps: 0 });
  const merged = mergeDaily([row('2026-07-02', 1), row('2026-07-01', 1)], [row('2026-07-02', 9), row('2026-07-03', 4)]);
  assert.deepEqual(merged.map((r) => [r.date, r.impressions]), [['2026-07-01', 1], ['2026-07-02', 9], ['2026-07-03', 4]]);
});

test('weeks start on Monday', () => {
  assert.equal(weekStart('2026-07-26'), '2026-07-20'); // Sunday
  assert.equal(weekStart('2026-07-27'), '2026-07-27'); // Monday
});

// Eight weeks at 1,200 US search impressions a day, then a step to 550 on Mon 2026-07-27, with a browse hump.
function series() {
  const rows = [];
  for (let d = new Date('2026-06-01T00:00:00Z'); d <= new Date('2026-08-23T00:00:00Z'); d.setUTCDate(d.getUTCDate() + 1)) {
    const date = d.toISOString().slice(0, 10);
    const after = date >= '2026-07-27';
    rows.push({ date, source: 'search', region: 'US', impressions: after ? 550 : 1200, impressions_unique: 0, page_views: 0, get_taps: 20, open_taps: 0, other_taps: 0 });
    rows.push({ date, source: 'browse', region: 'US', impressions: date >= '2026-07-24' && date <= '2026-07-28' ? 3000 : 150, impressions_unique: 0, page_views: 0, get_taps: 0, open_taps: 0, other_taps: 0 });
  }
  return rows;
}

test('weekly flag reads US search only and names the week of the step', () => {
  const weekly = weeklyFromDaily(series());
  const flagged = weekly.filter((w) => w.flag === 'FALL').map((w) => w.week_start);
  assert.deepEqual(flagged, ['2026-07-27']);
  const lines = flagLines(weekly);
  assert.equal(lines.length, 1);
  assert.match(lines[0], /week of 2026-07-27: US App Store search impressions -54\.2% on the week of 2026-07-20/);
  assert.doesNotMatch(lines[0], /8400|3850/); // counts stay out of the job output
});

test('a browse spike does not raise or hide the flag', () => {
  const rows = series().map((r) => (r.source === 'browse' ? { ...r, impressions: r.impressions * 100 } : r));
  assert.deepEqual(weeklyFromDaily(rows).filter((w) => w.flag).map((w) => w.week_start), ['2026-07-27']);
});

test('an incomplete week is never flagged', () => {
  const rows = series().filter((r) => r.date <= '2026-07-29'); // the week of 07-27 has three days
  assert.equal(weeklyFromDaily(rows).filter((w) => w.flag).length, 0);
});

test('a small base gives no percent', () => {
  const rows = series().map((r) => (r.source === 'search' ? { ...r, impressions: r.date >= '2026-07-27' ? 1 : 5 } : r));
  assert.equal(weeklyFromDaily(rows).filter((w) => w.flag).length, 0);
});

test('counts read back from a CSV file are numbers, so a run with no new days does not join strings', () => {
  const stored = fromCsv(toCsv(['date', 'source', 'region', 'impressions', 'impressions_unique', 'page_views', 'get_taps', 'open_taps', 'other_taps'], series()));
  const weekly = weeklyFromDaily(normalizeDaily(stored));
  assert.deepEqual(weekly.filter((w) => w.flag).map((w) => w.week_start), ['2026-07-27']);
  assert.equal(weekly[1].us_search_impressions, 8400);
});

test('a fall of exactly 25% is not flagged; more than 25% is', () => {
  const rows = (perDay) => {
    const out = [];
    for (let d = new Date('2026-07-06T00:00:00Z'); d < new Date('2026-07-20T00:00:00Z'); d.setUTCDate(d.getUTCDate() + 1)) {
      const date = d.toISOString().slice(0, 10);
      out.push({ date, source: 'search', region: 'US', impressions: date < '2026-07-13' ? 100 : perDay, impressions_unique: 0, page_views: 0, get_taps: 0, open_taps: 0, other_taps: 0 });
    }
    return out;
  };
  assert.equal(weeklyFromDaily(rows(75)).filter((w) => w.flag).length, 0);
  assert.equal(weeklyFromDaily(rows(74)).filter((w) => w.flag).length, 1);
});

test('a report with a renamed column stops the run instead of counting zero', () => {
  const rows = parseReport(HEADER.replace('Counts', 'Count').replace('Count\tUnique', 'Count\tUnique') + '\n' + line('2026-07-27', 'Impression', 'App Store search', '', 'US', 5) + '\n');
  assert.throws(() => aggregateDaily(rows), /missing the column/);
  assert.deepEqual(aggregateDaily([]), []);
});

test('the shared ASC helper signs an ES256 token from the three APPLE_API_* variables', () => {
  const { privateKey, publicKey } = generateKeyPairSync('ec', { namedCurve: 'P-256' });
  const pem = privateKey.export({ type: 'pkcs8', format: 'pem' });
  const token = tokenFromEnv({ APPLE_API_KEY_ID: 'KEY1234567', APPLE_API_ISSUER_ID: 'issuer-1', APPLE_API_KEY_CONTENT: Buffer.from(pem).toString('base64') });
  assert.throws(() => tokenFromEnv({ APPLE_API_KEY_ID: 'KEY1234567' }), /required/);
  const [h, p, s] = token.split('.');
  assert.deepEqual(JSON.parse(Buffer.from(h, 'base64url')), { alg: 'ES256', kid: 'KEY1234567', typ: 'JWT' });
  assert.equal(JSON.parse(Buffer.from(p, 'base64url')).aud, 'appstoreconnect-v1');
  const ok = verify('sha256', Buffer.from(`${h}.${p}`), { key: publicKey, dsaEncoding: 'ieee-p1363' }, Buffer.from(s, 'base64url'));
  assert.equal(ok, true);
});

const json = (body, status = 200) => ({
  ok: status < 400,
  status,
  json: async () => body,
  text: async () => JSON.stringify(body),
  arrayBuffer: async () => Buffer.from(JSON.stringify(body)),
});

test('the ASC client follows links.next, asks for 200 per page and puts the status on an error', async () => {
  const calls = [];
  const pages = {
    '/v1/x?filter[a]=1&limit=200': { data: [{ id: 1 }], links: { next: 'https://api.appstoreconnect.apple.com/v1/x?page=2' } },
    '/v1/x?page=2': { data: [{ id: 2 }] },
  };
  const fetchImpl = async (url) => {
    const path = url.replace('https://api.appstoreconnect.apple.com', '');
    calls.push(path);
    return path in pages ? json(pages[path]) : json({ errors: [{ code: 'CONFLICT' }] }, 409);
  };
  const client = createClient({ fetchImpl, getToken: () => 't' });
  assert.deepEqual((await client.list('/v1/x?filter[a]=1')).map((d) => d.id), [1, 2]);
  assert.equal(calls.length, 2);
  await assert.rejects(client.post('/v1/y', {}), (err) => err.status === 409);
});

function fakeClient(routes) {
  return {
    list: async (path) => routes[path] ?? [],
    get: async (path) => ({ data: routes[path] ?? [] }),
    post: async (path, body) => routes[`POST ${path}`](body),
  };
}

test('dailyInstances picks the Standard engagement report and sorts by date', async () => {
  const client = fakeClient({
    '/v1/analyticsReportRequests/R1/reports?filter[category]=APP_STORE_ENGAGEMENT': [
      { id: 'rep-detailed', attributes: { name: 'App Store Discovery and Engagement Detailed' } },
      { id: 'rep-std', attributes: { name: 'App Store Discovery and Engagement Standard' } },
    ],
    '/v1/analyticsReports/rep-std/instances?filter[granularity]=DAILY': [
      { id: 'i2', attributes: { processingDate: '2026-12-02' } },
      { id: 'i1', attributes: { processingDate: '2026-12-01' } },
    ],
  });
  const { instances } = await dailyInstances(client, 'R1');
  assert.deepEqual(instances.map((i) => i.id), ['i1', 'i2']);
});

test('instanceRows downloads each segment without an Authorization header', async () => {
  const text = `${HEADER}\n${line('2026-07-27', 'Impression', 'App Store search', '', 'US', 5)}\n`;
  const client = fakeClient({ '/v1/analyticsReportInstances/i1/segments': [{ attributes: { url: 'https://signed.example/seg1' } }] });
  let seenOptions = 'none';
  const fetchFn = async (url, options) => {
    seenOptions = options;
    return { ok: true, status: 200, arrayBuffer: async () => gzipSync(Buffer.from(text)) };
  };
  const rows = await instanceRows(client, 'i1', fetchFn);
  assert.equal(rows.length, 1);
  assert.equal(seenOptions, undefined);
});

test('instanceRows reads a report of 300000 rows (no spread of a large array)', async () => {
  const one = line('2026-07-27', 'Impression', 'App Store search', '', 'US', 5);
  const text = `${HEADER}\n${Array(300000).fill(one).join('\n')}\n`;
  const client = fakeClient({ '/v1/analyticsReportInstances/i1/segments': [{ attributes: { url: 'https://signed.example/seg1' } }] });
  const fetchFn = async () => ({ ok: true, status: 200, arrayBuffer: async () => gzipSync(Buffer.from(text)) });
  const rows = await instanceRows(client, 'i1', fetchFn);
  assert.equal(rows.length, 300000);
});

test('createOngoingRequest treats a 409 as "exists"', async () => {
  const conflict = Object.assign(new Error('conflict'), { status: 409 });
  const client = fakeClient({ 'POST /v1/analyticsReportRequests': async () => { throw conflict; } });
  assert.deepEqual(await createOngoingRequest(client, '1399715731'), { id: null, created: false });
});

const config = {
  app: { trackId: 1399715731, country: 'us' },
  competitors: [{ key: 'nsf', label: 'Next Spaceflight', match: '^Next Spaceflight' }],
  terms: ['rocket launch', 'artemis'],
};

test('rankRow finds both apps and says "not in" through an empty rank', () => {
  const results = [
    { trackId: 1, trackName: 'Next Spaceflight - Launch Tracker' },
    { trackId: 1399715731, trackName: 'Space Launch Now' },
    { trackId: 3, trackName: 'Other' },
  ];
  const row = rankRow({ term: 'rocket launch', results, config, runDate: '2026-12-29', listing: { listing_id: 'ab12', version: '5.55.0' } });
  assert.deepEqual([row.sln_rank, row.nsf_rank, row.results, row.first_result, row.live_version], [2, 1, 3, 'Next Spaceflight - Launch Tracker', '5.55.0']);
  const none = rankRow({ term: 'artemis', results: [{ trackId: 9, trackName: 'X' }], config, runDate: '2026-12-29' });
  assert.deepEqual([none.sln_rank, none.nsf_rank, none.results], ['', '', 1]);
});

test('fetchRanks keeps a row with the error when a term fails, and mergeRanks replaces a same-day run', async () => {
  const fetchFn = async (url) => (url.includes('artemis') ? json({}, 503) : json({ results: [{ trackId: 1399715731, trackName: 'Space Launch Now' }] }));
  const rows = await fetchRanks({ config, runDate: '2026-12-29', listing: null, fetchFn, pauseMs: 1, retries: 1 });
  assert.equal(rows[0].sln_rank, 1);
  assert.match(rows[1].error, /HTTP 503/);
  const good = [{ run_date: '2026-12-29', term: 'rocket launch', sln_rank: 2, error: '' }];
  assert.equal(mergeRanks(good, [{ run_date: '2026-12-29', term: 'rocket launch', sln_rank: '', error: 'HTTP 503' }])[0].sln_rank, 2);
  const merged = mergeRanks([{ run_date: '2026-12-29', term: 'old' }, { run_date: '2026-12-22', term: 'older' }], rows);
  assert.deepEqual(merged.map((r) => r.term), ['older', 'rocket launch', 'artemis']);
});

test('listing id changes when the keywords or the live locales change, not when nothing does', async () => {
  const base = { version: '5.55.0', locales: 'en-US', name: 'Space Launch Now', subtitle: 'Watch space launches live!', keywords: 'a,b', descriptionSha: 'x' };
  assert.equal(listingId(base), listingId({ ...base }));
  assert.notEqual(listingId(base), listingId({ ...base, keywords: 'a,c' }));
  assert.notEqual(listingId(base), listingId({ ...base, locales: 'de-DE en-US' }));
});

test('liveListingFromAsc reads the live version, locales, name and subtitle', async () => {
  const routes = {
    '/v1/apps/1399715731/appStoreVersions?filter[platform]=IOS&filter[appStoreState]=READY_FOR_SALE&limit=5': [{ id: 'v1', attributes: { versionString: '5.55.0' } }],
    '/v1/appStoreVersions/v1/appStoreVersionLocalizations': [
      { attributes: { locale: 'en-US', keywords: 'spacex,nasa', description: 'text', promotionalText: '' } },
    ],
    '/v1/apps/1399715731/appInfos': [{ id: 'info1', attributes: { appStoreState: 'READY_FOR_SALE' } }],
    '/v1/appInfos/info1/appInfoLocalizations': [{ attributes: { locale: 'en-US', name: 'Space Launch Now', subtitle: 'Watch space launches live!' } }],
  };
  const listing = await liveListingFromAsc(fakeClient(routes), 1399715731, '2026-12-29');
  assert.deepEqual(
    [listing.version, listing.locales, listing.name, listing.subtitle, listing.keywords, listing.source],
    ['5.55.0', 'en-US', 'Space Launch Now', 'Watch space launches live!', 'spacex,nasa', 'asc'],
  );
});

test('liveListing falls back to the public lookup when the API refuses', async () => {
  const client = { get: async () => { throw new Error('ASC GET -> 403'); }, list: async () => [] };
  const fetchFn = async () => json({ results: [{ version: '5.55.0', trackName: 'Space Launch Now', description: 'text' }] });
  const { listing, notes } = await liveListing({ client, config, runDate: '2026-12-29', fetchFn });
  assert.equal(listing.source, 'lookup');
  assert.match(notes[0], /403/);
});
