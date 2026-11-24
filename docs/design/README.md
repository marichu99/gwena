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

## Theme source

Since 2026-11-24 GWENA uses the visual language of Trovana Hub's **Aplaya** app (`~/personal/aplaya/frontend`):
warm paper and ink with a terracotta accent, Fraunces headings, Space Grotesk text, IBM Plex Mono for
codes, 2–4px corners, borders without shadows, and short ease-out motion. This was the product owner's
choice, and it takes precedence over the design skills' general advice (for example, their caution about
cream-and-terracotta palettes, Fraunces, and all-caps labels). GWENA's own constraints still apply on top
of it: WCAG AA, keyboard-first entry, low-spec devices, Kiswahili.

## Tokens

| Name            | Value                                  | Use                                              |
| --------------- | -------------------------------------- | ------------------------------------------------ |
| Paper           | `#F6F3EC`                              | App background                                   |
| Card            | `#FBF9F4`                              | Panels, inputs, the identity band                |
| Muted           | `#E7E2D6`                              | Hover and quiet fills                            |
| Ink             | `#15181A`                              | Text (16.1:1 on paper) and primary buttons       |
| Slate           | `#5C5750`                              | Secondary text (6.5:1 on paper, 6.8:1 on card)   |
| Rule            | `#D9D3C3`                              | Decorative dividers only (1.4:1)                 |
| Control edge    | `#8C8576`                              | Input and control borders (3.4:1+, WCAG 1.4.11)  |
| Terracotta      | `#B5472B`                              | Accent: current nav item, errors (5.1:1 on card) |
| Terracotta text | `#93371F` on `#F3E6DD`                 | Accent text on its tint (6.1:1)                  |
| Success         | `#2F5D3A` on `#E5E7DC`                 | Status: confirmed (6.1:1)                        |
| Warning         | `#7A5512` on `#F4ECD9`, edge `#B8862B` | Status: check this (5.7:1)                       |

Where GWENA departs from Aplaya, and why:

- **Input borders** use `#8C8576`, not Aplaya's `#D9D3C3` (1.4:1). An input's edge must reach 3:1 so staff
  can see where to type.
- **Warning text and icons** use `#7A5512`. Aplaya's `#B8862B` is 2.7:1 as text; it stays as the border colour.
- **Accent text on the accent tint** (the current nav item) uses `#93371F`. Aplaya's `#B5472B` is 4.25:1 there.
- **Errors share the terracotta**, as in Aplaya. Every error also carries an icon and words, so colour is
  never the only signal. The identity band's edge is ink, not terracotta, so it never reads as an error.

## Type

- **Fraunces** (500, 600) for page and section headings, the patient's name in the band, and the GWENA wordmark.
- **Space Grotesk** (400, 500, 600) for all other text. UI text is 14–15px, like Aplaya's.
- **IBM Plex Mono** (400, 500) for identifiers, where its distinct `0`/`O` and `1`/`l`/`I` help staff
  compare digits, and for small upper-case labels and badges, as Aplaya does.
- Self-hosted through `@fontsource`, Latin subset only. Aplaya loads Google Fonts; GWENA does not call
  any font CDN (facility networks, privacy, and the CSP allows only same-origin fonts).
- Scale (px): 12 mono labels, 13 meta, 14 UI, 15 body, 18 section heading, 26 page title.

## Shape and space

