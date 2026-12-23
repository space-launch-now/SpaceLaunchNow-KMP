#!/usr/bin/env node
// Checks the App Store listing files in iosApp/fastlane/metadata against Apple's limits.
// Usage: node scripts/check-ios-metadata.mjs [--strict]
// Default: a missing optional field is a warning. --strict makes it an error.
import { readdirSync, readFileSync, existsSync, statSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..', 'iosApp', 'fastlane', 'metadata');
const strict = process.argv.includes('--strict');

// Apple limits: characters, except keywords (UTF-8 bytes).
const fields = {
  name: { max: 30, required: true },
  subtitle: { max: 30 },
  description: { max: 4000, required: true },
  keywords: { max: 100, bytes: true },
  promotional_text: { max: 170 },
  release_notes: { max: 4000, onlyIfPresent: true },
};

// Fields that carry a URL. The "default" folder holds the ones every locale shares: deliver copies
// a default file into each locale that has no file of its own. App Store Connect needs a support
// URL on every version, so a locale has its own support_url.txt or default/ has one.
const urlFields = ['support_url', 'marketing_url', 'privacy_url'];
const requiredUrlFields = ['support_url'];

const errors = [];
const warnings = [];
const folders = readdirSync(root).filter((d) => statSync(join(root, d)).isDirectory());
const locales = folders.filter((d) => d !== 'default');
if (locales.length === 0) errors.push('no locale folders found');

const readField = (folder, field) => {
  const file = join(root, folder, `${field}.txt`);
  return existsSync(file) ? readFileSync(file, 'utf8').replace(/\r?\n$/, '') : null;
};

const checkUrl = (tag, text) => {
  if (text.trim() === '') errors.push(`${tag}: empty`);
  else if (!/^https:\/\/[^\s]+$/.test(text)) errors.push(`${tag}: not an https URL`);
};

if (folders.includes('default')) {
  for (const field of urlFields) {
    const text = readField('default', field);
    if (text !== null) checkUrl(`default/${field}.txt`, text);
  }
}
for (const locale of locales) {
  for (const field of urlFields) {
    const own = readField(locale, field);
    if (own !== null) checkUrl(`${locale}/${field}.txt`, own);
    else if (requiredUrlFields.includes(field) && readField('default', field) === null) {
      errors.push(`${locale}/${field}.txt: missing, and default/${field}.txt is missing too`);
    }
  }
}

for (const locale of locales) {
  for (const [field, rule] of Object.entries(fields)) {
    const file = join(root, locale, `${field}.txt`);
    const tag = `${locale}/${field}.txt`;
    if (!existsSync(file)) {
      if (!rule.onlyIfPresent) (rule.required || strict ? errors : warnings).push(`${tag}: missing`);
      continue;
    }
    const text = readFileSync(file, 'utf8').replace(/\r?\n$/, '');
    const size = rule.bytes ? Buffer.byteLength(text, 'utf8') : [...text].length;
    if (text.trim() === '') errors.push(`${tag}: empty`);
    else if (size > rule.max) errors.push(`${tag}: ${size} > ${rule.max}${rule.bytes ? ' bytes' : ' chars'}`);
    if (field === 'keywords' && /,\s/.test(text)) errors.push(`${tag}: no space after a comma`);
  }
}

warnings.forEach((w) => console.warn(`warn  ${w}`));
errors.forEach((e) => console.error(`error ${e}`));
console.log(`${locales.length} locale(s) checked: ${errors.length} error(s), ${warnings.length} warning(s)`);
process.exit(errors.length ? 1 : 0);
