# Studio Ledger

**Made by RivenDevs · Johnbosco J**


A free, private, offline Android app for makeup artists and beauty studios. It handles bookings, clients, itemised bills and quotations with one-page A4 PDFs, payments and receipts, expenses and profit, and an assistant you can type or speak to.

## Download
Get the latest signed APK from the [Releases](../../releases) page. Install it on Android 8.0 or newer. You'll need to allow "Install unknown apps" for your browser or file manager.

## What it does
- **Bills and quotations:**
  - itemised lines, line and bill discounts, GST (CGST/SGST/IGST), complimentary items and add-ons
  - one-page A4 PDF with your logo, UPI QR code and signature
  - shared on WhatsApp or printed
- **Invoice numbers per financial year:** for example `INV/26-27/0001`, restarting every April, never reused.
- **Payments:**
  - advance, part and final payments by UPI, cash, card or bank
  - receipts and refunds
- **UPI QR on bills:** upload your QR, or let the app make one with the amount due.
- **E-signatures:**
  - your signature is added to every bill automatically, drawn on screen or photographed;
  - the client can sign on the phone.
- **Bookings:** calendar with event days, start and ready-by times, trials, cancellations (advance kept or refunded), date changes, reminders.
- **Clients:** beauty profile, allergy alert, map location, dated notes, private look photos, WhatsApp templates.
- **Money:** expenses and profit, dues to collect, a six-month chart.
- **Assistant:** type or say "bill Priya bridal makeup 15000 advance 5000 gpay" and it fills everything in. It runs entirely on the phone.
- **Backup:** backup and restore to a file of your choice, plus CSV export.

## Privacy
- **No internet permission:** the app cannot send data anywhere.
- **Stays on the phone:** all data lives in the app's private storage (`files/studio_ledger.json` and `files/photos/`).
- **No cloud backup:** Android cloud backup and device-to-device transfer are off (`allowBackup=false`, `data_extraction_rules.xml`). Data only leaves the phone when the user exports a backup zip or CSV, or shares a PDF.
- **Voice:** voice input uses the phone's own speech service. Turn on offline speech recognition in phone settings to keep voice on the device too.

## Build
Requirements:
- JDK 21: `/opt/homebrew/opt/openjdk@21`
- Android SDK: `~/Library/Android/sdk`, with platforms 35 and build-tools 35

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./gradlew testDebugUnitTest assembleRelease
```

- The release APK is written to `app/build/outputs/apk/release/app-release.apk`.
- Signing uses `keystore.properties` and `studioledger-release.jks`. Neither is in git.
  - **Keep them safe.** Updates must be signed with the same key, or Android refuses to install them over the old app.
- Without `keystore.properties`, the release build falls back to the debug key.

## Structure
| Package | Contents |
|---|---|
| `data/` | Models (serializable) and `Repository`: a single JSON store, atomic writes, migrations |
| `data/Numbering.kt` | Document numbering per financial year (`INV/26-27/0001`). Restarts every 1 April. Back-dated bills use their own year's counter. Numbers are never reused. Unit-tested. |
| `domain/` | `BillCalculator` (line and bill discounts, GST CGST/SGST/IGST, inclusive or exclusive, round-off, trial credit, refunds), `AmountInWords` (Indian system), `Money`, `Dates` |
| `domain/assistant/` | On-device command parser for the type/voice assistant |
| `pdf/` | `PdfGenerator`: A4 invoice, quotation and receipt. Always exactly one page; a tiered fit engine shrinks or collapses rows. |
| `ui/` | Jetpack Compose Material 3 screens |
| `ui/theme/Theme.kt` | All design tokens |
| `ui/components/Motion.kt` | Hero card, press feedback, stagger, success burst, swipe rows, illustrations |
| `notify/` | Local reminders: bookings, daily agenda, backup |
| `share/` | WhatsApp, PDF share and print |

## Design
See `DESIGN.md`. The "Wedding night" direction:
- a sindoor-to-maroon hero card, one per screen;
- figures in Gloock, UI text in Bricolage Grotesque (both bundled, OFL; licences in `licenses/`);
- colour-coded occasions and categories;
- purposeful motion that respects "Remove animations".

Every money figure is traceable to the rows under it, and status is always a word plus a colour.

## Feature sources
The features come from two places:
1. **Prior apps:** an analysis of two existing makeup-artist apps, covering bookings, trials, advances, receipts, GST and the calendar.
2. **Research:** WeddingWire forums, Indian vendor listings, app reviews, and makeup-artist business guides. That research gave:
   - terms and cancellation outcomes
   - expenses and profit
   - backup safety
   - look photos and a beauty profile with allergy alerts
   - add-ons
   - WhatsApp templates
   - financial-year numbering

A working bridal makeup artist's feedback added:
- client location on the bill
- start and ready-by times
- a discount column
- a 25% advance with "advance received"
- complimentary inclusions shown on the bill
- travel and food charged separately

## Credits
Designed and built by **RivenDevs, Johnbosco J**. Released under the MIT License (see `LICENSE`). Bundled fonts (Gloock, Bricolage Grotesque) are under the SIL Open Font License 1.1 (see `licenses/`).
