// App Store Connect Analytics Reports: read the daily "Discovery and Engagement Standard" report,
// keep one row per day, source and region, and compute the weekly lines with the fall flag.
import { gunzipSync } from 'node:zlib';
import { fromCsv } from './csv.mjs';

export const REPORT_NAME = 'App Store Discovery and Engagement Standard';
export const DAILY_COLUMNS = [
  'date',
  'source',
  'region',
  'impressions',
  'impressions_unique',
  'page_views',
  'get_taps',
  'open_taps',
  'other_taps',
];
export const WEEKLY_COLUMNS = [
  'week_start',
  'days',
  'us_search_impressions',
  'us_search_page_views',
  'us_search_get_taps',
  'row_search_impressions',
  'row_search_get_taps',
  'us_browse_impressions',
  'us_search_wow_pct',
  'flag',
];
const REQUIRED_REPORT_COLUMNS = ['Date', 'Event', 'Source Type', 'Engagement Type', 'Territory', 'Counts', 'Unique Counts'];
const METRICS = ['impressions', 'impressions_unique', 'page_views', 'get_taps', 'open_taps', 'other_taps'];

/** Report text (gzip or plain, tab or comma separated) to an array of objects keyed by the header. */
export function parseReport(input) {
  const buf = Buffer.isBuffer(input) ? input : Buffer.from(input);
  const text = (buf[0] === 0x1f && buf[1] === 0x8b ? gunzipSync(buf) : buf).toString('utf8').replace(/^\uFEFF/, '');
  const firstLine = text.split(/\r?\n/, 1)[0] ?? '';
  if (!firstLine.includes('\t')) return fromCsv(text);
  const [header, ...lines] = text.split(/\r?\n/).filter((l) => l !== '');
  const cols = header.split('\t');
  return lines.map((line) => {
    const cells = line.split('\t');
    return Object.fromEntries(cols.map((c, i) => [c, cells[i] ?? '']));
  });
}

/** "App Store search" -> "search", "Web referrer" -> "web_referrer". */
export function sourceSlug(raw) {
  return String(raw ?? '')
    .trim()
    .toLowerCase()
    .replace(/^app store\s+/, '')
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_|_$/g, '');
}

const count = (value) => {
  const n = Number(value);
  return Number.isFinite(n) ? n : 0;
};

/**
 * Report rows to daily rows, one per date, source and region ("US" or "ROW", the rest of the world).
 * Impressions, page views and taps are the `Counts` column. Get taps are Event "Tap" with Engagement Type "Get".
 */
export function aggregateDaily(rows) {
  // A renamed column would turn every count into 0 without a sound. Stop instead.
  if (rows.length > 0) {
    const missing = REQUIRED_REPORT_COLUMNS.filter((c) => !(c in rows[0]));
    if (missing.length > 0) throw new Error(`report is missing the column(s): ${missing.join(', ')}`);
  }
  const byKey = new Map();
  for (const row of rows) {
    const date = row.Date;
    if (!date) continue;
    const source = sourceSlug(row['Source Type']);
    const region = row.Territory === 'US' ? 'US' : 'ROW';
    const key = `${date}|${source}|${region}`;
    let agg = byKey.get(key);
    if (!agg) {
      agg = { date, source, region, ...Object.fromEntries(METRICS.map((m) => [m, 0])) };
      byKey.set(key, agg);
    }
    const counts = count(row.Counts);
    const event = String(row.Event ?? '').toLowerCase();
    const engagement = String(row['Engagement Type'] ?? '').toLowerCase();
    if (event === 'impression') {
      agg.impressions += counts;
      agg.impressions_unique += count(row['Unique Counts']);
    } else if (event === 'page view') {
      agg.page_views += counts;
    } else if (event === 'tap') {
      if (engagement === 'get') agg.get_taps += counts;
      else if (engagement === 'open') agg.open_taps += counts;
      else agg.other_taps += counts;
    }
  }
  return [...byKey.values()];
}

/** Daily rows with numeric counts (rows read from a CSV file hold strings), sorted by date, source, region. */
export function normalizeDaily(rows) {
  const num = (r) => Object.fromEntries(METRICS.map((m) => [m, count(r[m])]));
  return rows
    .map((r) => ({ date: r.date, source: r.source, region: r.region, ...num(r) }))
    .sort((a, b) => a.date.localeCompare(b.date) || a.source.localeCompare(b.source) || a.region.localeCompare(b.region));
}

/** The new rows replace every stored row of the dates they cover. */
export function mergeDaily(existing, incoming) {
  const dates = new Set(incoming.map((r) => r.date));
  return normalizeDaily([...existing.filter((r) => !dates.has(r.date)), ...incoming]);
}

/** Monday of the week that holds `isoDate` (weeks start on Monday, as in Apple's weekly files). */
export function weekStart(isoDate) {
  const d = new Date(`${isoDate}T00:00:00Z`);
  const back = (d.getUTCDay() + 6) % 7; // Monday = 0
  d.setUTCDate(d.getUTCDate() - back);
  return d.toISOString().slice(0, 10);
}

