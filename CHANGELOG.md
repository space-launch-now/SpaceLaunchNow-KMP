# [5.57.0](https://github.com/space-launch-now/SpaceLaunchNow-KMP/compare/v5.56.0...v5.57.0) (2026-12-19)


### Features

* **ads:** send interstitial and rewarded ad revenue to RevenueCat ([0c33da4](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/0c33da45b0554fe3210b7d56bf500691d1d13912))
* **ios:** add the weather line to pre-launch notifications in the extension ([474cbec](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/474cbec8726829c88a202b848c70d3e010c146bf))
* **notifications:** add the Premium weather line to pre-launch notifications ([adc811b](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/adc811b381d4df3ea05e87d498888f60d6246854))



# [5.56.0](https://github.com/space-launch-now/SpaceLaunchNow-KMP/compare/v5.55.0...v5.56.0) (2026-12-15)


### Bug Fixes

* **ads:** hold a pending interstitial while a new detail screen opens ([2839c47](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/2839c4767e55d420e5eeb2f8cd5146361530d0cd))
* **ads:** match theme-screen entitlement check and name blocked reasons ([435f1b7](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/435f1b7d4ede54b85858641803f36a7c471875e6))
* **ads:** show the interstitial at a break after the last detail screen closes ([9a48b3c](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/9a48b3c0bf1b5bd7d2e51db91268eeb32b253e58))
* **desktop:** report not_mobile at once from the rewarded ad handler ([df4515f](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/df4515fccc267acb7ddd227c7e4bfb5404339e40))
* **detail:** localize merged-row count and guard mission timeline once ([e0c3f3d](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/e0c3f3dcd7e36e944b97846d8cdf4f422f570f45))
* **i18n:** map all Crowdin languages to the existing values folders ([2a96903](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/2a96903ba9e01d3087d360be15af57f790404176))
* **i18n:** move Crowdin languages_mapping into each files entry ([a395a7e](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/a395a7e830d2064863343a11d844ca3afe09161d))
* **i18n:** strip Crowdin quote escapes from Compose resources and keep same-as-English translations ([472512b](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/472512bf58f2eda7ff198f8d4accb552b02b8c6a))
* **ios:** drain NSE shown queue on didBecomeActiveNotification ([cb318b7](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/cb318b7157b4de732e38fb7b378056c6c8d7383d))
* **ios:** log notification_shown for pushes shown by the notification service extension ([2ca652a](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/2ca652a0013814ba897981b1bcfbe434d921d572))
* **ios:** name the reason when the rewarded ad is blocked ([e09b617](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/e09b617552b14fd906c46a1092af0636bb7a23e8)), closes [#392](https://github.com/space-launch-now/SpaceLaunchNow-KMP/issues/392)
* **launch:** order the window, hide the quiet line after launch, and draw short windows as a line ([7753157](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/7753157d4ecf8321352de24c4680d49d86b382ce))
* **weather:** hour cards on the pad's clock and both times in the sheet subtitle ([73a967f](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/73a967f49db40ed174e93fee2dfa594986039756))
* **weather:** match the line and sheet to the approved board ([93607da](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/93607daad8af2f38e00bea46b1d62c3136217dbf))
* **weather:** Meteocons sky icons, theme tile colours and no forecast label ([8e9fce1](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/8e9fce157cf40a8f4e9bae4ac99da9ff862309e0))
* **weather:** open only http or https credit links and tighten GO test ([c15ad72](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/c15ad72801c2a53ccbb79b6ccc63c2939085a330))


### Features

* **about:** add Bluesky link ([103184a](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/103184a5d8ea2c4c2c36cfef695d3c19cf537bc1))
* **ads:** add the Meta Audience Network mediation adapter on Android ([ecda1c0](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/ecda1c0dfa99ba3f3a12c1b5037fd99ba12911cd))
* **ads:** offer 24 h rewarded premium at theme and widget paywall gates ([aeac1a3](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/aeac1a311b9c5e5d572cd9f0c78086a69a9e7d97))
* **ads:** send ad events to RevenueCat ([27a9bab](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/27a9babe0614d747cb8d12b901d0afbcb75f2691))
* **api:** add Terminus launch weather route to the client ([61758d7](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/61758d7984251880de7fc52c2ef83dbabea04937))
* **api:** regenerate Terminus client with mission_timeline ([15907e8](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/15907e8470cfddcbcf339550089474a238f21307))
* **detail:** show the mission timeline on launch detail ([7079ea6](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/7079ea6e4ee1a0d56c6032744c5a78f91cad490a))
* **i18n:** weather and launch window text in 10 languages ([b80b321](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/b80b321ebe127d373c1010a05a1b2dc2ed019946))
* **ios:** add the Meta mediation adapter and set the advertiser tracking flag ([5554f7e](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/5554f7ee7f06a2e1f23cdf4ce8e8337449de6d5b))
* **launch:** faint stars on the night side of the sky strip ([78e3bce](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/78e3bce8794e2afbd12c863065cf221c3a92224c))
* **launch:** hour labels under the sky strip ([c1357ea](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/c1357eac5dca424b3849b1ba4855a7394c32fbf4))
* **launch:** put the sky strip on the pad's clock ([c5b64c2](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/c5b64c2f765f1b672209153a5377a00ebf567f11))
* **launch:** show the launch window as a sky strip (option E1) ([faac568](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/faac5681eb55f06a74bfde4ad072654ca7b4fb20))
* **push:** add debug fake push receiver and shared payload parser ([b3e7f30](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/b3e7f305769c862c2654667c68ecbf564173fd48))
* **weather:** add launch weather line, details sheet, Units setting and Premium gate ([7cc7686](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/7cc7686cb2616462c896f0452c3037c3ae2152aa))



# [5.55.0](https://github.com/space-launch-now/SpaceLaunchNow-KMP/compare/v5.54.0...v5.55.0) (2026-11-29)


### Features

* **offer:** frame the holiday sheet title with gift emojis ([e8f927b](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/e8f927b5ec60373113b6189d91fd5557f54b6574))



# [5.54.0](https://github.com/space-launch-now/SpaceLaunchNow-KMP/compare/v5.53.1...v5.54.0) (2026-11-29)


### Bug Fixes

* move subscription error helper into class and fix tests ([39996d4](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/39996d4e64fa28ef77d227bf094949e0904704e3))
* name each launch request in error logs ([f2b1b39](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/f2b1b391a04c6c9dfd155f9d28df402ede616731))
* **offer:** show the holiday sheet for a multi-month intro price ([5aa58e2](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/5aa58e20a4f2d5d3c4f5210cdde468773b04fd63))
* **release:** drop Play notes translation step from release workflow ([04f9848](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/04f9848167062e5c00a729f2e559d0e9acb3a8de))
* **release:** keep Play release notes English, drop model translation ([9f9168b](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/9f9168b5ceaa9b89c5fd85cb3f86dca5a1a95175))
* show fixed error text in EventViewModel ([3b6a57e](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/3b6a57e7e76ffb1bc6ceacc5a5094f6cd43aeaee))
* show fixed error texts in nine view models ([75e5421](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/75e5421aedc5768cf82d307773491ae0b63fe5fd))
* **test:** restore Dispatchers import in AgencyViewModelTest ([510e8b1](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/510e8b1d010e5f2753fec887203b38cde18ff727))


### Features

* **notifications:** opt in to FCM delivery data export on Android and iOS ([5fb9145](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/5fb9145e9cbcf0c6276c2689392b44e0cc1607df))



## [5.53.1](https://github.com/space-launch-now/SpaceLaunchNow-KMP/compare/v5.53.0...v5.53.1) (2026-11-25)


### Bug Fixes

* **release:** send short English notes to Firebase, not the full changelog ([6ce4e7f](https://github.com/space-launch-now/SpaceLaunchNow-KMP/commit/6ce4e7f1e3d0123645982cfa56a6fe5cc0282ee4))



