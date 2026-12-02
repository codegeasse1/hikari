# Hikari — Premium UI redesign (build 1)

Everything below only runs when **Settings → Appearance & Theme → Premium UI** is on.
With the toggle off the app renders exactly as it did before — no normal-path code
was rewritten, only new `if (isPremiumUi())` branches were added.

---

## New files

### `ui/premium/PremiumKit.kt`
The premium layout vocabulary. One spacing scale, one radius scale, one component
set, so screens stop inventing numbers.

- `PremiumSpace` — 2 / 4 / 8 / 12 / 16 / 20 / 24 / 32, plus `section` (30dp),
  `gutter` (20dp), `cardGap` (14dp), `touch` (44dp).
- `PremiumRadius` — tile 18, card 24, panel 28, sheet 32, pill 50.
- `PremiumType` — section 21sp, posterTitle 12.5sp, meta 11sp, stat 26sp.
- `PremiumSurface` — the only card implementation (gradient body, 1dp rim,
  accent lift, spring press). Delegates to the existing `PremiumBentoCard`.
- `PremiumSheetSurface` — rounded 32dp top, sheet gradient, grabber, rim.
- `PremiumShelfTitle` — one accent tick + bold title + count pill + trailing slot.
  Replaces the two competing header implementations.
- `PremiumShowAll` — ghost pill with chevron, used once per section.
- `PremiumChip` — the single chip grammar (selected = accent wash +
  accent rim + bold label). Fixes the five different selected states.
- `PremiumBadge`, `PremiumArtBadge` — tag on a surface / on artwork.
- `PremiumMetaBlock` — two-row metadata (replaces the six-line grey stack).
- `PremiumKeyValue` — label/value line for detail + settings.
- `PremiumListRow` — the standard 68dp row with leading tile + trailing slot.
- `PremiumGlyphTile` — rounded-square icon tile that heads a row.
- `PremiumSearchBar` — 52dp pill, accent focus ring, inline trailing slot.
- `PremiumStatTile`, `PremiumDivider`, `PremiumArtScrim`, `PremiumIconButton`.

### `ui/premium/PremiumMotionKit.kt`
Scroll-linked motion. All draw-phase only (`graphicsLayer` / `drawWithContent`),
so a scroll frame never recomposes a page. Every effect is a no-op with Premium
off or system animations disabled.

- `Modifier.premiumParallax(scroll)` — hero/header drift against the scroll.
- `Modifier.premiumCollapseHeader(scroll)` — header fades, lifts and shrinks.
- `Modifier.premiumPressGlow(interaction)` — spring press + accent halo.
- `Modifier.premiumShimmer()` — moving highlight band for skeletons.
- `Modifier.premiumSettle()` / `premiumPageEnter()` — opacity + 1.5% scale settle.

---

## Changed files

### `ui/components/Components.kt`
- **`PosterCard`** — premium branch: spring press with accent halo, 18dp clipped
  tile with a hairline rim, editorial title (12.5sp SemiBold, 2 lines) plus a new
  `year · Movie/Series` meta line. Normal path keeps the flat card byte for byte.
- **`ShelfHeader`** — premium branch now uses `PremiumShelfTitle` + `PremiumShowAll`
  instead of the old chevron pill. One header implementation instead of two.
- **`MediaRowVertical`** — premium gutters: 20dp page gutter, 14dp card gap,
  30dp between shelves (was 16 / 12 / 20).
- Imports for the new kit.

### `ui/screens/DetailScreen.kt`
- **`DetailsBlock`** — premium branch collapses `year · runtime · cert`,
  `status · country · language · votes · release date · director` into two rows
  via `PremiumMetaBlock`; ratings stay as their own scrollable strip; writers on
  one line. The TV path and the normal path are untouched.
- This is the six-line grey block from the screenshots.

### `ui/navigation/AppNav.kt`
- **The bottom-inset contract.** Premium now reserves the dock's height on the
  NavHost itself (`PremiumBarInset`) and provides `LocalTaskbarInset = 0.dp`, so
  every screen is lifted clear of the bar — including the 19 of 46 that never
  applied the inset (AnimeCalendar, MyStuff/Library, Detail, Catalog,
  CollectionScreens, …). No double padding anywhere.
- Normal path keeps the old `LocalTaskbarInset + BarMetrics` behaviour exactly.

### `ui/navigation/PremiumNav.kt`
- **Dock is now 5 destinations + More.** First four tabs stay, the fifth cell is
  `More`, which opens a `ModalBottomSheet` listing everything else
  (`PremiumSheetSurface` + `PremiumListRow` + `PremiumGlyphTile`).
- A page opened from More keeps the More cell lit, so the dock never shows an
  empty selection.
- Drag-scrub across tabs no longer navigates onto the More cell.

### `ui/screens/ExtensionsScreen.kt`
- Engine tile titles no longer truncate to `Anymex / S…` — two tight 13sp lines
  instead of one ellipsised line; subtitle 10.5sp.

---

## Build notes

- No new Gradle dependencies. Everything uses Compose Foundation / Material 3 /
  material-icons-extended, already on the classpath.
- `PremiumBottomBar` gained `@OptIn(ExperimentalMaterial3Api::class)` for
  `ModalBottomSheet` / `rememberModalBottomSheetState`.
- New public symbols are additive; no existing signature changed.

## Known compile risks (first build)

This was written without a JDK/Android SDK on the authoring machine, so expect a
small number of mechanical fixes:

1. Unused-import warnings (harmless).
2. `PremiumKit.kt` uses `Brush.verticalGradient(vararg colorStops)` and
   `Size.maxDimension` — both stable, but worth a glance.
3. If `ModalBottomSheet`'s parameter names differ in your Compose BOM version,
   remove `tonalElevation = 0.dp` first.

Paste the Gradle error output and it can be corrected in one pass.

## Not yet covered (next build)

These screens still use their previous premium visuals — they compile and run,
they are simply not part of this pass:

- Settings/Control Center row internals
- Home hero variants (6 competing implementations)
- Manga browse rows, Search field, IPTV guide, reader chrome, player UI
- Cast/production rows on Detail
- Episode row meta merge
