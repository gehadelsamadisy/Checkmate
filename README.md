# Checkmate

A simple Android app for splitting a restaurant or café bill.

1. Tap **New bill**, give it an optional name and choose how many people (1–50).
2. Add each person's items. The item name is optional and the price is required. Use **× n** for quantity, and **Share** to split an item equally with other people.
3. Add taxes and charges such as VAT or service, each as a %. There are one-tap buttons for VAT 14% and Service 12%.
4. Optionally add discounts (a % or a fixed amount, before or after taxes) and fees such as delivery or a tip (split equally or by what each person ordered).
5. Tap **See split** to see what each person pays, then share it as an image or as text. Tap the pencil to rename the bill.

Bills are saved automatically and kept in a history list. To delete a bill, swipe it away (Undo is available).

## How the math works

- Amounts are stored as whole piastres, so there are no rounding errors from decimals.
- A person's subtotal is their items (price × quantity) plus their equal part of every shared item.
- Discounts marked **before tax** come off the subtotal, and taxes are worked out on the lower amount.
- Each tax is a percentage of that amount. Taxes are not applied on top of each other.
- Discounts marked **after tax** come off the result. Fixed-amount discounts are divided in proportion to what each person owes.
- Fees are added last and are not taxed. Each fee is split equally or in proportion to what each person ordered.
- Fixed amounts are divided with the largest-remainder method, so the parts always add up exactly.
- Each percent line is rounded to the nearest piastre. The bill total is the sum of what each person pays, so the shares always add up exactly.
- Arabic-Indic digits (١٢٣) and the Arabic decimal separator (٫) are understood.

## Install on your phone

On your phone, open the repository's **Releases** page. Download `Checkmate.apk` from the latest release and open it. Android will ask you to allow installing apps from your browser.

## Building

There is nothing to install locally. GitHub Actions ([.github/workflows/build.yml](.github/workflows/build.yml)) runs on every push to `main`. It runs the unit tests, builds a release APK, and attaches it to a new GitHub Release tagged `v1.0.<run number>`.

### Signing (optional, recommended)

Without signing secrets, each build is signed with a new throwaway debug key. Android then refuses to install the new version over the old one, and you have to uninstall first, which deletes your saved bills.

To keep the same key across builds, add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `KEYSTORE_B64` | Your `.jks` keystore file, base64-encoded |
| `KEYSTORE_PASS` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASS` | Key password |

## Tech

Kotlin, Jetpack Compose and Material 3, with no other libraries. The share image is drawn with Android's built-in graphics. Data is stored in a JSON file in the app's private storage. minSdk 26 (Android 8.0), targetSdk 34.

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for licences.
