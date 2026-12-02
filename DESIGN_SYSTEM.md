# Hikari UI redesign — what changed

All settings, options and behaviour are untouched. Only visuals changed, mostly in the shared layer so every screen picks it up.

- theme/Color.kt — new ink canvas, tonal surface ladder (surfaceContainer*), softer text, status colours
- theme/Shapes.kt (new) — radius scale 8/12/16/22/28, wired into MaterialTheme so every stock Button/Card/Dialog/Chip/Menu restyles
- theme/Type.kt — full type scale, tight tracking on large roles
- theme/Glass.kt — rim-light + strong-border tokens
- theme/Theme.kt — containers + shapes wired into all four themes
- components/Components.kt — GlassCard/GlassDialog rim light, ShelfHeader (title + accent caption + "Show All" pill), poster titles, Continue Watching (inset pill progress), EmptyState tile, search field focus ring
- components/SettingsChrome.kt — gradient glyph tiles, brand badges, back button, page header
- screens/SettingsScreen.kt — folder rows, section/card headings, Extensions shortcut
- screens/HomeScreen.kt — header with soft icon chips
- navigation/AppNav.kt — accent-tinted active tab lens
- screens/ExtensionsScreen.kt — hub card + section headers
- screens/DetailScreen.kt — rating/age badges
