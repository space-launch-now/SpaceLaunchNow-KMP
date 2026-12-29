// The App Store listing that is live when a rank row is taken.
// Primary source: the App Store Connect API (live version, its localizations, name and subtitle).
// Fallback when the key is missing or refused: the public iTunes lookup (version and description only).
import { createHash } from 'node:crypto';

export const LISTING_COLUMNS = [
  'run_date',
  'listing_id',
  'source',
  'version',
  'locales',
  'name',
  'subtitle',
  'keywords',
  'promotional_text_sha',
  'description_sha',
  'description_chars',
];

const sha = (text) => createHash('sha256').update(text ?? '').digest('hex').slice(0, 12);

/** A short id for the set of fields that shape search: the same listing text gives the same id. */
export function listingId({ version, locales, name, subtitle, keywords, descriptionSha }) {
  return sha([version, locales, name, subtitle, keywords, descriptionSha].join('\u0001')).slice(0, 8);
}

function build(runDate, source, f) {
  const row = {
    run_date: runDate,
    source,
    version: f.version ?? '',
    locales: f.locales ?? '',
    name: f.name ?? '',
    subtitle: f.subtitle ?? '',
    keywords: f.keywords ?? '',
    promotional_text_sha: f.promotionalText ? sha(f.promotionalText) : '',
    description_sha: f.description ? sha(f.description) : '',
    description_chars: f.description ? [...f.description].length : '',
  };
  return { ...row, listing_id: listingId({ ...row, descriptionSha: row.description_sha }) };
}

/** Live listing through the App Store Connect API. Throws when the API refuses. */
export async function liveListingFromAsc(client, appId, runDate) {
  const versions = await client.get(
    `/v1/apps/${appId}/appStoreVersions?filter[platform]=IOS&filter[appStoreState]=READY_FOR_SALE&limit=5`,
  );
  const live = versions.data?.[0];
  if (!live) throw new Error('no READY_FOR_SALE version');
  const locs = await client.list(`/v1/appStoreVersions/${live.id}/appStoreVersionLocalizations?limit=200`);
  const en = locs.find((l) => l.attributes?.locale === 'en-US') ?? locs[0];
  const infos = await client.list(`/v1/apps/${appId}/appInfos?limit=10`);
  const liveInfo = infos.find((i) => i.attributes?.appStoreState === 'READY_FOR_SALE') ?? infos[0];
  let name = '';
  let subtitle = '';
  if (liveInfo) {
    const infoLocs = await client.list(`/v1/appInfos/${liveInfo.id}/appInfoLocalizations?limit=200`);
    const enInfo = infoLocs.find((l) => l.attributes?.locale === 'en-US') ?? infoLocs[0];
    name = enInfo?.attributes?.name ?? '';
    subtitle = enInfo?.attributes?.subtitle ?? '';
  }
  return build(runDate, 'asc', {
    version: live.attributes?.versionString,
    locales: locs
      .map((l) => l.attributes?.locale)
      .filter(Boolean)
      .sort()
      .join(' '),
    name,
    subtitle,
    keywords: en?.attributes?.keywords,
    promotionalText: en?.attributes?.promotionalText,
    description: en?.attributes?.description,
  });
}

/** Public fallback. The lookup shows the US text only, so `locales` stays empty. */
export async function liveListingFromLookup(trackId, country, runDate, fetchFn = fetch) {
  const res = await fetchFn(`https://itunes.apple.com/lookup?id=${trackId}&country=${country}`);
  if (!res.ok) throw new Error(`lookup HTTP ${res.status}`);
  const item = (await res.json()).results?.[0];
  if (!item) throw new Error('lookup returned no app');
  return build(runDate, 'lookup', { version: item.version, name: item.trackName, description: item.description });
}

/** Tries the API, then the lookup. Returns { listing, notes }. `listing` is null only when both fail. */
export async function liveListing({ client, config, runDate, fetchFn = fetch }) {
  const notes = [];
  if (client) {
    try {
      return { listing: await liveListingFromAsc(client, config.app.trackId, runDate), notes };
    } catch (err) {
      notes.push(`listing from App Store Connect failed (${err.message}); using the public lookup`);
    }
  } else {
    notes.push('no App Store Connect key; using the public lookup for the listing');
  }
  try {
    return { listing: await liveListingFromLookup(config.app.trackId, config.app.country, runDate, fetchFn), notes };
  } catch (err) {
    notes.push(`listing lookup failed (${err.message})`);
    return { listing: null, notes };
  }
}
