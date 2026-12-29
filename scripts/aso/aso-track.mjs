#!/usr/bin/env node
// Weekly ASO record (Tasks#2278): the daily App Store search series and the rank record.
//
//   node scripts/aso/aso-track.mjs --out <folder> [--create-request] [--skip-rank] [--skip-analytics]
//
// Writes four files into <folder> and reads them first, so each run adds to the history:
//   search-daily.csv    one row per day, source and region (US or ROW) from the daily engagement report
//   search-weekly.csv   the weeks (Monday to Sunday) built from the daily rows, with the fall flag
//   rank-history.csv    where the app sits in the iTunes Search order for each term, one row per term and run
//   listing-history.csv the listing that was live at the run (version, locales, name, subtitle, keywords)
//
// The App Store Connect key comes from APPLE_API_KEY_ID, APPLE_API_ISSUER_ID and APPLE_API_KEY_CONTENT
// (base64 of the .p8). It is read-only except for --create-request, which makes the ONGOING analytics request.
// The job output holds weeks, percents and ranks. The counts go to the files only.
import { existsSync, mkdirSync, readFileSync, writeFileSync, appendFileSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { toCsv, fromCsv } from './lib/csv.mjs';
import { AscClient, tokenFnFromEnv } from './lib/asc.mjs';
import {
  DAILY_COLUMNS,
  WEEKLY_COLUMNS,
  aggregateDaily,
  mergeDaily,
  normalizeDaily,
  weeklyFromDaily,
  flagLines,
  listRequests,
  createOngoingRequest,
  dailyInstances,
  instanceRows,
} from './lib/analytics.mjs';
import { RANK_COLUMNS, fetchRanks, mergeRanks } from './lib/rank.mjs';
import { LISTING_COLUMNS, liveListing } from './lib/listing.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const DROP_PCT = 25;
const RE_FETCH_DAYS = 14; // Apple can correct a day after the fact, so a run reads this far back again

function parseArgs(argv) {
  const args = { out: 'aso-out', createRequest: false, skipRank: false, skipAnalytics: false, requireKey: false, pause: 1500 };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === '--out') args.out = argv[++i];
    else if (a === '--create-request') args.createRequest = true;
    else if (a === '--skip-rank') args.skipRank = true;
    else if (a === '--skip-analytics') args.skipAnalytics = true;
    else if (a === '--require-key') args.requireKey = true;
    else if (a === '--pause') args.pause = Number(argv[++i]);
    else throw new Error(`unknown argument: ${a}`);
  }
  return args;
}

