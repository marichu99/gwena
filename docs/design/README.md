# GWENA design system

Applies to app screens in `apps/web`. Built per `CLAUDE.md` with the `frontend-design`,
`design-taste-frontend` and `minimalist-ui` skills. Where they conflict, GWENA's constraints win:
low-spec PCs and tablets, WCAG 2.2 AA, keyboard-first data entry, English and Kiswahili, and no PHI
in the browser beyond what is on screen.

**Design read:** a clinical data-entry app for records officers, clinicians, cashiers and claims staff in
Kenyan level 2–4 facilities. Trust-first and keyboard-first, built with plain CSS custom properties
(no CSS framework, to keep the bundle small).
Dials: variance 3, motion 2, density 6. The taste skill's marketing-page rules (hero, imagery, bento grids)
don't apply to product screens and are not used.

## Tokens

| Name         | Value                  | Use                                                                             |
| ------------ | ---------------------- | ------------------------------------------------------------------------------- |
| Ward         | `#F2F4F6`              | App canvas. Cool grey, so long shifts under fluorescent light don't feel yellow |
| Chart        | `#FFFFFF`              | Panels, inputs, the identity band                                               |
| Ink          | `#17212B`              | Body text (15.9:1 on Chart)                                                     |
| Slate        | `#525E6B`              | Secondary text and hints (6.6:1 on Chart, 6.0:1 on Ward)                        |
| Rule         | `#D3D9E0`              | Borders and dividers                                                            |
| Register ink | `#1D4A8C`              | The one accent: primary buttons, focus ring, current nav item                   |
| Verified     | `#22633A` on `#E6F1E9` | Status only: confirmed in a national registry                                   |
| Attention    | `#77510A` on `#FAEFD5` | Status only: needs a check, e.g. an ID format warning                           |
| Problem      | `#A3282A` on `#FBE7E7` | Status only: errors, blocked actions                                            |

The accent is blue because green, amber and red are reserved for status, and staff read those three
colours as status everywhere. An accent that shares a hue with a status would blur that.

## Type

- **Atkinson Hyperlegible Next** for all UI text. It was designed by the Braille Institute so that easily
  confused characters (`0`/`O`, `1`/`l`/`I`, `5`/`S`, `8`/`B`) look different. Front-desk staff read IDs
  off cards and type them, so that matters more here than style.
- **Atkinson Hyperlegible Mono** only for identifiers (national ID, CR ID, phone, SHA number), so digits
  line up and can be compared character by character. It is not used for labels or metadata.
- Self-hosted through `@fontsource`, Latin subset only, `font-display: swap`. No calls to a font CDN.
- Bundle: React, the other libraries and GWENA ship as separate chunks, so a GWENA update re-downloads
  about 10 kB gzipped, not the 106 kB total.
- Scale (px): 13 meta · 14 dense rows · 16 body · 19 section heading · 24 page title. Weights 400 / 600 / 700.
- Sentence case everywhere. No all-caps labels and no eyebrow labels above headings.

## Shape and space

- Radius rule: controls (inputs, buttons) 6px; panels 10px; status chips fully rounded. Nothing else.
- No drop shadows on panels. Borders only. A single soft shadow under the identity band, which sits above
  scrolling content.
- 4px spacing grid. Touch targets at least 44px tall, so tablets work.

## Layout

```
+-----------+------------------------------------------------------+
| GWENA     | Facility          HIE: not connected   EN | SW   User |
|           +------------------------------------------------------+
| Patients  | [ identity band: only when a patient is open ]       |
|  Find     +------------------------------------------------------+
|  Register | Page title                                           |
|           | Content, left-aligned, max 72rem                     |
| Later     |                                                      |
|  ...      |                                                      |
+-----------+------------------------------------------------------+
```

Below 900px (tablet portrait) the sidebar becomes a top bar with a menu button.

## The one memorable element: the identity band

When a patient is open, a white band runs across the top of the workspace with their name, age and sex,
and their identifiers in mono. It stays there on every screen until the patient is closed, like a wristband
or the header of a paper chart. Its job is safety: whoever is typing can always see whose record they're
in. Everything else stays quiet.

## Rules

- Label, then hint, then input, then error or warning, all linked with `aria-describedby`, so the hint
  is read before typing. No placeholder-as-label. Patient fields set `autocomplete="off"` and
  `spellcheck="false"`, so browsers don't keep the values or send them to cloud spellcheckers.
- Kenya Core IG format rules (national ID, phone, CR ID, household number) show as **warnings**, because
  the IG itself treats them as warnings. Only real errors (missing required data, a birth date in the
  future) block saving.
- Every screen has empty, loading, error and not-connected states. Errors say what happened and what to do.
- Keyboard: a visible focus ring everywhere, a skip link, and `/` to jump to patient search from any screen.
- The identity band stays until the patient is closed, except on registration, which always closes it:
  a new registration is never about the patient who was open.
- Motion only to show a change of state (the identity band appearing). Respects `prefers-reduced-motion`.
- PHI only in React state for the current screen. Never in `localStorage`, the URL query string or the
  console. Only the language choice is stored.
- Sample data (`pnpm dev:sample`) is fictional, always shows a "Sample data" banner, and never includes
  values in formats we haven't confirmed (for example, SHA numbers).

## Review against generic defaults

Before building, the plan was checked against the usual AI-generated looks:

- The first palette idea was the existing green header (`#0b5d4b`). Green-for-health is the default
  reach, and here it would clash with "verified" green. Changed to register-ink blue, for the reason above.
- The first type idea was IBM Plex Sans plus Plex Mono for "data". A mono face for small labels is a
  known tell. Changed to Atkinson Hyperlegible, chosen because of ID entry, with mono limited to identifiers.
- Cards everywhere (the SaaS-card kit) was dropped for flat panels and dividers. The identity band is the
  only raised surface.
- Dark mode is deferred. This is a staff tool used in lit rooms, and a second theme doubles the contrast
  testing. Revisit if wards ask for it.

## Screens (sample data)

Captured from `pnpm --filter @gwena/web dev:sample`. All patients shown are fictional.

| Screen                                                | Shows                                                     |
| ----------------------------------------------------- | --------------------------------------------------------- |
| [Find: results](screens/find-results.png)             | Name search, two matches, identifiers in mono             |
| [Find: no match](screens/find-no-match-warning.png)   | IG format warning (does not block) and the empty state    |
| [Patient summary](screens/patient-summary.png)        | The identity band and the not-connected eligibility state |
| [Register: errors](screens/register-errors.png)       | Error summary, inline errors and an ID format warning     |
| [Register: Kiswahili](screens/register-kiswahili.png) | The same form in Kiswahili                                |
| [Tablet](screens/tablet-band.png)                     | 820px wide: menu button, band wraps, single column        |

Checks on 2026-11-24: axe-core (WCAG 2.2 A/AA and best practice) reports no violations on find, results,
summary, register with errors, Kiswahili and the tablet menu. `/` and the skip link were tested with the keyboard.
