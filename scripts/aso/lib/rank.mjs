// Rank record: where the app sits in the iTunes Search API order for each search term.
// Free and public. The API order can differ from the order in the App Store app. Keep it as a trend line.
export const RANK_COLUMNS = [
  'run_date',
  'country',
  'term',
  'sln_rank',
  'nsf_rank',
  'results',
  'first_result',
  'top3',
  'listing_id',
  'live_version',
  'error',
];

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

/** Position (1-based) of the first result that `isMatch` accepts, or '' when none does. */
function positionOf(results, isMatch) {
  const i = results.findIndex(isMatch);
  return i === -1 ? '' : i + 1;
}

/** One search term to one rank row. `results` is the `results` array of the API answer. */
export function rankRow({ term, results, config, runDate, listing }) {
  const sln = positionOf(results, (r) => r.trackId === config.app.trackId);
  const nsfRule = config.competitors.find((c) => c.key === 'nsf');
  const nsf = nsfRule ? positionOf(results, (r) => new RegExp(nsfRule.match, 'i').test(r.trackName ?? '')) : '';
  return {
    run_date: runDate,
    country: config.app.country,
    term,
    sln_rank: sln,
    nsf_rank: nsf,
    results: results.length,
    first_result: results[0]?.trackName ?? '',
    top3: results
      .slice(0, 3)
      .map((r) => r.trackName)
      .join(' | '),
    listing_id: listing?.listing_id ?? '',
    live_version: listing?.version ?? '',
    error: '',
  };
}

/** Runs every term. A failed term keeps a row with the error, so a gap in the record is visible. */
export async function fetchRanks({ config, runDate, listing, fetchFn = fetch, pauseMs = 1500, retries = 3 }) {
  const rows = [];
  for (const term of config.terms) {
    const url =
      `https://itunes.apple.com/search?term=${encodeURIComponent(term)}` +
      `&entity=software&country=${config.app.country}&limit=200`;
    let row = null;
    let lastError = '';
    for (let attempt = 0; attempt <= retries && !row; attempt++) {
      try {
        const res = await fetchFn(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const body = await res.json();
        row = rankRow({ term, results: body.results ?? [], config, runDate, listing });
      } catch (err) {
        lastError = String(err.message ?? err);
        await sleep(pauseMs * (attempt + 1));
      }
    }
    rows.push(
      row ?? {
        run_date: runDate,
        country: config.app.country,
        term,
        sln_rank: '',
        nsf_rank: '',
        results: '',
        first_result: '',
        top3: '',
        listing_id: listing?.listing_id ?? '',
        live_version: listing?.version ?? '',
        error: lastError,
      },
    );
    await sleep(pauseMs);
  }
  return rows;
}

/** A run replaces the rows of its own date, so a second run on the same day does not double the record. */
export function mergeRanks(existing, incoming) {
  const dates = new Set(incoming.map((r) => r.run_date));
  // A failed term never replaces a good row of the same day.
  const goodBefore = new Map(
    existing.filter((r) => dates.has(r.run_date) && !r.error).map((r) => [`${r.run_date}|${r.term}`, r]),
  );
  const next = incoming.map((r) => (r.error && goodBefore.get(`${r.run_date}|${r.term}`)) || r);
  return [...existing.filter((r) => !dates.has(r.run_date)), ...next];
}