- Corners: controls 2px, panels 4px, as in Aplaya. No drop shadows.
- 4px spacing grid. Controls are 40px tall (Aplaya's `h-10`) and 44px on touch screens (`pointer: coarse`).

## Motion

Aplaya's timings, implemented in CSS so no animation library ships (Aplaya uses framer-motion):

| What                  | Motion                                      |
| --------------------- | ------------------------------------------- |
| A screen opening      | Fade in and rise 10px, 0.35s, ease-out      |
| Search results        | Each row rises 6px over 0.25s, 60ms apart   |
| Notices, band, errors | Drop in 8px from above, 0.3s                |
| Searching             | Aplaya's 1.4s sweep across the loading rows |
| Buttons               | Colour fades 0.15s; press scales to 0.98    |

All of it is off under `prefers-reduced-motion`.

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
- Patient search is by **one DHA identifier** (the seven Client Registry ID types, in a native select),
  because the registry API has no name or date-of-birth search (OQ-CR-01). A native select keeps
  type-ahead and the platform picker on tablets.
- Registry results are shown **as returned**. Gender, dates and identifier types are mapped only when
  GWENA can read them, otherwise "Unknown" or left out, never guessed.
- Eligibility shows AfyaLink's own status, reasons and suggested fixes, without GWENA colouring them
  as good or bad, until the status values are published (OQ-ELG-01). A patient the registry records
  as deceased gets a problem notice, and no visit can be started (DHA rule).
- Staff sign in before anything else. Signing out, or the session ending, drops every patient from
  memory and returns to sign-in with a short explanation.
- Kenya Core IG format rules (national ID, phone, CR ID, household number) show as **warnings**, because
  the IG itself treats them as warnings. Only real errors (missing required data, a birth date in the
  future) block saving.
- Every screen has empty, loading, error and not-connected states. Errors say what happened and what to do.
- Keyboard: a visible focus ring everywhere, a skip link, and `/` to jump to patient search from any screen.
- The identity band stays until the patient is closed, except on registration, which always closes it:
  a new registration is never about the patient who was open.
- PHI only in React state for the current screen. Never in `localStorage`, the URL query string or the
  console. Only the language choice is stored.
- Cover never delays care. A visit can start without confirmed cover once staff confirm they told the
  patient (GWENA's safeguard, OQ-ELG-06); emergencies skip that step, and an unidentified emergency
  arrival gets a visit before any identity or eligibility check.
- Eligibility reasons are shown exactly as the HIE returns them. GWENA adds only general next steps until
  official guidance per reason exists (OQ-ELG-04).
- Sample data (`pnpm dev:sample`) is fictional, always shows a "Sample data" banner, and never includes
  values in formats we haven't confirmed (for example, SHA numbers).

## History

- First version (2026-11-24, morning): an independent system with register-ink blue, a dark sidebar and
  Atkinson Hyperlegible. Replaced the same day by the Aplaya theme at the product owner's request.
- Dark mode is deferred. This is a staff tool used in lit rooms, and a second theme doubles the contrast
  testing. Revisit if wards ask for it.

## Screens (sample data)

Captured from `pnpm --filter @gwena/web dev:sample`, or against the API with the local mock, which serves
DHA's published examples (placeholder values such as `first_name`). All patients shown are fictional.

| Screen                                                        | Shows                                                     |
| ------------------------------------------------------------- | --------------------------------------------------------- |
| [Sign in](screens/signin.png)                                 | Staff sign-in                                             |
| [Sign-in refused](screens/signin-refused.png)                 | One message for any wrong username or password            |
| [Session ended](screens/signin-expired.png)                   | Back to sign-in after the session ends                    |
| [Find: DHA ID types](screens/find-id-types.png)               | ID type select and number, facility in the top bar        |
| [Find: registry result](screens/find-registry-result.png)     | DHA's example patient through GWENA's API and the mock    |
| [Summary: AfyaLink result](screens/summary-afyalink.png)      | DHA's example eligibility response, shown as sent         |
| [Summary: deceased](screens/summary-deceased.png)             | Deceased block (sample data), no visit can be started     |
| [Find: results](screens/find-results.png)                     | Earlier name search (removed in step 2a)                  |
| [Find: no match](screens/find-no-match-warning.png)           | IG format warning (does not block) and the empty state    |
| [Patient summary](screens/patient-summary.png)                | The identity band and the not-connected eligibility state |
| [Register: errors](screens/register-errors.png)               | Error summary, inline errors and an ID format warning     |
| [Register: Kiswahili](screens/register-kiswahili.png)         | The same form in Kiswahili                                |
| [Tablet](screens/tablet-band.png)                             | 820px wide: menu button, band wraps, single column        |
| [Summary: eligible](screens/summary-eligible.png)             | Visit section, eligibility result with the scheme table   |
| [Start visit: not eligible](screens/visit-not-eligible.png)   | Reasons, what to do, and the cover acknowledgement error  |
| [Start visit: Kiswahili](screens/visit-waiting-kiswahili.png) | Waiting period, in Kiswahili                              |
| [Visit started](screens/visit-started.png)                    | Confirmation with the visit number                        |
| [Emergency arrival](screens/emergency-errors.png)             | Unidentified patient form with errors                     |
| [Unidentified summary](screens/unidentified-summary.png)      | Temporary reference, emergency chip, no eligibility check |

Checks on 2026-11-24 (step 2a): axe-core reports no violations on sign-in (empty, refused, session
ended), find with DHA ID types, the registry result, the AfyaLink eligibility result, the deceased block,
Kiswahili, and the tablet layout.

Earlier checks on 2026-11-24: axe-core (WCAG 2.2 A/AA and best practice) reports no violations on find, results,
summary, register with errors, Kiswahili and the tablet menu; and on eligibility, start visit (each state), emergency arrival and the unidentified summary. `/` and the skip link were tested with the keyboard.