const readCsv = (file) => (existsSync(file) ? fromCsv(readFileSync(file, 'utf8')) : []);
const out = (line = '') => {
  console.log(line);
  if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, `${line}\n`);
};
const daysBefore = (isoDate, n) => {
  const d = new Date(`${isoDate}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() - n);
  return d.toISOString().slice(0, 10);
};

async function recordRank({ args, client, config, runDate, dir }) {
  const { listing, notes } = await liveListing({ client, config, runDate });
  for (const n of notes) out(`note: ${n}`);
  const ranks = await fetchRanks({ config, runDate, listing, pauseMs: args.pause });

  const rankFile = join(dir, 'rank-history.csv');
  writeFileSync(rankFile, toCsv(RANK_COLUMNS, mergeRanks(readCsv(rankFile), ranks)));
  if (listing) {
    const listFile = join(dir, 'listing-history.csv');
    const stored = readCsv(listFile).filter((r) => r.run_date !== runDate);
    writeFileSync(listFile, toCsv(LISTING_COLUMNS, [...stored, listing]));
  }

  out(`## Search order, US App Store, ${runDate}`);
  out(
    listing
      ? `Live listing ${listing.listing_id} (${listing.source}): version ${listing.version}, ` +
          `${listing.locales ? `locales ${listing.locales}` : 'locales not known'}`
      : 'Live listing not read',
  );
  out('| term | Space Launch Now | Next Spaceflight | first result |');
  out('|---|---|---|---|');
  for (const r of ranks) {
    const own = r.error ? `error: ${r.error}` : r.sln_rank || `not in ${r.results}`;
    out(`| ${r.term} | ${own} | ${r.nsf_rank || (r.error ? '' : `not in ${r.results}`)} | ${r.first_result} |`);
  }
  return ranks.filter((r) => r.error).length;
}

async function recordAnalytics({ args, client, config, dir, runDate }) {
  const appId = String(config.app.trackId);
  const dailyFile = join(dir, 'search-daily.csv');
  let daily = normalizeDaily(readCsv(dailyFile)); // a CSV holds text; the counts must be numbers

  let requests = await listRequests(client, appId);
  out(`## Analytics report requests (app ${appId})`);
  if (!requests.some((r) => r.accessType === 'ONGOING')) {
    if (args.createRequest) {
      const made = await createOngoingRequest(client, appId);
      out(made.created ? `Created the ONGOING request ${made.id}. Daily rows start within about two days.` : 'An ONGOING request exists already (409).');
      requests = await listRequests(client, appId);
    } else {
      out('No ONGOING request. Run this job by hand with create_request on, once.');
    }
  }
  // The ONGOING request goes last, so its rows win when two requests hold the same day.
  requests.sort((a, b) => Number(a.accessType === 'ONGOING') - Number(b.accessType === 'ONGOING'));

  const lastDate = daily.length ? daily[daily.length - 1].date : '';
  const cutoff = lastDate ? daysBefore(lastDate, RE_FETCH_DAYS) : '';
  for (const req of requests) {
    const { report, instances } = await dailyInstances(client, req.id);
    out(
      `- request ${req.id.slice(0, 8)} (${req.accessType}${req.stopped ? ', stopped for inactivity' : ''}): ` +
        (report ? `${instances.length} DAILY instances` : 'no engagement report yet'),
    );
    const wanted = instances.filter((i) => !cutoff || i.processingDate >= cutoff);
    if (wanted.length === 0) continue;
    const rows = [];
    for (const inst of wanted) rows.push(...(await instanceRows(client, inst.id)));
    daily = mergeDaily(daily, aggregateDaily(rows));
    out(`  read ${wanted.length} instances (${wanted[0].processingDate} to ${wanted[wanted.length - 1].processingDate})`);
  }

  if (daily.length === 0) {
    out('No daily rows yet. Nothing written for the series.');
    return;
  }
  const weekly = weeklyFromDaily(daily, { dropPct: DROP_PCT });
  writeFileSync(dailyFile, toCsv(DAILY_COLUMNS, daily));
  writeFileSync(join(dir, 'search-weekly.csv'), toCsv(WEEKLY_COLUMNS, weekly));

  out(`## Daily series: ${daily[0].date} to ${daily[daily.length - 1].date}, ${daily.length} rows`);
  const flags = flagLines(weekly, { dropPct: DROP_PCT });
  if (flags.length === 0) out(`No week fell by more than ${DROP_PCT}% on the week before.`);
  for (const line of flags) out(line);
  // A flag of the last four weeks also goes to the job annotations. Older flags are history.
  const recent = daysBefore(runDate, 28);
  weekly.filter((w) => w.flag === 'FALL' && w.week_start >= recent).forEach((w) => {
    console.log(`::warning::US App Store search impressions fell ${w.us_search_wow_pct}% in the week of ${w.week_start}`);
  });
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  const config = JSON.parse(readFileSync(join(here, 'terms.json'), 'utf8'));
  const runDate = new Date().toISOString().slice(0, 10);
  mkdirSync(args.out, { recursive: true });

  let client = null;
  try {
    client = new AscClient({ tokenFn: tokenFnFromEnv() });
  } catch (err) {
    out(`note: ${err.message}. App Store Connect is skipped.`);
    if (args.requireKey) process.exitCode = 1;
  }

  let failed = args.requireKey && !client;
  if (!args.skipRank) {
    const bad = await recordRank({ args, client, config, runDate, dir: args.out });
    if (bad > 0) {
      out(`error: ${bad} search term(s) failed`);
      failed = true;
    }
  }
  if (!args.skipAnalytics && client) {
    try {
      await recordAnalytics({ args, client, config, dir: args.out, runDate });
    } catch (err) {
      out(`error: ${err.message}`);
      failed = true;
    }
  }
  process.exitCode = failed ? 1 : 0;
}

main().catch((err) => {
  console.error(err.message);
  process.exitCode = 1;
});
