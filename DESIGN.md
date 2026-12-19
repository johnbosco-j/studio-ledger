# Studio Ledger: design direction

> **v2: "Wedding night" (bolder).** This replaces the quiet v1 look after feedback that it felt boring. All of v1's rules still apply (a single hero figure, sindoor only for money owed, status shown as a word plus a colour, 48 dp targets, AA contrast) except where this block says otherwise.
> - **One hero card per screen:** a sindoor-to-maroon gradient (`Gradients.hero`) with a haldi glow and a faint zari motif, a coloured shadow, and 28 dp corners. Its key figure is white, in Gloock at 48 sp. Use it only for the screen's focus: Home's money to collect, the bill total, the client's lifetime spend, profit on Expenses.
> - **Type:**
>   - Gloock (display serif, bundled under OFL) for figures, screen titles and section titles.
>   - Bricolage Grotesque (bundled under OFL) for all UI text.
> - **Colour-coding:** `Accents.category()` for services, `Accents.occasion()` for bookings. Shown as `AccentTile` icon tiles and coloured time blocks or spines.
> - **Surfaces:** white cards with 18 dp corners on Paper, no border. Rows sit in cards or are separated by space.
> - **Empty states:** `IllustratedEmpty` / `SpotIllustration` (an original drawn motif), never a bare line of text.
> - **Motion, always with a purpose:**
>   - `staggerIn(index, key)` cascades lists in.
>   - `pressable {}` gives a spring press with a haptic tick.
>   - `SuccessBurst` plays after the main action (bill issued, payment saved).
>   - `SwipeRow` adds shortcut actions. Every swipe action also has a visible button.
>   - Everything respects "Remove animations".
> - **Fonts:** both are bundled from the OFL fonts already on this machine, so nothing was downloaded. Both include the ₹ glyph.

## Who and what
Studio Ledger is for bridal makeup artists and small beauty studios in India. They use it between clients, one-handed, often on a 360 dp phone. They do three jobs, in this order of frequency:
1. Make a bill and send it on WhatsApp.
2. See who still owes money, and nudge them.
3. Check what is booked today and this month.

Every screen is judged by how fast it gets one of these jobs done.

## Art direction: "the bridal kit, not the boutique"
The colours come from the trade's own materials, not from "beauty app" pink:

| Name | Hex | Where it comes from | Role |
|---|---|---|---|
| **Sindoor** | `#A3153A` | Bridal red, the colour of the day itself | Brand, primary actions, money still owed |
| **Kajal** | `#211D1E` | Kohl, warm black | Text, totals |
| **Haldi** | `#F2B530` | Turmeric, the haldi ceremony | Today, highlights, part-paid |
| **Mehendi** | `#2F6B3A` | Henna leaf green | Paid, done, success |
| **Paper** | `#F4F2EE` | A plain bill book page (cool-neutral, *not* cream) | App background |
| **Card** | `#FFFFFF` | Clean white for anything you can tap | Surfaces |

Supporting neutrals: Ink-muted `#66605C` (secondary text, 6.2:1 on white), Rule `#E4E0DB` (1 dp borders), Haldi ink `#8A5A00` (amber text, 5.9:1).

**The one memorable thing: money is set like a printed figure.** Amounts that matter (total to collect, bill total, balance) use a serif display face at large size with tabular figures, in Kajal. Sindoor is used only for money still owed. Everything else stays quiet: sans-serif, small and grey. Nothing else gets the serif. That is where the boldness is spent.

### What we avoid (and why)
- Pink and lavender gradients: the generic "beauty" look, and they say nothing about bridal work.
- Cream backgrounds with terracotta: a common generated-design tell. Paper is a cool neutral instead.
- Identical cards for everything: cards only for things you can open. Lists sit on Paper, separated by space and hairlines.
- Uppercase tracked labels above every section: section names are sentence case, Title 16 sp.
- Decorative gradients and glows: the only gradient is the app icon.
- Emoji as icons: Material Symbols (outlined), one colour.

## Type
| Role | Face | Size / line | Weight | Notes |
|---|---|---|---|---|
| Figure XL | Serif display | 40 / 44 sp | SemiBold | One per screen: the hero amount. Tabular. |
| Figure L | Serif display | 28 / 34 sp | SemiBold | Sticky total bar, bill detail total |
| Headline | Serif display | 26 / 32 sp | SemiBold | Screen titles on the 5 main tabs |
| Title | Sans | 16 / 22 sp | SemiBold | Section names, list item names |
| Body | Sans | 15 / 22 sp | Regular | Default text |
| Label | Sans | 13 / 18 sp | Medium | Buttons, chips, field labels |
| Caption | Sans | 12 / 16 sp | Regular | Meta lines (date, number). Never smaller. |
| Money S | Sans | 15 / 22 sp | SemiBold, tnum | Amounts in lists |

