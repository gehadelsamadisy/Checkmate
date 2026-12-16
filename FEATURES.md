# Features

## 2026-12-16 · Shared items, quantity, discounts, fees, rename, share as image

Bills can now hold the things real restaurant receipts have: shared dishes, quantities, discounts, delivery and tips.

- **Quantity:** each item has a − × n + stepper. The price is per one, and the line shows the total.
- **Shared items:** tap **Share** on an item and tick who shares it. The price is split equally (to the piastre), and the shared part shows in each person's card marked "from …".
- **Discounts:** any number, each a % or a fixed amount, applied **before tax** (taxes are worked out on the lower amount) or **after tax**. Fixed discounts are divided in proportion to what each person owes.
- **Delivery, tip and fees:** fixed amounts, each split **equally** or **by what each ordered**. One-tap buttons add Delivery (split equally) and Tip (by order). Fees are not taxed.
- **Rename a bill:** the pencil button in the editor. Leave the name empty to show the date.
- **Share as image:** the share button now offers **As image** (a picture of the split, with each person's colour, items and charges) or **As text**.
- **Summary:** each person's card lists items with quantity and sharing details, discounts, taxes and fees.
- Taxes are still not compounded, by choice: each tax is a % of the (discounted) food subtotal.

**Not built yet:** who paid and who owes (postponed).

## 2026-12-16 · Dark mode text fix

In dark mode some text was black on a dark background. Text now follows the theme everywhere.

- **Fixed:** the people count on the New bill screen, the bill total in the editor's bottom bar, and "Pays" on the split summary.

## 2026-12-16 · Renamed to Checkmate

The app is now called **Checkmate** on the home screen. The download file is `Checkmate.apk` and releases are named "Checkmate 1.0.x".

## 2026-12-16 · New app icon

The app has a new "Cut here" icon on a white background.

- **Icon:** a black receipt header, a dashed cut line with scissors, and three shares in red, blue and green hanging below.
- **Themed icon:** a single-colour version for Android 13+ themed icons.

## 2026-12-16 · First version

A simple Android bill splitter with a neutral black-and-white look, a bright colour for each person, and dark mode.

- **Bills history:** saved bills with date, number of people and total, plus a card with this month's total. Swipe a bill to delete it, with Undo.
- **New bill:** an optional name and 1–50 people, set with − / + buttons or a slider.
- **Bill editor:** a card per person in their own colour. Items have an optional name and a required price. You can rename people and add or remove them.
- **Taxes and charges:** any number of taxes, each with an optional name and a %, plus one-tap VAT 14% and Service 12%.
- **Live total:** the bill total updates while you type.
- **Split summary:** what each person pays, line by line, which you can share as text to WhatsApp or other apps.
- **Saving:** every change is saved automatically. Empty bills are discarded when you leave them.
- **Settings:** currency label (default EGP) and theme (System, Light or Dark).
- **Exact money math:** amounts are stored as whole piastres, and Arabic-Indic digits are accepted.
- **Automatic builds:** every push to `main` runs the tests in GitHub Actions and publishes the APK as a GitHub Release.

**Not built yet:** splitting one item between several people, compound taxes (VAT on top of service), editing a bill's name after creation, and a quantity field on items.