export const addDays = (isoDate, n) => {
  const d = new Date(`${isoDate}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + n);
  return d.toISOString().slice(0, 10);
};

/**
 * Weekly lines from the daily rows. A week is complete when all seven days have rows.
 * The flag reads App Store search in the US only, never the total: a browse spike would hide a search fall.
 * `us_search_wow_pct` and `flag` are set only when this week and the one before are both complete
 * and the one before holds at least `minBase` impressions.
 */
export function weeklyFromDaily(daily, { dropPct = 25, minBase = 100 } = {}) {
  const weeks = new Map();
  for (const r of daily) {
    const ws = weekStart(r.date);
    let w = weeks.get(ws);
    if (!w) {
      w = {
        week_start: ws,
        dates: new Set(),
        us_search_impressions: 0,
        us_search_page_views: 0,
        us_search_get_taps: 0,
        row_search_impressions: 0,
        row_search_get_taps: 0,
        us_browse_impressions: 0,
      };
      weeks.set(ws, w);
    }
    w.dates.add(r.date);
    if (r.source === 'search' && r.region === 'US') {
      w.us_search_impressions += r.impressions;
      w.us_search_page_views += r.page_views;
      w.us_search_get_taps += r.get_taps;
    } else if (r.source === 'search') {
      w.row_search_impressions += r.impressions;
      w.row_search_get_taps += r.get_taps;
    } else if (r.source === 'browse' && r.region === 'US') {
      w.us_browse_impressions += r.impressions;
    }
  }
  const sorted = [...weeks.values()].sort((a, b) => a.week_start.localeCompare(b.week_start));
  return sorted.map((w) => {
    const prev = weeks.get(addDays(w.week_start, -7));
    const complete = w.dates.size === 7 && prev && prev.dates.size === 7;
    let wow = '';
    let flag = '';
    if (complete && prev.us_search_impressions >= minBase) {
      const pct = ((w.us_search_impressions - prev.us_search_impressions) / prev.us_search_impressions) * 100;
      wow = pct.toFixed(1);
      if (pct < -dropPct) flag = 'FALL';
    }
    const { dates, ...rest } = w;
    return { ...rest, days: dates.size, us_search_wow_pct: wow, flag };
  });
}

/** Job-output lines for the flagged weeks. They carry the week and the percent, not the counts. */
export function flagLines(weekly, { dropPct = 25 } = {}) {
  return weekly
    .filter((w) => w.flag === 'FALL')
    .map(
      (w) =>
        `FLAG week of ${w.week_start}: US App Store search impressions ${w.us_search_wow_pct}% on the week of ${addDays(w.week_start, -7)} (limit -${dropPct}%)`,
    );
}

// ---- Reading from App Store Connect --------------------------------------------------------

/** The analytics report requests of the app: [{ id, accessType, stopped }]. */
export async function listRequests(client, appId) {
  const data = await client.list(`/v1/apps/${appId}/analyticsReportRequests`);
  return data.map((d) => ({
    id: d.id,
    accessType: d.attributes?.accessType,
    stopped: Boolean(d.attributes?.stoppedDueToInactivity),
  }));
}

/** Creates the ONGOING request. Apple allows one per app, so a 409 means it exists already. */
export async function createOngoingRequest(client, appId) {
  const body = {
    data: {
      type: 'analyticsReportRequests',
      attributes: { accessType: 'ONGOING' },
      relationships: { app: { data: { type: 'apps', id: appId } } },
    },
  };
  try {
    const res = await client.post('/v1/analyticsReportRequests', body);
    return { id: res.data.id, created: true };
  } catch (err) {
    if (err.status === 409) return { id: null, created: false };
    throw err;
  }
}

/** The DAILY instances of the engagement report of one request: [{ id, processingDate }], oldest first. */
export async function dailyInstances(client, requestId) {
  const reports = await client.list(
    `/v1/analyticsReportRequests/${requestId}/reports?filter[category]=APP_STORE_ENGAGEMENT`,
  );
  const report = reports.find((r) => r.attributes?.name === REPORT_NAME);
  if (!report) return { report: null, instances: [] };
  const data = await client.list(`/v1/analyticsReports/${report.id}/instances?filter[granularity]=DAILY`);
  const instances = data
    .map((d) => ({ id: d.id, processingDate: d.attributes?.processingDate ?? '' }))
    .sort((a, b) => a.processingDate.localeCompare(b.processingDate));
  return { report, instances };
}

/** Downloads every segment of an instance and returns the report rows. */
export async function instanceRows(client, instanceId, fetchFn = fetch) {
  const segments = await client.list(`/v1/analyticsReportInstances/${instanceId}/segments`);
  const rows = [];
  for (const seg of segments) {
    const url = seg.attributes?.url;
    if (!url) continue;
    // The URL is signed. Send no Authorization header.
    const res = await fetchFn(url);
    if (!res.ok) throw new Error(`segment download -> ${res.status}`);
    // A loop, not push(...rows): a daily file holds far more rows than a call can take as arguments
    // ("Maximum call stack size exceeded" on the first live run).
    for (const row of parseReport(Buffer.from(await res.arrayBuffer()))) rows.push(row);
  }
  return rows;
}
