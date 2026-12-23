# App Store listing text

One folder per App Store Connect locale (`en-US`, `de-DE`, `ja`, ...). One file per field:

| File | Limit | Changes without a new version |
|---|---|---|
| `name.txt` | 30 characters | no |
| `subtitle.txt` | 30 characters | no |
| `description.txt` | 4000 characters | no |
| `keywords.txt` | 100 bytes, comma-separated, no spaces | no |
| `promotional_text.txt` | 170 characters | yes |
| `release_notes.txt` ("What's New") | 4000 characters | yes |
| `support_url.txt` | https URL | yes |
| `marketing_url.txt` | https URL | yes |
| `privacy_url.txt` | https URL | yes |

A missing file leaves that field as it is in App Store Connect.

## Shared fields: the `default/` folder

`default/` is not a locale. `deliver` copies a file from `default/` into each locale that has no file of its own, so
`default/support_url.txt`, `default/marketing_url.txt` and `default/privacy_url.txt` give all 11 locales the same URLs
(the values that `en-US` has in App Store Connect). A locale can still add its own `support_url.txt`. A new locale
then needs no URL file. The check fails when a locale has no support URL of its own and `default/` has none.

`release_notes.txt` ("What's New") is not kept here. The upload lane copies the English text of the latest release,
`docs/release-notes/whatsnew/whatsnew-en-US` (the text Google Play shows too), into `default/release_notes.txt` of a
temporary copy of this folder, so every locale gets it. A file `<locale>/release_notes.txt` here would win for that locale.

## When the upload runs

The upload needs an iOS version that is open for edit in App Store Connect (state "Prepare for Submission" or one of
the rejected states). A version that waits for review is left alone. Create that version in App Store Connect first.

- No editable version: the lane prints `No iOS App Store version is open for edit. Nothing was uploaded.` and the run
  succeeds. It does not retry.
- Scheduled run (every 6 hours, `ios-metadata.yml`): uploads once per version. It skips a version that has all 11
  locales and a What's New text in each, so a hand edit in App Store Connect is not overwritten.
- Push to `main` that changes this folder, or a manual run with `upload` on: uploads to the editable version, always.

- Check: `node scripts/check-ios-metadata.mjs [--strict]`
- Upload: merge to `main`, the scheduled run, or a manual run (workflow `ios-metadata.yml`), or `bundle exec fastlane upload_metadata` from `iosApp/`. Text only: no binary, screenshots or review submission.
- `en-US` `name`, `subtitle` and `description` came from the public App Store page (2026-11-20). Keywords and promotional text are not public. Run the workflow `ios-metadata.yml` by hand with `download` on (or `bundle exec fastlane download_metadata` from `iosApp/`) to pull them from App Store Connect into `fastlane/metadata_downloaded`, then copy `keywords.txt` and `promotional_text.txt` here.