- Planned faces: **Fraunces** (display serif, warm, wedding-card quality) and **Plus Jakarta Sans** (body; good at small sizes and 200% scale). Both are OFL licensed. Until the font files are bundled, the system **Noto Serif** and **Roboto** stand in, and the scale above stays the same.
- All sizes are in sp, so they follow the system font scale. Layouts must survive 200%: nothing has a fixed height except icons, and rows wrap instead of truncating money.

## Space, shape, depth
- Spacing: 4-point scale, using `4 · 8 · 12 · 16 · 20 · 24 · 32 · 40`. Screen gutter 16 dp (20 dp at 600 dp+ width). Section gap 24 dp. Inside a card 16 dp.
- Radius tells you what kind of thing it is:
  - 8 dp: inputs, chips
  - 14 dp: cards and list groups
  - 24 dp: bottom sheets and the sticky total bar
  - full: status pills, FAB, avatars
- Depth: flat by default. Cards get a 1 dp Rule border and no shadow. Only things that float over content get elevation: the sticky total bar and FAB (6 dp) and sheets (Material default).

## Layout rules
- **Hold one total above the list.** Each money screen leads with its answer: Home shows "to collect", Bills shows the month, the bill editor shows the grand total. Every total can be traced to the rows under it.
- **The main action is one tap from the tab.** The FAB depends on the tab:
  - Home and Bills: "New bill"
  - Calendar: "New booking"
  - Clients: "New client"

  Quotation, booking and enquiry are also on Home as a row of quick actions.
- **Status is a word plus a colour, never colour alone:**
  - Paid: Mehendi
  - Part-paid: Haldi ink on a Haldi 16% tint
  - Unpaid: Sindoor
  - Draft and void: muted
- **Left-aligned everywhere.** Amounts are right-aligned in lists so the figures line up.
- **Widths:** single column below 600 dp. From 600 dp up, content is capped at 720 dp and centred, and the Home stat tiles sit in one row.
- **Touch:** every target is at least 48 × 48 dp. Icon buttons have a content description. Destructive actions ask first.

## Motion
- Motion answers the person, nothing moves by itself.
- Totals roll when they change, 180 ms. Sheets and dialogs use Material defaults.
- Press feedback uses ripple plus haptic on add/remove item and on payment saved.
- Reduce-motion (animator scale 0) skips the rolls.

## Voice
Plain, short, sentence case. Name the job ("New bill", "Send on WhatsApp", "Record payment"), never the system ("Submit", "Generate"). Amounts always carry ₹ and Indian grouping (₹1,25,000). Empty screens say what to do next.

## Research basis (what changed the plan)
| Finding | Source | Applied as |
|---|---|---|
| M3 list rows: 2-line 72 dp, 16 sp label, 14 sp supporting text; filter chips 32 dp; FAB 56 dp | androidx material3 token source (ListTokens, FilterChipTokens, FabBaselineTokens) | Bill, client and agenda rows use a 72 dp minimum height. Amounts are never below 13 sp. |
| Premium finance dashboards use a separate number face; one 32–40 sp headline figure, card totals around 20 sp | Ivy Wallet source (IvyWalletDesign.kt) | Serif figure styles XL/L/M with tabular figures; one XL figure per screen |
| Indian GST billing flow: client → items (qty, rate, discount) → payment received → save → share | Vyapar docs and walkthrough | Same order in the bill editor; payment received sits inside it |
| Pay states are paid / partial / unpaid; overdue is shown from the due date, not as a fourth colour | Vyapar docs | Four statuses only, with "Overdue by N days" as secondary text |
| Booking statuses keep one colour everywhere; checkout marks it complete | Fresha help centre | One booking colour map shared by the calendar, lists and detail |
| Billing a booking is one tap from the day agenda | Square Appointments help | Agenda rows have a "Bill" action |

Not taken: Zoho's five-step item picker (too many taps), custom statuses (too much setup for a solo artist), heavy 40 sp headings everywhere.

## Dark mode
Same roles, adjusted for dark:

| Role | Hex |
|---|---|
| Background | `#141112` |
| Surface | `#1B1718` |
| Sindoor | `#FF8FA6` (on-primary `#3D0715`) |
| Haldi | `#F2B530` |
| Mehendi | `#7FC48A` |
| Text | `#F1ECEA` |
| Muted | `#B3AAA6` |

Every pair checked at 7:1 or more, except the Haldi tint chip, which is checked at 4.5:1 or more.
