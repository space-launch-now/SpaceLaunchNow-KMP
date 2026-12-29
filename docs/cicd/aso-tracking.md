# ASO weekly record

The `ASO weekly record` workflow (`.github/workflows/aso-weekly.yml`, code in `scripts/aso/`) keeps two records that Apple does not keep for us:

1. **The daily App Store search series.** Impressions, page views and taps per day, source and region (US or the rest), from the App Store Connect analytics report "App Store Discovery and Engagement Standard".
2. **The rank record.** Where the app sits in the iTunes Search order for nine search terms, with the App Store listing that was live at that time.

It exists because the analytics snapshot of 2026-12-20 held weekly and monthly rows only. A weekly row cannot say whether a fall began on the day of a release or one or two days later. A rank loss cannot be seen in our own data at all. See Tasks#2278 and Tasks#2267.

## What it runs

Every Wednesday at 07:23 UTC (Apple's reports for the Sunday before need a day or two to arrive), by hand (`workflow_dispatch`), and on a pull request that changes `scripts/aso/`.

On a pull request the job reads App Store Connect (read only), keeps no file and only warns when the record fails, so a fault never blocks the merge. A schedule or a run by hand fails when the record fails. Read the log of the `Record` step.

| Step | What it reads | Needs |
|---|---|---|
| Rank record | iTunes Search API (US, `entity=software`, 200 results) for each term in `scripts/aso/terms.json` | Nothing |
| Live listing | App Store Connect: live version, its locales, name, subtitle, keywords. Falls back to the public lookup (version, name, description hash) | The `APPLE_API_*` secrets |
| Daily series | App Store Connect analytics reports, `DAILY` instances of the engagement report | The `APPLE_API_*` secrets |

The key is the same one that `ios-metadata.yml` uses, and the client is the one in `scripts/appstore-iap/asc.mjs`. The job reads store data only. The one write is `create_request` (below).

## The files

They go to `SpaceLaunchNow-Contracts`, folder `kmp/aso-tracking/`, next to the audit. Each run reads them first and adds to them.

| File | Holds |
|---|---|
| `search-daily.csv` | One row per day, source (`search`, `browse`, `web_referrer`, `app_referrer`, ...) and region (`US` or `ROW`): impressions, unique impressions, page views, Get taps, Open taps, other taps. The `Counts` column of the report. |
| `search-weekly.csv` | Weeks from Monday to Sunday, built from the daily rows: US and rest-of-world search impressions and Get taps, US browse impressions, and `us_search_wow_pct` with `flag`. |
| `rank-history.csv` | One row per term and run: our rank, Next Spaceflight's rank, the number of results, the first result, the top three, and `listing_id` and `live_version` of the listing that was live. A blank rank means "not in the results" (see `results`). |
| `listing-history.csv` | One row per run: `listing_id`, `source`, version, live locales, name, subtitle, keywords and a hash of the description. Join it to the rank rows on `listing_id`. |

`listing_id` is a hash of version, locales, name, subtitle, keywords and the description. Two runs with the same text have the same id. An id from `source=lookup` is not comparable with one from `source=asc`, because the lookup shows neither locales, subtitle nor keywords.

## The fall flag

A week is flagged when **App Store search impressions in the US** fall by more than 25% on the week before (a fall of exactly 25% is not flagged). The total is never used, because a browse spike (as on 2026-07-24 to 28) hides a search fall. Both weeks must hold all seven days, and the earlier week must hold at least 100 impressions. The job prints one line for each flagged week:

```
FLAG week of 2026-07-27: US App Store search impressions -51.1% on the week of 2026-07-20 (limit -25%)
```

The output holds the week and the percent only. This repo is public, so the counts stay in the files. A flag of the last four weeks is also a job annotation (`::warning::`); older flags are listed as history.

## First run

1. Add the secret `ASO_DATA_TOKEN` (a token that can push to `SpaceLaunchNow-Contracts`). Without it the job still runs and prints, but keeps no file.
2. Run the workflow by hand with `create_request` on. If the app has no `ONGOING` analytics request, it makes one. Apple fills the first daily instances within about two days. The old `ONE_TIME_SNAPSHOT` request holds weekly and monthly files only, and the job lists the `DAILY` instances of every request (zero for the snapshot).
3. From then on the Wednesday run adds the week. It reads the last 14 days again on each run, because Apple can correct a day after the fact.

An `ONGOING` request stops when nobody reads it for a long time. The weekly run reads it, so it stays alive.

## Run it by hand

```bash
node --test "scripts/aso/test/*.test.mjs"
node scripts/aso/aso-track.mjs --out /tmp/aso            # the rank record only, with no key set
APPLE_API_KEY_ID=... APPLE_API_ISSUER_ID=... APPLE_API_KEY_CONTENT=<base64 .p8> \
  node scripts/aso/aso-track.mjs --out /tmp/aso          # the full run
```

Options: `--create-request`, `--require-key` (a missing key fails the run; the workflow sets it), `--skip-rank`, `--skip-analytics`, `--pause <ms>` (wait between searches).

## Limits

- The iTunes Search order can differ from the order in the App Store app. Read it as a trend line, not as the truth.
- Apple drops report rows under its privacy threshold, so sums are low. They are comparable from day to day.
- Add a term in `scripts/aso/terms.json`. A new term has no history before its first run.
