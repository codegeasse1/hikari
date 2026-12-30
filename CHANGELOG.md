## 0.12.296
- **New UI theme:** Expressive Material 3 Light and Dark themes with wallpaper-based dynamic color and a live palette mirror keep the app, player, dialogs, overlays and reader chrome in sync with the active theme; existing installs migrate once to Expressive Dark.
- **Subtitles fixed:** atomic MPV external-subtitle replacement, HLS side-loaded subtitle merging, libass text and bitmap rendering, and default/label/language track matching prevent missing, duplicate or unapplied subtitles; pinned dialog headers and subtitle search stay visible above the keyboard.
- **Player UI & gestures:** a single coordinated touch handler eliminates races between two-finger pinch, horizontal scrubbing and tap/double-tap, ignores system status/nav/gesture-edge zones, and keeps controls and sheets visible during a pinch; player chrome and dialogs follow the active Expressive theme.
- **Pinch to zoom:** two-finger zoom is enabled by default in the testing player UI, ExoPlayer and MPV (via MPV's video-zoom property), survives surface recreation and engine switches, and can be toggled in settings.
- **Downloaded episodes:** downloaded episodes play directly from local storage with working season/episode lists, prev/next switching and proper offline history extras.
- **Picture-in-Picture:** clamps PiP aspect ratio into Android's legal bounds while preserving vertical video, keeps PiP params synced with active video dimensions, and re-applies auto-rotation correctly after switching servers or streams.
- **Manga chapters & pages:** explicit chapter labels take priority over numeric upload IDs and duplicate scan-group/volume rows are collapsed; pages follow ordered API/DOM reading order instead of network-arrival order, and returning from background re-binds stalled page holders.
- **Manga auto-scroll:** Auto-scroll / reader cruise keeps running when you tap the reader HUD or images, uses shorter 350ms glides, and pauses only when you press Pause or switch it off.
- **Manga reader display:** removed the black gap below the reader and respected system bar insets so pages fill the screen cleanly.
- **Cinema posters:** verified 16:9 widescreen backdrops take priority over portrait posters so cinema cards no longer show vertical images with blurred bars on both sides.
- **Studio Hub navigation:** backing out of a Studio Hub folder now goes back one step instead of jumping to the Settings page.
- **Smooth scrolling:** unified scroll-linked reveal animations, rubber-band overscroll on phones, smooth fixed-width TV card scrolling and 350ms reader glides.
- **Crash & stability:** upgraded R8 to avoid the Kotlin 2.4.21 / R8 8.10.x register-coalescing bug behind the ART VerifyError in DetailScreen while keeping shrinking enabled, and fixed compose gesture/compile and subtitle/player stability issues.
## 0.12.295
- **Pinch-to-zoom enabled by default:** two-finger pinch zoom now works in the testing player UI, ExoPlayer and MPV (via MPV's video-zoom property), persists through surface recreation and engine switches, and can be toggled in settings.
- **Reader auto-scroll:** Auto-scroll / Studio reader cruise stays running across HUD-toggle taps, uses shorter 350ms glides, and pauses only when you press Pause or switch it off.
- **Expressive reader chrome:** Yomi reader bars, sheets and accents now follow the active Expressive Material 3 palette.
## 0.12.294
- **Expressive runtime theming:** a process-wide live palette mirror keeps View-based player dialogs, testing UI, enhance/Anime4K/color-picker overlays, server streams pages and the player itself synced with the active Expressive wallpaper theme, including cold starts directly into the player; existing installs migrate once to Expressive Dark.
- **Offline episode playback:** downloaded episodes play directly from local storage with season/episode parsing, local episode lists and prev/next switching, plus proper offline history extras.
- **Artwork & UI refinements:** verified widescreen backdrops take priority over portrait posters (with background upgrades), refined Expressive rating cards/details, TV home scrolling hero, and non-Expressive template safeguards.
## 0.12.293
- **PiP & orientation:** clamps Picture-in-Picture aspect ratio into Android's legal bounds while preserving vertical video, keeps PiP params synced to the active video dimensions (rotation-aware across ExoPlayer and MPV), and re-applies auto-rotation correctly after switching servers or picking a stream.
- **Subtitles:** throttles repeated addon subtitle lookups (30s), deduplicates identical subtitle track attachments, and resets addon subtitle state when the title/episode changes.
- **Expressive ratings:** balanced full-width rating cards on Expressive themes with no empty trailing slots.

## 0.12.292
- **Crash fix:** upgraded R8 to avoid the Kotlin 2.4.21 / R8 8.10.x register-coalescing bug behind the ART VerifyError in DetailScreen, keeping class and resource shrinking enabled.
- **Provider & UI fixes:** corrected the "Anymex Manga" provider label, extended Expressive styling to TV top bar icons, choice pickers, language tags, extensions and home sheet backgrounds, and refined episode-row reveal direction.

## 0.12.291
- **Scroll reveal & Expressive polish:** unified scroll-linked reveal animations across home, catalog, search, library, downloads, manga, Live TV, logs and filter sheets; Expressive light/dark color harmonization for dynamic wallpaper palettes; unified rubber-band overscroll on phones with TV left on native focus chrome.
- **Player & dialog accents:** active theme accent now carries into subtitle generation, dubbing, neural download, subtitle translation, resume and player sheet dialogs; refreshed player skin chrome including the MINIMAL pill controls and rotation icon; MPV timeline/seek bar reporting fixed via a proper Media3 Timeline bridge; native theme-aware resume dialog.

## 0.12.290
- **Expressive theming across the whole app:** Home, Detail, Catalog, Search, Library, Downloads, History, Manga, Music, Settings, Extensions, Telegram, Profiles, Stats, Calendar, Web Sites, reader chrome and dialogs now adopt Material 3 Expressive shapes, scalloped badges, pill segmented controls and surface colors when Expressive Light or Expressive Dark is selected.
- **Premium + Expressive coexistence:** expressive styling now applies alongside Premium and standard themes (including TV layouts), with premium palettes reserved for premium-only styling.

## 0.12.289
- **Expressive Material 3 themes:** added Expressive Light and Expressive Dark themes with wallpaper-based dynamic color (API 31+), softer-background toggle, Material 3 Expressive shapes/typography, scalloped badges and wavy progress, plus an Expressive Bento home in Settings with quick light/dark toggle and direct shortcuts.
- **Theme-aware UI across the app:** navigation bars, Studio Hub, Settings, Home, Detail, Catalog, Search, Library, Downloads, Manga, Music player and equalizer adapt cleanly to all six themes including light and Expressive variants; player startup applies the active theme accent immediately.
- **Status/navigation bar icons** now follow light themes including Expressive Light, and fullscreen-off/reader insets remain untouched.

## 0.12.288
- **Subtitles rendered properly:** MPV now renders text, SRT/VTT/ASS and bitmap (PGS/DVD) subtitles directly via libass with no double-rendering, ExoPlayer's SubtitleView is restored on failover, and subtitle track selection matches by exact ID, label and language with clearer applied/pending feedback.
- **Chapter order & dedupe fixed:** explicit chapter labels now take priority over numeric upload IDs in chapter URLs across native extensions, universal scraper and the manga detail/reader screens; only true duplicate scan-group or "Vol." entries are collapsed.
- **Manga page order & reader recovery:** network-arrival image URLs no longer pollute page reading order (ordered API/DOM first, numeric filename fallback), incremental chapter updates no longer reset your scroll position, and returning from background re-binds stalled page holders and resets wedged downloads.
- **Memory & background lifecycle:** cascading in-memory cache trimming on pressure, idle HTTP/Coil/extension connection pool eviction, bounded extension image threads with 20s timeouts and non-image rejection, plus clean service stop when swiped away from Recents (active music playback is preserved).
- **Fullscreen & settings state:** app-wide fullscreen-off is synchronized immediately without bar flicker and respected by the IPTV and manga reader screens; Settings folders now survive rotation/recreation.
- **Hardening:** bounded 64 MB IPTV playlist reads, GZIP stream closing, and safer poster-referer caching.

## 0.12.287
- **New extensions & media servers:** added Seanime plus Jellyfin / Emby, Plex and Debrid service support alongside new extension tooling and provider dialogs.
- **MPV player fixed:** rebuilt on instance-based mpv-android-lib with a compatible libc++ runtime, native-load and crash-loop guards, dedicated start-wait watchdog, image-only MpvHttpProxy retry, HTTP-error fallback to ExoPlayer without changing your saved engine, expanded image-codec detection, and full diagnostics demux logging.
- **Fixed lagging & extension cooldowns:** coalesced server-arrival bursts, trimmed host cooldowns and cache TTLs to ~30s, added hard cancelAll() cleanup for in-flight QuickJS/HTTP work on source switch, and reduced memory pressure across ContentRepository, Translator and resolvers.
- **Studio Hub & customization:** dedicated Server Time tab with per-extension and bulk 5–180s timeout controls, dedicated MPV start wait (5–120s), new Studio presets, and many theme/layout/customization options.
- **Extension content translation:** added offline ML Kit and Google batch translation for extension content, with rewritten translator and crash-free initialization.
- **Swipe-to-seek sensitivity:** adjustable seek sensitivity in player settings.
- **TV UI fixes:** Obsidian TV redesign without oversized banners, cinema-style detail hero, fixed-width smooth-scrolling cards, compact TV toolbars, visible D-pad focus, and a new arrow mouse cursor.
- **Anime4K upscaler & enhancer:** improved shader presets and GPU enhancement pipeline.
- **Auto subtitles & sync:** automatic subtitle find-and-select on playback, stricter title/episode matchers across OpenSubtitles, SubDL, SubtitleCat and Subscene, and corrected subtitle sync behavior.
- **Season & episode numbering fixes:** corrected wrong season division for series, preserved original numbering for flat donghua/anime lists, restored multi-season TMDb grouping, and stopped showing every episode as an unnumbered entry.
- **Manga fixes & fast chapters:** fixed broken manga extensions (MangaFire v2 client, disguised-HLS interceptor, in-WebView fetch pagination), progressive chapter/page loading, sliding-window page prefetch, and superfast multi-chapter downloads.
- **Sniffing, WebView & server reliability:** fixed WebView looping and verification-failed issues, hardened Web Sniffer and CF challenge handling, corrected clone-host Referer/Origin, and auto-advance past dead servers.
- **Hikari Music UI & playback:** new Hikari Music interface and fixed playback stalling at 30s / 1 min.
- **Player episode controls:** added an EPISODES tab with thumbnails plus Previous / Next episode buttons in the player.
- **Extension management fixes:** fixed auto-update continuing when the off toggle was set, and fixed deleted extensions reappearing.
- **And many more fixes** to backup/restore, TV navigation, search, downloads, and playback stability.

## 0.12.286
- Trimmed host cooldowns, empty-cache TTLs, and runtime timeouts to ~30s across Nuvio, Anymex, Vega, SkyStream, Sora, Zangetsu, StremioAddon, StreamProbe, UniversalExtractor and HeadlessCapture so failed hosts recover quickly; manual Refresh/Sniff clears cooldowns.
- Added cancelAll() hard-stops with active HTTP/QuickJS/Future tracking to all QuickJS runtimes, called by ContentRepository and PlayerActivity when closing or switching sources; Server Time overrides wired into runtime budgets.
- MPV: image-only track retry via MpvHttpProxy, expanded isImageCodec list, ANR trace diagnostics, torrent prefetch engine-down detection, and coalesced server-arrival bursts.

## 0.12.285
- Server Time controls: global (5–180s) and per-extension timeouts now apply to scraping, metadata, episodes, playback start and Cs3 plugin timeouts, with cached zero-latency sync lookups and backup/restore support.
- Dedicated MPV start wait (5–120s, default 16s) configurable in Settings and Studio Hub's new Server Time tab; drives the player watchdog, MPV network-timeout, and Referer retry budget.
- Playback diagnostics: full MPV state snapshot (diagnosticSnapshot) and demux log dump on slow/stalled/failed playback written to app.log.

## 0.12.284
- MPV buffering watchdog: silent extension up to 30s now uses real MPV progress signals (video track, buffered ahead, duration) instead of ExoPlayer's bufferedPosition, avoiding false 8s stall errors during initial track selection while still timing out on 0-byte servers; hides the error panel on playback resume.

## 0.12.283
- MPV startup diagnostics: synchronous MpvCrashGuard breadcrumbs around create/attach/load plus a native crash-loop guard that disables MPV for the session after a startup SIGSEGV/SIGABRT and records the exact step.
- Historical exit logging on launch (ActivityManager.getHistoricalProcessExitReasons) reports the previous native crash/SIGNALED/ANR/LOW_MEMORY reason plus the last MPV step and native trace snippet in app.log.
- R8 keeps is.xyz.mpv.** intact for JNI reflection.

## 0.12.282
- MPV native-load failure handling: MpvEngine now latches dlopen/missing-symbol failures and PlayerActivity switches straight to ExoPlayer for the current and subsequent sources instead of retrying a broken native library.
- Native runtime staging: stageTdJniLibs checks libc++_shared.so for __from_chars_floating_point and prefers a compatible AAR/NDK runtime over TDLib's older bundled copy, so libmpv can load.
- Subtitle scrapers: shared TitleMatch and EpisodeMatch filtering across OpenSubtitles, SubDL, SubtitleCat and Subscene prevents unrelated shows and wrong episodes from attaching; fast-miss episode retries are limited to <5s sweeps.

## 0.12.281
- RAM fix: MPV engine migrated to instance-based mpv-android-lib:0.2.2 (FFmpeg 8 ABI matching NextLib) with a rewritten MpvEngine, plus broad memory/timeout tuning across ContentRepository, Translator, PlayerActivity and the universal resolvers.
- New provider/dialog stack: DebridManager, Seanime (parser + provider + JS runtime assets), JellyfinProvider, PlexProvider and DebridAndServersDialogs wired into ProviderManager/AppStore/Settings, with BackupManager, Models and ProviderType updates.
- TV/Home/Detail/Studio: RAM-conscious card/list rendering, studio hub additions, and updated TV home/hero/top-bar components.
- Retained shipped features (exact episode identity stamping, manualSniff, shared WebView mutex, Obsidian TV styling, Rating/Season presets, Episode UI, Home manga routing, server defaults) plus restored ExtensionsScreen CircleShape import and SourcesOverviewView tvInstalled declaration.
## 0.12.280
- Episode identity stamping: web-extracted and fallback streams now carry the exact requesting episode's mediaId/mediaType/season/episode/episodeId so PlayerActivity never accepts a stale or wrong-episode stream.
- Player Testing UI episodes: new EPISODES tab with episode list (poster thumbnails, current indicator, titles/subtitles), Prev/Next episode buttons, and lazy episode loading; PlayerActivity pre-warms the episode list in the background for instant Prev/Next and drawer open.
- DetailScreen: cancels any in-flight episode prefetch before playback and never runs background origin prefetches for site-scraper/WebView providers (prevents the previous episode's sniffed stream leaking into a tap); tighter TV card sizes for 10ft density.
- TV performance: compact TvCs3 cards, fixed-width TvHomeStage cards with GPU focus scale instead of LazyRow width animation, TV provider picker skips bulk homeCatalogs() fan-out, and lighter provider selection animation.
- Extensions TV: compact single-line toolbars for repo pages and Installed extensions (Back, title, search, filter chips, Install all / Repair all / Clone site) replacing the 3 stacked rows.
## 0.12.279
- TV no-banner cleanup: removed the giant glass banner boxes from TV Search, Library, Catalog, Manga, Live TV, Extensions, and Anime Calendar (direct tabs/content, no "HIKARI TV" eyebrow bloat). TvObsidianBannerHeader is now a clean borderless single-line header with title/subtitle/stats/actions.
- TV detail cinema stage: continuous Obsidian scrim, full-width bottom-anchored 2-column hero with portrait poster anchor, unified micro-pill meta bar, bold display wordmark, inline ratings+genres, 2-line synopsis with More/Less pill and cyan CTA dock; TV episodes default to the bottom cinema shelf (never the right-side list), while phone studio presets are untouched.
- TV Home hero stays locked to the featured carousel (no D-pad focus hijack / scroll jitter); TvHomeStage debounces TMDB art fetches (160ms); TvObsidian focus uses a fast 80ms tween instead of springs for 60fps on low-end TV boxes.
- Prominent labeled Provider Pill under the clock island in TvHomeTopNav; 3 compact repo cards per row in Extensions with fixed 34dp Open/Copy/Refresh/Remove circles.
- TV mouse cursor upgraded to a real white arrow with click ripple, smooth acceleration while holding D-pad, exact root-coordinate SOURCE_TOUCHSCREEN clicks (Back/Escape exits), in both the Compose overlay and WebViewActivity cursor.
## 0.12.278
- Full TV wire-up: TV detail now uses Obsidian Glass (cyan primary CTA, frosted action circles, back capsule, episode range pills/section label and full-cast close button with glowing D-pad focus); manga detail chapter rows get Obsidian glass focus, CH index well and progress dot on TV (phone layouts unchanged).
- TV navigation wired end-to-end: Home uses TvHomeTopNav with TV layout styles (Classic/Modern/Grid), and all other TV tabs use TvTabTopBar with the top-bar inset; TvHomeTopNav icons/accents now use Obsidian tokens.
- Settings: TV settings styles apply only on TV (never leak onto phone); server sheet defaults to Horizontal layout + Split Console style across AppStore, HikariApp and the static defaults.
- Episode identity safeguards: site-scraper origin lists (CS3/Vega/Hikari/Universal/SkyStream/Aniyomi/Sora/AnyMex/Zangetsu/ForkVideo) never get flat-season regrouping or TMDB season/number rewrites; exact origin episode ID wins over stale S/E labels in ContentRepository and PlayerActivity so the right stream isn't dropped.
## 0.12.277
- Full TV redesign to Obsidian (new TvObsidianTokens/TvObsidianComponents): electric-cyan accent system with glass surfaces, glow focus rings (tvObsidianFocus), banner headers with stats, section labels, tags, progress strips and empty cards — applied across TV home (top nav, nav rail, cinematic hero, home stage), TV search + filter sheet, settings chrome, catalog, library (TV empty states + headers), anime calendar, profiles, all Live TV screens (home/guide/sports/on-demand/recordings/manage/settings/dialogs), TV universal shell + scraper settings, TV music (components/screens/player/root/settings), Clone screens, and the player’s TV panels/server cards/controller layout. TvScreenHeader now delegates to the Obsidian banner header; the old Cs3 token object stays as a compatibility layer.
- TV manga reader gets a progress dock: on TV the bottom HUD becomes a glass capsule with a page tag, progress strip, percentage and optional clock (the phone pill HUD is unchanged on mobile).
- Retained shipped fixes the zip bases predated: shared global WebView mutex (not applicable here — sniffer untouched), contentRepo.manualSniff in the player, Home isReadMediaItem routing restored at all hero/discovery sites (13 guarded now), server defaults back to Vertical layout + Timeline Rail style, and the player’s Web Sniffer section in the server sheet (State fields + section restored — the zip’s ServerStreamsPage had dropped it while the player still wires it).
- IMPORTANT: DetailScreen.kt and MangaDetailScreen.kt from this zip were NOT applied — their zip bases predate 0.12.271–276 (they would have deleted the Rating/Season UI presets, HikariMetaHub fallbacks, EpisodeThumbImage/SeasonsPosterStrip, progressive streaming and decimal dedupe). Phone detail keeps the current screens; TV detail keeps its current styling until those two files are rebased onto 0.12.276+. Everything else in the zip (47 files incl. the reader HUD port) is in.

## 0.12.276
- Universal site kind is now a user choice, instant and honest: adding/editing an auto site shows Auto/Video/Manga/Novel pills (Extensions screen, UniversalScraper page add + settings), the choice persists as mediaTypeHint on the site record (and uKind on the provider), explicit saved choices (including "video") are never overridden by heuristics, and kind resolution is now 0ms — mediaTypeHint, then saved uKind, then the URL/name heuristic (comix/mangafire-style hosts, /title/ paths). The old probe-based detection (rendered catalog crawl + 10-minute failure lockout in Extensions) is gone: unknown sites default to video and can be flipped in one tap anytime. Home routing uses the same universalKind()/isUniversalRead() so universal manga/novel cards open the reader surfaces, not the video detail.
- Reader chapter-text routing hardened: a chapter-looking URL (/chapter-N/, -N-chapter-, /chN) from a manga/novel item now routes to the novel chapter text fetcher even when the site kind was unknown.
- Sniffer pagination gains an in-WebView parallel fetch() fallback (batches of 4 with the page’s cookies) for JS/CF-cookie sites where plain OkHttp returns shells or 403s; an empty first batch falls straight back to the JS click walk.
- Cloudflare false-positive fix: HTTP 200 pages no longer trigger the challenge solver for embedding Cloudflare’s normal /cdn-cgi/challenge-platform/ telemetry script (Comix clones hanging 20s on blank cards) — 200 pages now need strict interstitial markers (Just a moment, wsidchk-form, etc.).
- MangaProvider catalog/search now log slow paths: page number, elapsed ms, timeout vs thrown (with reason) for every extension call, and cancellations are timed too.
- Retained shipped fixes the zip base predated: shared global WebView mutex with cancel guards in the sniffer, and Home hero/discovery routing restored at all 12 card sites (immersive + normal HeroBanner onClick, TvCinematicHero onOpen, HomeDiscoveryBlock onOpen had dropped their isReadMediaItem branch in the zip base).

## 0.12.275
- Clone sites fixed across every engine: a new CloneHosts.effectiveId() resolves the real underlying provider id for clone configs (clone|...), and every engine manager/provider now parses package, index and prefix from it instead of the raw clone id — Aniyomi, Anymex, CS3 (main + manga), ForkVideo, LnReader, Vega, SkyStream, Sora (plugin + manga), Zangetsu, Kotatsu/Fork manga variants, and the ProviderManager manga routing. Clones of extension-based providers now resolve their files, sources and chapters like the original.
- Clone request rewriting is more complete: the global host interceptor now also rewrites Referer and Origin headers that point at mapped old hosts (not just the URL), and MangaProvider page headers get the same rewriteGlobal treatment. CloneScreens siteUrlOf gains VEGA/NUVIO/UNIVERSAL/FORK_VIDEO branches (meta.js hosts, auto-site URL, fork domain) and uses effectiveId for the manga branch; isManga/isMangaProvider now recognize clones by their underlying provider type.
- Manga reader speed: UniversalScraper gained a theme fast-path extractor (ts_reader.run image arrays, __NEXT_DATA__ images, Madara reading-content) that returns chapter pages from plain HTTP with zero WebView, chapterHtml now reports whether the WebView was needed (chapterHtmlPair), and getMangaChapterPagesInternal is single-flight with a 2-minute RAM cache — reader + prefetch + retry for the same chapter share one load instead of spawning parallel WebViews.
- Sniffer harvest upgraded: chapter JSON-API image lists (__hikariApiImages) get their own fast exit (full page list from the SPA API stops the scroll immediately), virtualized-reader exit conditions are tuned (no premature exit with <=3 images), API/JSON endpoints are filtered from harvested URLs, and pagination first tries parallel ?page=N HTTP fetches with the WebView's real cookies/UA (Semaphore 4) before falling back to sequential WebView clicks.
- Player: playback URLs with raw spaces/brackets/pipes/braces/quotes are sanitized before ExoPlayer sees them (fixes host=- failures on signed CDN/R2 links), hostless servers are fast-skipped, and the stall watchdog is retuned (8s dead-CDN advance, 14s heavy, extension only when bytes actually arrive, host-aware stall gating, 5s next-server budget).
- 4KHDHub domains updated everywhere (.click/.one dead → .lol/.dad) in the Nuvio patch, the domain resolver, and the sniffer; tracker manga entries now sync as "reading" instead of "watching".
- Retained shipped fixes the zip base predated: shared global WebView mutex with cancel guards in the sniffer and contentRepo.manualSniff in the player.

## 0.12.274
- MangaFire v2 native client (new MangaFireV2Client): signed /api/v2 catalog, search, details, chapters and pages for MangaFire sites through both manga engines (extension-based MangaProvider and universal sites), with per-language caches, badge-title cleaning, RAM catalog/bundle caches, and one combined details+chapters fetch shared between meta and chapter loads. Chapter dedupe is now float-keyed everywhere (Ch.38Vol.3-style duplicates collapse, 158.1/158.2 stay distinct, strict /chapter- URL numbers win).
- Manga detail keeps painting progressively: getMeta runs first so its combined bundle warms chapters in the same call, the chapter list normalizes/dedupes by display chapter number (non-volume-noise labels preferred), and reader page cleaning now blocks JSON/API endpoints (comix.li /api/v1/chapters/... 403s) in both the scraper and the reader.
- Reader prefetch: a KizaKu-style sliding window preloads the next 6 pages (and 1 back) into Coil's cache while reading, so page flips feel instant; the sniffer harvest also filters API/JSON endpoints and its pagination loops now bail the moment the hosting coroutine is cancelled.
- Player HLS hardening: a new zero-copy OkHttp DisguisedHlsMediaInterceptor (net) self-heals disguised-HLS hosts (adaptive header strategies, 416 retry without Range, fake leading-byte stripping to the MPEG-TS sync triad, playlist BOM/whitespace fixes) and is wired onto the HLS client with chunkless preparation only for non-full-HLS URLs; HLS detection now also matches mpegurl//hls/ URLs and the extractor allows non-IDR keyframes/access-unit detection for mid-seek recovery.
- Engine pagination for manga chapters now walks until the real end (120s/200 pages) while the detail screen is open and cancels cleanly on exit; strict chapter-URL number parsing wins over loose text matches in both the engine and the detail screen.
- Retained shipped fixes the zip base predated: shared global WebView mutex with cancel guards in the sniffer, contentRepo.manualSniff call, reader batch 24 / warm 2.

## 0.12.273
- Progressive manga chapters: UniversalScraper.getMangaEpisodesStreaming + engine pagination partials (onChaptersProgress) paint the chapter list live as pagination pages finish — Page 1 chapters appear immediately instead of after the full multi-page scrape, and MangaDetailScreen updates in place.
- Progressive reader pages: getMangaChapterPagesStreaming streams newly harvested page URLs from the WebView sniffer (onReaderImagesUpdate) so the first pages render right away; the reader preserves live scroll position when streaming already painted Page 1+, cooldowns back off failed pages longer, and memory-warm now pauses while scrolling.
- Decimal chapter numbers are preserved end-to-end (158.1 vs 158.2 no longer collapse into one episode): engine decimalSort + UniversalScraper parseChapterFloat sort by the real float value, and distinct chapter URLs are never merged onto truncated Int keys.
- Dead MetaHub episode stills fixed everywhere: TMDB stills are never overwritten by episodes.metahub.space URLs (they 404), MetaSources only fills blank/dead slots, and Detail's new EpisodeThumbImage automatically falls back to the TMDB still/backdrop when a still fails to load — no more blank black episode cards. The dead duplicate season dropdown pill is removed (SeasonsPosterStrip handles switching).
- NuvioScraper episode parsing hardened: IMDb tt…:season:episode ids are parsed directly (Season 0 Specials no longer misread as season 13918446), episode numbers are coerced to >= 1, and season regexes are capped to 1–3 digits.
- Book/engine upgrades: JS-pager hydration budgets raised with live partial-HTML callbacks (onPaginationHtmlUpdate harvest injection), chapter-number-in-text parsing, stall-aware pagination clicking in the sniffer, and retained shipped fixes (shared global WebView mutex with cancel guards, reader batch 24 / warm 2).

## 0.12.272
- New native HikariMetaHub (KizaKu parity): all metadata-addon fetching is now single-flight + RAM/disk cached per (addon, type, id) through one hub — Detail, shelves, episode lists and episode thumbnails share one fetch per addon instead of 5–6×; user toggle order is always respected (no hardcoded first addon), ID resolution bridges tmdb:↔IMDb instantly (cached external_ids, Cinemeta search fallback), and empty shelves (companies/trailers/similar) get keyless TVMaze/YouTubio→Streailer/More-Like-This fallbacks that never override addons or TMDB.
- Full-field metadata merge: AddonMetaDetails now parses status, certification, country, language, releaseDate, voteCount and genres (plus logo/description/year fallbacks and cast roles/photos), MetaSources patches carry the same fields, and Detail merges TMDB- and addon-sourced details field-by-field with the richer set.
- Episode supply rework: STREMIO/NUVIO origins no longer claim episode-numbering ownership, so enabled metadata addons supply episodes first (~0.5s) instead of a 30s extension fan-out; retries never re-ask addons (triedMetaAddons gate), per-addon episode timeouts are capped after the first provider, real-name filling is gated on TMDB being on, and NuvioScraper tries Cinemeta season lists first via the TMDB IMDb bridge (Specials Season 0 included, upcoming/TBA shows show their full list instead of nothing).
- TmdbMeta additions: tvImdbId/cachedImdbId bridge, cinemetaSeriesEpisodes, regroup-by-Cinemeta-seasons and group-by-air-year helpers.

## 0.12.271
- Detail gets two new Studio-selectable preset families (with animated mini-previews in the Studio hub): Rating UI (6 — Classic Pills, Stat Tiles default, Unified Bar, Circular Rings, Editorial, Meter Bars) for IMDb/RT/Metacritic/Letterboxd/AniList/TMDB scores across all Detail layouts, and Season UI (6 — Poster Cards default, Pill Strip, Wide Banner, Underline Tabs, Index Rail, Dropdown Bar) for the season picker above episodes. Persisted in CustomStore (detailRatingUiPreset/detailSeasonUiPreset).
- Flat absolute-numbered episode lists (e.g. 1..1555 all season 1) are regrouped onto TMDB season slots (TmdbMeta.tvSeasons cached /tv fetch + regroupFlatEpisodesByTmdbSeasons, episode ids untouched so everything stays playable) before episode enrichment.
- Universal fast paths: the HTML heuristic engine skips the 30s headless WebView hydration when static HTTP already yielded ≥5 chapters (timeouts cut 30s→14s, scroll/pagination rounds reduced); UniversalScraper page fetching reworked alongside.
- StreamProbe.resolve gains forceUserAttempt (user-tapped plays force a fresh probe walk); PlayerActivity probing/auto-subtitle loops retuned to match — AutoSubtitleSync thresholds tightened (16s minimum audio, stricter confidence/SNR gates), subtitle offset persistence consolidated. playerAutoSubSync now defaults OFF.
- HikariPageSource rewritten download path: cookie-jar harvest (CookieManager), OkHttp fetch with real status/content-type checks, magic-byte image validation, and a WebView base64 fallback when direct download fails. Mihon/Keiyoushi SManga.Rating gains the (Int, Int?) compatibility constructor. HeadlessCapture effective-referer resolution refined.

## 0.12.270
- One-WebView-at-a-time, app-wide (KizaKu parity): HeadlessCapture and UniversalWebViewSniffer now share a single global mutex (globalWebViewMutex) so at most one off-screen Chromium WebView exists across the whole app, preventing multi-GB native RAM spikes; external sniffer WebViews register into HeadlessCapture’s active set (destroyed on cancelAll), and sniffer wait loops abort immediately when a global cancel lands (currentCancelGen guard).
- Universal (uni|auto) origins get first-class budgets: ContentRepository gives uni|auto origins a 45s hang / 40s primary budget, never skips their web fallback, and no longer spawns the always-sniff job for them (the universal sniffer already covers it); UniversalEpisodeStreamResolver fast-paths — once two real streams are in hand it stops chasing extra embed iframes, so episodes return fast and never trip the hang watchdog.
- Detail: when metadata addons resolve a more accurate TMDB/IMDb id than the initial title search (short titles like “King”), TMDB extras (Cast/Production/Trailers) are re-fetched with the deterministic id and published consistently; TmdbResolver title-match guard tightened (only 0–1-char or all-digit compact titles are rejected as too short).
- Reader page failures now show the actual reason under “Couldn't load page” (error message or exception name, updated in place on the error layout) and log “page load failed: <url> -> <error>” to the Manga log; server-page source labels dedupe case-insensitively and never list the ALL pseudo-label.

## 0.12.269
- Server page gains a manual “Sniff Web” button: on-demand WebView sniff (ContentRepository.manualSniff, 18s budget) that merges newly found streams into the current server list, tagged “· Web Sniffer”, with live status (“Sniffing web page…”, “Found N new stream(s)”, “No playable stream found on web page”) and WebView teardown on dismiss; auto-fallback now waits up to 5.0s for a healthy origin extension before spawning a WebView and keeps sniffed results even if the origin answers meanwhile; a 403 on a web-failed source no longer triggers needless failover churn.
- HeadlessCapture smoothness/memory: every tap/JS runnable is tracked (postTracked) and cancelled with its WebView on cancelAll, live WebViews are registered and destroyed immediately on abort (main-thread teardown when safe), rapid taps were retimed, and JS-chunk pseudo URLs (#mp4/r2/, mediastorage #mp4) plus non-stream embeds (YouTube embeds, ad/analytics hosts) are filtered out instead of bogus-captured.
- Webtoon page cache validates by magic bytes (JPEG/PNG/GIF/BMP/WebP/AVIF/JXL headers) in addition to dimension decode (min 8×8 with a per-URL dims RAM cache), so HTML/403/blank payloads are never served as pages; retry backoff tightened (350ms→180ms).
- Manga reader extraction pass: error/loading states, colour overlay, HUD pill (clock/battery) and save-page-to-gallery moved into dedicated composables/helpers with behaviour preserved; tuning: Webtoon batch 16→24, memory warm concurrency 1→2, one warm slot now runs even while scrolling, failed-download cooldown 8s→2s.

## 0.12.268
- Visual & Custom colour-grade presets now run through the fused OpenGL pass (HikariUpscaleGlRenderer) instead of Media3 setVideoEffects: new shared ColorGradeParams (hue/saturation/lightness/contrast/gamma/RGB-scale) for built-in presets and custom sliders, applied live with zero stream reopen, zero pipeline arming, and no “width -1” crash or frozen frame on AV1/HLS; Anime4K and grade share the GL surface (needsGlSurface), Compare split bypasses both on the original side, and grades are cleared on HDR/thermal shed/unsupported.
- Manga extension ABI bridge: a build-time ASM patch injects the SManga$Rating getRating() overload into SManga/SMangaImpl bytecode so both older Tachiyomi extensions (Float rating) and newer Keiyoushi/tachiyomix 1.7+ extensions (Rating object) load catalog/details/chapters/reader cleanly; SManga.Rating becomes a data class with fromNormalized10() and SMangaImpl tracks resolveRatingObj().
- MangaProvider hardening: LinkageError (extension ABI mismatch) is never retried by warming the site, page errors report their real reason (“pages failed: …”), and page URLs are normalized (protocol-relative → https:, relative paths resolved against the source origin, trimmed).
- Testing player center button shows a buffering spinner while the player is buffering instead of a frozen play/pause icon.

## 0.12.267
- Anime4K on ExoPlayer moves to a dedicated GL surface (new HikariUpscaleGlRenderer/HikariUpscaleGlView): the video renders through a SurfaceTexture GLSurfaceView behind the PlayerView (zero setVideoEffects attach/detach churn), with clean fallback to the normal PlayerView surface on any GL error or HDR; MPV keeps the shader-file path, now with per-mode+intensity filenames, stale shader cleanup, and change-list clearing.
- Anime4K shader v2 (MPV files): per-mode reach/restore/denoise/line-dark parameters, Sobel edge masking, bilateral denoise for Mode C/CA, wide-kernel deblur for Mode B/BB, and a painterly wide-soft Ghibli style.
- Detail opens paint progressively (“superfast” pass): shelves start at t=0 from nav args instead of waiting up to 6.5s on the origin name, backdrop/poster artwork paints as soon as TMDB answers, metadata-addon docs and TMDB resolve run concurrently, and TMDB extras publish immediately without waiting for slow addons (3.5s doc budget, merged extras guarded).
- Late stream sweep is cancellation-safe: it runs in a registered scope tied to the caller job, gated through RefundableGate(8) with soft-refund timeouts and locked progress callbacks.
- Tachiyomi SManga gains the structured Rating model (value/max/votes, normalized to /10) so newer Keiyoushi/tachiyomix extensions that call setRating(Rating) compile and score correctly alongside the legacy Float rating.

## 0.12.266
- Duplicate-episode safety net: seasons whose rows mostly collide on one number (e.g. 26 rows stamped S1E1) now infer numbers from episode names or renumber sequentially, so episodes never collapse or mislabel (ContentRepository.ensureDistinctEpisodeNumbers + EpisodeDubSub exact-ID dedupe). Cs3 episode numbering parses "Ep 12"/"第12集" from names with index fallback.
- Series-vs-movie evidence: a proven series (2+ episodes seen, or season/part/cour title hints) is never flipped to Movie by a transient 1-row fetch (Models SeriesEvidence/SingleVideoEvidence); Detail notes the evidence when it loads 2+ episodes.
- Anime4K everywhere: gear menu gains an "Anime4K Upscale" row in every player UI, the FX sheet gains an Anime4K tab, and MPV now applies the shader via GLSL chains (writeMpvShader/setGlslShaders) — changing mode/intensity reapplies live on both engines; Testing player mirrors the row.
- Metadata addons list now hides stream/subtitle-only addons (with a hidden count note), TMDB id translation to IMDb always runs for addon lookups even with TMDB enrichment off, Stremio addon URLs percent-encode ids safely, and opening a title from its own addon still fetches full meta (7s budget).

## 0.12.265
- Unified metadata addons ("balance fix"): artwork, TMDB id resolution and episode lists now ask your enabled Stremio metadata addons in your exact list order (MetaSources artworkFromAddons / resolveIdFromAddons / addonEpisodesDocs) instead of a hardcoded AioMetadata-first override; a legacy Aio endpoint migrates into a normal addon automatically, and turning TMDB off no longer silences addons. Live-action veto and the universal anime-score fallback are now gated by isAnimeCandidate/isTmdbAnimation so unrelated anime namesakes can't hijack live-action titles.
- Mislabeled-type fixes across providers (Cs3, Aniyomi, Nuvio, Universal, Hikari adapter, Vega, SkyStream, Sora, Zangetsu): movie-vs-series decisions use the plugin's real episode list / raw type / TMDB tv-match score, so series/donghua cards mistagged as "Movie" no longer collapse to one stub episode.
- Anime4K (new): same-size live-uniform GLSL upscaling (Anime4kGlEffect + persisted Anime4kState) attachable on ExoPlayer only, with a new Anime4K bottom sheet (presets/custom/visual tabs into the FX Studio); MPV playback is untouched. Bundled with faster tap-to-play for direct streams (0ms probe wait), halved Exo buffers (30s/90s) for low heap, and 800ms first-probe wait.
- Memory trim rebalanced KizaKu-style: idle HTTP connections evicted on memory pressure, emergency trim also cancels in-flight stream probes and searches; rolling provider concurrency lowered (fetch 8-12) to stop 512MB-heap spikes during 100+ provider sweeps. Extensions batch install is now parallel (4 at a time) with throttled progress. Settings metadata UI rebuilt around the addon list.

## 0.12.264
- New curated default preset ("Studio preset 1", one-time): fresh installs and a one-time in-place migration for existing users apply the screenshot-matched look — Spotlight hero at 100% height with overview/rating/meta, HIKARI floating-capsule dock with circle icon frames, Cinema Theater detail with side backdrop, Outlined Pills episode ranges (block 30), Timeline Rail vertical server pages, Cover Grid manga, Channel Grid Telegram, Poster Wall My Stuff, Timeline Rail Upcoming, Tile Rail search (trending hidden), Compact Matrix extensions, Vinyl Studio music, Sakura launcher icon, and reader defaults (Webtoon, pure black, fit width, no HUD/page-number/zoom taps, keep screen on). Every unseen setting is preserved; the migration runs once.
- Native defaults aligned: ask-server-on-play and play-scope-ask default on, tab labels default off, episode view default list, hero style default Spotlight, server layout default vertical, server screen default Timeline Rail, recommendations source default plugin.
- Settings/Extensions/Search layout text now wraps instead of truncating (removed single-line ellipses in template headers/rows), and settings folder subtitles get more room.

## 0.12.263
- Music upgrade: Instant-Start FLAC Upgrade (new toggle in music settings) — YouTube starts playing instantly, then a silent background search for a verified full-length FLAC seamlessly swaps the stream at the exact position (micro fade, label updates to the FLAC bit-depth/sample-rate); guarded by hit/miss caches so it never re-searches the same song.
- Vx lossless resolver gets hit cache (15 min) + miss cache (30 min), tighter budgets (5 s per search call, 9 s search, 14 s tier walk) so dead backends yield promptly, and a stricter anti-preview gate (bigger minimum file sizes per duration, unknown size+duration on long songs skipped) so 30-second clips can never play as full songs.
- Studio Refine mastering DSP (new toggle + Studio Air / Balanced / Warm Analog profiles, ON by default): one-tap on-device curves (tight sub-bass, anti-mud dip, airy top, gentle widening) applied only when no custom 10-band EQ is enabled; your custom EQ always wins.
- Arch Gallery music theme redesigned; refined theme accents and settings rows.

## 0.12.262
- Music gets 9 full structural UI themes (new MusicUiTemplate + MusicUiThemes.kt, selectable in Studio's Music tab with previews): Orbital Arc (circular cover, curved arc seekbar, mood gradient), Clickwheel Pod (matte graphite iPod wheel, recessed rows), Sculpted Sheet (big rounded-bottom art, dark dock, lyrics drawer), Arch Gallery (light U-arch cover, semi-circle scrub), Lyric Halo (ambient halo, inline 3-line lyrics, lime play ring), Vinyl Turntable (spinning grooved disc, crate shelves, analog bar), Cassette Tape (Walkman dual-reel deck, boxy monospace UI), Split Studio (vertical left nav rail + split-pane player) and AMOLED Mono (pure-black minimal rows). Classic Hikari stays the default and returns whenever the hub is off.
- Themed chrome follows the theme everywhere: bottom nav, mini player and full player restyle per theme (MusicThemedBottomNav/MiniPlayer/FullPlayer), home/search/library/settings screens consume the shared theme spec, and the Split Deck layout uses a side rail instead of the bottom bar.
- Music display toggles in Studio: mood chips, recently played, mini-player progress + thumbnail, artwork glow riding the theme, navigation labels, quality hint, compact rows and a global corner-roundness slider — all persisted (defaults/disabled-defaults/export/import) and applied live from the effective config.
- Settings and Extensions template screens restyled to match (row subtitle/badge layout, compact tile sizing/spacing, engine/tool row polish from the same pass).

## 0.12.261
- Search idle landing gets 5 new structural layouts (new SearchDiscoveryUiTemplate + SearchDiscoveryLayouts): Spotlight Hero (#1 trending hero card, prompt ticker, genre strips), Editorial Magazine (masthead, ranked #1–5 list, wide genre banners), Bento Board (asymmetric featured mosaic + quick genre tiles), Poster Mosaic (3-column trending wall with floating genre bar) and Split Explorer (side genre/prompt rail + live trending feed) — plus Classic. Each section (try chips, trending, genres) can be shown/hidden independently in Studio; TV stays Classic and hub OFF restores Classic.
- Settings home gets 5 new structural layouts (SettingsUiTemplate + SettingsUiLayouts): Grouped Cards (inset rounded groups with colored badges), Bento Dashboard (hero profile card, 2×2 actions, tile grid), Split Rail (left category rail + right folder pane), Minimal Index (numbered hairline editorial ledger) and App Grid (3-column visual launcher grid) — plus Classic. Studio toggles for quick controls, search bar and subtitles row, compact rows and corner-radius control. Opening any folder returns to the stock folder view; TV unchanged.
- Extensions hub gets 5 new structural layouts (ExtensionsUiTemplate + ExtensionsUiLayouts): App Store (featured banner, engine carousel, store cards), Split Console (left category rail + right repo/tool pane), Dense Matrix (2-column compact engine tiles + tool ledger), Layered Decks (tabbed category switcher + oversized deck cards) and Editorial Ledger (KPI masthead, quick pills, numbered rows) — plus Classic. Toggles for stats header, counts badge and tools section, compact tiles and card radius. TV stays Classic.
- Card Stack Home deck drag physics reworked (pointer-input driven fling/dismiss with rotation and spring-back).
- All new templates are persisted in the Studio config (defaults, disabled-defaults, export/import) with matching Studio Hub preview sections; hub OFF restores stock screens everywhere.

## 0.12.260
- Search Command Palette rows lose the trailing circular arrow button that rendered as a broken glyph on some fonts.
- Hero banner is always horizontally centered: the saved freehand hero offset no longer applies to it in any hero style (Carousel, Spotlight, Compact, Showcase, Immersive, Immersive 2), so left/right margins are always equal.
- Every full-page Home template (Magazine, Cinema Wall, Streaming Hub, Spotlight Deck, Minimal Index, Bento Grid, Reel Scroll, Channel Guide, Card Stack, Split Ticker) now opens with the real swipeable hero carousel fed by the full featured list; the old frozen static lead cards in Magazine, Bento Grid and Spotlight Deck are gone.
- Card Stack Home is now a swipeable deck: drag the top card down/sideways/up past the threshold and it animates away, the next card rises, back cards animate depth, and the deck cycles; tap still opens the top card.
- My Stuff Poster Wall and Manga Catalog Cover Wall are less crowded: wider gutters/padding, 18dp row spacing, 14dp rounded posters, and titles moved below the artwork in a fixed two-line well so rows stay even.
- Section headers no longer jump while horizontally scrolling: two-line title heights are reserved (minLines=2) on rail/grid/template cards across Search and Home, and the provider/rating line is reserved where it was conditional, so the genre header under Trending stays put.
- Subtitle translation upgraded: a "Translate subtitle" row in the Hikari player Subtitles tab (both views) opens a dialog with From-language (source) and To-language (any target) selectors plus a source-filtered subtitle picker; translation streams partial SRT snapshots to a live floating caption preview at the current playback position, and the finished translated subtitle is added and selected automatically.
- "Load from internet" subtitle picks are no longer overridden: explicit picks (remote/site/add-on download, user file, translated, manual) clear pending auto-apply state, set the sticky pick and re-assert it until the rebuilt track list selects it; the select-first-text-track auto-apply condition is reverted so an applied pick is never overridden.

## 0.12.259
- Studio Hub folder list gains three direct entries: Upcoming UI, Subtitles & Captions, and Search UI (no more hunting through tabs).
- New Subtitles & Captions Studio tab with every player subtitle control in one place: auto-find, auto-apply found subtitle, auto-sync, sync step, subtitles-on-by-default, subtitle size and vertical position, full caption style (presets, custom mode, text/edge/background colours, edge mode, bold/italic, font family) and auto-translate for found subtitles — persisted in the Studio config, applied by the player on next open, and mirrored back when edited in the player.
- Auto-find subtitles is now ON by default (sites + addons) and the best found track is auto-applied when auto-apply is on; auto-sync locks faster (high-confidence checks from ~6s, strict from ~16s, offsets down to 80ms, also armed for auto-applied provider/addon subs). The +/− sync controls use the configurable step and show the numeric offset with percent of the ±30s range and direction, in both the classic sheet and the Testing overlay. The Caption Style dialog is rebuilt as compact full-width cards (Mode, Presets, Colours, Text & edge, Font, Reset) instead of clipped horizontal strips.
- Home grows to 11 layouts: Bento Grid, Reel Scroll, Channel Guide, Card Stack and Split Ticker join the existing six, each a full-page structural render with its own heading/body and Studio previews (hub OFF = Classic).
- Search grows to 6 layouts (new SearchUiLayouts): Command Palette (spotlight header + indexed rows), Canvas Posters (full-bleed 4-column mosaic), Split Browser (source rail + result list), Stream Cards (large 16:9 cards) and Tile Rails (provider tabs + horizontal rails), plus Classic. TV always Classic; results, engine filter and collection hits are shared across layouts.

## 0.12.258
- Upcoming tab gets 6 full structural redesigns (Studio Hub → "Upcoming UI" folder, 7 preview cards including Classic): Spotlight Deck (next-premiere hero + next-up rail + compact schedule), Poster Wall (dense 3-column cover wall by day with badges/overlays), Timeline Rail (vertical time spine with dot nodes and time-block cards), Week Board (interactive 7-day strip with dots + selected-day board), Broadcast Board (TV-listing TIME/PROGRAM columns with date ribbons and split clock), and Magazine Edit (masthead, widescreen cover story, numbered rows). All apply to the Anime, Movies and Series calendars; search, date picker and detail navigation keep working, and Classic Agenda is byte-for-byte the stock layout (same scroll keys) when the hub is off or Classic is picked. New `UpcomingUiTemplate` config persisted in export/import.
- Manga Cover Wall tiles are now perfectly equal: rows share the tallest intrinsic height, the language tag always reserves its slot, and action buttons pin to the bottom — no more height jitter between tiles with/without a language chip.
- My Stuff Poster Wall shelf headings are proper header blocks: bold uppercase title with accent bar, count pill, elevated ALL pill and an accent divider, so Watching/Reading shelves no longer blend into the poster grid.

## 0.12.257
- Manga browse gets the WebView globe button on every redesigned layout: a reusable `EngineWebButton` (same site-open dialog logic as Classic) now sits on the featured deck and all five redesigned Manga layouts (Shelf Deck, Cover Grid, Editorial Mag, Glass Cards, Compact Index), with engine icons properly centered in their tiles.
- Studio Hub Details folder cleaned up: the duplicate "Details Header (All 5 Styles)" selector is removed, leaving `Backdrop Style Override` (Layout default + Wide/Side/Tall/Poster/Plain, applied with real TMDB art) as the single control.
- Navigation Expand Capsule fixed: turning "Show Text on Taskbar Buttons" OFF now hides the label there too (sleek compact active icon pill instead), and when text is on, the active pill sizes to the full label length (Settings, Manga, Schedule, Extensions render completely, no clipping).
- My Stuff is now a full structural redesign, not just tab buttons: the entire body below the LIBRARY/HISTORY/DOWNLOADS tabs transforms across all 6 My Stuff layouts — Wall Posters (3-column poster wall with gradient titles), Dashboard Cards (16:10 showcase cards), Editorial Shelf (numbered hairline index), Compact Ledger (dense slim rows), Glass Hub (frosted rim cards) and Classic — covering tracker shelves, the saved library catalogue, history entries and the downloads list in Library, History and Downloads.

## 0.12.256
- Detail crash fix hardened: all 84+ DetailScreen state declarations now use an explicit `safeStateOf(initial)` with `structuralEqualityPolicy()`, the trailer/logo, tracker entry, IPTV siblings and episode view mode moved to `MutableStateFlow` + `collectAsState()`, R8 full mode is disabled (`android.enableR8.fullMode=false`) with explicit Compose snapshot keep rules `SnapshotStateKt__SnapshotStateKt` and `SnapshotMutationPolicy` (class + interface) — the `SnapshotMutableStateImpl.setValue` null-policy NPE cannot recur from policy stripping.
- Navigation bar on all 7 Studio designs (shared by Normal and Premium): bars smoothly shrink/expand with scroll (animated height/padding/icon size, spring motion; only the Expand Capsule stays wide with its label when expanded) and every style gains a slide-to-switch drag gesture with haptic ticks on slot boundaries and a live highlight preview that never swallows taps.
- Studio Hub folder gets the Tune sliders icon (was AutoAwesome sparkles) and true AMOLED styling: Settings → Studio & Interface → Studio Hub row and Customize → Open Studio Hub now use a `#050507` surface, `#141418` hairline icon tile and white Tune icon.
- Telegram: the header respects the status bar (`statusBarsPadding`), channel/group avatars render real photos (loaded via the Td thumbnail path on IO) across all 6 Telegram layouts with initial-letter fallback, and channel video collections are redesigned structurally across all 6 templates (Channel Grid, Feed Stream, Compact Inbox, Media Mosaic, Glass Vault, Classic).
- Manga detail rebuilt: the Chapters/Comments tab switcher and the chapter list are restructured across all 6 Manga layouts (Cover Grid 2-column tiles, Compact Index dense chips, Editorial Mag numbered hairline index, Shelf Deck pill rows, Glass Cards frosted cards, Classic stock rows), showing real read/done state and formatted dates.

## 0.12.255
- Detail layouts now use real TMDB art: every redesigned Detail template runs the same TMDB backdrop pipeline as the native hero (rotation + error fallback), and a new Studio "Backdrop Style Override" (Layout default / Wide banner / Art + poster / Tall cinematic / Poster only / No art) lets you force any native hero style with real art onto any layout's body.
- Navigation dock gets two-way Studio sync (tab labels, Manga/IPTV/Stats/Telegram tabs and My Stuff sections now match Settings instantly in both shells), a "Show Text on Taskbar Buttons" toggle, My Stuff section toggles (Library/History/Downloads), and 7 original taskbar designs (Hikari floating dock, Aura Glass prism, Dynamic Capsule, Edge Dock notch tray, Orbit Orb, Aurora Crest wave, Split Dock) shared by Normal and Premium navigation with matching Studio previews.
- Six layouts each for Manga (Browse, Catalog, Detail: Classic, Shelf Deck, Cover Grid, Editorial Mag, Glass Cards, Compact Index), Telegram (Classic, Channel Grid, Feed Stream, Compact Inbox, Media Mosaic, Glass Vault) and My Stuff (Classic, Wall Posters, Dashboard Cards, Editorial Shelf, Compact Ledger, Glass Hub), all selectable in StudioHub's new Manga/Telegram/My Stuff folders.
- Continue Watching cards on all redesigned Home templates get a circular × remove button wired to history removal.
- Studio Hub folder list and master banner polished: separated rounded cards with per-folder icons/accent colors, new Server Pages/Manga UI/Telegram UI/My Stuff UI entries, and an AMOLED master banner with the Tune sliders icon.

## 0.12.254
- Home and Detail are now full top-to-bottom layout renders instead of native layouts with template rows injected: all 6 Home templates (Classic, Magazine Feed, Cinema Wall, Streaming Hub, Spotlight Deck, Minimal Index) and all 6 Detail templates (Classic, Cinema Theater, Poster Split, Editorial Dossier, Glass Sheet, Compact Studio) are complete page builds in both Normal and Premium UIs, honoring the Studio master toggle, with a floating-logo overlap fix on Detail.
- Automatic subtitle sync: a new zero-dependency `AutoSubtitleSync` cross-correlates dialogue energy with subtitle cues in real time to nudge subtitle timing automatically during playback (persisted `playerAutoSubSync` Studio toggle, wired lock-free into the player), plus a one-tap "Auto" button in the Sync row for manual syncing.
- Volume boost processor reworked to a zero-allocation design with a 100ms RMS energy tap for steadier boosted loudness without allocation churn in the audio path.
- Studio Hub labels cleaned up: "Home Screen Layout" and "Detail Screen Layout" selectors with the Auto-sync subtitles toggle alongside the player controls.

## 0.12.253
- MPV seek freeze fixed at the root: FFmpeg reconnect is no longer layered in front of the local MPV proxy (loopback `Connection: close` responses deadlocked `demux_lavf` inside `seek()` — OkHttp in the proxy already retries), segment aborts no longer fire during normal seeks, `eof-reached` is cleared and seekable is forced once duration is known, and seek recovery attempt #3 bypasses the proxy with a direct load when a host stalls.
- Backdrop trailers start fast and never stop early: InnerTube profiles now race in parallel (with Piped hosts racing too, negative cache 20s), HLS manifests are preferred to dodge YouTube's 5–6s progressive throttling, the native trailer player uses a tuned load control (12–45s buffers, 450ms start), and looping restarts explicitly on ended so short clips replay seamlessly.
- Manga chapters load fast on every path: universal sources try static HTTP first and only fall back to the WebView when too few images are present, the sniffer also captures SPA API JSON responses and background-images, accepts single-image harvests with a JSON-array fallback, extension page resolution doubled to 16 concurrent with an 18s call timeout, reader downloads clone the extension's own client (cookies/Cloudflare/auth intact) lifted to 16 sockets per host, HTML error payloads are rejected with one sanitized-Referer retry, and the reader auto-retries empty chapters with a force refresh, silently prefetches the next chapter's page list, and widens webtoon lookahead to 16 pages. Empty results are never cached.
- Six full-page UI templates for Home (Classic, Magazine Feed, Cinema Wall, Streaming Hub, Spotlight Deck, Minimal Index) and six for Detail (Classic, Cinema Theater, Poster Split, Editorial Dossier, Glass Sheet, Compact Studio), selectable with wireframe previews in Studio Hub and rendered in both Normal and Premium UIs, respecting the Studio master toggle. The SIDE detail hero's back button is fixed to the top-left (was top-right, THE ODYSSEY screenshot bug).

## 0.12.252
- ExoPlayer picks decoders per codec: hardware capability is now inspected per MIME type, and Auto quality prefers hardware-accelerated H.264/HEVC/VP9 on SoCs without AV1 hardware decode instead of choking on software 4K AV1. "Original" stays uncapped. When a stream plays audio with no decodable video (~6s of `decoder=?`), full track diagnostics are logged (`hw codec caps`, per-track MIME/codec/dimensions/support) and a one-shot "Try MPV for this video" prompt offers MPV without changing the default engine — or keep ExoPlayer.
- MPV fixes: the HTTP proxy no longer sends broken `206` responses without `Content-Range` when stripping disguised headers (falls back to `200`), manifest caching is smarter (4s TTL, skips live/tokenized playlists, clearable per session), `Accept-Encoding: identity` is always sent, and segment-call snapshots avoid concurrent-modification crashes. MPV buffering/seeking retuned (bigger caches/readahead, `cache-pause-wait=0.75`, no forced seekable on live streams, no EOF reconnect loops, segment aborts only on >45s jumps), and seek recovery is now 3 clean steps (fresh manifest → software decode → reload+seek) that releases the spinner instead of hanging forever.
- Studio Hub gains a Server Pages folder: orientation (Horizontal/Vertical) plus 7 genuinely distinct server-list layouts (Classic, Streams, Theater Dock, Timeline Rail, Matrix Tiles, Editorial Sheet, Split Console) with structural previews, live-synced to the player and respecting the master Studio toggle, OLED/accent, refresh, long-press download and TV focus.
- Extensions no longer auto-update when the toggle is OFF: the forced enable on install is removed, the Extensions screen no longer assumes ON before DataStore emits (frame-1 premature updates), the allowed-check is fail-closed and also honors the Wi-Fi-only rule.

## 0.12.251
- Recommendation shelves go Cinema in Cinema mode: when the 16:9 cinema poster style is selected, Detail's More/Collection/Related/Similar/Recommended rows render true 204×168dp landscape cards using backdrop art (matching Home), and the "Show all" sheet switches to 2 columns so wide cards never squish. Portrait mode stays 2:3.
- Studio Hub gains Episode UI controls (in Details Header): 6 episode layouts (List, 3-grid, Big Carousel, Compact Number, Minimal Text, Cinema Wide) and a 5-style Episode Range Bar (Dropdown, Solid Chips, Outlined Pills, Segmented Bar, Minimal Text — themed to the app accent) used on phone and TV, plus Episodes-Per-Range-Block chips (15/20/30/50/100, persisted). The detail header cycle button stays in sync with Studio when the hub is ON; with the hub OFF, native episode view/range behavior is untouched.
- Music starts and skips faster: NewPipe hedge clients now race near-simultaneously (400ms head start, 60ms stagger), the next queue item's stream is prefetched on transition, the HTTP pool/dispatcher grew (12 connections, 48 requests), and playback buffers dropped (350ms/800ms) for snappier starts.
- Universal manga scraping is hardier: extensionless CDN image URLs (e.g. comix.li) are now harvested in the WebView sniffer with a persistent on-page harvested set (virtualized readers keep already-seen pages while scrolling), blank/thin SPA shells retry via a rendered DOM pass (35s, waiting for reader images), non-ASCII headers (e.g. a curly apostrophe in Referer) are percent-encoded instead of crashing the fetch, page downloads get one quick retry, and the webtoon prefetch window grows from 8 to 12 pages.

## 0.12.250
- Detail backdrop trailer rebuilt in three stages: a new native resolver (`HikariTrailerStreamResolver`) turns YouTube keys into direct playable HLS/MP4 streams via 4 InnerTube client profiles plus 2 Piped fallbacks (single-flight dedup, 20-min positive cache honoring URL expiry, 90s negative cache); the backdrop plays them muted+looping in native ExoPlayer (no WebView embed errors, instant mute toggle), falls back to a hardened `YT.Player` IFrame WebView with a JS bridge when no direct stream resolves, and always keeps the real backdrop art underneath, fading video in only once playback actually starts, retrying up to 3 trailer candidates with failures logged under `TrailerBackdrop`.
- Every extension's video now goes through the strengthened `PlayerHttp` client: the disguised-HLS interceptor (playlist unmasking for `.txt`/`.jpg`/`.png`/BOM, fake-image MPEG-TS header stripping, adaptive 401/403/400/416 header self-healing with WebView cookie bridge) is attached directly to ExoPlayer's main client instead of only the Universal path, with a bigger pool (16 connections, 48 requests, 12/host), shorter connect timeout (12s) for faster dead-host failover, and 25s read timeout.
- YouTube-backed extension links get automatic 3-tier resolution (NewPipe → InnerTube → Piped) inside `YouTubePlayables`, so a NewPipe failure no longer breaks those sources.
- New `ServerHealthTracker` records per-URL/per-host time-to-first-frame, stall bursts, fatal errors and a 0–100 smoothness score with temporary quarantine (3min fatal / 90s stall); the player consults it when picking the first source and when failing over, preferring healthy fast servers and skipping recently broken hosts.

## 0.12.249
- Detail-screen crash fixed: opening any series crashed ~200ms after episodes loaded with `SnapshotMutableStateImpl.setValue` NPE (`SnapshotMutationPolicy.equivalent` on null) — the initial detail tab was a `rememberSaveable` state written by a `LaunchedEffect` when episodes arrived, and that state instance carried a null equality policy. The tab is now purely derived (`pickedDetailTab ?: preferredTab`, plain `remember`), and R8 keeps for all Compose snapshot-state/policy classes were added as belt-and-suspenders.
- Studio Hub is now its own Settings folder (Studio & Interface, Normal/Premium/TV) with a master ON/OFF switch: OFF instantly restores stock Hikari everywhere without losing saved studio settings; ON re-applies them. Folder-card navigation (11 folders) replaces the cramped pill strip; Home & Hero and Details Header give direct synced access to all 6 native home banner styles and all 5 native detail header styles with previews. Detail now supports all 5 native `DetailHeroStyles` instead of collapsing to 2.
- Launcher icon picker fixed: 12 of 13 icons showed blank/small on Android 13 because disabled `<activity-alias>` icons threw `NameNotFoundException` — all 13 now render from their `R.mipmap.ic_launcher*` resources, and the active badge reads real enabled-component state.
- Deleted extensions/repos no longer resurrect: CS3 repo add/seed/remove/dedupe are now atomic single-transaction writes of both the repo list and tombstone list (with all normalized identity variants tombstoned), `removeProvider` accounts for burst depth, extension removal cleans orphaned on-disk files (CS3/Sora/Anymex/AnymexManga/SkyStream/Vega/Zangetsu), and every ecosystem's `uninstall()` now matches via `SourceUrls.matchKeys` instead of exact string equality.

## 0.12.248
- Customization Studio complete pass: every option selector now shows a visual mini-preview (wireframe/shape/swatch previews for home/detail/TV styles, studio builds, palette/tonal harmony, dock chrome/icon frames, resume/carousel/poster presets, hero height, backdrop-trailer mode, player bar, reader modes/backgrounds/fits/orientations, novel sample paragraph, and the real launcher icon bitmaps), and the audit now covers 84/84 config fields live-wired with zero dead toggles.
- Reading tab is fully synced with the real manga reader settings (mode/background/fit/orientation, padding, keep-screen-on, page numbers, crop borders, double-tap/pinch zoom, tap-to-change-pages, grayscale/invert/enhance, volume-key nav, HUD, clock/battery, auto-scroll + speed) instead of studio-only overrides.
- Detail backdrop can now play the muted trailer (Title Stage toggle): a looping youtube-nocookie trailer inside the hero backdrop with back + mute pill, or the standard backdrop image when off. Modern detail heroes no longer collapse WIDE to SIDE; Classic stays POSTER.
- Bottom dock/taskbar customization now applies in BOTH the normal and premium UIs (bar preset, dock chrome, opacity, compact mode, icon frame shape, tab order/hide, scale, bottom margin, translucency, pure-black surfaces), premium palette obeys custom accent/harmony/OLED, the freehand header canvas really drags (brand title/badge/hero offset by your placements), and TV home/settings styles cycle their three layouts each.

## 0.12.247
- Studio wiring completed: all 71 customization options are now live-wired into their runtime surfaces (Home styles/hero/carousel/title, detail style/OLED/backdrop/tab order, poster badges/glow/radius/blur, theme palette source/accent/OLED/tonal harmony/glass, player accent/hold-boost/double-tap/burst/edge-swipe, reader gap/keep-awake/auto-cruise, novel theme/font/spacing, network UA profile/DoH/proxy with auth, download parallel/HLS lanes/split streams, TV card layout/poster scale, nav order/hide/scale/margin/translucency, bloom/grain/FPS/refresh-rate/immersive) — dead/UI-only studio fields removed, saved studio JSON from 0.12.246 loads unchanged.
- Detail pill tabs no longer cut off "Production": the premium segmented bar scrolls horizontally with intrinsic-width labels when there are 4+ tabs (Episodes | Details | Cast | Production | Trailer all fully visible), and duplicate "Episodes loaded" log spam on the detail screen is deduped.
- Poster cache no longer wipes every time you switch apps: `TRIM_MEMORY_UI_HIDDEN` is numerically ≥ `RUNNING_CRITICAL`, so the old check cleared the whole poster cache on every app switch — now it only clears on genuine low/critical memory or real heap pressure.
- TMDB resolver also skips manga providers by id prefix (`manga|`, `anymex_manga|`, `cs3_manga|`, `sora_manga|`, `lnreader|`) even when the type is blank, not just by declared manga/novel type.

## 0.12.246
- Customization Studio (new, Settings → Customize → Customization & Studio Hub): a 10-tab customization hub — Customize (UI/home/detail styles, poster header height, TV styles), UI Editor (freehand header canvas, element scale/visibility, brand title, one-tap builds), Chroma (accent color/OLED pitch-black/bloom/film grain), Dock & Motion (nav tab reorder+hide, bar scale/margin/glow, animation speed, immersive fullscreen), Posters (aspect/scale/badges), Title Stage (backdrop blur/brightness/tint, detail tab+section reorder), Cinema Deck (player HUD/accent/gesture settings), Reading (reader chrome/flow/tap-zones/novel typography), System & Net (FPS overlay, refresh-rate hint, UA profiles, strict TLS/DoH/proxy, download lanes), Snapshots & Icons (save/apply/export/import builds, launcher icon switcher) — backed by a unified JSON-persisted store wired live into theme accent/OLED, HTTP user-agent, bottom-bar tab order/visibility, fullscreen + bloom/grain/FPS overlays and detail tab order.
- Speed + bug fixes: Coil image loading reworked (dedicated background executor, RGB_565, tighter timeouts, larger cache); TMDB lookups skipped entirely for manga/novel/comic rows and rich cached TMDB episode metadata (still/overview/rating/runtime/air-date) added; universal manga details cached (48-entry LRU) with a tighter walk budget, reader capture caps polling and progressively harvests real chapter images via request interception + live DOM injection (ad banners rejected); Search genre cards tap anywhere to open the genre list; manga global search bounded/off-main/batched; detail Episodes tab now sits before Details for series (both UIs, honoring custom tab order) with parallel episode loading (no 3s blocking wait).

## 0.12.245
- Extension settings gear (StreamPlay/XD Movies) root cause fixed in the release build: R8 was still shrinking `androidx.compose.**` (stripping `ComposableLambdaKt`/`Composable` and mangling `Text`), so plugin settings dialogs died with swallowed linkage errors before their fragment was queued. ProGuard now keeps all of `androidx.compose.**` (classes + interfaces) and the Gradle daemon heap is raised to 8 GB so R8 can process the full keep set. The 244 browser/WAF, chapter-pagination and Compose BOM fixes are unchanged.
- Universal manga reader (comix-style long-strip sites) now loads real pages: capture scrolls the actual inner reader container (not just the window) step-by-step dispatching scroll events so lazy pages mount, counts reader-shaped images regardless of URL extension, snapshots the DOM on every image-count change, and returns the best partial DOM instead of 0 pages on timeout; page extraction knows the Comix reader selectors and rejects ad/non-image URLs. Headless capture now prefers the app's real WebView user-agent.
- Universal manga posters: title pages fall back to JSON posters (initial-data / JSON-LD / NEXT / NUXT scripts) for both static and rendered DOM, and SPA catalogues read JSON script posters so page 1 has real cover URLs instead of timeouts.
- Real manga-extension covers hardened end to end: one shared loader tries the extension's own image fetch first (honouring its client/interceptors), then a cloned client with source headers + exact `Cache-Control: no-store` (activates keiyoushi cover headers), then the app client; every response is validated (non-2xx/empty/HTML/non-image rejected) before Coil sees it, and every source/host/reason is logged under `ExtensionCover`. Poster surfaces on Home/Search/Catalog/History/Manga now preserve the extension's provider context so covers fetch through that extension, blank covers on old history/library rows backfill themselves from metadata, and Coil loader setup failures are logged instead of swallowed.

## 0.12.244
- Dead-page fixes from the 211 log: the visible browser no longer installs its sniffer/shield JS at document start or on page start — browser hooks install only after load + a 2s settle and only when the page is not a WAF/anti-bot/Turnstile page (Comix-style WAF detection added to challenge polling; challenge URLs/resources are never blocked), which removes the JS-hook vs anti-bot reload collision behind the comix.li loop while leaving the check iframe usable.
- Universal manga title pages now follow static chapter-list pagination (`?page=N`, `/page/N/`, numbered pager, `rel=next`, "Next") and merge every page's chapters; manga-like pages always render in WebView, static + rendered + rendered-paginated chapter lists are merged instead of taking only page 1, and the chapter cap rises from 300 to 2000. The JS pager walk now works without an active-page marker, handles Next links/numbered pages/SPA pushState URL changes, and resolves harvested links against the correct page.
- Compose BOM updated 2025.01.01 → 2026.01.00 (Material3 1.4.0, Compose 1.10.1) so extension settings dialogs built against newer Compose no longer throw linkage errors inside the settings fragment transaction; failed fragment transactions on the settings-gear path are now logged with the exact exception instead of being swallowed silently.

## 0.12.243
- Cloudflare checks in the in-app browser: the WebView user-agent is no longer stripped of its WebView markers (that mismatch is what made managed checks reload forever — the site now sees the same UA the WebView engine reports), request blocking, sniffing probes, userscripts and JS injection stay completely hands-off while a check is on screen, the check is flagged from the first page start instead of the first poll tick, and every check seen/passed/blocked transition is logged.
- Extension settings gear completes the full reference open sequence before invoking the plugin: app-context binding, plugin load when missing, bundled-resources attach, PluginManager registry sync (plugins map + loaded-plugin lists — plugins whose settings code checks these used to silently do nothing), activity injection into all of the file's registered providers on the main thread, a bounded wait for the fragment manager to be ready, and settings-dialog host callbacks (expanded sheet on phone, sized modal on TV) — each step logged, including a post-invoke fragment check so a dead tap names its stage.
- Universal manga sites load the complete chapter list: title-page capture now walks the site's own numbered pagination (harvesting every page's chapter links until the last page) instead of only ever seeing page 1, uses the stock WebView user-agent so JS-rendered pages pass their checks, and never mistakes a check interstitial for the real page.
- Manga reader pages: chapter capture now allows real images and waits until the reader's page images actually exist in the DOM (with scroll-promotion between polls) instead of snapshotting placeholders and ad banners.

## 0.12.242
- WebView check-loop guard fixed for real: the trip card used to be hidden again by the very same page-start/commit/finish callbacks that follow every reload, so the site looped forever behind a flickering card. A tripped site now stays stopped with the card up (every further reload start is swallowed) until you tap Retry/Continue/Back or type a new address.
- Extension settings gear now follows the full reference tap sequence, not just visibility: the host activity is bound as the CloudStream activity right before invoking the plugin, bundled plugin resources are attached when the .cs3 ships them, the live activity is re-injected into the plugin's providers, and fragment transactions are flushed around the invoke — plus step-by-step Cs3Settings logging so any remaining dead tap names its exact stage in the log.
- Universal manga sites (comix & friends): the full chapter list is used instead of a short latest/widget subset (larger of the chapter-anchor list vs extractor result wins, same-title slug filtering keeps other titles' chapter links out), title pages are rendered with scroll-through so JS-paginated chapter lists load completely, and chapter reading now scrolls through the whole chapter so lazy-loaded page images enter the DOM — pages are taken from the reading container with ad banners/networks filtered out, instead of every image on the page.

## 0.12.241
- WebView loop guard actually catches comix-style mirror bouncing now: it counts page starts per site over 90 seconds (was 20s/4, which never triggered), logs every suspicious start so it is measurable, then stops the load with the Continue/Retry card.
- Universal/autoextension manga sites are now detected from the rendered page itself: chapter links are scraped straight from the JS-rendered DOM (comix title pages expose 0 episodes to the old extractor), sites added before detection existed are reclassified automatically when you open Extensions, and classified manga/novel sites list in the Manga tab, open the manga detail screen and read chapters in the reader instead of the video Play page and video search.
- Music Equalizer no longer crashes the app on tap: the studio page now opens in a bounded full-screen dialog instead of being embedded inside the settings list.
- Extension Test results are no longer truncated: the full verdict line (titles/search/details/play counts) shows in the row instead of being cut off.
- Installed-extension settings gear now follows the reference rule exactly: a CloudStream extension shows the gear when its plugin actually exposes a settings screen — the configurable set is now populated by loading each installed plugin (the old check only recognised plugins already loaded this session, which is why the gear appeared on some rows and not others) — and Stremio/Nuvio/Vega/Zangetsu/SkyStream installed extensions always show it, opening their settings surface (or the info dialog where a plugin ships no settings) instead of crashing or doing nothing.

## 0.12.240
- Cloudflare check pages no longer spin forever: shield/sniffer scripts stay off the interstitial itself, the blank-page reload waits for the first challenge check, and a site bouncing between mirrors or reloading its check repeatedly is now stopped with a Continue/Retry card instead of reloading endlessly — including when you type the address yourself.
- Universal sites can now be manga/novel sources: detected at add time when title pages expose chapters whose pages are image galleries (manga) or text (novel), they list in the Manga tab, open the manga detail screen, and chapters open in the reader with extracted pages/text — the same flow as native manga extensions, instead of a video Play page.
- Auto extensions folder is now one flow: the single Add URL box (paste a name or link, auto-detect mirrors, inspect, add) replaces both the old add dialog and the separate universal entry, the built-in reference-site presets are gone, and sites added in the universal flow appear as Home extensions instantly — sync now runs live on every add/edit/delete/toggle instead of only when the manager closes.
- Extension Test buttons now run the full upstream test pipeline behind the same button and result sheet: catalogue, sample search, details, episodes and streams/pages with counts and timing, so a source that lists titles but cannot play them reads as broken. Downloaded CloudStream sources are loaded for real and probed the same way instead of passing on file shape alone.
- Continuous release is back to just the three release APKs (universal, arm64-v8a, armeabi-v7a); the per-variant zips remain available as separate run artifacts only.
- Music equalizer rebuilt 1:1 on the reference studio equalizer: the old 15-band engine (with its Clarity/Bit-Perfect chain) is removed and replaced by the 10-band studio EQ — platform equalizer bypassed on Flat, bass boost, loudness enhancer and studio reverb, spatial 8D and stereo widener — with simple (polar dial) and advanced (10 faders) modes, Signature/Dolby/Dirac presets and AutoEq headphone profiles, reachable from Music Settings (phone, TV and the quality dialog) and as an Equalizer panel in the Now Playing screen. The old EQ settings are gone and no longer apply.

## 0.12.239
- Auto-extension playback now matches the reference universal player end to end: movies resolve through the details page's actual watch/play target (not the bare catalogue page, where server embeds do not exist), static page fetches share the WebView cookie store (Cloudflare clearance included, so protected watch pages load instead of returning a challenge), and the engine, all-server resolver and WebView sniffer now log every phase — a site that still fails shows exactly where it stopped in the log instead of silently returning no servers.
- Downloads are no longer one ~900 MB bundle: every build ships as separate zips — arm64-v8a, armeabi-v7a and universal release zips, plus matching debug zips — as separate run artifacts and separate continuous-release assets, so you only download the build your phone actually needs.

## 0.12.238
- IPTV player taskbar fixed: Hikari's bottom taskbar (and the TV rail) no longer draws over the fullscreen channel player — the bar now hides while a channel is playing and returns when you leave the player, so playback is clean edge to edge in both orientations.
- Auto extensions rebuilt on a universal scraper: adding any site URL now auto-detects its catalogue rows, categories, search, details and episodes with heuristic HTML scraping (ad/redirect stripping, WordPress-JSON and SPA-render fallbacks, moved-domain learning), and playback runs the full all-server pipeline — parallel embed resolution (100+ host extractors, packed-JS/API unpackers, mirror hubs), invisible headless WebView sniffing with real taps and server cycling, site-playback extraction for locked embeds, and multi-profile stream verification (disguised HLS/TS unwrapping included) — so sniffed servers play directly without opening the site.
- New Universal scraper manager (Extensions → Auto extensions → Universal scraper, phone and TV): paste a site name or link, auto-discover live mirrors, inspect and add, test-scrape any site (catalogue/search/details/streams counts), edit its learned selectors, enable/disable or remove it. Sites managed there become normal auto extensions on Home automatically.
- The IPTV section's code now lives under a neutral name throughout (package, classes and release notes scrubbed); behaviour is unchanged.

## 0.12.237
- IPTV tab rebuilt 1:1: same screens, same logic, same player. Obsidian header with LIVE count pill, refresh / add-playlist / manage buttons, floating search, All · Favorites · Recent · group chips, "Jump Back In" resume strip, and the 2-column channel grid (#number pill, logo stage, one-tap favorite star). The tune button opens Manage: Groups/Channels tabs, drag-to-reorder groups, eye show/hide, tap-to-rename, channel filter with favorite/hide toggles. Tapping a channel opens the channel player — fullscreen surface, tap controls, channel drawer with guide tab, prev/next zap (including ChannelUp/ChannelDown remote keys), audio/subtitle track picker, speed and aspect controls, screen lock — powered by the same channel model (per-channel UA/Referer headers, sports/VOD tagging), the same M3U parser (group-title, tvg-logo/id, EXTGRP, EXTVLCOPT, inline `|user-agent=` params, dedupe), and the same repository rules (IPTV-Org global default playlist, 12 h cache with disk persistence, merge with sequential renumbering, favorites/recently-watched/group meta persistence). TV devices get the TV IPTV layout. Hikari's previous LiveTV home screens remain in the codebase but the IPTV tab now opens this section.

## 0.12.236
- Music starts instantly like other apps: YouTube is now tried FIRST on every fresh play (its hedged multi-client race usually answers in a second or two; Qobuz → JioSaavn lossless and mirrors are fallbacks only if YouTube fails, and a retry after a source dies still rotates to the next stage). The YouTube race also starts in parallel with the fallback searches (hedged, not serial), and music playback/probe traffic goes direct (`NO_PROXY`) so a Wi-Fi/VPN proxy refusing CONNECT tunnels can no longer stall or kill songs. InnerTubeX's outcome (time, result, or filter reason) is now logged on every race, it has a hard timeout so a stuck cipher call can no longer hang a race thread forever, and every resolve stage logs its timing so any remaining slowness is diagnosable from the log alone.
- Equalizer honesty/logging: every apply now logs why it was skipped when it is (no audio session attached yet, user EQ + Studio Clarity both off, bit-perfect on), the audio-session attach path logs at every step, and which effect actually took control is checked (`hasControl` for DynamicsProcessing and the platform Equalizer) and logged — if a device blocks audio FX itself, the log now says so instead of failing silently.
- Click-to-play sniffing is now measured, not guessed: the background capture taps the actual play element (center measured from the live DOM each time) instead of fixed screen fractions, and logs page visibility/size/video+iframe counts, every tap point with the element it aimed at, and any iframe request the ad-blocker stops during capture — so a still-failing site can be diagnosed from the log alone.

## 0.12.235
- Music streaming rebuilt on VxMusic's proven logic: InnerTubeX now races alongside NewPipe and 13 direct YouTube clients (hedged 300 ms apart, last-good client first, failed clients cooled down per song). Web clients send a BotGuard PO token on phones too, native clients send a player PO token, and every accepted address plays with ONE plain request — the old past-the-first-megabyte probing (which burned each address before playback) and 900 KB chunked playback are gone. Stream cache is expiry-aware (4 h cap, never past the URL's own expiry minus 2 minutes), and a mid-song refresh that returns the identical dying address is rejected instead of looping on it. Qobuz → JioSaavn → YouTube → mirrors order is unchanged, and the extra Videos search (remix/slowed/slowmo uploads) keeps working on the YouTube path.
- Music equalizer parity with VxMusic: all 12 presets (Default, Studio Master, Acoustic, Vocal Clarity, Classical, Jazz, Rock, Pop, Treble Air, Deep Bass Clean, Electronic, R&B) on phone and TV settings, manual edits read as Custom, and the EQ now runs through DynamicsProcessing on Android 9+ (exact 15-band frequencies, headroom gain and a limiter) with the platform equalizer as fallback. Studio Master Clarity now stacks additively with your own EQ curve like VxMusic.
- Clipboard crash fixed (Meizu/Flyme and other OEMs that deny clipboard reads): pasting into any text field or dialog no longer crashes the app when the system forbids clipboard access — the paste simply does nothing, and works normally where allowed.
- Auto-extension sniffing fixed for click-to-play sites (e.g. HDPlay4u / neopulse): the background capture WebView is now laid out full-size like the visible browser, receives real taps on the player (repeated), and clicks broader play controls — so these sites sniff their server on their own instead of showing "no servers found" while the same page works when opened manually.

## 0.12.234
- Player: the manifest probe no longer blocks cookie/Cloudflare-gated CDNs (the "server answered with a page instead of a video" false failure on sniffed/Auto-Extension servers) — probe refusals are treated as unknown, the probe now carries WebView cookies, and ExoPlayer's own verdict is final.
- WebView redirects: a site's own domain move (same name, new TLD — prmovies.farm → .institute) is no longer blocked as a hijack; blocked redirects show an Allow action, and Retry loads the blocked target instead of looping on the white page.
- WebView verification: the globe button now watches the check even in full-browser mode — chain-walk and blank-page reloads freeze while a check is on screen, a passed check wakes the app instantly, and a page stuck reloading its check stops with a Continue/Retry card instead of looping forever.
- Chain walk: new ON/OFF option (Settings → WebView safety, plus a toggle in the WebView's own Shield Controls) respected immediately; the walker never taps captcha pages and its tap budget survives reloads, so a looping page can be stopped for good.
- Auto extensions: catalog fetches now carry WebView-earned cookies, a moved domain is learned and reused (no more empty catalog after a domain change), and an empty catalog is negative-cached for 10 minutes instead of refetching every few seconds.
- Manga downloads at full speed: download-all now runs 12 chapters in parallel sharing 48 image downloads (HTTP dispatcher 192 requests / 48 per host), so bulk downloads saturate the connection instead of crawling one-by-one.
- Music playback rebuilt: songs no longer stop at ~30–50 seconds or hang on "Loading…". The unchecked YouTube fallback address (the one dying after ~1 MB) is now probed past the first megabyte like every other source and only used as a last resort; mid-song chunk failures reopen at the exact byte instead of ending the song, and a failed address refresh no longer aborts recovery. The stall watchdog no longer kills a slow first resolve (it restarted it forever), failure counters are no longer reset the moment playback starts (the die-at-50s loop), and Qobuz/JioSaavn searches are hard-timed with session negative-caching and wider genuine-match tolerances, so retries move to the next free full-length source (Qobuz FLAC → JioSaavn 320k → verified YouTube → mirrors) in seconds instead of re-asking dead ends. Downloads likewise refuse truncated chunked addresses.

## 0.12.233
- Music: YouTube addresses that die after ~1 MB (the mid-song stop / 30-second preview) are no longer cached or picked over full-length sources — used only as a last resort. Mid-song reconnects now only accept a refresh from the same file (same itag/length/mime), fixing "No matching stream" song deaths.
- Player: sniffed `.m3u8` links are checked for a real playlist body first — JSON/HTML wrappers are unwrapped to the media URL inside them, and dead page/token answers skip to the next server instead of a "server failed" error. PlaylistCheck gains verdict caching and 403/404/410 = broken.
- Manga downloads: download-all now runs up to 6 chapters in parallel sharing one global 24-image gate (HTTP dispatcher raised to 96 requests / 24 per host), so bulk downloads finish far faster. Catalogs a site refuses (403/empty answer) now show an actionable empty result instead of an error screen.
- WebView verify/browser: verification can no longer trap you on a white page — Continue-anyway escape, load watchdog, blank-page auto-reload, ad shield stays on during checks, moved-domain redirects (same site, new TLD) are allowed, and a 40s hard timeout always closes. The globe button now opens the full browser everywhere instead of verify-and-close (cookies still clear the challenge).
- Extensions: manga/anime extensions get a "Change domain" button in their info dialog, using the same clone-domain editor as video extensions.
- Nuvio: host cooldowns are keyed per provider + host, so one provider's Cloudflare challenge on a shared API host no longer takes every other extension down with it.

## 0.12.232
- Sniffed servers are now counted as a running search, so no screen says "No streams found" while sniffing is still waiting or running; the origin settles only after the sniff finishes when it came up empty.
- New PlaylistCheck inspects each candidate link: web pages are dropped, unreadable playlists are ranked last, and short finished playlists (likely ads/trailers) are deprioritised below real streams.
- Player recovers from "Unable to bind a sample queue" by retrying with full HLS preparation, and when the last server is a sniffed link whose playlist still cannot be read it hands over to the site's own player in the WebView instead of failing.

## 0.12.231
- **Auto extensions:** add any website URL and Hikari turns it into an extension automatically — no extension code needed. Auto Site cards also support opt-in rendered-catalog capture.
- **WebView sniffing fallback:** even if an extension is dead or returns no servers, Hikari now opens the page in a background WebView and sniffs the real video streams from it. The new sniffing WebView captures streams from movie, episode and provider pages, so servers still show up when scraping fails.
- **Manga downloads section:** new Downloads section in the Manga tab — downloaded manga and novels now show up in one place.
- **New manga/novel reader UI:** redesigned reader with new options and settings.
- **Offline models:** on-device GGUF models for offline translation, downloadable once and usable without a connection.
- **Performance & stability:** fixed lagging issues and out-of-memory (OOM) crashes — leaner caching, bounded background WebView work, and playback-priority cancellation keep browsing and playback smooth.
- **MPV player option:** MPV is now available as an alternative playback engine next to ExoPlayer. Note: MPV is still experimental and most videos fail there, so ExoPlayer remains recommended.
- **Anime calendar:** jump to any date — past or future — with the new calendar date picker.
- **Hikari Music:** fixed songs stopping at a 30-second preview — full songs now play. Added high-quality audio streams sourced from YouTube, plus better stream selection, reconnect handling and quality labels.
- Improve web extraction, Auto Site cards, and inline embed playback fallback.
- Add date navigation and a calendar picker for releases.

## 0.12.230
- Tune cross-extension and Nuvio server search concurrency and timeouts.
- Improve Auto Site HTML fallback, episode detection, and WebView settling for detail pages.

## 0.12.229
- Serialize headless WebView work and share rendered Auto Site requests.
- Improve web stream filtering, header selection, and HLS handling for playback.
- Cancel live provider searches when their session closes and refine Auto Site and metadata handling.

## 0.12.228
- Add and edit Auto Site extensions from a website URL, with opt-in rendered catalog capture and dedicated filters on Home and Search.
- Resolve player iframes even when the page exposes a progressive stream; filter tiny progressive ad clips and prioritize adaptive streams.

## 0.12.227
- Headless capture reports DNS/refused/SSL main-frame failures immediately (host cooldown + fast settle) and flags hard errors so the web fallback skips instead of retrying dead pages.
- Web fallback is single-flight per page URL (concurrent searches share one capture, relabeled per provider) with a warm retry for cold JS pages and a longer 13.5s budget; failed origins only force fallback-skips in always-sniff mode.
- Sniff pass gives a healthy origin a 2s head start in fallback-only mode and stands down the moment the origin answers.
- Relative-URL resolution handles query-style page links; JSON-embedded URL extraction kept.
- Fix on top: removed reintroduced unused pageBackground import + duplicate Brush import in MusicMode (-Werror).

## 0.12.226
- Detail opens paint instantly from nav-arg/stashed poster + RAM meta; TMDB/translation names resolve off the critical path (3s immediate remap, deferred background fill).
- Navigation poster stash: data-URL posters tokenized + stashed so detail never loses its thumbnail across the 600-char route cap.
- Music layer is fully opaque on phones too (no video-home bleed in Glass) with a glass glow wash; video pages leave composition while music is up.
- Headless capture: headless-aware DOM scan, lazy/data-url iframes, inline-script + player-object stream sniffing, enter/age-gate clicks, stream-vs-iframe settle priority.
- Web fallback: JSON-embedded page URLs, JSON-LD/id-provider skips, WebView capture for JS-driven embeds, per-provider fallback logging.
- Origin pass resolves series episodes up front (4s) and settles immediately on tagged extract.
- Fix on top: removed now-unused pageBackground import + duplicate Brush import in MusicMode (would trip -Werror).

## 0.12.225
- Probe embed-resolve moved under the per-host lock (no concurrent races on dead hosts) and bails the moment playback yields; MixDrop/HubCloud cooling checked before resolving.
- Player cancels remaining searches once playback stabilizes (picked source) instead of delayed sweep release; foreground play holds provider priority.
- TMDB resolver: manga/IPTV/torrent fast-path skip, 6h negative-result memory, disk cache loads once into RAM, single-flight network resolves, known-miss check for artwork.
- Artwork skips lookups that cannot pay off (manga/IPTV with art, TMDB known-miss); detail hero reuses the decoded cell bitmap as an instant placeholder (no blank frame).
- Catalog pages single-flight per key; search loop yields to playback; detail paints frame-1 from RAM meta snapshot.
- Tracker resolve dedupes concurrent matches per key.
- Fix on top: metaKeyFor stays suspend (MetaSources.fingerprint is suspend), metaMemoryOrNull is suspend.

## 0.12.224
- Probe stops hammering dead hosts: per-host mutexes, dead-host cooldowns, 2-strike rule, empty/cooling memory shared with the extractors, yt-dlp only as a bounded fallback, and everything stands down the moment playback starts yielding.
- Player + resolvers bail out fast when playback yields (no more background sweeps fighting the decoder); origin gets longer budgets.
- Posters back off failing hosts for 60s (success clears it) and skip retries while backed off; Home/Artwork prefetch less.
- TMDB/Nuvio log spam deduped; Nuvio tracks host failures with cooldowns.
- Carried over: WebView sniff toggles, MPV instrumentation, AtomicBoolean + suspend fixes.

## 0.12.223
- Headless capture goes cancellable: generation-tracked WebView jobs with global cancelAll, per-host cooldowns (3min) + failure counts, no headless on JSON dead-ends/challenges/closed sheets, render-process-gone recovery, deferred-cookie capture.
- Resolver hygiene: cancellation-cooperative fallbacks, StreamProbe pre-checks (bad/dead/challenge) before network, host-cooldown gates, resolve-generation guards.
- Home + detail paint instantly from disk snapshots (stale-while-revalidate), tracker syncs accounts in parallel with no-match memory, TMDB dedupes repeat logs behind a 6-permit gate, artwork/meta caches write atomically.
- Carried over: WebView sniff toggles, MPV instrumentation, AtomicBoolean needsVerify fix (re-applied; user base reverted it).

## 0.12.222
- WebView server sniffing fallback: when a broken scraper returns 0 streams, a background WebView extractor (multi-stream/iframe, stops on verification gates) fills in — for the title's own extension first, optionally always, with origin-priority budgets (28s vs 18s).
- MPV loop hardened: manifest caching on the relay, dedicated dispatcher headroom, force-seekable always on, bounded reload attempts (hw drop + subtitle mute only on #2), far-jump segment cancel.
- Poster cache protects the active session from LRU eviction (384MB budget, 2-pass prune) and Home drops rows whose cache tokens died.
- New Customize toggles: WebView sniffing on/off + always-sniff mode.
- Carried over: 216/217 MPV instrumentation (demux ring intact) and reader float fixes.

## 0.12.221
- Providers go lazy: every installed extension publishes instantly as a lightweight wrapper and loads its Dex/JS/network runtime on first real use — no more 33-batch background warmer storm or ~17s startup hold; removed the now-dead warmer (would have tripped -Werror).
- Search/extraction gates get two-stage refunds (fast soft refund + hard wedge reclaim) with wider pools and tighter provider timeouts; Nuvio/Sora/Vega/SkyStream/Anymex/Zangetsu runtimes raise concurrency and cut fetch/call ceilings.
- MPV seeks reload cleanly at the target (loadfile+start) instead of re-issuing stuck seeks; per-format seekability set in load; gentler cache/readahead tuning.
- Extension/NSFW/language syncs skip unchanged files via size+mtime signatures; reader cache validates payloads.
- Carried over: 216/217 MPV instrumentation (demux ring intact in new engine base) and reader float fixes.

## 0.12.220
- MPV seeks go gentler: hr-seek default, force-seekable, 20s readahead, progress-gated stall nudges (only re-seek when neither position nor cache advances), hwdec fallback only when the decoder itself is wedged, and in-flight proxy segments cancelled on seek so the new target downloads immediately.
- Reader cache validates saved images (never serves an HTML/403/corrupt payload) with invalidate + forceRefresh; manga provider caches chapter page lists and resolves pages in parallel (8-way) through a reader-stream lane; reader screens open instantly (no pre-chapter blocking), stream translations in live, and prefetch the next chapter.
- GGUF runtime picks models per target language (EN/JA-only models gated with a warning) and kills token-stutter loops instead of painting gibberish.
- Carried over: 216/217 MPV instrumentation (demux ring re-applied on the new engine base, poster-trap failover, track logging) and the reader float fixes.

## 0.12.219
- Offline translation runtime fix batch: token-callback collection (native tokens arrive via callback, not the launchCompletion return), stop-sequence detection with NonCancellable stop, Gemma vs LFM2 prompt shapes, smaller/faster defaults (n_ctx 512, fewer tokens, 2-4 threads), per-chapter script cache keyed by series with re-probe fallback, parallel text translation, bubble-first room scanning.
- MPV proxy: treat /hls/ URLs and octet-stream bodies as playlist-ish on the relay path; StreamProbe narrows its extension sniff back to .m3u8/.mpd.

## 0.12.218
- On-device GGUF LLM runtime for offline manga & novel translation (llamacpp-kotlin: LiquidAI LFM2.5, LFM2-ENJP-MT, Qwen3, Qwen2.5, Gemma 3 or any user .gguf URL, downloaded to filesDir/llm_models/), wired into MangaTranslate/NovelTranslate and the Yomi reader chrome (model picker + status).
- MPV seek reliability: generation-guarded seeks with a stall watchdog, hwdec soft-fallback (mediacodec-copy first, sw fallback on stall), keyframe seeks, cache-pause tuning, reconnect backoff, core-idle/seeking observers that keep the Play/Pause/buffering UI honest.
- Player chooser: explicit user-pick flag (pickedByUser = userPicked) with a "Starting <server>..." cover/loading line; page-resolve now skips HLS/DASH/SSR URLs.
- Reader screens batch: Yomi chrome refresh, gestures screen refresh, manga/novel screen updates (user batch, merged verbatim).
- Carried over: 0.12.216/0.12.217 MPV instrumentation (poster-trap failover, mpv track logging, demux drain, MpvHttpProxy loopback relay).

## 0.12.217
- MPV now plays through a local loopback relay (MpvHttpProxy): every mpv request goes through the app's own HTTP stack (DoH DNS, Cloudflare clearance, cookie jar, redirect-cookie capture, HLS ad stripping, extension interceptors) instead of libmpv/FFmpeg's own C stack — and HLS manifests are cleaned/rewritten so sub-fetches stay on the relay, with image-disguised TS/fMP4 segments unwrapped on the fly. This is the actual fix for the Cinejoy-class poster-trap (mpv saw only mjpeg because the segments were disguised), plus per-file headers/UA/referer and byte-exact Range forwarding for seeking.
- MPV poster-trap safety net: an HLS whose mpv track list never grows past the mjpeg poster is treated as no-picture after the first-frame budget and routes to the MPV-failure choice (same-server Exo rebuild) instead of sitting on black.
- Watchdog transparency (engine choice per source, guard stand-down logs) and MPV picture-path logging (full track list, decoded size, surface size); MPV demux/stream chatter is captured and dumped into the log on every MPV failure.
- Manga/reader fixes: MangaScreen, MangaReaderScreen, NovelReaderScreen, MangaTranslate, NovelTranslate, ReaderSettings, YomiReaderChrome, MangaOffline, and the Tachiyomi webtoon/pager page holders.
- Still includes 0.12.216.
## 0.12.216
- MPV poster-trap fix: an HLS whose mpv track list never grows past the mjpeg poster (no feature track to switch to) is now treated as no-picture after the first-frame budget and routes to the MPV-failure choice — same-server Exo rebuild — instead of sitting on black at 0:00.
- Watchdog transparency: the first-frame guards now log when they stand down, and every source logs its engine choice (mpv build vs Exo), so the next exported log shows the engine, the guard, and the failover.
- MPV demux capture: demux/stream chatter (playlist parse, variant opens, HTTP failures) is kept per source and dumped into the log on every MPV failure — the next Cinejoy-class log will carry mpv's own explanation, which is what the actual mpv-side fix needs.
- MPV picture-path logging: full track list (codec/dimensions/selection) at load/ready/change, plus decoded video size and video-surface size per source, so small-video reports are measurable from the log.
- Still includes 0.12.215.
## 0.12.215
- MPV reliability: same video Exo plays now plays on MPV — if mpv auto-picks a poster/thumbnail track (mjpeg) instead of the feature, it switches to the largest real video track automatically.
- MPV failure dialog now reports the real cause (filter-label noise no longer fills it), and a picture-less MPV source routes to the MPV-failure choice (same-server Exo rebuild) instead of walking the server list.
- Fixed MPV full-process freeze (black screen, then "not responding"): engine create/destroy moved off the UI thread with singleton quiescing, track-list reads and the state poller no longer block the main looper, playback starts only once the video surface exists, and the stall watchdog now watches MPV too.
- Still includes 0.12.214.
## 0.12.214
- Optional MPV playback engine next to ExoPlayer, with the same Hikari UI on both (gear menu -> Player engine: Exo/MPV, plus an MPV-failure policy row). MPV renders into the normal player surface through a bridge, so subtitles, audio/subtitle pickers, speed, video enhance, PiP and the no-picture ladder keep working untouched; live grade/equalizer swaps apply without a rebuild.
- MPV cannot do DRM (no MediaDrm path), so protected streams always stay on ExoPlayer, and if MPV fails the player asks: Exo just this time, always Exo, or MPV first then Exo.
- Still includes 0.12.213.
- Minimum Android version is now 8.0 (API 26): the MPV library requires it.

## 0.12.213
- Provider list shows ALL installed extensions again: the 64-warmer cap is removed (it was leaking into the `providers` list every screen and count label reads). Warming still runs in the background behind the heap/interactive/playback gates, so startup stays fast and rows fill in; taps and searches demand-load whatever isn't warm yet.
- Still includes 0.12.212: single auto-advance epoch, video-track + dead-status guards, watchdog disarm on error, iframe blacklist guard.

## 0.12.212
- Single auto-advance token: every tap starts a new epoch; stale watchdogs/walks/probes/replacement-waits from the previous server can no longer fire (the VidOut abandon), and tapping during a stall switches instantly.
- A server with a video track is never walked/skipped (only errors move on); a server that already died 403/404/410/428 is never header-walked.
- Stall watchdog disarmed on playback error; terminal status recorded per attempt.
- Iframe probes: manual blacklist no longer eats media/images/same-site.

## 0.12.211
- Fix OOM process death behind the browser kick-out: provider warmer capped to 64 (was: all 791 at startup), slow page-resolve fallback 25s->10s.
- Instant tap: first 8 servers pre-resolved at list time so taps hit cache.
- Search cancel on page close verified untouched (abandon -> cancelAllSweeps + cancelAllSearches).

## 0.12.210
- CF-blocked hosts deprioritized in server order + pre-warmed in background; manual blacklist never eats media/images/same-site; element-block single-tap; renderer restart cap 4.
- Stall replacement gated too: a stalled server now prefers a same-provider replacement and always asks before jumping providers (Castle silently sliding onto Nebula closed).
- MixDrop: no client change — same 0.12.209 build played it at 14:01 and got host-403s at 14:22; extractor refreshes fine, the file host refuses that token on every header combo (server-side/per-file).
- HubCloud gpdl: extractor now mines packed JS/data-* attrs/POST forms + pixel.* file host (was 0 candidates); UniversalExtractor page-check regression reverted.
- Failover: silent auto-advance stays within the same provider; a provider switch always asks (stops wrong-video autoplay like Kisskh after Vidlink). Same-provider probe-verified preferred.
- ServerMemory now actually learns: failed() on abandoned servers, played() on first frame (ordering was reading empty scores).
## 0.12.208
- A14 all-in-one: same-video fallback guard, ServerMemory ordering, EpisodeMatcher, TitleMatch gate, StreamCache TTL+stale-while-revalidate, HubCloud/gpdl extractor signals, server pager (10+more), search fan-out caps.

## 0.12.207
- Same-video fallback foundations: ServerMemory (played-first/failed-last buckets), EpisodeMatcher (season+episode, never list position), TitleMatch (year/type gate, single-word titles need year/TMDB).
- Fresh-on-tap foundations: StreamCache list TTL 10min + getFresh/getStale/isStale/pruneStale — lists may show cached, play URLs must re-resolve.
- HubCloud note: pixel/gpdl already reach the walker via ?id= match; 0-candidate failures are extractor coverage, not routing — needs provider-side resolver work + device log capture.

## 0.12.206
- Instant start: confident file links (media extensions, download/API/signed URLs) play with no probe wait; mined file URLs are pinned so they never re-enter the page walk.
- Server refresh loop fixed: each file id refreshes once per session, and page/embed resolves are bounded (8s) so a tap never hangs.
- File-host coverage: tighter page-vs-file classification (signed/API/presigned downloads are files), content-first media sniffing (MP4/MKV/WebM/FLV/audio frames/MPEG-PS) with image/font guard, one bare-header retry on refused probes, and new VLC + own-web-player profile steps with learned-host ordering.
- Challenge hosts unpin after verification: a solved check clears the probe's skip record too, so previously blocked hosts play.

## 0.12.205
- Crash/stall fixes: no 120Hz request in player (browser-only), right-sized Exo bank (45/120s, 32-64MB heap), mxcontent refresh via embed page, buffering diagnostics to log.
- WebView teardown: skip saveState/JS/stop-then-posted-destroy on finish, only live attached tabs serialise — fixes back-press freeze and black-screen wedges.

## 0.12.204
- Universal page-to-file: MixDrop/HubCloud embed resolver + generic JS-mine/headless extractor wired into player, probe and fallback (page URLs resolve before Exo sees them).
- Captured-header hygiene: browser client-hints dropped (UA/Referer/Origin/Cookie/Auth/x-* only) + redirect Set-Cookie session jar merged back.
- Playback owns the device: sweeps cancelled outright + 30min quiet window, centre button spinner re-asserted on buffering state.

## 0.12.203
- Player buffers deeper (90/300s, 45s back-buffer, 48-128MB heap bank) + session-cookie attach for web captures + slower-edge probe budgets + banner-ad threshold widen.
- Browser refreshes stale (>90s) captures from the live page before play + faster 3.5s probe wait.
- Centre button shows spinning ring while buffering (new hikari_buffering drawables + cd_buffering string).

## 0.12.202
- Playback-first: 25s sweep quiet window + warmer yields while video plays, bigger Exo bank (60/180s, 32-96MB heap-scaled) + banner-ad clip auto-skip.
- Shield: same-site never blocked, images/fonts/media only blocked from explicit ad networks, curated AD_NETWORKS.
- Browser: probe-verified tap refresh (fresh token from live embed when all tokens dead), prism same-file freshest-URL.

## 0.12.201
- Alt-token retry (same-file signed URLs as silent failover), config-list provider scoping, shield same-site + cosmetic fixes, max-refresh browser, prism altUrls merge.

## 0.12.200
- Smoothness: thermal effect shedding, diet-order search (dead providers last), warmer diet gate, buffer/heap retune, sheet scroll fix, token-dedupe prism families, half-clear image cache, fling-paused poster decode, quiet scroll keeper.

## 0.12.199
- Media stack: media3 1.11.1 (smoothstreaming + rtsp + session), HLS playlist cleaner, SampleGuard extractor caps, LinkChainWalker tap-through, WebViewActivity 212KB rework, download + probe + fallback hardening.

## 0.12.198
- Full port: compact HostSet blocklist index, WebPageShield document-start shield + popup/hijack guard, HeadlessCapture bounded off-screen embed capture, FallbackResolver headless + prism pipeline, webkit hardening, AppStore host-list defaults.

## 0.12.197
- Playback resolve: embed-page resolution (walk + packed-JS unpack + media-candidate follow), yt-dlp last-resort extraction (bundled -J probe, serialized, 30s timeout), WebView-sourced /e/ URLs probe before play, embed Referer carried into playback; live iframe probing in throwaway WebView (12s cap).
- Ads/shield: every block logs rule+reason, This-Page rows show reason/rule, Allowed grouped by domain, font/CDN labels; ad hosts blocked from video list (media CDNs exempt), embed-ID-as-file URLs ignored.

## 0.12.196
- Ad-block engine fix: single decision everywhere (whitelist + same-site + www-equivalence honored), caps raised, badfilter supported, HaGeZi Multi preset + pasted-hosts import; browser shield stops eating same-site clicks, logs every block, uses live UA; WebViewResolver + site previews use shared engine.
- Player: 7s zero-byte watchdog, first-picture probe wait 1.5s, 403 header/UA retry ladder for WebView media + webPlay diagnostics.

## 0.12.195
- Deep server + playback + web stability: background sweeps yield while playback starts (workers 8->3, pool 15->10), fresh-play guarantee (new server links every Play tap), StreamProbe dead-page + octet-stream handling, single-pass HDR-safe color grade, in-place seek/segment recovery, browser load watchdog + safe tab/probe cleanup, ad-block zero-alloc lookup.

## 0.12.194

- Player overlay reworked: the seek bar now scrubs by dragging anywhere (bar or screen slide) with a live position preview and ends-at readout, plus a compact flash pill that confirms each double-tap/slide jump without covering the play button.
- Player recovers on its own now: a dead segment or an expired link after seeking retries in place (up to twice) before moving on, and shows exactly what failed with its request URL.
- Link probing hardened: responses are read safely with a retry that drops the range header, and pages hiding playlists behind /hls/ URLs are detected.
- Seek feedback and error panels have their own proper assets now.

## 0.12.193

- Browser tab reworked for lag: rebuilt toolbar with a proper error page and secure-connection handling, themed to the app accent, and a lighter startup. The stuck-video auto-extract monitor is gone, so pages stop reloading themselves mid-read.
- Ad blocking is faster now: filter rules are indexed up front so pages don't stall while long lists are checked.
- Streams start with less jank: background extraction throttled to 3 at a time, link probing only runs while the server page is open, repeated failing hosts cool down in Nuvio, and the script engine is capped on low-memory and TV devices.
- Website previews refresh faster.

## 0.12.192

- Browser tab upgraded: the media picker now finds every playable video on a page (HLS/DASH/MP4 grouped by quality) with safe link probing, plus subtitle and embedded-player detection.
- Ad blocking is now a full filter-list engine with cosmetic hiding and a popup shield, with its own panel in the browser.
- Video enhance presets moved into a compact floating FX Studio panel (Looks/Picture tabs, custom presets, compare, reset) in every player skin and the testing overlay.
- Link resolving is faster and smarter: quality labels from the page, header fixes for protected hosts, and direct-play detection that skips re-downloads.

## 0.12.191

- Trackers show what you are watching right away now, you don't have to finish the episode first. Progress still only updates when the episode is actually done.
- Telegram search finally understands your channel the way you wrote it. Write a name like a character or a tag as its own message and every video under it is found by that word, even when the videos themselves are titled something else.
- Telegram videos start playing almost instantly now instead of sitting on loading for seconds. The player used to re-download from the end of the file before showing the first frame.
- Telegram channels show their real channel photos now, not blank placeholders.
- Detail pages got a new look and open faster, catalogues and artwork load quicker too.
- Extensions keep themselves updated on their own now, with an optional Wi-Fi-only switch.
- Fixed the app running out of memory and crashing on big lists and long sessions.
- Fixed videos failing with a server error in the middle of playback, playback picks itself back up now.
- Premium UI is on by default, turn it off in Settings Appearance if you want the old look.

## Hikari Fixes & Redesign (this build)

- **Home polish** ÃÂ¢ÃÂÃÂ merged the duplicate overlines into the masthead/source row; the hero description is capped at two lines with smaller pager dots and reduced padding; shelf headers are one line with an inline provider caption and a chevron Show All; rows are tighter with soft dividers.
- **Posters** ÃÂ¢ÃÂÃÂ one status badge per poster, Movie/Series removed from the artwork, a fixed caption well (no row bobbing), draw-phase press scaling, and a larger decode for cinema cards.
- **Continue Watching** ÃÂ¢ÃÂÃÂ compact 16:9 strip in Premium UI: no remove button, no "time left" pill, 2dp progress rule.
- **Layout** ÃÂ¢ÃÂÃÂ bottom inset plus an end spacer so the floating taskbar never covers the last shelf; Add-repo is pinned above the dock with no dead gap.
- **Navigation and search** ÃÂ¢ÃÂÃÂ Manga Popular/Latest stay in the engine page's top bar; duplicated headings and extension names removed; one-line mastheads on sub-pages; the search fields move to the top; shared dialogs keep their rounded shape; long labels ellipsize.
- **Player recovery** ÃÂ¢ÃÂÃÂ 403/404/410/428 never walk the UA/header ladder: re-extract once, then blacklist the host; recovery resumes at the seek position; 403/428 hosts are probed before play; the cover says "Refreshing linkÃÂ¢ÃÂÃÂ¦".
- **Cloudflare** ÃÂ¢ÃÂÃÂ verification cookies are flushed to the shared jar, the verify view returns RESULT_OK and screens reload automatically.
- **Updates** ÃÂ¢ÃÂÃÂ scheduled self-update for the Hikari APK (once a day, optional Wi-Fi-only, download + system installer) alongside the existing extension auto-updaters.

## Hikari Many Design (previous build)

- **Upscaling now always applies when selected** ÃÂ¢ÃÂÃÂ the persisted "device cannot do video effects" flag is gone; a GL failure only stands down the source that failed, and the next video retries. Battery-saver, thermal and dropped-frame auto-off are removed. New per-video fallback runs a native-resolution sharpen if supersampling is refused. Off / Auto / Always remain in the player menu.
- **Sharper FSR shader** ÃÂ¢ÃÂÃÂ RCAS-style limiting with headroom (the old local-min/max clamp cancelled most of the effect, especially at Light); strength values raised so Light is visible.
- **Auto vs Always fixed** ÃÂ¢ÃÂÃÂ Auto upscales only when the source is below the screen short side; Always upscales every source below 4K.
- **Episode tap fix** ÃÂ¢ÃÂÃÂ the session pins the exact episode at tap time and the cache key carries season/episode, so "tap E2, play E1" can no longer come from a stale entry.
- **Rounded design pass** ÃÂ¢ÃÂÃÂ larger corner scale across the premium system (cards, segments, icon controls, dock, settings tiles, SOURCE bar) while keeping every size/height unchanged.
- **New skeletons** ÃÂ¢ÃÂÃÂ sweeping shimmer blocks shaped like the real posters/titles (title + subtitle + card + caption), so Home/Detail loading no longer shows flat grey slabs and nothing jumps when data lands.
- **Home row cache** ÃÂ¢ÃÂÃÂ last-good rows paint immediately on return; a live refresh replaces them.
- **Silky scroll** ÃÂ¢ÃÂÃÂ list entrance animation still capped; no per-row animation on long lists.

## Hikari All Fix (previous build)

- **Premium UI ÃÂ¢ÃÂÃÂ Ember Editorial repaint** ÃÂ¢ÃÂÃÂ the premium mode now has its own design language instead of the old blue-glass look: warm obsidian/paper surfaces, a technical grid backdrop, sharper architectural corners, heavier editorial type, numbered section headers, flat instrument-panel surfaces, squircle controls, a new floating dock with a rectangular selected tile, vertical page transitions, a new Home masthead, and new Settings folder rows. The system cascades through every premium surface and shared card/row/pill/segment component.
- **Universal server extractor** ÃÂ¢ÃÂÃÂ every provider/extension link (CloudStream, Aniyomi, Stremio, Nuvio, SkyStream, Vega, IPTV, future plugins) goes through the same central resolver: direct media fast-path, known-host extractors, generic iframe/JS unpack, then a hidden WebView capture as the last resort. Successes are cached and unmarked embed links are detected too.
- **Smooth playback** ÃÂ¢ÃÂÃÂ Auto quality caps adaptive selection to the phone's real hardware decode ceiling (Force original keeps the source untouched), frame-rate matching is explicit, and the existing deep buffer/decoder fallback stays in place.
- **FSR-style 4K upscaling** ÃÂ¢ÃÂÃÂ a real GPU effect (RCAS-like adaptive sharpen + upscale) in the existing media3 pipeline. Off / FSR Auto / FSR Always, Light / Medium / Strong, live in the player Enhance menu and in Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Video enhance; auto-disables on battery saver, severe heat, or dropped frames.
- **Library tabs** ÃÂ¢ÃÂÃÂ Library now separates **Hikari** (local saves) from **Trackers** (AniList/MAL/Trakt/Simkl/Kitsu/Shikimori/Nuvio shelves), with per-tab filters and counts.
- **Auto-update extensions** ÃÂ¢ÃÂÃÂ Settings ÃÂ¢ÃÂÃÂ Sources & Extensions has a master switch (plus Wi-Fi-only). It now covers CloudStream, Nuvio and Aniyomi/Mihon extensions, with checksum/version checks, rollback, and no interruption to playback.

## Premium UI (new option)

Settings ÃÂ¢ÃÂÃÂ Appearance & Theme ÃÂ¢ÃÂÃÂ **Premium UI** (off by default; phone/tablet only).
One switch that re-skins every screen at the root, so all existing options keep working:

- Theme layer: deeper canvas, accent-tinted surfaces, rounder shapes, heavier headings (`ui/premium/PremiumUi.kt`, wired in `ui/theme/Theme.kt` and `Glass.kt`).
- Touch: every click in the app springs down with a soft light wash (`PremiumIndication`).
- Backdrop: slow animated aurora behind every page (`PremiumBackdrop`, drawn in `AppRoot`).
- Navigation: depth transitions for push/back, fade-through between tabs (`ui/navigation/PremiumNav.kt`).
- Taskbar: floating glass capsule whose selected tab morphs into a labelled accent pill (`PremiumBottomBar`).
- Scroll: poster rows/grids use a bigger springy reveal; glass cards, Extensions lists and episode rows rise into place (`premiumAppear`, `PremiumItem`).

## 0.12.164

 - Added a Translate subtitle button in the player's Subtitles menu  it takes any available subtitle (server  addon internet or file) in any language translates it with Google Translate into the language you choose  and adds it with the same timing and switches it on

## 0.12.164

- Extension lists scroll smooth now, even repos with a thousand extensions ÃÂ¢ÃÂÃÂ the per-row provider match is done once instead of on every scroll frame
- Detail pages open faster: first paint no longer waits on the heap check or the snapshot read, and shelves load in one pass instead of two
- Episode range chips fixed so they no longer leave black gaps above and below, title shows again; horizontal blocks are 30 episodes now like everywhere else

## 0.12.163

- Select Provider shows one provider per row on phones now, no more squeezed two-per-row on wide phones
- Tracker and calendar titles resolve through season names too, so Nuvio servers show up for season 2 titles like Beyond Time's Gaze 2
- The dead This extension only option no longer shows for tracker titles that have no servers
- Heap snapshot description shortened to one line
- Episode ranges get a horizontal chips style in Settings with 50 per block, phone only

## 0.12.162

- Fixed slow metadata loading, detail pages open much faster now
- Added cloned site option, clone any extension to a new domain
- Added new player UI, and the settings bar can be dragged around, just hold it for half a second
- Added title art on/off toggle
- Added playlist import by link in music, paste a YouTube or Spotify link and it plays
- Added discovery rows with on/off toggle
- Added new search tab UI
- Fixed recommendations not showing for your own plugins
- Added explore genres with on/off toggle
- Added new banner style
- Added streaming services row
- Episode thumbnails now load from TMDB for all extensions
- Mark episodes watched or watching manually with press-hold
- Mark manga chapters reading or completed manually with press-hold
- Provider chips can be moved now, hold for half a second and drag them where you want

## 0.12.161

- Cloned sites actually load now on every engine, not just some: catalogue, search, details, playback and web view all follow the new domain, including extensions whose code still names the old domain in its addresses and page parsing
- Marking a manga or novel chapter Reading after Completed works again ÃÂ¢ÃÂÃÂ the badge flips back instead of staying stuck on Completed

## 0.12.160

- Clone site screen has Cloned sites and All extensions tabs, with a delete button on every clone; one Clone site row everywhere instead of two
- Clone site lives inside Settings ÃÂ¢ÃÂÃÂ Sources & Extensions now ÃÂ¢ÃÂÃÂ no more jump to the Extensions tab
- Manga and novel chapters get the episode treatment: press-hold a chapter for half a second for a small Completed / Reading tile ÃÂ¢ÃÂÃÂ slide and lift to mark

## 0.12.159

- Clone site asks only for the new domain ÃÂ¢ÃÂÃÂ the old one is detected automatically, and clones now actually load from the new host across lists, details, playback and web view
- Clone save buttons sit above the taskbar so Save is always visible and tappable
- Clone site is also in Settings ÃÂ¢ÃÂÃÂ Sources & Extensions and as a Cloned site folder in Sources, opening the same searchable extension list

## 0.12.158

- Details header gets a Title artwork toggle above the size slider ÃÂ¢ÃÂÃÂ turn the title logo art off and the page shows a plain text title instead
- Press-hold any episode for half a second for a small Watched / Watching tile ÃÂ¢ÃÂÃÂ slide up or down and lift to mark, works on list rows, poster grids and big cards, and changes auto-marked episodes too
- Clone site in Extensions ÃÂ¢ÃÂÃÂ Installed extensions: pick any installed extension from the searchable list, set a new name and replacement domains, and the clone appears as its own extension with the same code and your new domains (original untouched)
- New Cloned section in Select Provider next to Hikari, CloudStream and Nuvio ÃÂ¢ÃÂÃÂ every clone lives there for direct picking
- Provider chips are movable now: press-hold any chip for half a second, drag it anywhere and drop ÃÂ¢ÃÂÃÂ the order saves and stays

## 0.12.157

- Episode thumbnails now actually land: anime and donghua are no longer skipped, and rows where the provider stamped the same poster on every episode prefer the real per-episode still instead
- Recommended row can never show the opened title itself anymore, and same-extension picks rank by shared genres first, so similar series show up instead
- This update switches everyone to Hikari Player (pick another player skin in Settings ÃÂ¢ÃÂÃÂ Player if you want)

## 0.12.156

- Every episode row now shows its own thumbnail, rating and overview for all extensions, and episode art is a wide rectangle instead of a square ÃÂ¢ÃÂÃÂ numbering, order and playback untouched
- Featured banner switches to Immersive 2 for everyone on this update (pick another style in Settings ÃÂ¢ÃÂÃÂ App layout if you want)
- Recommendations source fixed: Original plugin shows a Recommended row from the same extension only, TMDB shows Related + Similar, TMDB + plugin shows all three

## 0.12.155

- Double-tap left/right skips 10s even while the player buttons are showing (double-tap middle plays/pauses, single tap still shows/hides)
- This update turns Discovery rows OFF for everyone (turn them back on in Settings ÃÂ¢ÃÂÃÂ Customize if you want them)
- New Explore genres toggle in Settings ÃÂ¢ÃÂÃÂ Customize: hides the genre tiles from Home only, the Search tab keeps them

## 0.12.154

- Player tool rail: stays exactly where you drop it up/down (no more sliding down); if it lands on any player item it sits just below that item instead of covering it
- Search tab: "Try searching" chips and "Trending today" refresh from TMDB every day with a daily rotation, instead of the same fixed list

## 0.12.153

- Player tool rail: hold it half a second to lift it, drop it anywhere, it docks to the nearest edge and remembers the spot
- Player header floats on the video without the dark bar

## 0.12.152

- Hikari Player fresh look: header card, accent play disc, ends-at seek row, side tool rail and icon-rail option panel with radio rows ÃÂ¢ÃÂÃÂ all in your accent colour
- Discovery rows are now off by default (turn back on in Settings ÃÂ¢ÃÂÃÂ Customize)

## 0.12.151

- Apple TV+ and Prime Video tiles use your transparent logos (black glyph / blue smile on transparency, verified on-tile): printed on the tile, no black or white pasted box, wide fill kept

## 0.12.150

- All 9 streaming tiles are wide TV wordmarks now: Netflix / Hulu / Paramount+ / Crunchyroll replaced with wide art (same TMDB logos you liked, bundled instant), padded so nothing touches the edges; Disney+ / Apple TV+ / Prime Video / Peacock keep your wide logos

## 0.12.149

- Streaming tiles use your wide Disney+ / Apple TV+ / Prime Video / Peacock logos, cropped to fill the landscape box; Home row prefers bundled art over the square TMDB stamp so all 9 tiles fill evenly

## 0.12.148

- Coming soon shows only truly unreleased movies (release_date after today); already-released titles like Spider-Man / Hail Mary never leak in again
- Streaming service grids fixed: provider filter now always sends a watch region (US default) so Crunchyroll/Netflix/etc. only return titles actually streaming there ÃÂ¢ÃÂÃÂ no more Iron Man / Black Mirror randoms

## 0.12.147

- Discovery rows now follow your watching per extension: most-recent watch in the opened extension sets the basis (Spiderman -> Spiderman recs, Death Note -> Death Note recs), rows genre/type-matched to it
- No more wrong rows: movie basis never leaks into donghua/anime titles, Coming soon and Airing now hide in extension mode instead of showing released items as upcoming
- Anime/Donghua picks personalized to your genres with daily rotation; Top 10 personalized; Greats reversed-personalized
- Player renamed Testing Player UI -> Hikari Player and auto-selected on update (old TV/Minimal defaults migrate; explicit Cinema/Neon/Default kept; change anytime in Settings)
## 0.12.146

- Testing dialogs match Testing UI: caption-style editor, Audio-only vs Audio+video choice and Hindi/Tamil/Telugu/English track picker now use the dark Testing rows/text instead of TV glass; portrait Testing tabs scroll instead of clipping
- Streaming tiles are thinner small rectangles like marked (110dp wide, 54dp tall)
- Immersive 2 shows vertical poster art so Dune/Blue Road fit perfectly in the tall frame
- Discovery rows build from the selected extension: Anime4i open shows donghua across Hot/Top 10/Series/Picks instead of TMDB movies/anime
- Search keyboard white bar fixed: Search screen resizes with the keyboard (imePadding) on app background so no white strip shows
## 0.12.145

- Testing player tap fixed: first tap shows and stays 5s, second tap hides ÃÂ¢ÃÂÃÂ no more show-and-blink (600ms show guard, re-arm only while visible)
- Streaming tiles now use light plates with TMDB wordmarks preferred (full-fit like the detail screen), so HBO and all logos read instead of dark-on-dark squares
- More genres tile is half height (small rectangle)
- Testing Audio now lists every in-stream track under THIS STREAM (English/Hindi/etc. with codec detail + loading row), not just Default
- Testing Subtitles gains Italic, Background and Edge rows plus clearer sync row; More gains Stats and Decoder
- All player dialogs (Resume/Start over, Load from internet, decoder) use the Testing dark sheet under the Testing skin, never TV glass

## 0.12.144

- Explore genres: every tile now carries a real thumbnail (anime tags fall back to title search, then trending, so no bare letter tiles), and the big More genres card shows a collage too
- Streaming services row is now wide landscape cinema tiles instead of square logos in a box
- Testing Player UI Audio tab shows the playing stream's real audio languages (English/Hindi/etc., codec/channel detail, loading state) with switching, not just Default
- Testing panel hides after 5s of no touch only ÃÂ¢ÃÂÃÂ any touch/scroll re-arms it ÃÂ¢ÃÂÃÂ and tapping outside the right-side box closes it
- Testing Subtitles/More reach full parity: Load from internet, Sync, Off/Auto, all tracks, Add external, Make from voice, Remove added, Caption style, Position, Find automatically, plus Captions/PiP/Rotate in More

## 0.12.143

- Home Discovery rows are back as a catalogue: Hot right now, If you like, Top 10, Series watching, In cinemas (Airing now for animation), Anime/Donghua picks, All-time greats and Coming soon, with badges, ratings and Show All everywhere ÃÂ¢ÃÂÃÂ shifting with the picked extension, hideable from Settings ÃÂ¢ÃÂÃÂ Customize ÃÂ¢ÃÂÃÂ Discovery rows
- Testing Player UI is now a full one-to-one rebuild of the reference player: same top bar, center play cluster, title/time/ends-at line, seek bar and pill, with Sources, Quality, Audio, Subtitles, Speed and More tabs holding every existing Hikari option
- Explore genres has a More tile opening the full genre list in the same card UI with search; the top wide Genres card is gone
- Streaming row carries real service logos including new Crunchyroll, bundled in-app so tiles paint instantly on the first frame with no network

## 0.12.142

- Streaming tiles are instant real brand wordmarks (local, first frame, readable on brand colours) with taps arming in parallel in the background
- Immersive 2 is full-bleed again like the reference (tall frame, crop to fill) with same-URL poster/backdrop guard plus backdrop retry so portrait-only items heal
- New Testing Player UI entry in Settings Player UI: reference-style dark skin with white rounded play button, same settings and sheets, other skins untouched

## 0.12.141

- Immersive 2 banner is taller like the reference (about seven tenths of the screen), with tighter bottom spacing
- Odyssey-style art no longer beheads: Immersive 2 never hard-crops, portrait art shows full on a blurred fill, and same-URL poster/backdrop mixups no longer flag as wide
- Streaming services tiles paint instantly with local brand badges, network logos swap in when they arrive

## 0.12.140

- Immersive 2 banner is now big like the reference: taller frame owning the top of the screen with the header floating over the art, and portrait art shows as a full poster on a blurred fill instead of a beheading crop
- Streaming services row now shows on Home in every state: tapping a studio with an extension picked asks Only this extension (progressively matches the extension's shelves against the studio) ÃÂ¢ÃÂÃÂ unlimited Everything grid stays one tap away
- Taskbar Anime tab renamed to Upcoming
- Player zoom no longer moves subtitles: fit/crop/stretch and pinch zoom scale only the picture, captions stay screen-fixed in size and position

## 0.12.139

- Search genre browsing now loads page after page with a Load more button and a live title count, so big studios and genres are never cut off after the first pages; the Sci-Fi explore card is fixed (it looked up the wrong name and spun forever) and dead cards now show a letter tile instead of spinning
- Filter sheet genres sit outside like the reference app: the core genres are chips you tap directly, the full list stays behind More genres
- Home catalogue restyled like the reference: red-bar section titles with red Show All, a Streaming services logo row and Explore genres tiles, plus a new Immersive 2 banner option with a Play button and add/info buttons (top bar, taskbar and Continue Watching untouched)

## 0.12.138

- Search tab redesigned: suggestion chips, trending-today rail, and genre explore cards on the idle screen; all filters moved into a Discover-style sheet (sources, type, genres, release year with From/To, upcoming toggle, rating with slider, votes, language) opened from the new filter button beside translate; studio grid searches TMDB by production company

## 0.12.137

- Detail pages now load in a blink: cast, trailers, production, and recommendation rows fetch at the same time instead of one after another, the full pass starts immediately instead of waiting on slow sources, and last visit's sections survive app restarts

## 0.12.136

- Fixed famous live-action movies showing no cast, trailers, or recommendations: an exact anime namesake (e.g. Marvel Anime's "Iron Man") no longer hijacks the movie's detail page ÃÂ¢ÃÂÃÂ when TMDB confidently identifies the title as non-animation, the live-action page wins and cast, trailers, production, and shelves all show
- Manga and novel chapters now download for offline reading: per-chapter download buttons plus Download all on the detail page, with progress, cancel, and delete; downloaded chapters open in the readers with no connection (works even if the engine is later uninstalled)

## 0.12.135

- Downloads now run multi-connection (1DM parity): direct files split into up to 16 parallel Range parts, so speed is the server's total allowance instead of one connection's share; strict hosts auto-step down (16 ÃÂ¢ÃÂÃÂ 8 ÃÂ¢ÃÂÃÂ 4 ÃÂ¢ÃÂÃÂ 1) and are remembered per host, with single-stream fallback when ranges are refused

## 0.12.134

- In-Hikari downloads no longer fake success: the downloader resolves the server link first (same as playback), and a web-page or empty reply now fails loudly instead of showing "Available offline" with nothing on disk
- Downloads are now logged, so any future miss is provable from Settings ÃÂ¢ÃÂÃÂ Logs & diagnostics

## 0.12.133

- Detail pages reopen instantly: last visit's sections paint at once and refresh behind with fresh data
- Fixed lagging issues: the app now watches heap pressure and drops re-fetchable image caches first, plus a cleanup when opening details
- Updated Discord invite link

## 0.12.132

- Added default quality and audio select
- Added Hikari Music
- Added new integrations
- Added a new servers page
- Added new customize options
- Divided manga and novel section
- Fixed TV UI
- Fixed lagging issues
- Added tracker status ÃÂ¢ÃÂÃÂ shows which episode/chapter you have watched or read
- Fixed audio donor ÃÂ¢ÃÂÃÂ you can now select audio from another server (earlier it wasn't working)
- Fixed wrong episode issues
- Direct play now starts on a server matching your default quality

## 0.12.131

- Tracker library stops refetching everything on every open: shelves stay in memory (5-minute fresh, 30-minute stale), so reopening Library or coming back from a title paints instantly with an "UpdatingÃÂ¢ÃÂÃÂ¦" hint while a quiet refresh confirms behind it; only a truly first load shows "LoadingÃÂ¢ÃÂÃÂ¦"
- "Show all" no longer downloads the whole library twice: it paints the already-loaded shelf at once and confirms behind it, so it opens instantly and no longer blanks on the second fetch's rate-limit
- AniList pressure halved: anime + manga halves fly together (total wait is the slower half, not the sum), the viewer name is cached instead of re-asked every load, parallel Library + Show-all calls share one fetch, and a 429 honors AniList's Retry-After with a fast "rate-limited ÃÂ¢ÃÂÃÂ retry in ~Xs (tap to retry)" instead of burning full retry chains
- Your watch/read sync shows at once: every successful tracker push records progress in memory immediately, and detail pages read back your tracker state ÃÂ¢ÃÂÃÂ a title you left at episode 5 / chapter 4 opens with "Watching ÃÂÃÂ· Ep 5" and those rows marked watched, plus Completed / Plan to Watch / On Hold badges (AniList direct per-title read; MAL/Kitsu/Shikimori from loaded shelves)

## 0.12.130

- Dual-audio EAC3 now actually plays: the second player uses the same FFmpeg-backed renderers as the main player, so Dolby Digital Plus / AC-3 Hindi/English/Spanish dubs decode in software where the phone has no hardware decoder (the exact "same server plays as video but fails as donor" case ÃÂ¢ÃÂÃÂ the video player always had FFmpeg, the donor didn't); zero APK growth, the library was already bundled
- Detail page feels instant without stale data: episode rows paint as soon as names land instead of waiting out the slow backfill/stills enrichment, and cast / production / trailers sections show shimmer skeletons while their shelves pass is still resolving ÃÂ¢ÃÂÃÂ placeholders, never yesterday's rows
- Fresh-install defaults: AioMetadata legs (movies/series + anime) default OFF until the user adds their own endpoint/key, Season & episode ordering defaults OFF until enabled; both TMDB toggles stay ON; anyone who already flipped a toggle keeps their choice
- Cut-off settings text fixed: tapping any toggle's description expands it to full text (tap again to collapse)

## 0.12.129

- Dual audio survives undecodable donor tracks: the donor now starts on the first track this phone can actually decode (your log's FSL EAC3 5.1 case ÃÂ¢ÃÂÃÂ the phone has no Dolby Digital Plus decoder ÃÂ¢ÃÂÃÂ no longer errors on the default track), a decoder failure steps to the next playable track on the same donor with a "Trying compatible audioÃÂ¢ÃÂÃÂ¦" toast instead of killing the pairing, the track picker badges undecodable tracks as Not playable, and only a donor with nothing playable releases with video sound restored
- Series rows that arrive typed as movies no longer stick at Episodes (0): when the late full meta corrects the page to series after the movie shortcut already settled episodes empty, the lookup restarts once automatically (the Bleach: Thousand-Year Blood War case ÃÂ¢ÃÂÃÂ 4K HDHUB's row said movie and the first TMDB resolve agreed before tv won), proven by a "type corrected to series" log line; real movies behave exactly as before

## 0.12.127

- Episode list no longer flashes a false "No episode list available": every lookup resets the finished flags first so the page shows Loading until it really settles, series get one bounded second chance only on fast/transient misses (a full exhausted sweep settles at once with the retry button instead of searching twice as long), partial rows publish as they land, and only a genuinely empty final shows the empty text
- Dual-server audio resolves the donor like video does: the picked sound server goes through StreamProbe classification first, so landing-page URLs (HubCloud/Cinejoy wrappers that played fine as video but failed as donors) resolve to direct media before the second player starts; unresolved donors still try the raw URL once and fail loudly
- Picking a server for sound always answers with that server's audio list: every donor opens its embedded track picker (Hindi / English / Spanish / whatever it carries, even a single track), zero-track donors toast and release with video sound restored instead of a muted picture, fatal donor errors unmute the video, and the Audio sheet marks the active sound donor with a Sound badge (tap it to stop)

## 0.12.126

- Dual-server audio lists every mixable server when the toggle is on: donor rows are no longer limited to servers whose names carry a language word and match the playing release, so a plainly-named Hindi 720p server appears as a donor for sound-under-4K-video; language-tagged servers keep their label and sort first, untagged ones list under their server name, the playing server and torrent/DRM/local streams stay out, and toggle-off behavior is unchanged
- Cold-open episode misses retry once with warm caches: when every episode leg times out on first contact the pipeline runs a second pass instead of publishing "No episode list available" as final (the reported open-shows-0-reopen-shows-rows), and only a second miss returns empty; the retry is logged

## 0.12.125

- TMDB enrichment is on by default and now says so where you can see it: the master switch lives in Custom metadata tweaks ÃÂ¢ÃÂÃÂ Movies & series (it was previously only reachable via Settings search), and all TMDB defaults stay on for fresh installs
- Genre grid no longer bleeds the home page through in Dark Glass UI: the overlay root is opaque in every theme (TV keeps its black page), so cards sit on a solid surface instead of overlapping the hero behind them
- Production logos fill from TMDB with Aio on: the logo map and the merge now share one company-key form (the old pair ÃÂ¢ÃÂÃÂ spaced vs spaceless ÃÂ¢ÃÂÃÂ missed every lookup), and the by-name backfill also matches the spaced title form, so truncated/punctuated variants still lend their logo; addon order and names are untouched
- Anime identity pipeline is logged end to end: episode opens log incoming id/rawType/category, the Aio leg (ids tried, hit/miss, rows, ms), TMDB resolve (id/type, source, ms) and the winning leg's row count, plus restoreAnimeSeasons before/after ÃÂ¢ÃÂÃÂ One Piece / Black Clover style mismatches are now provable from one Logs export
- Kitsu rows resolve exactly: a Kitsu id maps through Kitsu's keyless edge API to MAL/TVDB for Aio (both namespaces the backend answers) and to AniList for the tracker leg, before any TMDB fuzzy search ÃÂ¢ÃÂÃÂ no key or login needed for Kitsu
- New Season & episode ordering switch (Custom metadata tweaks ÃÂ¢ÃÂÃÂ Episodes, on by default): off means addon/provider lists are never renumbered or replaced by TMDB and no silent TMDB list is generated; TMDB enrichment of names/images keeps working either way, and the toggle invalidates cached episode rows immediately
- Local JVM unit tests guard the pure logic (company-key equality, trust-bar thresholds, dub/sub merge keeping dub release dates) and run in CI on every push

## 0.12.124

- Detail shelves are source-agnostic now: trailers, cast, production, logos, similar and recommendations merge across every enabled metadata leg (Aio plus all installed metadata addons plus TMDB) instead of first-doc-wins, so turning any one source off no longer blanks rows the others could fill ÃÂ¢ÃÂÃÂ and a newly installed metadata addon feeds every row automatically with no per-row wiring
- TMDB legs resolve from an id any trusted metadata doc already knows (Aio/Cinemeta TMDB and IMDb ids) before falling back to fuzzy title search, so a wrong origin-side numeric id (the reported Odyssey case, where the origin's id pointed at an unrelated title) no longer kills trailers, production and similar when Aio is off; Logs now carry a one-line shelf diagnostic (which legs ran, what resolved, what filled) so any future miss is provable instead of guesswork
- Unreleased episodes no longer keep unreadable foreign-script names: the direct episode fetch asks TMDB in the app's language instead of the show's original, cached lists are re-checked for leftover translation when opened, and still-foreign names on future-dated episodes fall back to the bare episode number instead of a script the user cannot read

## 0.12.123

- Phantom episode rows are gone: when the resolved TMDB title knows fewer episodes than the origin lists (the reported 11-row list for 8-episode TMDB 291507), rows past TMDB's count that no source vouched for (no overview, date, rating or runtime) are dropped instead of shown with raw foreign text ÃÂ¢ÃÂÃÂ any row with details from any source always survives, so a genuinely new episode is never trimmed
- Leftover foreign-script episode names are machine-translated even with TMDB naming off or when TMDB answered nothing ÃÂ¢ÃÂÃÂ previously the translation pass only ran after a successful TMDB lookup, so TMDB-off rows kept raw Chinese names; still skipped for non-English content languages, and a failed translation no longer poisons retries for the session
- Production logos come from TMDB even with TMDB metadata off: a toggle-independent logo-only fetch backfills company logos by normalized name whenever the shelves leave them bare, so the Production row shows real logos regardless of which metadata sources are selected
- Provider toggles actually toggle (0.12.122's fix, which never reached devices): flipping a switch now swaps the live provider instance, because provider configs are immutable and the old instance kept the previous on/off value ÃÂ¢ÃÂÃÂ the switch snapped back and the addon stayed consulted until an app restart; toggling Cinemeta (or any addon) off now removes it from metadata, catalogs and streams at once

## 0.12.122

- Provider toggles actually toggle: flipping a switch now swaps the live provider instance, because provider configs are immutable and the old instance kept the previous on/off value ÃÂ¢ÃÂÃÂ the switch snapped back and the addon stayed consulted until an app restart; toggling Cinemeta (or any addon) off now removes it from metadata, catalogs and streams at once

## 0.12.121

- Metadata toggles take effect immediately: flipping any metadata switch (addon on/off, TMDB legs, Aio legs/endpoint, external-metadata families, per-extension translate) now invalidates the cached detail + episode rows on the spot instead of serving the previous source's data until the cache expired ÃÂ¢ÃÂÃÂ this was the "toggle does nothing" report
- App updates no longer show the previous build's rows: the detail + episode caches are keyed by app version, so updating re-resolves once instead of replaying stale lists (episode titles, thumbs, production logos) for up to 3 days
- Leftover foreign-script episode names are machine-translated to English when the content language is English: TMDB only translates the episodes its editors translated, so a list could end in e.g. Chinese names ÃÂ¢ÃÂÃÂ those are now translated instead of left raw (a non-English content language is never touched)
- Production logo match is punctuation/case-insensitive, so the same studio spelled/punctuated differently on the two sides still gets TMDB's logo

## 0.12.120

- Episode list + numbering now come from the title's own extension for Stremio, Nuvio and tracker rows too (already true for CloudStream, Hikari, Universal, SkyStream, Aniyomi, Vega, Sora, Anymex, ZanGetSu and Fork): Aio/TMDB no longer replace these lists, so a foreign layout can't map an episode to the wrong video ÃÂ¢ÃÂÃÂ they stay as fallback and fill episode names/photos only, and the detail metadata pipeline is untouched
- Server page close now stops the whole server search: backing out of the sheet/chooser without playing cancels the pass, the background sweep and its pending work ÃÂ¢ÃÂÃÂ the search only keeps running while the player is open (for picking other servers) and stops fully when the player closes, so nothing keeps loading behind a closed page
- Production row backfills missing logos from TMDB: when the addon-supplied company has no logo, TMDB's logo for the same company fills in (logo only ÃÂ¢ÃÂÃÂ names and order unchanged)
- Player episode sheet shows the episode's own image as-is, TMDB stills included (same as the detail episode list), with retries on failure instead of leaving the S/E tile bare

## 0.12.119

- CloudStream parity for slow extractors: every loadLinks attempt now gets the plugin's full declared budget (default 2 min, up to 8 min) instead of 10s retries that could never finish ÃÂ¢ÃÂÃÂ the Cinefreak case (subs arrived, video links need longer) plays like the CloudStream app instead of wedging, then sitting out 30 minutes
- Stall recovery actually replaces the stuck instance: CloudStream providers now drop their cached MainAPI object (and load cache) when the runtime is reloaded, so "breaking the stall" hands later calls a fresh object instead of the same wedged one
- Episode detail (load) honors the plugin's own timeout (default 2 min, clamped 5s-8min) instead of a fixed 45s, and the background re-ask of the title's own extension gets its declared budget (capped at the player's 150s wait) instead of 45s ÃÂ¢ÃÂÃÂ same waits CloudStream itself uses

## 0.12.118

- Metadata addon toggles actually switch: Settings now reloads the provider list after save, so off stays off instead of snapping back
- Detail poster flight lands: row-namespaced keys suffix-match the bare detail key, wide/tall heroes report their rect too, and the safety hold drops 600ms to 250ms ÃÂ¢ÃÂÃÂ no more stuck grid poster
- Production row fills by union: addon studios plus TMDB backfill (deduped) instead of either/or, with wider Stremio shapes (app_extras, links, string lists); Aio text still fills with TMDB off, studios backfill when TMDB answers
- Player episode thumbs never black: the S/E tile always paints behind the still, so a dead CDN or missing thumb shows a labeled tile instead of a black box

## 0.12.117

- Universal detail shelves from your metadata addons: Cast, Production, Trailers and Similar now fill from the winning addon doc (Aio first, then enabled Stremio addons in Extensions order) ÃÂ¢ÃÂÃÂ Aio aggregates TMDB server-side, so its doc already carries cast/director/trailers/production and they show even with TMDB off; TMDB still backfills cast photos, certifications, collections and anything the addon lacks
- Metadata addons section is now interactive: every installed Stremio addon (Cinemeta, Porn Tube, PenguPlayÃÂ¢ÃÂÃÂ¦) gets its own on/off toggle ÃÂ¢ÃÂÃÂ off means never consulted for catalogs, detail or shelves; toggling or reordering invalidates the detail cache so old text can't stick
- TMDB off truly means no TMDB network on the detail path (addon-id fallbacks no longer phone home); stream-only addons keep their TMDB-backed browsing, governed by their own provider toggle

## 0.12.116

- Real Nuvio-style metadata addons: detail descriptions and art now come from AioMetadata first, then every installed Stremio metadata addon (Cinemeta and friends), then TMDB ÃÂ¢ÃÂÃÂ a dead backend falls through instead of blanking the page, and a wrong origin overview gets corrected instead of sticking
- Metadata sources section shows the live addon order (Aio first when its endpoint is set, installed metadata addons next) plus per-category switches: CloudStream, Stremio, Nuvio, Hikari, SkyStream, Aniyomi, Anymex, Vega, Sora, ZanGetSu, Fork, IPTV, CS3 and Universal can each keep pure extension site metadata or take the external pipeline; TMDB off now truly means no TMDB network
- Detail hero stops flashing: art resolves on a priority lane the moment the page opens and the wide band holds the poster until the backdrop lands ÃÂ¢ÃÂÃÂ one smooth crossfade instead of blank-then-pop
- Player episode lists survive a dead image CDN: missing thumbnails are refilled from the addon legs (Aio, then installed metadata addons) without touching episode ids or playback

## 0.12.91 (continuous build only)

- Scroll-linked reveal everywhere: cards dim/shrink while leaving the viewport and brighten/rise back as they enter ÃÂ¢ÃÂÃÂ same behavior on horizontal rows and vertical lists/grids, in both scroll directions, with no timers (position-driven, draw-phase only)
- Select Provider drawer rows are now full-bleed art cards: torii-moon scene for hikari, koto scene for HIKari music, with a dark scrim, accent border + glow on the selected card

## 0.12.90 (continuous build only)

- HIKari music search shows all results: plain YouTube videos (remixes, slowed + reverb edits, live/lo-fi versionsÃÂ¢ÃÂÃÂ¦) are no longer dropped ÃÂ¢ÃÂÃÂ every row with a playable videoId becomes a track, the "All" tab merges a new "Videos" section, and both phone and TV search get a "Videos" filter pill

## 0.12.89 (continuous build only)

- Sakura app icon reverted to its previous daylight cherry-blossom art (the torii-night art stays on Torii Moon / Sakura Moon only)
- The plain hikari provider badge in Select Provider now shows the torii-moon scene instead of the blue box

## 0.12.88 (continuous build only)

- Home posters stop going blank: every feed tile shared one animation key per title, so the same title in two rows fought over it and one rendered black ÃÂ¢ÃÂÃÂ row tiles now carry row-scoped keys (search grids and collection grids keep the shared key, so their fly-into-detail animation still works)
- Sakura app icon gets new torii-night artwork, and the HIKari music provider badge gets the koto scene
- Downgrade-safe app icons: starting a build without the selected icon falls back to Sakura, else the original gold, instead of losing the launcher entry

## 0.12.87 (continuous build only)

- Poster rendering: keep Coil ImageRequest models stable across Compose recompositions so lazy-list remeasurement does not repeatedly cancel and restart image painters; persisted poster requests use a bounded metadata cache.

## 0.12.86 (continuous build only)

- Shared-transition lookahead crash fixed: poster tiles no longer measure aspect-ratio and shared-element on the same node (that combination crashed navigation mid-transition) ÃÂ¢ÃÂÃÂ the aspect sizer stays outer, the hero travels on an inner full-size node, on every poster grid (home, search, collections, detail)
- Detail recommendations: third "TMDB + plugin" source in Customize shows all three rows ÃÂ¢ÃÂÃÂ Related (TMDB), Similar (TMDB) and Recommended (plugin) ÃÂ¢ÃÂÃÂ and every Related/Similar/Recommended row gets a "Show all" button opening the full grid
- Music genre banners: Focus, Sleep, Rock and Classical tiles get their own artwork like the other genres, and the HIKari music provider row uses the torii artwork
- Programmatic scrolls hardened: player-style, telegram tabs and kept scroll positions can no longer crash on stale indices

## 0.12.85 (continuous build only)

- HIKari music provider: a menu button at the left of the Home header opens a "Select Provider" drawer (Hikari / HIKari music). Picking music lays a full-screen music app over Hikari ÃÂ¢ÃÂÃÂ Hikari's own screens stay alive underneath and nothing else in the app changes.

## 0.12.85 (continuous build only)

- Infinite auto-scrolling poster carousel: Home's anime sections each get a self-moving marquee row under the hero ÃÂ¢ÃÂÃÂ posters glide by on a seamless loop with no interaction needed, every section at its own speed and alternating direction, with a slower glow drifting behind the cards for a parallax read. Touching a row pauses it and it resumes a moment after release; TV keeps its static shelves
- Genres crash fixed: opening Genres no longer dies when TMDB has no backdrop/poster for a genre ÃÂ¢ÃÂÃÂ misses are remembered instead of re-fetched
- Old "Browse by genre" strip is gone: genres live only behind the new artwork-backed Genres button (Action-genre art, list icon) under the hero and at the end of the TV feed
- Poster-travel animation between screens: tapping a poster now flies it into the detail header (and back) with a slide between pages ÃÂ¢ÃÂÃÂ catalog, collection, home-search and phone-search tiles all take part, TV heroes stay out so remote focus is untouched
- 0.12.84 entry below still applies (search-poster streaming fix, server-first download-all, Genres browser, stagger reveal)

## 0.12.84 (continuous build only)

- Search posters stop going blank: result lists publish at most ~3x/sec (the 120ms stream churn was cancelling Coil loads faster than DoH+TLS+burst could complete), each tile retries 4x instead of 2x, the image DNS is warmed when a search starts, and every finished scan gives dead tiles one more round ÃÂ¢ÃÂÃÂ so images land on the first search, not the 3rdÃÂ¢ÃÂÃÂ4th
- Download-all is server-first with ALL episodes at once: every selected episode searches simultaneously, and the instant any episode reveals a server, that server is checked for all other episodes immediately ÃÂ¢ÃÂÃÂ rows complete with every episode together, no episode goes first, no more "1 of 3 ÃÂ¢ÃÂÃÂ missing E2ÃÂ¢ÃÂÃÂ3" waits
- Genres browser like the reference app: a Genres button under the hero plus a grid button in the genre strip open a full-screen 2-column genre card grid (artwork backdrops, own search field); tapping a genre asks everything-vs-extension as before, then the grid shows a removable genre chip, "Filtered ÃÂÃÂ· source", Clear, and a search-this-genre box
- Staggered grid reveal: cards fade + scale in one after another (capped stagger), new rows animate as results stream in ÃÂ¢ÃÂÃÂ search grids, TMDB/catalog grids and the genre grid
- 0.12.83 entry below still applies (Playlists removal, home cold-start force-parse, concurrent batch sweep, Websites previews)

## 0.12.83 (continuous build only)

- Playlists middle page is gone: the IPTV tab is just the Live TV home now ÃÂ¢ÃÂÃÂ channels in group cards plus torrent and network-stream rows in the same UI, playing in place. "+ Add torrent" / "+ Add stream" moved into Live TV settings next to Xtream/M3U (add, Play-now, remove all there). Nothing to drill into and come back from
- Home cold-start fixed for real: it force-parses every enabled source with no rows yet (the same bridge pattern opening a playlist used) before reading groups, under the spinner ÃÂ¢ÃÂÃÂ no more "No channels yet" on first entry with playlists added
- Batch download searches per server, not per episode: all selected episodes sweep concurrently (3 at a time), so a server holding everything completes fast and can be picked without waiting for the slowest extension to finish every episode in turn
- Websites are 2-per-row with live page-preview banners: each card shows a real miniature screenshot (captured once on add in a hidden WebView, cached on disk), falling back to the letter avatar until its shot lands; retake button per card, previews deleted with the site
- 0.12.82 entry below still applies (51CG v6 note, home self-load, group rows)

## 0.12.82 (continuous build only)

- 51CG posters are back: the site's theme renamed its card lazy-load attribute (x-bg-loader-url ÃÂ¢ÃÂÃÂ z-bg-loader-url), so 23 of 25 cards arrived with blank poster URLs while the site looked fine in a browser ÃÂ¢ÃÂÃÂ the extension now reads the new attribute first (51CG v6, update it in-app). Verified 25/25 cards with posters on home + category pages
- Live TV home loads its own data: it now inits the engine and imports the stored playlists itself before reading groups, so first entry shows a loading spinner and then the groups ÃÂ¢ÃÂÃÂ no more "No channels yet" dead-end just because the Playlists page was never opened
- Playlist groups are rows now: the per-playlist flag grid is a group-card row list in the new Playlists language (thumb, name, channel count, chevron ÃÂ¢ÃÂÃÂ tap still opens the channels), with the scroll position still held per playlist
- 0.12.81 entry below still applies (poster diagnosis + pool, Playlists page, Websites page)

## 0.12.81 (continuous build only)

- Poster pipeline can finally be diagnosed AND keeps up: decode pool 2 ÃÂ¢ÃÂÃÂ 8 threads, first attempts are never parked behind the failure cooldown (backoff now applies to failures only), and every blank now leaves a line ÃÂ¢ÃÂÃÂ empty-poster census, http-poster fetch census, tokenize-ok success census, and coil-error lines for File decodes / 200-with-garbage that bypass the Image interceptor (filter "Poster" in the Logs live tail)
- Playlists page rebuilt in the new Live TV style: the old swipeable IPTV/Tor/Network pill layout is gone ÃÂ¢ÃÂÃÂ one stacked page with IPTV, Tor and Network stream group cards (rows with cover, counts, delete, tap-to-open). Torrent and network-stream add/play flows are unchanged, and the engine import still runs on open
- Saved websites are their own Websites page: searchable card grid with letter avatars, one-tap open in the ad-free web view, add dialog and delete confirm ÃÂ¢ÃÂÃÂ the Extensions entry card opens it instead of inline rows
- 0.12.80 entry below still applies (Live TV home, player Channels, full-app logger)

## 0.12.80 (continuous build only)

- IPTV tab is now a Nuvio-style Live TV home: big Live TV header with overflow menu (Manage groups and channels, Update now, Playlists), icon action row (Search / Guide / Calendar / On Demand / Sports / Settings), expandable group cards with channel counts and logo strips, inline channel rows (logo + number + name) that play on tap with favorite stars, group pin-to-top stars, inline channel search, and an empty state that points at playlist setup. The old playlist/Tor/Network tiles moved one tap away under Playlists
- Manage screen matches Nuvio: Groups and Channels are tabs ÃÂ¢ÃÂÃÂ Groups lists every group with show/hide eye, reorder arrows and tap-to-rename; Channels keeps the hide/reorder/rename/number/EPG/favorite row
- Player has a Channels pill on live TV: opens the current group with the playing channel marked, an All groups step for big lists, and one-tap switching that restarts playback on the new channel without stacking players
- Full-app logger: per-poster/per-image failures are finally recorded ÃÂ¢ÃÂÃÂ a hot-path trace (ring + logcat, never the file) with redacted URLs, a sampled file census line every 20ÃÂ¢ÃÂÃÂ50 repeats, ring grown to 2000 lines, log file to 2MB, and a Live log tail card on Settings ÃÂ¢ÃÂÃÂ Logs with a filter box (try "Poster" or "Image") so the next blank-tile report names the exact host, HTTP code and payload signature
- 0.12.79 entry below still applies (WebView-cookie merge, UA-aligned clearance)

## 0.12.79 (continuous build only)

- Prmovies 403 root fix: the extension ships a hardcoded Cookie from the author's browser, and the app used to yield to it entirely ÃÂ¢ÃÂÃÂ the user's own Verify WebView cookies never reached the site. Extension requests now merge the WebView jar cookies in front (user's real session wins), and clearance is always sent under the WebView UA it was minted for (mismatched UA gets rejected). Same UA alignment for the app client first shot and quiet probes
- 0.12.78 entry below still applies (search-error bucket, empty-search diagnosis, heap delete/clear)

## 0.12.78 (continuous build only)

- Search No-matches screen shows the search error, never a stale catalog-row error ("No items in Hollywood" is gone from search): CloudStream title-search failures are tracked in their own bucket, and a silent empty search now probes the site and names the real reason (bot-block 403, site down, or genuinely no match)
- Heap dumps can be deleted: each snapshot card has Delete, plus Clear heap dumps with a confirm that shows count + MB ÃÂ¢ÃÂÃÂ the list won't fill up anymore
- 0.12.77 entry below still applies (unbounded server page, no remember-merge)

## 0.12.77 (continuous build only)

- Server page is now unbounded: while it is open there is no stall/ceiling cut-off, no 5s rescue re-lookup, slow/hung/403 providers never block the rest, 0 stays loading until every target really answers, and every Play is a fresh live search (remember-merge removed per user)
- Prmovies hardening: search success clears stale search errors, title probes and fallback now send the Verify WebView cf_clearance (getQuiet), undecodable giant posters share one pooled instance instead of 2-3 copies
- 0.12.76 entry below still applies (Live TV, heap snapshot, manga-on-Home)

## 0.12.76 (continuous build only)

- Full Live TV section in the IPTV tab: M3U playlists, Xtream logins (server/user/password, guide comes with the login) and XMLTV guide sources, with update-everything-now, per-source refresh intervals, stream format Auto/MPEG-TS/HLS, backup-channel switching, Continue Watching row, guide grid with now-line, catch-up replays, On Demand movies/series import, recordings (schedule + series rules + foreground record service), Sports hub (ESPN scoreboards, follow teams, channel matching, game alerts), reminders, calendar, parental PIN with adult locks, hide/reorder/rename/custom groups, EPG assignment, and export/import backup
- Settings ÃÂ¢ÃÂÃÂ Logs can capture a heap snapshot next to the logs (share/save like a log file) for out-of-memory reports
- Picking a manga provider on Home now shows its catalogue instead of an empty "Couldn't load" ÃÂ¢ÃÂÃÂ taps open the manga detail and chapters open in the reader

## 0.12.70 (continuous build only)

- Dub is much faster: the neural voice helper now makes lines of different voices at the same time (3 lanes instead of 1), keeps every voice loaded on phones with enough memory (no more unload/reload between two voices), and the dub queues new lines 3x more often with a deeper queue. The cause of the slow dub was one single voice lane plus the slow cloned women (Myira, Kyra), which held every line behind them
- New "Fast dub" switch in the Dub audio panel (on by default): every character uses the quick Piper voices; the 2 slower cloned women are used only when it is turned off. Fast dub also skips the ~200 MB cloning download. Saved lines of fast and normal dubs are kept apart
- The whole subtitle is translated in the background right away (6 lines at a time), and while the voice scan is still listening, so the voices never wait for a translation
- Voice scan is much faster: the sound decoder no longer waits for one buffer at a time, HLS pieces are downloaded AND decoded side by side (still handed over in video order), and the pitch / voice-fingerprint work of every line runs on several threads (each with its own model copy) while decoding goes on. A voice fingerprint now uses at most 6 s of a line instead of 8 s

## 0.12.69 (continuous build only)

- added a option to Select default audio and quality.


## 0.12.69 (continuous build only)

- Server page layout split fixed: the start/download chooser follows the Vertical/Horizontal setting again (portrait box vs full-bleed rows with orientation lock/unlock) ÃÂ¢ÃÂÃÂ only the in-player Source-pill reopen is always horizontal
- Donghua/anime Characters universally: AniList synonyms are matched everywhere (alias pairs like Renegade Immortal / Xian Ni), the anime index's own id resolves characters with no title match at all, exact title equality skips the year veto, and decorated queries fan out into stripped variants
- Cloudflare solved in background like CloudStream: the CS3 client now earns the clearance in a hidden WebView and retries with it (plus 200-status challenge pages detected), with an offscreen warm + re-read as last resort for empty rows ÃÂ¢ÃÂÃÂ no manual globe verify needed
- Cinema artwork keys universal: every known title spelling banks and reads under all year/yearless variants in plain form (decorations stripped on both sides), so rows find the banked landscape on first paint ÃÂ¢ÃÂÃÂ not only after a detail open

## 0.12.68 (continuous build only)

- Cinema rows read the detail background through a yearless twin key: rows that carry no year now find the wide art the detail banked under title|year (MobLand / VisionQuest / Make Me Tingle class) instead of sitting on blurred portraits
- Untagged anime/donghua get the full anime-source path: the second chance falls through to multi-query AniList + Bangumi at the same exactness bar, and the character-cast gate opens on a confident anime-index hit ÃÂ¢ÃÂÃÂ not just provider tags or TMDB's genre
- Catalogue rows serve the exact fetch CloudStream shows: getCatalog reads the catalogs() snapshot when fresh (no re-fetch/re-match against rotated trays), one dead tray no longer brands a healthy provider, and empty rows name the mirror host + mirror-setting hint
- No more automatic scope widening: a narrowed dead end stays narrowed and says where to widen by hand; the leak that turned a Nuvio-only pass into ~485 providers is gone
- Probe storm capped: process-wide ceiling of 10 concurrent resolves, so a giant pass queues instead of filling the heap (the Resident Evil lag)
- Unseekable links speak up: a hold that never lands gets one "this link doesn't support seeking ÃÂ¢ÃÂÃÂ try another server" instead of silent dead seeks (holds themselves still never restart from 0)
- In-player server sheet is always the full-bleed horizontal page in any orientation (the vertical setting now shapes only the outside server page)
- Dub audio panel scrolls: the tall panel no longer cuts off voice/ducking options in small dialogs

## 0.12.67 (continuous build only)

- Rows paint what the detail screen settled on: the header's wide art is published into the row lookup the moment it lands, so Bigg Boss / Dexter-class rows heal to the TMDB/TVDB background instead of sitting on blurred portraits ÃÂ¢ÃÂÃÂ any title, any source, no detail-open needed first
- TVDB exact bridge: when TMDB's title search misses, TVDB's remote id resolves the exact TMDB entry, so /images backdrops run for the right show instead of nothing
- Anime/donghua Characters everywhere: the character list is attempted for provider-tagged anime/donghua too (not only TMDB-Animation Japanese titles), with authoritative names tried first ÃÂ¢ÃÂÃÂ voice-actor fallback only when AniList cannot confidently match
- Empty rows fixed at the root: the direct row retry uses the row's real url (never the row-ref id), empty answers are never cached, and an empty row names the plugin file + mirror with an update hint in the log
- Any-host 5xx refresh: a 502/503/504 re-resolves fresh sources (capped 2x) exactly like a stale 403 ÃÂ¢ÃÂÃÂ Filmu's bridge class can no longer walk a dead list
- Seeks never restart: a seek on an unseekable timeline is held and applied once the header lands (logged both ways), instead of jumping to 0 ÃÂ¢ÃÂÃÂ HubCloud/Pixeldrain progressive links and every server like them

## 0.12.65 (continuous build only)
 
 -server planning.
 
 -ldhe old batch picker listed the UNION of every server any selected episode
 -then , then ÃÂ¢ÃÂÃÂ at queue time ÃÂ¢ÃÂÃÂ matched each episode with a very loose rule
 * (same provider, then ANY usable server). That caused two problems:
 *
 *  1. An episode that none of the extensions had (e.g. a not-yet-released
 *     E17) only failed AFTER the user had picked a server and queued the
 *     rest ("Queued 5 of 6 ÃÂ¢ÃÂÃÂ no server for E17").
 *  2. An episode that lacked the picked server was silently queued from some
 *     other server, which could be a different audio (Hindi vs English).
 *
 * This object gives the picker the information it needs up front:
 *  - which servers ("flavours") exist, and for WHICH episodes,
 *  - which audio languages / resolutions are on offer, so the user can choose
 *    audio / quality first and see only matching servers + episodes,
 *  - a strict per-episode matcher that never swaps the audio language
less the caller explicitly allows it (Auto mode).
Nothing othing here is invented: audio / resolution are only read from what tserver'srver's own name / details already say.


## 0.12.65 (continuous build only)

- Multi/MultiMovies servers play again: extractor URLs are HTML-entity decoded (signed bridge links arrived as ...m3u8&amp;Policy=...&amp;Signature=... and the bridge 502'd the mangled signature while CloudStream played) ÃÂ¢ÃÂÃÂ URLs, referers, headers and subtitle links are decoded in one place before playback
- Prmovies rows stop sticking on empty: plugin web responses are no longer HTTP-cached (a cached block/empty page kept "No items in Zee5" while CloudStream showed content), and an empty catalog page gets one fresh retry plus a Cs3Catalog diagnostic log line before reporting empty

## 0.12.64 (continuous build only)

- Instant posters both ways: cinema and vertical rows warm their first 12 cards on appear (TMDB /images + anime banner + TVDB), stale misses retry in background, artwork cache v6 drops old poster-only misses ÃÂ¢ÃÂÃÂ 16:9 paints sharp immediately, no blurred-portrait wait, no detail-open needed
- TVDB joins the chain keyless: TMDB -> TVDB (website search API, no key) -> AniList/Bangumi -> IMDb for posters, banners, overviews and companies; donghua/anime missing on TMDB now resolve via TVDB aliases + TMDB remote ids
- Wrong metadata vetoed: TMDB details must match names (exact 40+ or containment + year, else alt-titles 40+), anime candidates require Animation/ja-zh/JP-CN, TMDB cache v4 drops poisoned Barbie-style mappings ÃÂ¢ÃÂÃÂ wrong show never paints the page, TVDB/anime fallback wins instead
- Anime/donghua Characters: AniList characters for JA + ZH/CN (Swallowed Star, Xian Ni/Wang Lin), multi-query (title + original + Donghua + TVDB + TMDB original), titleScore 40+ match, unfiltered voice actors so donghua shows Chinese actors ÃÂ¢ÃÂÃÂ voice-actor list only when no confident character match

## 0.12.63 (continuous build only)

- Cinema 16:9 truly lands on phone Home: the phone shelf no longer borrows the TV's focus-expanding cards (which stay portrait without a remote) and instead draws real 16:9 landscape cards with theme-correct titles ÃÂ¢ÃÂÃÂ the TV shelves keep their new expanding look untouched
- Stuck extensions stop blocking the lane: a call waiting more than ~5s on a busy extension takes a fresh lane and proceeds while the stuck call keeps loading in the background; its late answer still merges into the list. No tap stands behind a wedged call anymore

## 0.12.62 (continuous build only)

- Cinema 16:9 sticks on phone Home shelves: switching the poster shape now rebuilds every row instead of reusing the old subtree, so billboard rows redraw as landscape cards on the next frame and no portrait row can survive the switch (or the way back)

## 0.12.61 (continuous build only)

- TV UI refresh: Home, detail and settings screens are tidier on TV, with cleaner spacing and sizing that fit a big screen better
- Smoother remote navigation: focus moves in a predictable order and the highlighted item is easier to see from across the room
- Phone layouts are unchanged; the new look applies on TV only

## 0.12.61 (continuous build only)

- Sweep scope leak fixed: the unfinished-work ledger is now tagged with the pass's own scope (replaced, not unioned), background sweeps only ask in-scope repos, and a narrower pass no longer attaches to a running wider sweep ÃÂ¢ÃÂÃÂ a lookup with "only this extension" stays that way even when an earlier wide lookup of the same video is still unfinished; the 177-provider background re-ask from the logs cannot happen anymore
- Sora dub/sub twins merged in one pass: when every server of a Sora origin speaks one audio, its counterpart module (Anikoto SUB for Anikoto DUB and vice versa) is asked directly for the same episode and its servers join the list tagged, instead of the other audio never appearing
- Dead servers stop stacking: remembered-vs-fresh dedupe ignores rotating signed-URL params (token/expiry), so a re-extract joins its twin instead of growing "(2)", "(3)" rows, and remembered rows whose own expiry timestamp passed are dropped instead of re-entering the list
- Cinema posters: site HTML entities (&quot; etc.) are decoded at Sora ingest so TMDB/AniList matching works on clean titles; catalog rows of unknown type now resolve wide art like the detail page does; art order is TMDB first, then AniList, then Bangumi, so cinema 16:9 cards get real landscape frames instead of the blurred-poster fallback (which now only covers titles with no wide art anywhere)
- Wrong TMDB match hardened: containment-only name hits against a different year's title are vetoed (name search and IMDb fallback alike), and the resolve disk cache moved to v3 so historically poisoned mappings are dropped

## 0.12.60 (continuous build only)

- Server search honesty: "done" is only said when nothing is unfinished anywhere ÃÂ¢ÃÂÃÂ live runners, sweep-owned repos and the unfinished-work ledger ÃÂ¢ÃÂÃÂ instead of when the tally merely went quiet, so a first open can no longer say "3 servers, done" and find 6 on reopen; every unfinished tail is swept (no more minimum-tail/thin-result/time gates dropping stragglers), background sweeps run every queued repo with no round or retry caps, and the header keeps reading "Finding more" until the list is truly complete
- Extension globe always opens the site: the module's own baseUrl is scanned through the whole script file (not just the first 8KB), with the install metadata's baseUrl and apiUrl host as fallbacks, so the WebView opens the extension's site instead of "Couldn't determine this extension's site"
- Row/detail artwork parity: rows resolve through the same wide-art truth as the detail header (anime banner, then TMDB /images backdrops, TMDB posters for the vertical card), and the artwork cache v4 to v5 step drops stale poster-only answers so titles like Seven Knights show the real 16:9 frame on rows too

## 0.12.59 (continuous build only)

- Poster styling honesty: portrait mode shows portrait posters (TMDB / AniList / Bangumi covers, provider art first) and cinema mode fills the 16:9 frame with a real landscape backdrop ÃÂ¢ÃÂÃÂ TMDB backdrops via the images endpoint (Animation-gated so mismatches like Big Brother keep the anime art), AniList banners, universal fallback when TMDB has nothing; Bangumi-only titles stay blurred-portrait (portrait covers are all Bangumi has). Phone + TV share the same path
- CloudStream manga extensions route to the Manga tab: a manga/manhwa/manhua/comic/webtoon/doujin module installs as a Manga provider (Browse/search/reader, chapters + hotlink-Referer pages) instead of a dead video row on Home; video modules unchanged. Nuvio/Stremio/Vega/Zangetsu/SkyStream stay video-only (no chapter interface); Aniyomi/Sora/AnymeX already routed
- AnyMex catalogues that never listed: filter rows now answer the extension's own filter array verbatim at the original positions (AnimeWorld's Tipo/Generi/Stato/Sottotitoli/Audio/Ordine read filters[0..5], so a trimmed rebuild read the wrong answers and threw) including GroupFilter checkboxes (only the opened box checks); a bot check served as HTTP 200 is now named instead of silent empty (globe Verify offered); the globe opens the module's own declared site (its baseUrl, not the raw .js URL or raw.githubusercontent.com origin), which also feeds the dead-catalogue homepage fallback and the wall marker ÃÂ¢ÃÂÃÂ 123AV's stale Popular/Latest paths (404) fall back to its front-page titles
- Novel routing unchanged (novel modules still go to the Novel tab); TV uses the same paths, no separate TV code

## 0.12.58 (continuous build only)

- Manga translation auto-fit: long translations (Hindi runs long) shrink down to a 6px floor to stay inside the bubble instead of spilling out and running down the page, and the words draw clipped to the bubble cover as a final guarantee
- Subtitle pick honesty: tapping a subtitle resolves it against the live track list (not the sheet-time snapshot a re-prepare kills), the toast claims the language only when it actually took effect, the auto default clears stale overrides first, and the re-assert window covers slow manifests

## 0.12.57 (continuous build only)

- Server show/play logic reverted to 0.12.0: archive links skip instead of unwrap, no 15s stuck verdict (20s re-poll), no same-server re-resolve, no disk-bridge (direct play), no R2 octet-stream verify, no hub scoring, CS3 early-handover + per-batch mapping back. Playback logging kept. UI untouched.

## 0.12.56 (continuous build only)

- Pixeldrain/R2 direct play: verified video, real media files and big CDNs (pixeldrain, R2, googleusercontent, hub family) play direct instead of the localhost download-to-disk bridge ÃÂ¢ÃÂÃÂ the bridge added the 20s stall the other app never had; it stays only for unknown hosts
- R2 probe fix: MKV/MP4 served as application/octet-stream now verifies as playable instead of dead-end, so R2 servers get the fast path
- Bridge wait 10s to 1.5s; double slow-path log removed

## 0.12.55 (continuous build only)

- Full playback logging: every tap, probe, play start, stuck verdict, skip and error now records server, host, timing and reason ÃÂ¢ÃÂÃÂ no more missing-log dead ends

## 0.12.54 (continuous build only)

- AI dub stays in sync: stale queued lines drop when behind, faster 1.25x speech, shorter merge window
- AI dub male/female voices: character genders from AniList + TMDB (cached a month), per-line speaker detection, System voice pick + pitch and Piper pitch shift
- HubCloud family back: HubCloud/HubDrive/hblinks + pixel/gpdl unwrap (.mkv.zip to video), higher probe priority, archive rewrite at play time ÃÂ¢ÃÂÃÂ HubCloud-FSL style servers list and play
- Provider language chips in Home + Search pickers: short code (EN/HI/CN/Multi) with flag on every row, same as Manga extensions

## 0.12.53 (continuous build only)

- Player stuck-start watchdog: a server with no first frame past its budget is skipped automatically (covers every provider, not just HubCloud)
- Expired-link recovery: a link that dies mid-play re-resolves the SAME server for a fresh URL and resumes before walking on
- Subtitle position re-applies after every prepare, track change and server switch, with retries while the subtitle view is recreated
- AI dub queueing: rapid subtitle lines queue and merge instead of each one cutting the previous speech off; flushes on seek/pause
- Source language grouping: per-source language saved for Aniyomi, manga, Zangetsu, AnymeX, Kotatsu and Sora installs, script detection (Chinese/Japanese/Korean/Thai/Arabic/Indic scripts) plus one-time backfill ÃÂ¢ÃÂÃÂ far fewer rows in Other
- Short language chip (EN ÃÂÃÂ· HI ÃÂÃÂ· BN ÃÂÃÂ· CN ÃÂÃÂ· JA ÃÂÃÂ· KO ÃÂ¢ÃÂÃÂ¦) on provider rows, the Select Language dialog and Manga/Novel engine cards
- Sora manga and novel modules now install and read in the Manga tab (AllManga, MangaDex, LnCrawler, ÃÂ¢ÃÂÃÂ¦) with headers the image CDNs require
- Manga tab split into Manga / Novel pills: separate engines, search, Browse and Continue reading per side

## 0.12.52 (continuous build only)

- AI Dub in the player Audio menu: speaks subtitles in Hindi, English, Spanish, French, Urdu, Arabic, Bengali, German, Russian, Portuguese, Turkish, Indonesian, Italian, Japanese, Korean and Chinese
- Two dub voices: instant System TTS plus natural offline Piper voices (~20 MB download per language, 64-bit phones only)
- Server audio ducks automatically while the dub speaks, then comes back up
- Hardcoded subtitle translation for videos with burned-in subs (donghua Chinese+English): reads, translates, overlays and speaks them
- Per-language System/Piper readiness, voice storage controls, and Stop, all in the AI Dub sheet

## 0.12.51 (continuous build only)

- Added manga translation in reader settings
- Added vertical server page for phone layout
- Added Show all button in shelves and grids
- Fixed search results restarting from the start
- Added novel translation
- Added Customize folder in settings
- Added custom background image option in Customize
- Added new player UI layout editor in Customize
- Added per-extension metadata settings
- Added AniList metadata and comments for manga
- Added Simkl and AniList anime metadata
- Moved TMDB language to Appearance and theme folder
- Fixed backup and restore
- Added new banner hero image UI
- Added Series, Movie, Manga and more option pills in Library, with Show all and search inside Show all
- Fixed Google Translate getting rate-limited on manga pages (requests now go one at a time with retries, no more stuck "Translating..." badge)
- Fixed lettering stutters like "O-OBVIOUSLY!" translating into junk like "0-0- ..."
## 0.12.50 (continuous build only)

- Manga translate logging is now end-to-end: every page logs its settings + file facts on entry (tl-page start), cache hits (tl-page cache-hit), the engine call going out (tl-tr run with engine/orig/target/box count), per-page Google totals (tl-tr google batch/lines with ok counts), and every distinct engine failure mode once (tl-tr gtx-http-429, timeouts, parse, ML Kit download/identify, Gemini key/network) ÃÂ¢ÃÂÃÂ plus each holder attempt (tl-hold pager/webtoon with retry/status/boxes). Next log will name the failure instead of showing replies=0 with no reason.

## 0.12.49 (continuous build only)

- Manga "No text found" was a lie on some pages: when the region decoder rejects a page file (mid-download partial, or a format it can't handle while the viewer shows it fine) the scan died in a silent early exit and every page got stamped blank. Those paths now log the facts (tl-decode lines: file size, dimensions), fall back to a plain full-bitmap OCR pass through the same probe + recognizers, and otherwise mark the page retryable so it keeps trying with backoff (then tap-to-retry) instead of a permanent "No text found" ÃÂ¢ÃÂÃÂ genuinely blank pages still report at once, and previously mis-stamped pages rescan on their own (blanks were never cached)

## 0.12.48 (continuous build only)

- Search "See all" Back now returns to the shelves: drilling into a provider's own grid and pressing the phone Back button collapses back to that provider's shelf row instead of popping the whole Search screen to Home
- Home search survives opening a title: the in-place search scan now lives in its own process-wide session (like the Search tab already did), so going into a movie and coming back re-shows everything already found and resumes the same scan instead of restarting from page 1 ÃÂ¢ÃÂÃÂ the kind chip (All/Movies/Series/Anime) is remembered too, and it never fights the Search tab's own scan

## 0.12.47 (continuous build only)

- Manga stops spinning "Translating..." on pages it can never translate: same-language pairs (English page, English target ÃÂ¢ÃÂÃÂ the default) short-circuit at once, echo-only results report "Already English" instead of retrying for minutes, truly blank pages say "No text found", and only real failures (downloading models, dead network) keep retrying ÃÂ¢ÃÂÃÂ the badge also narrates each stage (ReadingÃÂ¢ÃÂÃÂ¦ / Translating 12ÃÂ¢ÃÂÃÂ¦), so a stuck page says where it is stuck
- (0.12.46 notes below still apply: multi-tile probe, runner-up + full-res second chance, AniList 429 retry + tap-to-retry)

## 0.12.46 (continuous build only)

- Manga translates dense pages now: the script probe reads top/middle/bottom tiles (a credits strip at the top no longer picks the wrong recognizer for the whole page), a page the winner still blanks gets a second chance with the runner-up script, then one full-resolution re-pass for tiny hand-lettering the tile scale smeared ÃÂ¢ÃÂÃÂ plus Manga-tag log lines (probe, boxes, failures) so the next log shows why a page stayed blank
- AniList library survives rate-limits: the collection query retries with backoff on 429/5xx and network blips (the transient "did not return a library" a reopen fixed), a real 401 says the login expired instead, and tapping the tracker error retries the load in place ÃÂ¢ÃÂÃÂ library header and Show-all shelf both

## 0.12.45 (continuous build only)

- Fixed the crash on opening a manga: float dust could invert the overlay's page clamp by 1 ulp (maximum 540.0 < minimum 540.00006) and coerceIn throws on an empty range ÃÂ¢ÃÂÃÂ the clamp now falls back to center, and each box draws defensively so a drawing bug can never take the app down again
- Manga translates like manhwa now: when Latin OCR sees almost nothing (vertical Japanese, clean CJK pages) every recognizer is asked at once and the one that reads something wins; tile OCR runs 3 lanes in parallel, room + bubble scans run together, and translation calls go out several at a time ÃÂ¢ÃÂÃÂ plus a dims fallback so no page is ever silently skipped, and a "tap to retry" badge if the engines stay offline
- Manga tab: the "In your library" row is gone (followed manga already live under My Stuff ÃÂ¢ÃÂÃÂ Library ÃÂ¢ÃÂÃÂ Manga)
- Library Show-all grids have a search field ÃÂ¢ÃÂÃÂ instant find inside big synced shelves
- Provider "All Plugins (Global)" applies on the first tap: the Home pick's two preferences now save in one transaction (two separate writes let the watcher see All + the stale single pick and revert to the old provider), and in multi-select the pill applies All at once

## 0.12.44 (continuous build only)

- Manga Translate starts instantly on toggle: the OCR/translation models now download in the background when the reader opens (before the toggle is ever flipped), the first OCR pass waits for a still-downloading model instead of reporting "no text", and the open page retries with backoff for minutes with the Translating badge up ÃÂ¢ÃÂÃÂ the translation appears on the open page by itself, no close/reopen or scrolling needed

## 0.12.43 (continuous build only)

- Manga Translate centering fixed at the root: StaticLayout already centers lines, so the paint textAlign is now LEFT (CENTER double-shifted every line into a right-edge-aligned block sitting left of the bubble) ÃÂ¢ÃÂÃÂ Hindi now draws truly centered in every bubble
- Library tracker rows: one horizontal line of the first 12 posters + Show-all tile/button; Show all opens the whole shelf as a catalogue grid (3 posters per line), back returns to the row

## 0.12.42 (continuous build only)

- Manga Translate centering fixed for real: the box anchors on the bubble/room center (a partial OCR box no longer drags Hindi left), mixed Latin leftovers are stripped but the Hindi + white cover stay (no half-English garbage), and only tall glyphs on dark art count as SFX (dialogue never draws huge stroked spill)
- Manga Translate retries twice on the open page (6s, 20s) so rate-limited pages fill in without a restart
- Library type pills (All / Anime / Movies / Series / Manga) always show when there is anything to filter and filter the tracker shelves too (AniList Watching/Reading etc.), with counts covering saved + tracker

## 0.12.39 (continuous build only)

- Manga Translate adaptive centering: translation centers in the measured white room around the text (directional ink scans, leak-proof), so Hindi or any language sits in the bubble middle instead of hugging the English edge ÃÂ¢ÃÂÃÂ still width-fixed, 1.35x height cap, shrink-to-fit, never a spill
- Manga SFX on art (BOOM/HUFF/SCRATCH/BANG): detected separately, translated with no white box ÃÂ¢ÃÂÃÂ white words with black outline sized to the original lettering, so no stickers and no half-hidden originals
- Manga tiny-text gate: site-credit strips and speck noise no longer become garbled transliterations
- Servers page default: vertical cards on phones (in-player picker + servers screen), horizontal rows stay on TV; a stored choice always wins

## 0.12.38 (continuous build only)

- Manga Translate spill fixed for good: box is the source text box again (width never grows, height at most 1.35x for readable-size Hindi), font shrinks below the floor (to 8px) instead of spilling up/down/left/right, opaque rect over source glyphs stays ÃÂ¢ÃÂÃÂ translations sit inside bubbles like 0.12.34 with no ghosting; grouping, full-translation and novel fixes unchanged

## 0.12.37 (continuous build only)

- Manga Translate spill-proof: the bubble outline is only trusted when it contains the text and runs at most 3x its sides (leaked page-sized regions rejected, full-inside crops rejected), the oval is hard-capped at 2x the source box, and the font only shrinks (down to 8px) to fit inside ÃÂ¢ÃÂÃÂ giant spill is structurally impossible; opaque hide rect over source glyphs stays, so no ghosting either

## 0.12.36 (continuous build only)

- Manga Translate overflow fixed: the white bubble outline around each text is detected now, words are fitted and shrunk inside it (down to 8px) instead of growing past it ÃÂ¢ÃÂÃÂ no more text spilling left onto the art, in any bubble
- TV home hero back to the 0.12.0 glass box: smaller rounded card with glass edge (~a third of the viewport) plus the dimmed ambient backdrop behind the feed, instead of the full-bleed banner

## 0.12.35 (continuous build only)

- Manga Translate bubbles keep their oval bubble shape and grow to fit long Hindi text (joint bubbles stay two bubbles, no more square block); cover hides every source word with margin to spare
- Manga Translate misses fixed: shout-case lines (LET GO! LET ME GO!) are sentence-cased for the engine with a retry pass, so nothing stays English and no stray GO leaks into Hindi ÃÂ¢ÃÂÃÂ old partial caches are invalidated
- Novel Translate rows open scrollable pickers (Original language / Translate to / Engine) instead of tapping through one by one
- Novel Google Translate fixed: long chapters are split into small URL-safe chunks, so Google translates instead of silently keeping the original

## 0.12.34 (continuous build only)

- Manga Translate cover reworked: tight rectangle over the old words (nothing peeks through anymore), softly rounded + smaller growth so it still sits inside the bubble; short Hindi labels stay big
- Translation junk filter: numbering/quote echoes dropped, and boxes whose translation holds none of the target script fall back to the original instead of floating half-English in the bubble
- Novel reader floating Translate button (bottom-right): same auto-detect/language/engine/key options as manga, per-novel or global, chapters translate in place with cache
- Novel chapters open at the top now: every chapter keeps its own position; a fresh Next chapter starts from the beginning instead of the previous chapter's middle
- HdHub-type seek fixed properly: the range bridge now downloads through the player's own session (cookies/headers/interceptors), so those hosts answer it like the app; temp files are wiped on player close and leftovers on the next play ÃÂ¢ÃÂÃÂ manual downloads live elsewhere and are never touched

## 0.12.33 (continuous build only)

- Seek/skip fixed on servers that restarted from 00:00: those links now play through a local range bridge (downloads once to a temp file the player deletes on close, so app size doesn't grow)
- Manga Translate: short bubbles (THIS IS..-type) render big like the original instead of a tiny speck; long translations stay inside the bubble ÃÂ¢ÃÂÃÂ oval cover, no square corners spilling onto the art
- Translate switch applies to the open page instantly both ways, no scroll needed
- TMDB modules window is solid now, no overlapping text behind it

## 0.12.32 (continuous build only)

- Translate: no more tiny specks ÃÂ¢ÃÂÃÂ 11px readable floor with bounded cover growth instead of shrinking to nothing, wider bubble grouping so split lines translate as one
- Translation is instant now: flipping the switch translates the open page right away, turning it off reverts to the original immediately (no scrolling needed)
- Customize preview top row slimmed (smaller back button, title and pills) to match the compact bottom row
- Sakura is the default app icon now
- Integrations hides the TMDB Enrichment + MDBList Ratings rows (still installed, still searchable): TMDB modules moved into Custom metadata tweaks below the Movies & series toggle as a floating window, Title language (TMDB) moved to Appearance & Theme below App language

## 0.12.31 (continuous build only)

- Manga Translate bubbles stay inside the outline now: tight covers that never spill onto the art, stacked bubble lines translated as one sentence so the wording reads naturally, deeper shrink-to-fit so long lines always fit, cleaner OCR text before translating, and a pro-translator Gemini prompt
- Customize preview bottom row is always one line: compact pills in a sideways-scrolling row, still tappable to open each button's editor
- New Customize ÃÂ¢ÃÂÃÂ Player gestures & decoder page (gestures + video decoder moved there); Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls removed ÃÂ¢ÃÂÃÂ placement lives in each button's "Where it sits" editor

## 0.12.30 (continuous build only)

- Manga Translate looks like real lettering now: solid white bubble covers (no ghost of the source text showing through), translation grown to fill the bubble like the original, and more natural manga-style dialogue (Google Translate now uses the whole bubble set as context, Gemini prompt tuned for comic speech)
- Customize ÃÂ¢ÃÂÃÂ Player UI style preview shows every button where the layout puts it (top bar, bottom left/right, hidden) with the player's real glyphs; tapping any button in the preview opens its editor; Gestures moved here from Player controls
- Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls is now just the placement lists (preview and gestures removed ÃÂ¢ÃÂÃÂ they live in Customize)

## 0.12.29 (continuous build only)

- Manga reader Translate / Dub: new section below "Apply to this manga only" with master toggle, Original language (Auto/Japanese/Chinese/Korean/Hindi/English), Translate to (11 languages), Translation engine (ML Kit offline, Google Translate online, Gemini best with your API key) and per-series scope; text on pages is detected and replaced in place, cached per page

## 0.12.28 (continuous build only)

- TV home hero is full-bleed now: the artwork melts into the background with no glass card/box around it
- Player UI style: "Where it sits" moved up between size and shape in every button editor
- Integrations renames Anime Metadata to Custom metadata tweaks
- Appearance & Theme drops the Provider catalogs row

## 0.12.27 (continuous build only)

- Backup/restore now carries every installed extension family (manga/anime extension copies plus SkyStream/Sora/Vega/Zangetsu/Anymex/LNReader modules, alongside CS3/Hiki/Nuvio), so a restore brings the binaries back too and extensions work without Repair all; repo single-file artifacts re-download, everything else is embedded

## 0.12.26 (continuous build only)
## added
- new Custom Background (BG) Option in Setting

## 0.12.26 (continuous build only)

## added 
- Added search suggestions to improve the search experience.
- Introduced a glass-style sliding effect for a smoother, more modern UI.


## 0.12.26 (continuous build only)

- Manga detail page: Characters row (circular portraits + names, horizontal scroll) below the genres ÃÂ¢ÃÂÃÂ AniList for every title, PornHwaDB characters for adult titles with a key; Chapters | Comments tabs below it, tappable and swipable (drag left for Comments, right for Chapters); Comments shows the title's AniList forum threads (tap to read, New thread to post ÃÂ¢ÃÂÃÂ posting needs the AniList sign-in under Settings ÃÂ¢ÃÂÃÂ Trackers) or PornHwaDB reviews for adult titles; chapter rows gain external subtitles when PornHwaDB describes that chapter number, else the extension's own rows exactly as before ÃÂ¢ÃÂÃÂ everything fills in behind the instantly-painted list
## 0.12.25 (continuous build only)
### Added
- Introduced a new **Immersive Banner** style for the Home screen.
- Features edge-to-edge artwork with a large, centered title for a cinematic experience.

## 0.12.25 (continuous build only)

- Manga metadata now wins: AniList (every title) and PornHwaDB (adult titles, key set) blurbs/genres/covers/scores replace the provider's row, whose text is only the fallback when neither source knows the title ÃÂ¢ÃÂÃÂ and the external lookup runs in parallel with the provider fetch, so it costs no extra wait
## 0.12.24 (continuous build only)

- Continue-reading split: the cover resumes reading, the title + chapter lines open the title's detail page (Manga tab shelf and History/My Stuff shelf; library cards open detail either way)
- Manga tab Back position fixed: the grid now restores by anchored item (with follow while late rows stream in) instead of a bare index, so a read that adds history/library sections above no longer parks the return one section too low
- Manga metadata: keyless AniList manga records (blurbs, genres, covers) fill the detail page's blanks for every title, toggle in Settings ÃÂ¢ÃÂÃÂ Integrations ÃÂ¢ÃÂÃÂ Metadata sources; adult titles additionally enrich from PornHwaDB when its toggle is on with your own free key (get it from pornhwadb.com ÃÂ¢ÃÂÃÂ Profile ÃÂ¢ÃÂÃÂ Settings ÃÂ¢ÃÂÃÂ Developer, paste + Save ÃÂ¢ÃÂÃÂ the key is checked on save, stored locally, and only ever sent to pornhwadb.com)
## 0.12.23 (continuous build only)

- Terabox 105 chain, log-driven round: the sign+timestamp are now read from the metadata answer itself (its keys carry exactly those alongside randsk/shareid/uk ÃÂ¢ÃÂÃÂ the share page never had them), and a share whose metadata already embeds its file `list` resolves straight from it with no list call at all; the in-page fetch runs in the same WebView load as the session read (one load, not two, so it fits the lookup budgets) with the replay also re-signed from the metadata; plus a short-key-only probe (no shareid/uk ÃÂ¢ÃÂÃÂ never tried until now)
- Terabox in-page resolution: a refused list is now re-run as the share page's own same-origin fetch inside the hidden WebView (the page's real cookies + JS state, shaped from the tokens the page itself embeds ÃÂ¢ÃÂÃÂ jsToken, randsk/sekey, sign+timestamp, shareid+uk ÃÂ¢ÃÂÃÂ with root + one folder level in one run), because plain-HTTP replay of a gate that only the rendered page passes kept answering 105; the sekey reader now decodes the official `randsk` field (earlier builds only looked for a literal `sekey` and sent none), and the log names the metadata's real field names, the page's token markers, the in-page errno + token shapes, and how many bundles the recon actually fetched

## 0.12.21 (continuous build only)

- Terabox recon fix: the bundle scan now includes the client's own CDN hosts (same-origin-only saw nothing) and the rendered page is scanned for embedded file data (fs_id, names, links, title) so a single-file share can resolve without any list call
- In-player horizontal server rows run edge to edge on phones (container inset dropped, row padding kept) instead of floating in side margins
- Server header logo height-capped on every screen (phone too) and smaller on TV, and the TV loading wordmark capped, so the title always sits small above the server box and can never push it down or overlap it

## 0.12.20 (continuous build only)

- Terabox recon round: a refused list on an existing share now tries several cheap call shapes in order (browser XHR headers, no token, browser user agent, canonical host with its own session) with first success winning and every shape logged, and the browser-rendered share page's own script bundles are scanned for the token/list endpoints the page never carries ÃÂ¢ÃÂÃÂ the next log names the exact winner or the official client's real call

## 0.12.19 (continuous build only)

- In-player server list always horizontal: the Source pill and the failover back-to-list open the horizontal rows even with the Vertical page layout set (outside the player the setting still rules), so the sheet fits the playing video instead of cramping portrait cards over it
- Terabox shares refused with `share/list errno=105` on a share the metadata says exists now replay the list with a real browser session: the share page loads in a hidden WebView (real cookies + JS-set values, the gate a plain GET never passes) and the metadata + list calls re-run with that session; the share-page shape is logged for the next report

## 0.12.18 (continuous build only)

- Metadata sources: a search bar sits under the Extension metadata header so a long source list filters as you type (name, id or engine) instead of scrolling to find a toggle

## 0.12.17 (continuous build only)

- Settings ÃÂ¢ÃÂÃÂ Integrations ÃÂ¢ÃÂÃÂ Metadata sources: anime merges Simkl, then AniList, then TMDB with first hit winning per field (no logins ÃÂ¢ÃÂÃÂ everything enabled fetches automatically; Simkl works off a connected tracker login or a free pasted app ID), movies & series keep TMDB behind their own switch, and sources whose own metadata is better can stay native per extension so their titles, posters and episode names are used as-is

## 0.12.16 (continuous build only)

- Manga fixes: chapter lists and catalog pages retry once after a breather on rate-limit/transient failures (429/5xx) instead of dying on the first refusal, and empty answers now log which host they came from so the next report pinpoints the URL; image memory is guarded by app-heap pressure (caches drop at 80%+ heap on any trim and on resume, fewer concurrent decodes) so thousand-cover scrolls can't OOM the process; the manga globe now asks WebView vs Browser ÃÂ¢ÃÂÃÂ browser opens the site in the device default app

## 0.12.15 (continuous build only)

- Server rows show the full picture like the reference: every horizontal row now carries the red provider name above its title plus its own host/link detail line (vertical cards already had the header ÃÂ¢ÃÂÃÂ their facts line never named the host), and vertical cards read bigger (3-line titles, 6-line detail, more chips, roomier padding) so nothing is cut

## 0.12.14 (continuous build only)

- Vega packs show their own season's episode names: picking "[Season 3]" fills the rows from TMDB's season 3 instead of season 1's, and a "PART - 2" second cour shifts past the first part's files so its rows align with the season's second half ÃÂ¢ÃÂÃÂ the metadata lookup follows the picked entry's explicitly named season (single-season lists only, everything else unchanged)

## 0.12.13 (continuous build only)

- GokuHD multi-season posts show their seasons: the provider's heading lookup stopped at the inner button wrapper while the season/quality heading sits beside it, so every row fell back to bare "Source N" ÃÂ¢ÃÂÃÂ installs now carry a compatibility patch that climbs the button's ancestors for the heading (exact-match, self-disabling the moment upstream fixes it for real), the background self-refresh compares against the patched build so it stops reinstalling once the fix is in, and the diagnostic line carries a SHA fingerprint that reads equal for equal builds

## 0.12.12 (continuous build only)

- Vega diagnostic line + provider self-refresh moved into the detail job, which runs on every open ÃÂ¢ÃÂÃÂ the saved-header shortcut had been skipping both, so reopened titles never printed the raw-entry line and never checked for a stale parser

## 0.12.11 (continuous build only)

- Vega providers now refresh themselves like the Vega app's do: once per session per provider, in the background without delaying the open, the installed parser is hashed against the repo's and replaced on mismatch (same validated reinstall path as a manual reinstall, outcome written to the log) ÃÂ¢ÃÂÃÂ a stale parser can no longer serve bare "Source 1" rows forever while the repo moved on
- Vega diagnostic log line also carries the installed parser's fingerprint (size + install time), so the next bare-rows report shows whether the module was stale

## 0.12.10 (continuous build only)

- Vega picker stops guessing seasons from the post title: on a multi-season post that painted every row "Season 3", rows with bare provider titles now show their count (+ quality) instead of the wrong season ÃÂ¢ÃÂÃÂ real titles still render verbatim, and episode-title seasons still apply where the rows carry them
- Vega detail open writes one diagnostic line (post URL + raw per-entry titles) to the on-device log, so the next "Vega shows seasons, Hikari shows bare rows" report shows whether search picked a different post or the site served different markup

## 0.12.9 (continuous build only)

- Vega picker rows read like the Vega app's SeasonList: each entry's own quality tag is carried through and shown next to its title (deduped, so titles that already carry it don't repeat it), and packs with bare mirror titles fall back to the post's own season ÃÂ¢ÃÂÃÂ a "[Season 3]" post whose rows and episodes name no season now reads "Season 3 ÃÂ¢ÃÂÃÂ¢ 720p ÃÂ¢ÃÂÃÂ¢ 12 episodes" instead of "9 episodes", with the same verbatim titles and per-pack episodes as before
- Donghua mistranslations fixed at the gate: untagged anime items (site scrapers never tag) used to go straight to TMDB, where a live-action namesake wins ÃÂ¢ÃÂÃÂ "Big Brother" wore the US reality show's backdrop, overview and companies. Now a single exact-title AniList probe runs first, and when TMDB's own details aren't Animation and the probe is exact-level confident, the anime's own overview, score and art win (stable misses cached 12h, failed requests retry next open; TMDB and tracker rows are never second-guessed)

## 0.12.8 (continuous build only)

- Vega detail picker names seasons like the Vega app: packs whose provider titles are bare mirror rows ("Source 1") now read what their episodes actually hold ("Season 3 ÃÂ¢ÃÂÃÂ¢ 12 episodes") instead of "Source 1 / Source 2" ÃÂ¢ÃÂÃÂ real provider titles still show verbatim, and picking a pack still loads that pack's own episodes

## 0.12.7 (continuous build only)

- Select Language dialog gains a search box: typing a language name jumps straight to its group, and typing a source name filters matching sources across all language groups
- Select Language dialog buttons float over the list like the Select Provider sheet's Close button ÃÂ¢ÃÂÃÂ no more half-height bar with a divider
- Home search keeps its scroll spot: opening a movie or series and going back lands on the same cell instead of dropping further down
- Extensions tab is instant: the tab ViewModel is activity-scoped so switching tabs no longer rebuilds every provider and refetches every repo listing over the network; language grouping and installed-kind mapping are computed once per provider change on a background thread and shared by the landing, folders and repo pages instead of recomputed on the main thread on every page visit

## 0.12.6 (continuous build only)

- Extensions tab gains a Source language entry (medium row, full label, phone + TV) opening a Select Language dialog: All Languages master toggle plus every language group with its own enable-all toggle and per-source checkboxes, Cancel/Confirm to close ÃÂ¢ÃÂÃÂ toggles apply instantly so search, shelves and downloads follow; the language list moves out of the All sources page, which is a repo list again
- Removed the Install .cs3 plugin / .hiki / .sky / Aniyomi file rows from the Extensions landing (phone + TV) ÃÂ¢ÃÂÃÂ nobody installs extensions by picking a file
- Search survives the round trip: what a scan had found is snapshotted to disk as it lands, so coming back from a result or the player instantly re-shows every result and the scan keeps running in the background until finished ÃÂ¢ÃÂÃÂ it only stops on a new query or when the search is fully left

## 0.12.5 (continuous build only)

- Sources screen groups installed sources by language: Multi, English, ÃÂ ÃÂ¤ÃÂ¹ÃÂ ÃÂ¤ÃÂ¿ÃÂ ÃÂ¤ÃÂ¨ÃÂ ÃÂ¥ÃÂÃÂ ÃÂ¤ÃÂ¦ÃÂ ÃÂ¥ÃÂ, EspaÃÂÃÂ±ol, FranÃÂÃÂ§ais, Deutsch, PortuguÃÂÃÂªs (Brasil), Polski, ÃÂÃÂ ÃÂÃÂÃÂÃÂÃÂÃÂÃÂÃÂºÃÂÃÂ¸ÃÂÃÂ¹, ÃÂÃÂ£ÃÂÃÂºÃÂÃÂÃÂÃÂ°ÃÂÃÂÃÂÃÂ½ÃÂÃÂÃÂÃÂÃÂÃÂºÃÂÃÂ°, ÃÂÃÂ§ÃÂÃÂÃÂÃÂ¹ÃÂÃÂ±ÃÂÃÂ¨ÃÂÃÂÃÂÃÂ©, ÃÂ ÃÂ¹ÃÂÃÂ ÃÂ¸ÃÂÃÂ ÃÂ¸ÃÂ¢, ÃÂ¤ÃÂ¸ÃÂ­ÃÂ¦ÃÂÃÂ, ÃÂ¦ÃÂÃÂ¥ÃÂ¦ÃÂÃÂ¬ÃÂ¨ÃÂªÃÂ, ÃÂ­ÃÂÃÂÃÂªÃÂµÃÂ­ÃÂ¬ÃÂÃÂ´ and the rest ÃÂ¢ÃÂÃÂ with an Other bucket for sources that declare and name none ÃÂ¢ÃÂÃÂ each group with an enable-all toggle and each source with its own checkbox, across anime/manga/novels and every extension type; the toggles use the same provider switch as everywhere else, so search, shelves and downloads follow them at once
- Vertical server page rotates portrait art: the detail screen hands over the plural TMDB posters and the portrait column turns them over every 2.5s like the horizontal backdrop rotation (a lone poster, or none, keeps the old single-frame path)

## 0.12.4 (continuous build only)

- Vertical server page is glass like horizontal: the rows float directly over the portrait poster art with no dark box behind them (still a narrow centered column); row, card and chip borders are black-tinted in both layouts so they read on bright art
- Downloads are foldered by title in both destinations: an episode download creates a "<Title>" folder holding that episode, and later episodes join the same folder ÃÂ¢ÃÂÃÂ Downloads/Hikari/<Title>/ on phone storage, title folders in app storage, and title folder headers in the Downloads screen
- TV server page header stays compact: the title logo is width- and height-capped on TV, so servers start mid-screen like the small-title reference instead of being pushed to the bottom by a huge logo
- TV detail re-opens at the top: a stale mid-page scroll restore stranded the remote (opening focus grab only fires at the top), leaving up/down/click dead ÃÂ¢ÃÂÃÂ re-entry now starts at the top with focus working
- Backing out of the server list abandons the play: no more auto-starting the first server when you press Back without picking anything

## 0.12.0

- Added new TV UI
- Added TMDB images in detail screen
- Added new server page
- Added novel reader
- Fixed search tab UI
- Fixed provider tab
- Added TMDB hero images
- Fixed trackers synchronization
- Added Zangetsu and LNReader repo support
- Fixed download all issue
- Fixed many known bugs

## 0.11.117 (continuous build only)

### Fixed (batch: adaptive low hero + button gaps + TMDB-Anilist-Bangumi chain)
- TV detail hero is adaptive and low on any panel: fixed tall banner (~94% viewport, 88% with the episode panel, 480dp floor) with the narrow 0.36f bottom-left column inside ÃÂ¢ÃÂÃÂ art above, title/text/Play at the very bottom like the reference on 720p/1080p/any TV; phones untouched
- TV Play row no longer touches: wider 0.36f column + Play min 110dp gives download/trailer real gaps on any TV width, required sizes kept so nothing squashes on focus
- Metadata is TMDB -> AniList -> Bangumi now: a bare/cover-only anime hit no longer suppresses TMDB (overview/score/votes gate), and any title TMDB misses gets one AniList-then-Bangumi try for art, details/overview and ratings ÃÂ¢ÃÂÃÂ data comes from wherever it exists

## 0.11.116 (continuous build only)

### Fixed (batch: TV hero tall fixed banner, block sits low)
- The bottom anchor had no room to work in: the hero wrapped the block so bottom behaved like top. The hero is a fixed tall banner again (~80% of the viewport like the reference, 420dp floor on short screens) with the narrow bottom-left column inside it ÃÂ¢ÃÂÃÂ art above, title/text/Play low on the image. TV only, phones untouched

## 0.11.115 (continuous build only)

### Fixed (batch: TV hero fits low like the reference)
- The TV detail block was bottom-anchored but taller than its fixed hero box, so it spilled upward and the title landed at the top anyway: the hero now only guarantees a minimum height and grows with the block, the column is ~1/3 width, the title/logo/meta/overview are all smaller with tighter gaps, and the overview runs 3 small lines ÃÂ¢ÃÂÃÂ the whole block truly sits low-left on the art like the reference; phones untouched

## 0.11.114 (continuous build only)

### Fixed (batch: TV detail hero like the reference, provider-box D-pad)
- TV detail hero now looks like the reference shot: the detail block is a narrow column parked low on the left (provider tag, slightly smaller title/logo, small meta line, small badges, 2-line overview + More, Play row) so the backdrop art stays visible on the right instead of sitting under full-width edge-to-edge text; both TV hero modes share it, phones untouched
- TV provider boxes are fully D-pad walkable: the Select box (Home + Search) chains pill ÃÂ¢ÃÂÃÂ filter ÃÂ¢ÃÂÃÂ Websites ÃÂ¢ÃÂÃÂ multi toggle ÃÂ¢ÃÂÃÂ grid explicitly, the filter lets the remote leave it, and the multi toggle answers the D-pad itself instead of being skipped past; the Manage box gets the same toggle + field treatment, so every corner is reachable and nothing strands the focus

## 0.11.113 (continuous build only)

### Fixed (batch: black-screen playback rescue, Websites pill)
- Black screen with sound gets a full automatic rescue ladder: after the effects pipeline is disarmed and software decoding is tried, the player now rebuilds once more capped to a compatibility rendition (SD H.264-class) for HLS/DASH manifests ÃÂ¢ÃÂÃÂ a top rendition the phone cannot decode (4K HEVC / Dolby Vision on a decoder-less SoC) often sits beside a plain lower one that anything draws, so the video plays at compatibility quality instead of sitting black; any decoder mode, one attempt per link, a rendered frame keeps it
- When even that fails but the sound IS playing, the player says so honestly: instead of an error panel over audible playback (or a "not responding" lie for a live channel that is responding), it offers "Open in another player" ÃÂ¢ÃÂÃÂ VLC & co decode with their own bundled codecs and rendering path and routinely show exactly these streams ÃÂ¢ÃÂÃÂ or keep sound-only; once per link, never nagging
- Every source now logs one line naming its video (manifest codec strings, biggest rendition size, HDR range) plus the decoder media3 chose, so the next black-screen report is answerable from the log instead of a guess
- Saved websites ride the provider picker as one "Websites" pill (phone + TV): a tap opens the full saved list under the row, and a tap on a site loads it at once in the ad-free WebView ÃÂ¢ÃÂÃÂ straight from Home, no Extensions detour

## 0.11.112 (continuous build only)

### Fixed (batch: IPTV thumbnails, group covers, WebView site pills)
- IPTV channels show their own thumbnails now: the cinema frame prefers a channel's real `tvg-logo` instead of the generated initials tile, so logoed channels draw their logo in the group grid (a channel with no logo keeps its initials tile)
- IPTV group tiles wear real covers: a known country wears its flag (India ÃÂ¢ÃÂÃÂ Indian flag, USA ÃÂ¢ÃÂÃÂ USA flag), any other group wears the first real channel logo inside it (entertainment shows an entertainment logoÃÂ¢ÃÂÃÂ¦), and only a group with no logo at all falls back to initials; a cover that fails to load falls back to the generated tile instead of a bare icon
- Saved websites ride the provider picker: Extensions ÃÂ¢ÃÂÃÂ Webview sites entries appear as pills beside All / Nuvio / Hikari in the Select Provider box (phone and TV), and a tap loads that site at once in the ad-free WebView ÃÂ¢ÃÂÃÂ straight from Home, no Extensions detour

## 0.11.111 (continuous build only)

### Fixed (batch: TV pills, TMDB for every extension, TV focus, TV scroll, TMDB posters, poster default, TV text size, rotation timings)
- TV detail action row can no longer squash: Play / save / download pills ride a full-width row at required sizes, so a cramped ancestor squeezes nothing ÃÂ¢ÃÂÃÂ the pill shape survives scrolling
- Detail enrichment is universal now: a bare numeric id only counts as a TMDB row id for TMDB-backed items ÃÂ¢ÃÂÃÂ an extension's own numeric ids (Castle TV and every site scraper like it) go to the title search instead of resolving as someone else, so hero art, details, cast, trailers and Related/Similar load for them like for every other extension; the artwork cache version is bumped so titles burned by the old mapping heal immediately
- TV detail parks the remote on Play when the page opens (like the phone row does), so focus no longer sits on the rail's Home tab and the next OK press no longer goes Home
- TV scrolling no longer stalls on the backdrop: the rotating banner decodes w1280 art instead of full-res originals (still TMDB quality), and the server screen rotates every 2.5s while the detail banner rotates every 2s
- Fresh installs open on poster cards on TV too (Vertical is the new default; a stored Auto/poster choice always wins, so nobody who picked a style ever changes)
- TV text is smaller at 100 and user-scalable: detail title/meta/overview/section text stepped down to a small/medium look, and Settings ÃÂ¢ÃÂÃÂ TV & Remote ÃÂ¢ÃÂÃÂ Text size scales TV text 50ÃÂ¢ÃÂÃÂ150% with a D-pad-workable slider ÃÂ¢ÃÂÃÂ detail text, episode cards, rating badges and rail labels all ride it (phones unchanged, episode cards keep their own size slider)

## 0.11.110 (continuous build only)

### Fixed (batch: plugin langs, rotating server art, tighter header, gated repo help, bigger pills, uncut sheets)
- Provider flags from the plugin itself: CloudStream MainAPI.lang is banked per provider at install and on every sync (kept when a load comes back blank) and the picker prefers it over any guesswork ÃÂ¢ÃÂÃÂ Anime4i shows GB exactly like CloudStream does; other engines still show none where they declare none
- Server Sources background rotates through the title's header backdrops every 2s, exactly like the detail header (first frame doubles as the opening art; single art = no loop, loop dies with the chooser)
- Server header tightened upward (title/logo/ep pill/found-line/pills gaps shaved, ep pill slightly smaller) so more servers fit; engine pills themselves slightly bigger (9.5ÃÂ¢ÃÂÃÂ10.5sp, 21ÃÂ¢ÃÂÃÂ24dp)
- Add-repo dialog obeys the explanations switch: the per-kind worked example above the box and the example URL inside the box are both hidden when explanations are off (generic https://ÃÂ¢ÃÂÃÂ¦ placeholder instead)
- Search filter pills (provider scope, Type, Year, Genre) slightly bigger: 12sp medium text, roomier padding, larger icons
- Player sheets never slice their last row in half: generous open height (rows run taller than the old 34/46 constants on TV skins and wrapped titles), the panel clamps to the live window on show/refit/late-settle, and a 300ms settling pass re-fits after art and typeface land

## 0.11.109 (continuous build only)

### Fixed (batch: floating close, server logo badges, provider flags, icon fit, rounder cards)
- Phone provider box: Close (and Done / Save as folder in multi) now floats over the list's bottom end with a soft shadow ÃÂ¢ÃÂÃÂ the dead strip that existed only to hold the Close button is gone, the grid runs the full height underneath with bottom clearance so the last row scrolls clear
- Server rows: codec / source / audio logo badges (x265/HEVC, HD, DD+, DTS, Atmos, WEB-DL, Blu-ray, DV/HDR, resolutions ÃÂ¢ÃÂÃÂ¦) plus small text pills for facts with no logo artwork ÃÂ¢ÃÂÃÂ the same detector and artwork the card variant already used, now on the live row; shown for every fact the name/details/url already state, nothing invented
- Provider rows: country flag beside the extension name for extensions whose language is known (Aniyomi/manga language packs and members ÃÂ¢ÃÂÃÂ Bengali, Hindi, English ÃÂ¢ÃÂÃÂ¦), nothing guessed where no language is stored
- Extension icons: failed or white loads no longer leave a blank white disc (letter tile fallback on a dark tile), logos draw whole with fit + padding instead of being cropped off the edge; TV reference cards share the same fixed icon
- Rounder provider UI: cards and the phone dialog use 20dp corners, tighter dialog padding/spacing shows more rows

## 0.11.108 (continuous build only)

### Fixed (batch: never-empty servers, pinned pills, bold + full details, phone box, hero backdrop)
- Same episode can no longer show no servers once and all the next time: servers a live session actually found are banked when the session closes (a cancelled pass remembered nothing, so backing out wiped a visible list), and the reopen merges them back in; plus the chooser re-asks once on its own when the search goes quiet and empty without a genuine finished-empty verdict ÃÂ¢ÃÂÃÂ the play flow already retried, the chooser waited for a manual Retry
- Engine filter pills (All/Nuvio/ÃÂ¢ÃÂÃÂ¦) are pinned in the fixed header under the "Found N" line, above the progress bar ÃÂ¢ÃÂÃÂ they never scroll away with the rows (child-0/anchor/fast-path/trim math moved with them)
- Server rows read on any art: name, full detail line and engine pills are bold with the dark halo; the detail line is no longer cut at 2 lines ÃÂ¢ÃÂÃÂ the row grows to fit all audio/quality/size data
- Phone provider box: Manage feed entry removed (TV-only; the phone mixes with hold-to-multi + Done), bottom bar is floating pills with no enclosing box, grid gets the room
- Featured showcase banner draws the TMDB backdrop behind the poster + detail (was a black box), dimmed so text reads; featured artwork is warmed on phone too, not TV-only

## 0.11.107 (continuous build only)

### Fixed (batch: 135-style layout save, TV prefetch stampede)
- Layout switch saves like 135 again: the store is the single source of truth and the UI follows its emission ÃÂ¢ÃÂÃÂ with the one functional change that the write runs in the app scope instead of the card's scope, so leaving the folder in the same second can no longer cancel it mid-flight (the "applied for now but NOT saved" toast is gone because the failure mode is gone)
- Opening the TV feed mixer no longer fires one catalog load per installed provider all at once: a 4-wide gate plus a process-level cache (dropped when the install set changes), so a 649-provider install doesn't saturate the device right before the tapped provider's own feed has to load ÃÂ¢ÃÂÃÂ the phone picker never did this work, now TV doesn't stampede either

## 0.11.106 (continuous build only)

### Fixed (batch: provider switch stale rows, poster-shape first frame)
- Switching provider can no longer leave the old provider's shelves on screen: the pick clears them synchronously the moment it changes (cached feed of the new pick paints instantly when one exists, otherwise a loading state), instead of holding the previous rows with no loading indicator while the async load waits for the provider list and fetches
- Saving the TV feed can no longer park Home on a blank page with no spinner: Save used to fire two loads (pick + forced refresh), the second cancelling the first mid-flight and suppressing the spinner on the just-cleared screen ÃÂ¢ÃÂÃÂ now the forced rebuild runs only when the pick itself did not change, matching the phone path which always ran a single load
- Vertical poster setting can no longer flash cinema cards after a layout switch or recreation: the live poster style seeds from the last value seen this process instead of AUTO, and the choice is mirrored into memory the moment it is set, so a Vertical user never gets a 16:9 first frame while the store re-emits

## 0.11.105 (continuous build only)

### Fixed (batch: orientation heal, provider switch, phone picker size, cinema sharp inset, server footer pills)
- Layout and window orientation can no longer disagree: MainActivity re-asserts the orientation matching the effective layout on every foregrounding, so the TV layout in a portrait window and the phone layout stuck horizontal are both healed instead of surviving until reinstall
- Switching layout to phone can no longer silently revert on restart: a failed settings write now toasts and logs instead of being swallowed, so "switched back but reopened in TV" always leaves a trace
- Picking one provider can no longer silently revert to All (every provider's catalog): disabled-but-installed picks and tracker picks are kept instead of stripped by the installed-list watcher, every applied pick is logged, re-tapping the current provider refreshes instead of no-op, and the first load waits for the provider list to exist instead of judging the pick against an empty list
- Phone provider box is bigger and no longer truncates: wider + taller dialog (fills most of the window), title at a size that fits beside the All pill, two-line subtitle, grid takes the remaining room with the bottom bar pinned
- Poster-only titles stay recognizable on TV shelves: cinema cards keep the blurred atmosphere fill but now carry the sharp 2:3 poster centered over it, instead of a full-bleed blur when wide art has not loaded yet
- Server Sources screen footer pills removed as marked (filled Skip Loading + outlined Cancel); Back still dismisses with the same fallbacks, and the list keeps a fixed bottom clearance
- Home empty state names a disabled pick ("enable it in Extensions, or pick another provider") instead of the generic failure text

## 0.11.104 (continuous build only)

### Fixed (batch: provider-pick feed, TV-stuck-on-phone, Show All removal, server pill removal, bigger phone rows)
- Picking an extension can no longer show another provider's rows or an empty feed with no error: the single-pick filter matches on the provider ID only (display names change with renames and repo tags), so a name mismatch no longer drops every row silently
- Phone can no longer get stuck in the TV layout: a failed touchscreen query during device detection no longer counts as "no touchscreen" (only a positive absence does), so load-time PackageManager flakiness can't flip a phone to TV + cinema cards mid-session; the Layout setting also applies instantly instead of waiting for the store round-trip, and the startup log now records the stored mode for diagnosis
- TV shelf art retries like everywhere else: cinema/vertical cards use the self-healing PosterImage instead of a raw request, so one failed fetch no longer parks a card on its placeholder forever
- Removed the Show All entry from home shelves (TV View All pill + phone button); collection rows keep theirs
- Removed the SOURCES count pill from the server page entirely (it remeasured on every count change ÃÂ¢ÃÂÃÂ the jitter source); the live found line stays
- Phone server rows read bigger: taller touch target, roomier padding, larger title/meta; TV metrics unchanged

## 0.11.103 (continuous build only)

### Fixed (batch: TV detail restyled to the reference client + thin focus + plugin icons)
- TV detail hero now mirrors the reference client: blue provider name above the wordmark, smaller logo/title, one compact meta line (year, type, cert chip inline, runtime, genres), small IMDb/TMDB badges, two-line overview with its own small More button, and a white Play pill with small square Save/Download buttons (trailer last)
- TV D-pad focus ring is thin (1.5dp) with a narrow halo and light tint, hugging the card edge instead of painting a thick yellow frame
- TV home has a glassy full-bleed ambient backdrop behind the whole feed (the featured title's own backdrop, dimmed) ÃÂ¢ÃÂÃÂ the smaller hero card keeps its own treatment on top
- TV side-panel episode cards set text at 0.85 so titles don't crowd the still
- Server sheet re-fit ignores sub-3dp wobble and can't re-enter itself, so the last row parks above the footer instead of jittering while servers land
- TV extension rows show a brighter letter tile when the plugin icon is missing or fails to load, instead of a blank dark square

## 0.11.102 (continuous build only)

### Fixed (batch: download-all reuse, single scope ask, sheet footer, no-stall sweep, IPTV cert)
- Download-all reuses the picker sweep's own per-episode answers at queue time and matches the same mirror across passes (normalized name + provider), so a picked server queues for every picked episode instead of reporting "no server for E1, E2"
- Single-episode download now asks This extension / My selected servers like Play does, instead of silently riding one scope
- Sources footer stays on screen: the room counts the full header (status + server header) and re-fits when the footer itself changes height, so Skip/Cancel are never cut off
- Stuck origin no longer holds the family back: same-engine repos release after 2s instead of 8s, with no sweep-time increase ÃÂ¢ÃÂÃÂ loaded servers keep painting while the slow one continues behind
- Bad IPTV certificate shows one friendly line and stays per-provider instead of a full stack trace that blocks the list

## 0.11.101 (continuous build only)

### Fixed (batch: server sheet re-fits itself while open)
- The Sources sheet now re-fits its scroller to the live window/header/footer on every paint and on every header layout change: the title logo landing late, the found-line wrapping, or the search bar showing/hiding used to grow the header after the room was measured and push the last row back under the window edge ÃÂ¢ÃÂÃÂ now the scroller shrinks to match instead, so the last row stays reachable no matter when anything loads

## 0.11.100 (continuous build only)

### Fixed (batch: adaptive server-sheet clearance, compact TV Play pill, rail Tune removal, batch-download scope fallback, family chips + feed search)
- Server sheet last row now always scrolls fully into view: the footer clearance is re-measured from the footer's real height on every list paint (late arrivals included), and the ghost sheet no longer carries halo padding that pushed its end past the window edge
- TV detail Play pill is a compact reference pill again (fixed 48dp height, wrap-content label): the label's weight was claiming the whole hero width and stretching the white pill edge to edge; long labels still fit via the adaptive font size
- Removed the Tune/Manage-feed icon between the globe and the provider pill in the TV home header ÃÂ¢ÃÂÃÂ the provider pill opens the same box, so it was a duplicate entry
- Multi-download no longer reports "No downloadable server found" after picking a server: the batch picker lists only downloadable servers (torrent/external/blank-URL rows excluded), and an empty this-extension scope falls back to the all-extensions sweep before giving up ÃÂ¢ÃÂÃÂ the exact LINK CLICK/1Shows case from the log
- Manage Home Screen Feed chips are now engine families (All, Nuvio, Hikari, CloudStream, ...) instead of Movies/Series/Anime/Docs, with a search field above them to find an extension by name fast

## 0.11.99 (continuous build only)

### Fixed (batch: dup pill removal, TV focus visibility, smaller hero, catalog read marks)
- Removed the two duplicate "1Shows" floating pills (TV hero side + phone one below the provider rail): both opened the same picker as the header/rail pill, which stays the single entry; TV-only duplication gone, phone portrait keeps its only picker entry
- TV D-pad focus is now always visible: explicit accent ring on every provider-box control (cards, filter chips, multi toggle, arrow/remove/add buttons, Save & Close, Back), the home header pills and buttons, and the hero box and buttons ÃÂ¢ÃÂÃÂ plus the dialog grabs initial focus on open so the remote starts somewhere visible
- TV home hero is a smaller rectangle with side margins and a lower cap, TMDB art top-anchored crop so it fits perfectly instead of covering the whole home
- Manga and novel catalog tiles show Reading / Completed under the type line, from the same chapter marks the reader writes ÃÂ¢ÃÂÃÂ visible from outside without opening the title

## 0.11.98 (continuous build only)

### Fixed (batch: adaptive provider text, full TV D-pad, hardened download-all)
- Provider-box card names and subtitles shrink to fit one line instead of truncating, so long names read in full in the 4-per-row grids
- TV D-pad reaches every control on the extensions screens: plugin rows hand Down into Test/Uninstall/Update/Install with Left/Right chains, repo rows hand Down into Copy/Refresh/Remove, and the TV plugin cards carry a card press plus Install/Uninstall chains and the previously missing settings gear
- Download-all hardened: per-episode all-extensions retry when the origin-only scope finds nothing, server match prefers usable URLs and never crashes, quality auto-shift steps down before up, audio falls back picked > multi > English > first
- Phone UI untouched

## 0.11.97 (continuous build only)

### Fixed (batch: 4-in-a-row boxes, two-pane multi in both, single-line text)
- Both TV boxes are landscape rectangles with 4 providers per row when the multi toggle is off; compact cards keep icon + name + subtitle on one line each
- Multi toggle on (Home Manage box AND Search Select box): left pane Active with up/down arrows + remove, right pane all installed plugins with + to add, Save & Close applies the mix
- Every title, subtitle, label and card line is capped at one line ÃÂ¢ÃÂÃÂ nothing wraps onto a second line in either box
- Phone UI untouched

## 0.11.96 (continuous build only)

### Fixed (batch: reference-exact provider boxes on every screen + full resume label)
- TV Select Provider is the reference cinema rectangle on every screen: near-full width on portrait phones, 65% on wide/TV, title + All Plugins (Global) pill on one line, full-width filter, providers side-by-side (never the tall narrow strip)
- Home provider button opens Manage Home Screen Feed (always titled so, never "Select Provider"): Enable Multi-Provider Feed toggle, type chips, single grid with counts + Tune, two-pane Advanced mixer with + add / arrows / drag / expanders / remove, Save & Close; Search keeps the Select Provider box only
- Resume pill never truncates again: label shrinks adaptively with no ellipsis, so even Episode 2774848 shows in full
- Phone UI untouched

## 0.11.95 (continuous build only)

### Fixed (batch: provider box + feed mixer ported one-to-one from the reference client)
- Both TV dialogs deleted and rewritten from the reference source (ProviderSelectionDialog + HomeManagementDialog): 65%-width Select box with title/subtitle + All Plugins (Global) pill, full-width filter, adaptive provider cards (icon + name + repo tag + "types ÃÂ¢ÃÂÃÂ¢ domain" subtitle, purple pick), tap picks and closes ÃÂ¢ÃÂÃÂ the same box in Home and Search
- Manage Home Screen Feed is now the reference mixer: Enable Multi-Provider Feed switch, Movies/Series/Anime/Docs/Live chips, single grid with catalog counts + Tune button, two-pane Advanced mixer (+ add, drag grip, up/down reorder, expandable per-catalog switches, remove), Back + Save & Close; the Tune sub-screen edits catalogs with switches, arrows and Reset Order
- Catalog toggles/reorder persist per provider and the Home feed honors them (skipped catalogs never load, custom order curates rows); the mixer opens from the TV header's Manage entry ÃÂ¢ÃÂÃÂ Search keeps the box only
- Phone UI untouched

## 0.11.94 (continuous build only)

### Fixed (batch: TV provider box rebuilt one-to-one, Search TV box-only, phone hold-to-multi)
- TV Select Provider rebuilt from the reference: duplicate names carry the repo tag ("(repo)") instead of a raw id suffix, so cards show full names; the same exact box serves Home and Search
- Search tab on TV is the provider box only: the Manage feed entry is gone there; the mixer lives in Home
- Phone provider cards answer the half-second hold again: touch hold ticks the multi-pick (TV remote hold unchanged), tap still picks and closes ÃÂ¢ÃÂÃÂ the hold only ever lived in the remote key path before, so held rows did nothing on phones

## 0.11.93 (continuous build only)

### Fixed (batch: true instant download-all servers, one-to-one reference provider boxes, restored TV search provider control, boxed phone filters, rotating phone detail art)
- Download-all shows servers instantly: the server list opens on the first downloadable server and appends every new server live while the sweep keeps searching behind it. A stuck provider never gates later servers; rows stay clickable during the search, and tapping a server starts destination/quality/audio/queue from the already-found server instead of re-running the whole lookup
- Select Provider is one reference dialog in Home and Search on TV: title plus subtitle in full, All Plugins (Global) pill, full-width filter, fixed two-column provider cards; Manage Home Screen Feed stays the same reference two-pane mixer in both places
- TV Search has its provider control back: a visible provider selector plus Manage feed above the results, opening the same exact dialogs as Home instead of only showing an ÃÂ¢ÃÂÃÂAll providersÃÂ¢ÃÂÃÂ subtitle
- Phone search filters are compact boxed selectors: Provider, Type, Year and Genre pills each open their own selection box (years/genres searchable multi-pick with Clear), instead of dumping every option as horizontal pills
- Phone detail header rotates through the same plural TMDB backdrops as TV, changing every 2 seconds; the loading card still uses the settled first image

## 0.11.92 (continuous build only)

### Fixed (batch: the sweep never gates, download-all waits, one-line filters, TV box guaranteed wide)
- Server lists stream live on EVERY path: a stuck provider never gates the list ÃÂ¢ÃÂÃÂ loaded servers render the instant they land and the stuck one keeps searching in the background. The episode-switch slow path appends progressively like the fast path instead of holding a spinner for 90s
- Download-all waits like playback: the batch lookup harvests each pass's own progressive feed under a total 100s budget across 3 passes instead of reporting nothing after one cut-off 30s pass, and every pass logs its result so the next failure explains itself in Settings ÃÂ¢ÃÂÃÂ Logs
- Phone search filters are ONE slim row: provider pill + kind + years + genres as small wrap-content pills in a single sideways scroller ÃÂ¢ÃÂÃÂ full names always fit, nothing truncates, nothing collapses, results get the room. TV keeps its own provider + search box screen
- TV Select Provider box is structurally exact now: width anchored to the screen (never the window) with a fixed 2-column card grid, so it can never render narrow single-column with a truncated title again
- Titles shrink to fit instead of cutting: manga/novel poster names and phone search result names auto-size down so the full name shows (Reading/Completed sits ABOVE the manga/novel title on the detail page, outside the reader, so progress reads at a glance)
- Sources pill can never clip again (measured with the pill's own paint after its size is set), the chooser header is compact, and the last row converges above the footer once it is measured

## 0.11.91 (continuous build only)

### Changed (batch: exact phone provider box, grouped phone search, TV search manage-feed fix)
- Phone provider box is now the exact reference dialog like TV: wide card with title + All Plugins (Global) pill, full-width filter, engine chips, then providers SIDE BY SIDE in a grid of icon+name+type cards (duplicate names carry their repo tag), purple when picked. Tap picks and closes, hold ticks into multi-select, Done saves; pins and the pack caret live on the cards, folders/catalogues/trackers stay full-width above the grid, and Manage feed opens the same feed mixer TV uses
- Phone search groups hits by provider: each source is one shelf with a big name + tiny "engine ÃÂÃÂ· repo" tag + a sideways row of its posters, and "See all (N)" opens that provider's own vertical grid with a back row. TV keeps its single reference grid untouched. The scope button is one compact line that always fits, and TV's Manage entry now opens the multi-select provider dialog instead of the personal-catalogue folder
- Manga reading progress: chapters track started/finished automatically (marked at the end page) and manga shows Reading/Completed, so finished and in-progress reads are visible at a glance
- Backup repair: extensions whose files went missing reinstall from their repo URL, with a repair-all pass that names the ones it could not reach at the end
- Download-all asks This extension vs All extensions after the episode pick and unions servers across every picked episode like playback does, instead of the current-provider-only search
- Player server screen stays readable over bright art (shadowed text), the last row scrolls clear of the footer, source filter pills narrow rows by origin, and the header is compact on phones

## 0.11.90 (continuous build only)

### Changed (batch: exact server screen, exact provider box, exact manage feed, full download-all, resume fit)
- Player server screen is now the exact reference sheet on phone, TV and landscape: full-bleed title art, title wordmark, episode pill (duplicate names dropped, so no more "Episode 2 ÃÂ¢ÃÂÃÂ¢ Episode 2"), live "Found N sources" + SOURCES pill (uncapped width, never clipped at the edge), progress line, then glass READY rows directly over the art with no dark box ÃÂ¢ÃÂÃÂ each row a 54dp quality badge (or SRC), name + meta badges, READY (PLAYING on the active server), download / open-in-browser / play buttons. No engine chips and no section headings; the list is one flat origin-first result list. Skip Loading plays the best server found so far (says so when empty); Cancel abandons without fallback. The start chooser opens in landscape on phones
- TV Select Provider is now the exact reference box in Home and Search: Adaptive grid, 12dp horizontal cards with 28dp icon, 13sp name with duplicate-repo tag, "Types ÃÂ¢ÃÂÃÂ¢ domain" subtitle, purple selected container + border, title + All Plugins (Global) pill + full-width filter
- TV Manage feed is now the exact reference dialog: "Enable Multi-Provider Feed" switch, Movies/Series/Anime/Docs/Live type chips, single-provider grid when off (tap picks and closes), Active/Available two-pane mixer when on (reorder with arrows, add/remove) with Save & Close
- Download-all fixed end to end: every picked episode gets its own task id (a blank provider episode id used to collapse the batch onto one id, so only a single download survived); each episode lookup retries on failure and failures are named in the final toast instead of silently dropped; the queued count is success-gated. After the server pick and destination comes quality, then the new audio question (Original/English/Hindi/ÃÂ¢ÃÂÃÂ¦ from the same server, per-episode fallback to each playlist's own default); a picked 1080p auto-shifts to the nearest variant an episode actually carries. The single download flow asks quality then audio the same way
- Resume pill label takes the room the icon leaves and steps down further, so even "Resume E2693" fits on one line

## 0.11.89 (continuous build only)

### Changed (batch: TMDB phone header, reference server screen, wide provider card)
- Phone detail header now paints the plural TMDB (/images) backdrop art ÃÂ¢ÃÂÃÂ the same list TV's banner rotates ÃÂ¢ÃÂÃÂ instead of provider art; single backdrop_path is often null while /images has art. Dead art falls back to the normal hero, never black. Same image feeds the loading card and the Play intent (serverArt/bannerBackdrop), so the player cover and server screen match the header
- Player server screen rebuilt to the reference: full-bleed title art with readable gradient scrim (was blacked out), title wordmark (or uppercase title), episode pill (S1:E + name), live "Found N sources" + SOURCES pill, progress line while searching, glass server rows unchanged (chips kept), Skip Loading + Cancel footer ÃÂ¢ÃÂÃÂ phone and TV. Cancel abandons without fallback play; Skip plays the best server found
- TV Select Provider is now the wide reference card (92% width, max 960dp): title + All Plugins (Global) pill on one line with no truncation, full-width filter, 2-column grid showing ~4 rows. Same dialog in Home and Search; tap = pick + close, hold = multi, Close saves

## 0.11.88 (continuous build only)

### Changed (batch: big TV provider card, phone art, unstuck downloads+servers, art server screen)
- TV provider box is now the big reference card in BOTH search and home: title + All Plugins (Global) pill, subtitle, full-width filter, 2-column provider grid showing ~4 at once, tap = pick and close, hold = multi, Close saves; search keeps its own collections as full-width cards on top
- Phone detail prefetches the title's artwork on open (TMDB first, AniList/Bangumi for anime) and retries stale misses, like TV ÃÂ¢ÃÂÃÂ headers and the loading card stop sitting on black when the provider ships no art; the loading card also prefers the looked-up art now
- Download-all can never wedge again: the cross-extension fallback has a 30s ceiling per episode, the "Finding servers" phase always has a Cancel (in-dialog + dialog dismiss), cancellation clears the busy flag and progress line (the stuck greyed-out dialogs), and the queueing pass resets its flag even if the screen goes away ÃÂ¢ÃÂÃÂ so all picked episodes queue, not just the first
- TV always opens the server list on play (toggle on by default); the player's server screen paints the title's TMDB/AniList/Bangumi backdrop full-bleed behind its glass rows on both TV and phone, keeping the All/engine chips and live-growing list

## 0.11.87 (continuous build only)

### Changed (TV batch: cards, search, repos, rail, adaptive type, anime honesty ÃÂ¢ÃÂÃÂ phone UI untouched)
- TV episode cards are true 16:9 and fall back to TMDB's own episode title/overview whenever the provider shipped none, so cards stop reading "Episode 12" + "No description available"
- TV search is provider selection + the search box only: recent searches and the kind/year/genre chip strips are hidden, and the provider button opens a reference-style Select Provider dialog (title, subtitle, All Plugins (Global), filter field, tap = pick one, hold = multi-select with Done)
- Extension repo-folder lists (per-engine folders, group page, all-repos page) pair RepoCards 2-per-row on TV like the repo plugin grids; plugin cards themselves were already the reference boxes
- Anime/donghua honesty port: AniList ÃÂ¢ÃÂÃÂ Bangumi now wins outright for anime candidates TMDB mistranslates (artwork, overview, banner/cover, episode stills off, TMDB shelves/logos off, ratings = the AniList score only), with the animation-genre gate so titles TMDB itself files as Animation keep the normal path ÃÂ¢ÃÂÃÂ a Hollywood "Big Brother" can never overwrite the donghua again
- The nav rail expands to its full labelled panel while the D-pad sits on it and collapses to the icon strip when focus leaves (overlaying the content, like the reference)
- Adaptive TV type: rail, hero, detail and episode text sizes ride the viewport width (1.0 on a 1080p panel, smaller on dense sticks, larger on 4K); episode card widths fold the same scale in

## 0.11.86 (continuous build only)

### Fixed (TV detail + home art, desktop parity ÃÂ¢ÃÂÃÂ phone UI untouched)
- TV detail banner is now the desktop rule: the title's own TMDB backdrops rotate behind the whole page (full resolution, crossfading every 9s) and every section scrolls over that one image ÃÂ¢ÃÂÃÂ the hero no longer paints a second copy, and provider art only fills in when TMDB has nothing, never flashing first
- One Play/Resume row per TV detail page (was showing the same row twice); TMDB stills now win on every TV episode card with the position fallback for absolute-numbered donghua seasons, and the show-art fallback paints sharp instead of a blurred copy of the banner
- TV home hero paints TMDB backdrops sharp (full file, top-anchored) instead of the blurred fill; stale artwork misses now re-resolve on open so healed titles pick up their TMDB art by itself

## 0.11.85 (continuous build only)

### Changed (TV layout one-to-one with the desktop client ÃÂ¢ÃÂÃÂ phone UI untouched)
- TV accent is the reference purple everywhere (was the phone's gold setting); navy triple background + divider tokens across the TV surfaces
- TV detail sections rebuilt to the reference: cast/characters rail with View All dialog grid, trailer rail with count header and OFFICIAL/type cards, Show Details two-column block with studio/network logo rows, Screenshots mosaic with count pill, Related/Similar shelves with chevron headers, hero with wordmark-or-title plus Watch Now
- Every home shelf wears the reference header (bold title, purple View All pill, scroll chevrons) with the provider line kept underneath; Continue Watching adds Clear History on TV; extension repo pages and search results render the reference 2-per-row boxes (icon, name + flag, version ÃÂ¢ÃÂÃÂ¢ repo, description, type chips, Install/Installed/Uninstall)
- TMDB title resolution now tries every known name of a title (display + original), so non-Nuvio sources land their TMDB hero/detail art more often

## 0.11.84 (continuous build only)

### Changed (TV layout rebuilt toward the desktop client ÃÂ¢ÃÂÃÂ phone UI untouched)
- TV detail is now the reference client's header: aspect-safe backdrop (TMDB 16:9 art sharp with the triple gradient; poster-only titles fill blurred, never stretched), title ÃÂ¢ÃÂÃÂ year/type/runtime ÃÂ¢ÃÂÃÂ branded ratings + genres ÃÂ¢ÃÂÃÂ plot ÃÂ¢ÃÂÃÂ actions, a Season N ÃÂ¢ÃÂÃÂ¢ Episodes header with sort/list actions, and ÃÂ¢ÃÂÃÂ for series ÃÂ¢ÃÂÃÂ episode cards with stills, S/E codes, ratings, progress and watched checks in every view mode
- New TV Screenshots strip from TMDB backdrops; cast, trailers, collection and Related/Similar rows unchanged and still shared
- TV shelves and the home hero paint posters sharp only when genuinely wide and blur-fill otherwise, so portrait art stops cropping mid-face; home hero keeps its rotation, dots and prefetch

## 0.11.83 (continuous build only)

### Fixed
- Download-all now always shows the server picker when ANY selected episode has a downloadable server: every picked episode is asked (not just the first) and the picker opens on the union, with a live "Finding servers (i/N)ÃÂ¢ÃÂÃÂ¦" line and a Cancel that truly stops a stale search from popping the picker later. Queued episodes land in Downloads as before, where pause/resume/delete already live and the service starts each in turn.
- Detail/hero backdrops prefer high-quality TMDB art over low-res provider thumbs on phones and TV alike (the stretched donghua backgrounds).

### Added (TV layout only, except the backdrop fix above)
- Whole TV interface repainted in the desktop-client language, every corner: rail, headers, hero, shelves, cards, detail hero/episodes/dialogs, search field, settings cards/rows, extension repo rows, library cards, downloads rows, IPTV/My Stuff pills, choice dialogs, genre chips, empty states, skeletons ÃÂ¢ÃÂÃÂ true-black surfaces, 8dp/12dp corners, hairline edges, white/muted text, accent selections.

## 0.11.82 (continuous build only)

### Added (TV UI only ÃÂ¢ÃÂÃÂ phone UI untouched)
- Television wears the desktop client's visual language: true-black AMOLED surfaces, 8dp corners, accent focus ring + scale on every poster card (focus is hover on a TV), thin accent bar on the rail's current tab, hero art crossfade between titles
- Same language on the rest of TV chrome: home header pills, provider/feed/profile dialogs and every tab header paint from the same black/8dp/accent tokens
- TMDB art first on TV: detail backdrops/heroes always prefer high-quality TMDB images (lookups start the moment a title opens), episode shelves fill blank thumbnails with TMDB stills, home hero prefetches TMDB backdrops

### Fixed
- Tapping a download-all quality queued the whole batch twice (Highest + the pick): the quality sheet now queues exactly once

## 0.11.81 (continuous build only)

### Added
- Download-all asks the same questions a single-episode download asks: after the destination it reads the picked server's qualities once and asks "Choose quality" once (Highest + the server's variants, like the player's own menu) ÃÂ¢ÃÂÃÂ the answer rides on every episode. Backing out of the quality sheet keeps Highest so the batch still runs

## 0.11.80 (continuous build only)

### Added
- Download-all asks the destination once after the server pick ÃÂ¢ÃÂÃÂ In Hikari or Phone storage, the same two the player's Download button offers ÃÂ¢ÃÂÃÂ and every episode queues there

### Fixed
- Blocking "Preparing downloads" box sitting on screen, undismissable, while a batch queued (screenshot-proven, app unusable until every episode resolved): queueing runs in the background with a toast at the start and the end ÃÂ¢ÃÂÃÂ each episode lands in the Downloads section the moment it queues, where pause / resume / delete already live

## 0.11.79 (continuous build only)

### Fixed
- Resume button showing "Resu..." and repo Add button showing "Add Repos..." (screenshot-proven): only the label text shrinks ÃÂ¢ÃÂÃÂ the pills keep their exact size ÃÂ¢ÃÂÃÂ and adaptively, so even "Resume E2650" steps down and fits instead of cutting off. The phone Play button and both dialog pills also give the label more of the pill via tighter inner padding

## 0.11.78 (continuous build only)

### Fixed
- Episode watch pill hugging the download-icon side (screenshot-proven): it is centred under the play + download pair now, equal space on both sides
- Repo-add URL field showing a collapsed "https://ÃÂ¢ÃÂÃÂ¦/repo.json" stub with dot-dot-dot (screenshot-proven): the placeholder shows the full example URL for the kind being added, and the field wraps up to five lines so a long pasted URL shows in full instead of collapsing

## 0.11.77 (continuous build only)

### Added
- Automatic watch tracking: playing anything for even a second marks it Watching, and watching it through to the last ~5 minutes (the credits nobody sits through) marks it Watched ÃÂ¢ÃÂÃÂ per episode for series, same rule for movies. One shared rule (WatchProgress) drives the player writes, the Resume button, the Watching/Watched chips, the Continue Watching shelf and the tracker push, so marks and real plays can never disagree
- Each episode row now shows its own small Watched / Watching pill under the play + download buttons; untouched episodes show nothing

### Fixed
- Resume button ("Resume E1") wrapping onto two lines and coming out taller than the Download / Library buttons beside it (screenshot-proven): the label is strictly one line with ellipsis now, on both the phone row and the TV hero, so all three buttons share one height
- Cheap-looking repo-add box (screenshot-proven): the add dialog is restyled like the reference ÃÂ¢ÃÂÃÂ centred title, engine tile with icon + name, REPOSITORY URL caption, rounded URL field, and twin Cancel / Add Repository pills at equal weight and one height. It is the one shared dialog, so every repo kind (CloudStream, Hikari, Nuvio, SkyStream, Aniyomi, Vega, Zangetsu, LNReader, Sora, Anymex, Kotatsu) gets the new look

## 0.11.76 (continuous build only)

### Fixed
- Player closing when returning from the background with PiP off (screenshot-proven: Home for one second, back to Hikari, player gone, detail screen showing): MainActivity was singleTask, and reusing the task for a singleTask root clears every activity above it ÃÂ¢ÃÂÃÂ it is singleTop now, so the task comes forward intact and the player resumes. Download/work notification taps carry CLEAR_TOP|SINGLE_TOP so they still reach the existing window instead of stacking a second one. PiP auto-enter is also gated on the OS actually allowing PiP (feature + app-ops check, re-asserted every resume): with PiP turned off, Home no longer fires a doomed auto-enter whose dismiss check finished the player behind the user's back
- IPTV tab now reads like My Stuff: three swipeable pages (IPTV | Tor | Network stream) under a pill strip, with the strip and pager sharing one state in both directions (TV draws the section directly, pills only). Each page has its own header counts, its own tile-shape button with its own remembered shape, its own scroll position, and its own + button opening the add dialog preset to that kind (playlist link/file, torrent magnet/URL/hash, direct stream link). The dialog title follows the preset too

## 0.11.75 (continuous build only)

### Fixed
- Episode cards showing the play + download buttons riding high above the episode text (screenshot-proven): the card row aligned to the top ÃÂ¢ÃÂÃÂ the whole row is vertically centred now, so the buttons sit in the middle of the box
- Sources sheet opening onto a blank box while servers are still being searched (screenshot-proven: empty list over the searching footer): the empty-list fast path skipped the loading placeholder on the very first paint, so nothing was ever added ÃÂ¢ÃÂÃÂ an empty search now always shows "Please wait ÃÂ¢ÃÂÃÂ servers are loadingÃÂ¢ÃÂÃÂ¦" (naming the provider when one is searched first, plus "servers appear here the moment the first one is found"), which hides itself the moment the first server lands. The detail screen's searching state shows the same wait message
- Cold-start crash after an extension's settings screen outlived its code (crash-log-proven on 0.11.33: `Unable to instantiate fragment com.cncverse.M3UPlaylistPlayer.Settings` on every launch): the saved fragment back-stack is dropped before the FragmentManager restores it ÃÂ¢ÃÂÃÂ fragments here are only plugin dialogs/sheets, so nothing of the app is lost and a stale save can never kill launch again

## 0.11.74 (continuous build only)

### Fixed
- Kotatsu repo rows keeping the Install button after installing (screenshot-proven on fork-video rows): the installed set only knew `kotatsu://` URLs, so `forkvideo://` rows never matched ÃÂ¢ÃÂÃÂ all three fork URL shapes are identities now, and the button flips to Uninstall
- Fork video rows answering "no playable sources" (log-proven on 91Pinse: details/chapters failing with "no scheme was found"): parser domains are bare hosts, and the bridge built schemeless URLs from them ÃÂ¢ÃÂÃÂ every fork URL is now rooted on `https://` (or the domain's own scheme), manga page images are absolutized too, and video streams carry each page's own request headers (Referer/cookies/UA, the same headers Kotatsu's reader sends per image) over the parser-level fallback

## 0.11.73 (continuous build only)

### Added
- Kotatsu third-party repo entries now install and run instead of refusing as "not bundled": kototoro (skepsun) manga/novel sources install as `manga|forksk|` rows and its VIDEO/HENTAI_VIDEO sources as `forkvideo|skepsun|` rows (their playback pages are the video urls), while hany18h manga/novel sources install as `manga|forkhany|` rows and its ANIME sources as `forkvideo|hany18h|` rows (chapters resolve via `getVideoStreams`). Novel rows read chapter text; installed rows keep the repo entry's own icon with a site-favicon fallback; uninstall/status/gear/stall-recovery cover all three row shapes. all 39 hany18h repo entries resolve (Lavatoons ships inside a file upstream misnamed ThunderScans)

## 0.11.72 (continuous build only)

### Fixed
- Kotatsu repos ignoring the pasted link (screenshot-proven: kototoro / hany18h links each showing the same 882 bundled sources): adding a repo now fetches the link ÃÂ¢ÃÂÃÂ a Kotatsu `{"sites": [...]}` parser list (the shape those community repos publish) ÃÂ¢ÃÂÃÂ and opening the repo lists THAT repo's own entries with their own icons, while only the "kotatsu" shorthand (and the upstream page) keeps the bundled index. Entries matching a bundled parser install exactly like official ones; entries shipping their own fork-only parser code are still listed but say "not bundled", and their Install refuses honestly instead of creating a row that could never run. An Aniyomi/Mihon index pasted into the Kotatsu box is redirected to the Aniyomi flow instead of misreading
- Kotatsu wiring gaps vs the other engines: the gear on a Kotatsu row opens the honest "Kotatsu source" info dialog (was an empty settings screen), and stall recovery now evicts the wedged parser/bridge instance instead of a file that was never there

## 0.11.71 (continuous build only)

### Added
- Kotatsu folder reads like every other engine's now (Extensions ÃÂ¢ÃÂÃÂ Kotatsu repos): a repo card for the official parser index (seeded once, deletable) plus an "Add Kotatsu repo" button ÃÂ¢ÃÂÃÂ paste a link (or the "kotatsu" short name) and it files as a repo, opening it lists every bundled source with search and per-source Install/Uninstall. "Install all" is refused on Kotatsu repos (installing ~1200 rows at once is the flood 0.11.69 did and 0.11.70 pruned)

### Fixed
- Trakt shelves showing titles with blank clapperboard posters: the library asked Trakt with bare extended=full, which strips the images object ÃÂ¢ÃÂÃÂ all endpoints now ask extended=full,images, the sharpest served poster size wins (full ÃÂ¢ÃÂÃÂ medium ÃÂ¢ÃÂÃÂ thumb), and rows Trakt still leaves imageless get their poster from TMDB by exact id (never a title search)
- Trakt library taking ~6s to draw (log-proven: eight endpoints walked one-by-one on a single worker): the same requests now run in one concurrent wave
- Some extensions taking forever to load a catalogue: a hung site never failed, so the catalogue screen spun with it ÃÂ¢ÃÂÃÂ every catalogue page read now has a 20s ceiling (timed-out hosts fall back to the last good/disk answer with a log line, no pointless re-ask), and the manga engine's own catalogue/search/chapter calls are bounded at 30s (WebView warm-up at 15s) with the honest "the site took too long" reason in the empty state instead of a block warning

## 0.11.70 (continuous build only)

### Added
- Kotatsu repos folder (Extensions ÃÂ¢ÃÂÃÂ Add a source ÃÂ¢ÃÂÃÂ Kotatsu repos): every bundled Kotatsu parser (the official kotatsu-parsers extraction code) listed with search and per-source Install/Uninstall, riding the normal manga pipeline (catalogue, search, detail, chapters, reader) once installed

### Fixed
- Trakt catalogue still empty while sync history lands (log-proven: six endpoints all silent, shelves=0 with no reason): the library now also reads the recent-history and favorites endpoints, falls back to Trakt's own "me" alias when the stored username is stale, resolves season/episode list rows to their show, keeps id-less rows as virtual tracker rows even when Trakt sent no ids object at all, and always logs every endpoint's HTTP code plus raw-vs-kept counts ÃÂ¢ÃÂÃÂ an empty account now says which endpoints were empty vs failed instead of silence
- Zangetsu titles still answering "no playable links resolved" (log-proven on Evil Dead Burn: 12 harvested links re-asked packed, zero resolved): the runtime never kept cookies, so every LinkPress gate POST looked like a fresh visitor and the gate re-issued forever ÃÂ¢ÃÂÃÂ the Zangetsu client now keeps a session cookie jar exactly like the reference app, and the UHD Movies bypass walks every landing form behind the gate in turn until a ticket or driveseed page appears (v1-patched installs upgrade to v2 in place)
- Manga tab lagging/crashing under 1200+ auto-seeded Kotatsu rows (log-proven: 1502 installed providers, megabyte scroll keys): the auto-seed is gone ÃÂ¢ÃÂÃÂ existing installs get the seeded rows pruned once (sources installed afterwards from the folder are never swept), and nothing auto-installs again
- Catalogue pages crying "verify in the WebView" when the site is simply down (log-proven: MangaRead.co HTTP 521 ÃÂ¢ÃÂÃÂ Verify prompt): the Verify button, header globe and Cloudflare wording now appear only when the failure actually looks like a bot wall (403/429/503/Cloudflare) ÃÂ¢ÃÂÃÂ dead sites say they are down with the engine's real reason underneath, and empty lists no longer suggest a browser pass

## 0.11.69 (continuous build only)

### Added
- Kotatsu manga sources, running the official kotatsu-parsers library (the exact extraction code the Kotatsu app runs): 1200+ manga/manhwa/manhua/comics/novel sources seed as their own providers (16 reliable English libraries on, the rest installed-but-off and one toggle away), with Popular/Latest catalogues, search, details, chapters and pages all flowing through the existing manga tab and reader. Kotatsu parsers are manga-family only, so anime and movies keep riding the anime/video engines that already cover them

### Fixed
- UHD Movies showing zero servers while 4K HDHub played (log-proven "no playable links resolved" on Bad Apples / Spider-Man): the site moved its download buttons to a new shortener gate the installed script predates ÃÂ¢ÃÂÃÂ the installed file is patched in place on first use (gate bypass + selector update, skipped with a log line once upstream moves), and empty packed answers now re-harvest the page and re-ask before giving up
- Trakt catalogue empty while sync history landed on the service: anime/donghua entries carrying neither a TMDB nor an IMDb id were dropped in parsing, and bare media objects were rejected ÃÂ¢ÃÂÃÂ both are kept as virtual tracker rows now, with per-endpoint raw-vs-kept counts in the log so the next export proves it
- Tracker sync searching the literal word "null" (junk candidates on every title): org.json renders JSON null as the string "null" and it slipped into alias/search queries ÃÂ¢ÃÂÃÂ filtered everywhere
- Simkl library 401s now say to reconnect instead of a bare HTTP code

## 0.11.68 (continuous build only)

### Fixed
- Zangetsu movies listing but never playing ("no download links" on 4K HDHub/UHD Movies/HDHub4u/VegaMovies): a movie tap carried no episode so the bare detail URL hit the provider's pack unpacker and died instantly ÃÂ¢ÃÂÃÂ taps now resolve the packed single-episode id first, and when the page's hub links drifted past the installed script's selectors the app harvests them itself (fresh shortener domains included) and re-asks packed, then falls back to direct files before giving up
- Zangetsu TMDB enrichment 401s (episode names/stills/plots missing on hub providers): the reference app attaches its TMDB key to every api.themoviedb.org call and the bridge didn't ÃÂ¢ÃÂÃÂ the key (yours when Settings holds one, else built-in) is now attached
- JSON playlist links (raw .json channel lists, encrypted TERAPLAY_ENC: Livetv/terabox lists, playlist configs): the IPTV tab now reads them like M3U ÃÂ¢ÃÂÃÂ groups as catalogues, ClearKey DRM + cookies honored, Terabox shares resolved at play, embed pages played via the embed engine, Stremio manifest.json links routed to Extensions ÃÂ¢ÃÂÃÂ Add Stremio with a message, TMDB-key configs saved to Settings
- Episode rows with the play triangle floating above the download icon: both are one centered row of equal 44dp buttons now
- Home back still parking above/below the folder tile: restores no longer seed a high index into a half-loaded list (the clamp-to-end jump), wait for the saved shelf row to actually exist before landing, and short layout settles re-anchor instead of standing the follow down
- Tracker picks on Home still blank with no reason: connected-but-empty libraries now say so in the empty state and the log (shelf counts logged per load), and the no-rows line carries the reason

### Fixed
- Zangetsu titles opening but never playing ("no playable server") and most providers listing nothing: the bridge missed three host globals the providers expect (htmlText, absUrl, base64ToBytes) so detail/episodes threw and play fell back to a bare slug the provider rejects ÃÂ¢ÃÂÃÂ all three are now injected, and failing fetches plus provider errors are logged under Zangetsu/Tracker tags so the next log names any block
- Tracker picks on Home silently empty (Trakt): the failure reason is now logged and shown in the empty state instead of a blank "Couldn't load", and Trakt endpoint errors are logged per call

## 0.11.66 (continuous build only)

### Fixed
- Back landing below the tile you tapped (Japan/Netflix folders from Home: late shelves arriving above misread as you scrolling, so the follow stood down early): the follow now tells feed insertions apart from your scroll and only stands down when you move
- Tracker libraries showing nothing (Trakt only read the watchlist and swallowed expired logins; MAL read the title as an object so every row said Untitled; Shikimori dropped all posters and only read the first 50 per shelf): Trakt now reads watchlist plus history, collection and your lists with expired-login errors surfaced, MAL titles/posters fixed, Shikimori posters fixed with full paging, Kitsu/MAL/Shikimori/Trakt 401s now say reconnect instead of empty
- Zangetsu repos adding with no sources inside (CloudStream folder said no plugin for Spyou/zangetsu-providers index.json): Zangetsu is now a full source type ÃÂ¢ÃÂÃÂ its own Extensions folder, repo add by URL or short name, per-source install/update/uninstall, catalogue/search/detail/episodes/streams through its JS runtime

## 0.11.65 (continuous build only)

### Fixed
- Shelf rows still resetting for cinema-style posters (the log showed every vertical restore landing while the rows visibly jumped: cinema rows used a title-only slot with no poster anchor, so the sideways scroll died on every visit): cinema rows now hold the same per-page poster-anchored slot as normal rows

## 0.11.64 (continuous build only)

### Fixed
- Home feed drifting off right after landing (log-proven: restore hit its row, then late shelves inserted above it and pushed it off ÃÂ¢ÃÂÃÂ open Netflix folder, back, wrong rows): the restore now follows its row for 15s while late shelves stream in, and stands down the moment you scroll

## 0.11.63 (continuous build only)

### Fixed
- Home feed coming back above where you were (Japan row gone, scroll down to find it): the feed saved only the row number while its shelves reload in arrival order with shimmer placeholders coming and going ÃÂ¢ÃÂÃÂ it now remembers the exact shelf row and lands on that row wherever it sits

## 0.11.62 (continuous build only)

### Fixed
- Back still resetting the poster rows (Japan folder and every shelf: scroll right along a row, open a title, come back at the row's start ÃÂ¢ÃÂÃÂ the log proved the pages held while the rows had no keeper at all): every shelf row now holds its own horizontal spot per page (folder rows, Home rows, anchored to the exact poster), and the Scroll log now says "drop (left at top)" instead of a misleading save when a page is left at its top

## 0.11.61 (continuous build only)

### Fixed
- Back still landing up/down somewhere else (Japan folder, movie/series catalogues, main catalogue): the keeper saved only the row number, so rows arriving in a different order parked you on the wrong content, deep catalogue spots stalled (more pages only load at the bottom) and then jumped to the very end after 10s ÃÂ¢ÃÂÃÂ it now remembers the exact item at the top and lands on THAT item wherever it sits, pulls more pages itself while the saved cell is not loaded yet, opens at the saved spot instead of flashing the top first, and never jumps to the end on a miss; every save/load/restore is also in Settings ÃÂ¢ÃÂÃÂ Logs under the Scroll tag so the next log export proves it

## 0.11.60 (continuous build only)

### Fixed
- Every page forgetting where you were: Back from anything (Japan folder, a title, a download link, a settings sub-folder) dumped you somewhere else and you had to scroll back ÃÂ¢ÃÂÃÂ one shared ScrollKeeper now holds every page-level list, grid and column (Home feed, catalogues, folders, detail, search, library, history, downloads, manga, Telegram chats/channels, extensions, IPTV, collections, calendar, stats, settings pages, TV shelves), each in its own slot per content, waiting for the real rows before landing and standing down if you grab the list first

## 0.11.59 (continuous build only)

### Fixed
- Server list waiting 40-50s then dumping everything at once (log-proven on LOST: origin answered in 37s): Stremio spellings are now asked in ONE concurrent wave with 10s per URL instead of sequential batches on 20s/30s timeouts, each answer merges the moment it lands and publishes live while slower ones fly, empty answers re-ask on a short 10s budget instead of a second full 45s, and the player's fresh-lookup rescue fires after 5s of silence instead of 45s ÃÂ¢ÃÂÃÂ one stuck server never holds the ones behind it
- Tapped download links (Filester et al) dying on a bare "Blocked redirect" toast with no choice: a user-tapped foreign link now asks Allow once / Always allow / Block always / Cancel inline (automatic redirects keep the silent block), and the popup question was rebuilt as real buttons after its options rendered invisible on some themes
- Blocked ad site popping again while a "Close Ad" overlay sits over the page: "Close Ad"-style interstitial overlays are now hidden like any other ad box (overlay ancestor goes, video never touched), alongside the new link Block-always which writes the same two Settings lists "Block this ad site" uses

## 0.11.58 (continuous build only)

### Fixed
- WebView ad overlay surviving the blockers (the "1 MESSAGE FROM: CINDY" card on bunkr.cr): chat-bait overlays are now hidden like any other ad box (fixed cards matching dating/chat-bait wording, video never touched), the ÃÂ¢ÃÂÃÂ¯ menu carries "Block this ad site" for the ad host behind the last popup/blocked redirect (adds it to the blocklist AND the popup block-always list, reverts in Settings), and the popup question is now Allow once / Always allow / Block always / Cancel ÃÂ¢ÃÂÃÂ both popup lists live in Settings ÃÂ¢ÃÂÃÂ Privacy & Browsing ÃÂ¢ÃÂÃÂ WebView safety with one-tap revert
- Server list holding one extension's 15 servers until all finished (15-20s of nothing, then everything at once): a running extraction now publishes each server the moment it resolves, so server 2 prints in a second and server 3 right after ÃÂ¢ÃÂÃÂ plus the search names the extension it is asking ("Searching PenguPlayÃÂ¢ÃÂÃÂ¦") on the player cover and the sheet instead of a nameless line
- Search tab needing a second tap on the bar: opening Search now puts the cursor in the bar and raises the keyboard at once (phones only, one-shot ÃÂ¢ÃÂÃÂ results never steal focus back)

## 0.11.57 (continuous build only)

### Fixed
- AniList login showing `unsupported_grant_type` JSON instead of the login page: AniList's server killed the old implicit login, so sign-in now uses the authorization-code flow (code ÃÂ¢ÃÂÃÂ token exchange, secret required ÃÂ¢ÃÂÃÂ paste the id AND secret from AniList's developer page until the app's own secret is embedded)
- WebView ads surviving the host blocklists: URL-pattern blocking (uBlock-style rules for popunders, redirect gates and same-host ad scripts) now runs on every request next to the hosts check, ad popups are dropped without even asking, and the ÃÂ¢ÃÂÃÂ¯ menu carries a per-site allow/block switch that bites instantly
- Same title, same extension, "0 servers / still searching / re-extracting" forever (log-proven on LOST: origin answered in 37s, HdHub never): Stremio id-spellings are now asked in parallel instead of one-by-one, a repo silent twice in a row sits out 30 minutes instead of holding "still searching" open, and re-extraction asks the title's own provider alone first so fresh links land in seconds
- Manga "Couldn't load page" needing manual Retry taps: a failed page now retries itself up to 10 times with a growing pause (stops early the moment it loads), the Retry button stays for after that and always works

## 0.11.56 (continuous build only)

### Fixed
- Tracker "Open in browser" / "Open developer page" / "Open confirmation page" dead (log-proven, convict=Guava frame): our own browser launches are now stamped trusted at the launch site instead of inferred from the stack, and library packages are never convicted ÃÂ¢ÃÂÃÂ unstamped background plugin fires are still blocked exactly as before
- Same lookup sometimes missing servers the addon has (VidLink present once, gone the next): Stremio id-spelling walk returned the first spelling that answered ÃÂ¢ÃÂÃÂ it now merges every spelling's rows into one union, so the full set shows whatever order they answer in
- Telegram high-quality buffering on fast links: TDLib run-ahead window 24ÃÂ¢ÃÂÃÂ64 MiB (disk, not heap), so dips cost banked seconds instead of a spinner; priority was already max, player buffers untouched

## 0.11.55 (continuous build only)

### Fixed
- Telegram videos + webview sites unclickable (log-proven): our own auto-open guard convicted our own player/view intents as "an extension fired on its own" and the tap died silently inside runCatching ÃÂ¢ÃÂÃÂ explicit intents into our own activities now always pass (the guard keeps blocking foreign/auto opens exactly as before), and any future block names the convicting class in the log
- Slow server lists (10-15s, all-at-once): the search held cross-extension work 2.5s before starting and staggered everything after it ÃÂ¢ÃÂÃÂ grace/head-start/wave gaps cut to ~0.6s/0.25-0.4s/0.15s so first servers paint in ~1-3s and keep streaming in live; every repo is still asked, budgets/sweeps untouched, no server left behind

## 0.11.54 (continuous build only)

### Fixed
- Source-sheet link rows dead on devices with no outside browser: YouTube + external watch pages were sent to the outside browser where the tap became a no-op ÃÂ¢ÃÂÃÂ they open in Hikari's own WebView again exactly like the main release (the trailer button still uses the YouTube app)
- Stremio settings opening with a blank title when the addon names itself blank: falls back to "Stremio addon" like the main release

## 0.11.53 (continuous build only)

### Fixed
- Webview-site Open buttons dead: saved websites were rerouted to the outside browser, where the tap became a no-op ÃÂ¢ÃÂÃÂ they open in Hikari's own ad-free WebView again, which is what the section is for (outside browser stays as the last-resort fallback)
- Home's per-extension search missing the translator: its search bar now carries the same translate button the Search tab has (tap toggles the translation, long-press picks the target language)
- Tracker sign-in links dying silently ("Open the confirmation page" / "Reopen the page" doing nothing, token field with no address anywhere): the service login page now opens in the dialog's own in-app view first ÃÂ¢ÃÂÃÂ guaranteed to appear on every device ÃÂ¢ÃÂÃÂ with the real browser one tap away underneath, and the page address is always shown with its own copy button so a token/code can always be fetched by hand
- Extension-settings Google login stuck on "Waiting for Google...": config pages are user-driven setup, not video sites, so their login popups (Google GIS, debrid flows) are no longer dropped for missing a gesture the WebView credits ÃÂ¢ÃÂÃÂ the login finishes in the view like a real browser
- Telegram videos silently not playing: opening the player can no longer fail without a word ÃÂ¢ÃÂÃÂ a failure now says so out loud and is logged (a warmup throw that used to crash the tap is also contained)
- Source sheet looking like it appears all at once: while the sweep still runs, the list carries a live "Found N ÃÂ¢ÃÂÃÂ still searchingÃÂ¢ÃÂÃÂ¦" header over the rows arriving one by one
- WebView "Blocked popup" dead-ends: a popup your tap opened now asks what to do ÃÂ¢ÃÂÃÂ Allow once, Always allow that site, or Cancel ÃÂ¢ÃÂÃÂ instead of just dropping it with a toast
- Browser taps falsely reporting "Couldn't open the link": the pre-flight probe lied on modern Android (package visibility hides every browser without a `<queries>` entry, while the real launch works) ÃÂ¢ÃÂÃÂ removed, the launch itself is the only test, and the release's own code says the same
- AniList sign-in showing no address to copy: the in-app login screen now carries the page address with its own copy button, exactly like Simkl's confirmation row, and the developer page falls back to the in-app view when no browser opens

## 0.11.52 (continuous build only)

### Fixed
- Kitsu asking for a client id: it signs in with the account's own email + password and has no app registration at all ÃÂ¢ÃÂÃÂ the credential step never shows for it now, and neither does the "different app id" row
- Dead-end searches sitting on zero servers while servers exist elsewhere: a pass that reaches a real empty verdict with a narrowed scope now fires one widened wave on its own (explicit "this extension only" or the "only this extension" setting ÃÂ¢ÃÂÃÂ preference gates lifted for that single pass, then restored; IPTV/exception/originless scopes untouched), feeding the same live session the player and sheet already listen on, with an honest note when even the widened pass finds nothing
- Frame drops undiagnosable: every 25 dropped frames now logs decoder name + position, so the next report names the cause instead of just a total

## 0.11.51 (continuous build only)

### Fixed
- Simkl/Trakt "Open the confirmation page" silently doing nothing: the tap is now logged with its address, and if the browser refuses to open, the dialog says so out loud and copies the address ÃÂ¢ÃÂÃÂ the sign-in can always be finished by hand ÃÂ¢ÃÂÃÂ plus the address sits under the button with its own copy tap, so no outcome is a dead end

## 0.11.50 (continuous build only)

### Fixed
- Tracker sign-in still opening the "register your own app" screen on phones that had typed an id before the app shipped its own: the shipped id now always wins on first open (a typed id only sticks when explicitly chosen via Continue, and step 1 says so with a one-tap way back to the built-in) ÃÂ¢ÃÂÃÂ plus the deeper half of the same bug, the shipped id never reaching the sync layer, so a sign-in through it left nothing syncing after a restart: the store now merges the shipped ids in for every reader and every sign-in persists the client it used
- Shikimori still waiting on its id + secret pair (manual step kept); Kitsu needs nothing

## 0.11.49 (continuous build only)

### Fixed
- Tracker sign-ins still asking users to register their own app id: the app now ships its own owner-registered ids (AniList, MyAnimeList, Simkl, Trakt ÃÂ¢ÃÂÃÂ each live-verified before embedding), so sign-in is tap ÃÂ¢ÃÂÃÂ Sign in ÃÂ¢ÃÂÃÂ normal browser login ÃÂ¢ÃÂÃÂ approve ÃÂ¢ÃÂÃÂ back in the app with the account named, like signing into any site ÃÂ¢ÃÂÃÂ no developer pages, no paste (a typed id still overrides per device; Kitsu never needed any of this; Shikimori keeps its manual step until its id + secret pair is supplied)
- Novel drag-highlights being permanent: Mark mode has an Erase toggle now ÃÂ¢ÃÂÃÂ tap removes the highlight under the finger, a long-press drag removes every highlight it touches, which is the only way to undo a free-dragged range that can never be re-tapped exactly

## 0.11.48 (continuous build only)

### Fixed
- Extension settings opening in the outside browser: the gear opens the addon's config page in Hikari's own WebView again, as in previous builds ÃÂ¢ÃÂÃÂ configuring ends on the page's Install button, whose manifest URL comes back and installs
- Google "Sign in" stuck on "Waiting for Google..." on extension settings pages (e.g. PenguPlay): login popups on foreign hosts (accounts.google.com) were dropped as ad popups and the page waited forever ÃÂ¢ÃÂÃÂ settings pages relay them now, so the login finishes in the view like a real browser and the provider redirects back signed in
- Novel highlighter needing Mark-mode taps: a long-press (~0.5s) on any word now starts a copy-like selection anywhere ÃÂ¢ÃÂÃÂ drag to the wanted word or line, release to commit it in the current color (snapped to word edges, logged like every other highlight)
- Novels opened from history/continue shelves landing in the manga reader ("couldn't load images"), and the reverse: every opener now goes through one novel-or-manga rule (novel rows carry their own provider ids, so it is exact) ÃÂ¢ÃÂÃÂ novel opens as novel and manga as manga from detail, continue reading, History and My Stuff alike
- Tracker sign-ins asking for a self-registered app id per service: the app now ships its own registrations when they exist, so the flow is tap ÃÂ¢ÃÂÃÂ Sign in ÃÂ¢ÃÂÃÂ browser login page ÃÂ¢ÃÂÃÂ approve ÃÂ¢ÃÂÃÂ back in the app with the account named ÃÂ¢ÃÂÃÂ no developer pages, no paste (a typed id still overrides per device; Kitsu never needed any of this)

## 0.11.47 (continuous build only)

### Fixed
- Stremio addon gear opening nothing useful: it now opens the addon's own settings page in the user's browser and nothing else ÃÂ¢ÃÂÃÂ finishing on the page's Install button hands the configured copy back to Hikari, which installs it over the row (including links that come back as stremio://, which the Add dialog used to reject)
- Tracker sync missing titles that are on the tracker (manga/manhwa/manhua, movies, series, anime, donghua): seasons are read from the title itself when the record carries none ("Season 5", including Chinese numerals), Chinese entries date themselves from their start date now that the year field is probed empty, searches also try the alias spellings (pinyin/English) that find entries the plain title misses, exact title hits win ties, and same-show season chains plus release-order picks rescue full ties ÃÂ¢ÃÂÃÂ with guards, so a tie that cannot be proven (overlapping side stories, an episode number no season total fits) still reports honestly instead of syncing the wrong entry. Note: Simkl rejecting every call with 401 is its login key being refused server-side ÃÂ¢ÃÂÃÂ logging into Simkl again is the fix, there is no code change for it
- Tapping the picture-in-picture window to go fullscreen closing the player instead: it returns to fullscreen playing now, and only a real dismiss stops playback
- Blank video with audio (some IPTV channels and extension videos play sound over a black screen): an audio-only stream is watched while its sound progresses (up to ~60s) and then left playing with an honest log line instead of a stuck title card, and a video track that exists but never draws a frame ÃÂ¢ÃÂÃÂ even with video effects disarmed ÃÂ¢ÃÂÃÂ gets one software-decode rebuild per server before the player gives up (explicit decoder picks are never overridden)
- Novel reader highlighter, re-added and finer than before: Mark mode highlights a word, a line or a whole paragraph in 12 colors ÃÂ¢ÃÂÃÂ tap again in the same color to remove, tap in another to recolor ÃÂ¢ÃÂÃÂ saved per novel+chapter and restored on reopen

## 0.11.46 (continuous build only)

### Fixed
- Novel reader back to the build that loaded (0.11.42 behavior restored: no per-page caps, no reader timeout ÃÂ¢ÃÂÃÂ the text path that worked): the batch-74 caps are gone, the batch-75 stage logging stays, so a slow chapter is both loadable and diagnosable from Settings ÃÂ¢ÃÂÃÂ Logs
- Explicit "only this extension" taps fanning out to sibling repos: a one-shot narrowed lookup no longer triggers the family fallback ÃÂ¢ÃÂÃÂ it searches exactly the extension tapped
- Outside pages opening inside Hikari's WebView (universally, not per-extension): Stremio addon config pages, saved websites, trailer/YouTube rows, external-link rows and every tracker login page now open in the user's own browser with the result pasted back into Hikari ÃÂ¢ÃÂÃÂ only the manual Cloudflare globe keeps the in-app WebView (the clearance cookie has to land in this app's jar)
- Out-of-memory crash during playback (heap 100% full, died inside a settings read): the player never set a byte cap on its buffers ÃÂ¢ÃÂÃÂ a fast link banked the whole 150s ceiling (hundreds of MB on a high-bitrate stream) on top of an already-full heap ÃÂ¢ÃÂÃÂ buffers are now byte-capped to a heap-scaled budget, and the long-lived lookup caches (remembered servers, TMDB episodes/layouts) have hard ceilings with oldest-drop

## 0.11.45 (continuous build only)

### Fixed
- Novel reader still undiagnosable from logs (chapter taps, page calls and timeouts left no lines ÃÂ¢ÃÂÃÂ a spinner could never be answered from Settings ÃÂ¢ÃÂÃÂ Logs): every novel stage now logs start/end/duration ÃÂ¢ÃÂÃÂ reader tap + chapter-list load + chapter text load with parts/paragraphs/chars, every page-list and page-text call with per-call ms + timeout flag, the single-text fallback, prev/next/picker navigation and every Try-again attempt ÃÂ¢ÃÂÃÂ on both plain-source (Manga tag) and LNReader (LnReader tag) engines
- Logging is now a standing rule, not a per-batch favour: new `Logs.timed()` helper (start/end/duration/failure in one call) plus `docs/LOGGING.md` ÃÂ¢ÃÂÃÂ every user-visible flow, including any feature added in future, must log start, end with duration, each stage's timing + timeout flag, and every failure with retry attempt; tag registry included

## 0.11.44 (continuous build only)

### Fixed
- Tracker sync now logs everything (Settings ÃÂ¢ÃÂÃÂ Logs): per-title search start/end, exact queries sent per service, per-query HTTP status + new candidates, top candidates with id/score/kind/year/total, and the decision (direct / alias / cached / no-match) plus push results ÃÂ¢ÃÂÃÂ a "no confident match" is fully answerable from the log
- Sources sheet sitting empty while servers are in hand: the open sheet now re-checks the live session and repaints on its status tick, so any blank-with-servers state recovers within ~1.5s instead of sitting empty
- Novel chapters spinning forever on tap: chapter loads ran on the background lane (queuing behind stream prefetches) with no timeout anywhere ÃÂ¢ÃÂÃÂ they run on the interactive lane now, each page call is capped at 30s, and the reader itself caps the load at 75s (chapter list at 60s), landing on the error card with Try-again instead of an endless spinner
- Poster hold-menu Library filing silently with no category choice: it opens the same "Add to library" category sheet the detail screen uses (type-appropriate category pre-ticked, new categories + re-file + remove included) on every poster grid

## 0.11.43 (continuous build only)

### Fixed
- Tracker sync "no confident match" for donghua seasons (Battle Through the Heavens Season 5 vs Dou Po Cangqiong entries): every season scored 1.0 through the shared alias and the tie-breaker gave up and reported no match. Same-show seasons now separate by release-year order (the Nth-earliest same-show entry is season N), bare-number markers ("Jade Dynasty 4") count as season markers, and only a tie on every signal is still reported as unmatched ÃÂ¢ÃÂÃÂ same fix covers Spanish-vs-English titles on Simkl/Trakt (all spellings a record carries are scored now, not just its display title) plus 8 more donghua alias pairs
- Home losing its place after entering a personal-catalog folder (Back landed at the bottom): the feed scroll position is saved on leaving and restored once the rows are back
- Novel reader opening the next chapter scrolled to the bottom (the old chapter's scroll position carried over) and never resuming where it was left (the open-mark overwrote the saved page with 0 before it was read): the chapter resets to the top, and the saved page is read before the mark now
- Novel reader highlighter: Highlight mode + 6 colors, tap a paragraph to mark it (tap again to remove), saved per novel+chapter and restored on reopen
- Narrowed-search dead end ("Playback failed ÃÂ¢ÃÂÃÂ¦ only the extension this title came from is searched", e.g. an origin returning only page-links): the empty sheet now offers "Search all my servers instead", re-running the same title across the user's selected servers
- Torrent-only extensions starting slow (rows resolving one by one): every torrent row warms its peer discovery in parallel while choosing, and the tap plays whichever row is ready first instead of cold-starting one row
- Installed extensions listed inside the Sora/Anymex/LNReader repo folders while Nuvio never did: repo folders list repos only now ÃÂ¢ÃÂÃÂ installs live on the global Installed page

## 0.11.42 (continuous build only)

### Fixed
- LNReader catalogues empty on every source ("Nothing here right now" on Popular/Latest, e.g. AllNovelFull, Beast Novels): two real causes, both in the app. First, every multisrc source parses its lists, details, chapters and chapter text with the `htmlparser2` streaming Parser ÃÂ¢ÃÂÃÂ which threw "not supported", so every call failed before any network happened. It is a real implementation now (tags with quoted/unquoted attributes, entity decoding, script/style raw text, void elements, `onend`). Second, the front-page call passed empty filters while sources read their listing/genre defaults from their own `filters` ÃÂ¢ÃÂÃÂ those are passed now
- Globe "Couldn't determine this extension's site" on novel sources: a novel source's site lives in its own script, which the button never read. The plugin's site is captured at install (older installs backfill it on first open) and every globe button resolves it ÃÂ¢ÃÂÃÂ catalogue, detail, reader, Extensions rows, Home header

## 0.11.41 (continuous build only)

### Fixed
- Extension-proxy rescue never actually playing (0.11.40 log-proven: the "playing its upstream directly" line logged, then silence and the next server's 400): the rescued slot was replayed through the source router, which sent its still-aniyomi id back into the extension resolver ÃÂ¢ÃÂÃÂ where a direct media URL resolves to nothing and is skipped without a line. The rescue now plays the resolved URL directly
- LNReader novel sources now install and read: paste an LNReader repo (its plugins.min.json index, a `github.com/owner/repo` page, or the `lnreader` short name ÃÂ¢ÃÂÃÂ pasting the `lnreader/lnreader` app URL lands on the plugins repo, which carries no plugins itself) into the new LNReader folder, install a source, and read it from the manga tab ÃÂ¢ÃÂÃÂ Popular/Latest catalogues, search, chapters and the novel reader with its themes and saved position. Sources run in the same QuickJS + cheerio + fetch stack as the other script engines, one fresh engine per call
- Vega repos reading short next to the reference app (DHR 35 of 58, Zenda 36 of 60): entries the repo flags `disabled` were hidden outright while the reference app lists them ÃÂ¢ÃÂÃÂ they are listed now with a "disabled by repo" marker, still installable (their files either serve or the install says so honestly)

## 0.11.40 (continuous build only)

### Fixed
- MissAV loopback HTTP 400 on every quality (0.11.39 log-proven: new code running, yet each quality 400s at the local /m3u8 with no diag/rescue lines): extension-local URLs are never probed or warmed now (their ?url= tokens are single-use ÃÂ¢ÃÂÃÂ the probe burned the token the play needed), and a loopback 400 gets the full treatment a malformed manifest does ÃÂ¢ÃÂÃÂ bounded diag refetch, direct-upstream rescue, and fresh-link re-resolve for a spent signed link
- Servers found but not shown on flaky runs ("31 servers" once, empty "Re-extracting expired links" the next): the search-rescue window 15s ÃÂ¢ÃÂÃÂ 45s and the shared-extraction stale cutoff 15s ÃÂ¢ÃÂÃÂ 60s (slow providers need 10ÃÂ¢ÃÂÃÂ64s), and a pass that finishes with nothing now keeps the previous lookup's servers instead of reporting empty
- VidLink-via-Stremio direct mp4 failing download with HTTP 428 while the same URL plays (log_31: plays on the player's 4th attempt): the download header walk gains the player's reference-UA 4th step (full ÃÂ¢ÃÂÃÂ no-Referer ÃÂ¢ÃÂÃÂ UA-only ÃÂ¢ÃÂÃÂ reference-UA, bounded, fresh each step)
- Novel extensions with no reader (plain text-chapter sources were skipped at install): they now register as manga-tab rows, list chapters through the detail screen, and open a new novel reader ÃÂ¢ÃÂÃÂ chapter list with prev/next, font size, light/sepia/dark themes, position restored via the manga progress store; novel text travels apart from image pages so the image reader never sees it

## 0.11.39 (continuous build only)

### Fixed
- MissAV /m3u8 proxy still failing every quality after the gunzip fix (log_30-proven: proxy answers 200/mpegurl with a bare `http://localhost:ÃÂ¢ÃÂÃÂ¦/segment?ÃÂ¢ÃÂÃÂ¦` line, never #EXTM3U): the loopback player now wraps such single-URL answers in a minimal manifest so the server plays instead of malformed-manifest; the proxy's declared Referer/UA are remembered per local authority and ride on its /segment fetches too (segment URLs carry no params of their own, and the proxy forwards whatever the player sent); the `loopback diag` line now refetches with the same headers playback used, so it diagnoses the request that actually failed
- Stremio showing two torrent rows while Hikari showed one that played a .nfo and died "no extractor could read the stream" (screenshots + CloudStream Torrent source-proven): same-hash rows with no fileIdx shared one identity and collapsed everywhere, and the surviving row defaulted to file 0. The addon now also parses behaviorHints.filename/videoSize; identity keeps same-hash rows distinct by filename/name + size; and fileIdx-less playback re-aims the TorrServer URL at the row's own file (filename/size hit, else the largest video file ÃÂ¢ÃÂÃÂ never a sidecar) instead of blind index 0
- Servers found but not shown (log_31: "done ÃÂ¢ÃÂÃÂ 34 servers" yet "none inside the current scope", empty chooser): with no per-extension pick for an engine the scope collapsed to the origin alone ÃÂ¢ÃÂÃÂ an empty pick now means every repo of that engine, mirroring the no-origin branch
- VidLink-style signed mp4 downloading "Failed" while the same URL played after the player's header walk (log_31 428ÃÂÃÂ3 then play): direct downloads now walk full ÃÂ¢ÃÂÃÂ no-Referer ÃÂ¢ÃÂÃÂ UA-only on 428/403 (bounded, fresh each step) instead of failing on the first refusal

## 0.11.38 (continuous build only)

### Fixed
- Extension-proxy links playing "Server failed" on every quality (MissAV /m3u8 class, log-proven): the proxy answers HTTP 200 labelled mpegurl while the body is GZIP bytes (first bytes 1F 8B, never #EXTM3U). The loopback player now gunzips gzip-magic responses itself ÃÂ¢ÃÂÃÂ playlists and segments, streaming, plain responses untouched ÃÂ¢ÃÂÃÂ and the `loopback diag` line logs raw byte hex instead of a UTF-8 read (the old line corrupted 8B into EF BF BD and made it look like the proxy's doing)
- Torrent rows taking forever to start ("did not start streaming (no peers?)"): the first torrent row now warms its engine + peer discovery in the background while a server is still being chosen, so the tap skips straight to play; fallback trackers 6 ÃÂ¢ÃÂÃÂ 20 (the engine's own working set ÃÂ¢ÃÂÃÂ every tracker announces in parallel, so peers arrive in the first seconds instead of the twentieth)
- Stremio torrents collapsing two rows into one failing row (two qualities, one "Torrent (1)" that dies): every merge in the app keyed torrents by URL alone, and Stremio torrent rows carry url="" ÃÂ¢ÃÂÃÂ the second row was dropped as a "duplicate". Identity is now infoHash + file index + URL everywhere (search merges, session, player list, chooser sync, labels), so both rows render and each addresses its own file; Stremio fileIdx also reads from behaviorHints when the addon nests it there

## 0.11.37 (continuous build only)

### Fixed
- Aniyomi extension-server links (MissAV localhost /m3u8 proxy, malformed-manifest "Server failed" while the same link plays in the reference apps): the player now defaults to the Referer/User-Agent the proxy itself declares in its own URL (its upstream needs those, and the reference server only forwards what the player sent), retries once with the reference player's UA on IO failures, and ÃÂ¢ÃÂÃÂ when the proxy itself answers garbage ÃÂ¢ÃÂÃÂ plays the upstream file it names directly with those headers instead of abandoning the server
- VidLink rows via Stremio ("server failed" while the row plays in Stremio): same reference-UA retry ÃÂ¢ÃÂÃÂ some stream CDNs serve the reference app and refuse a browser UA on media URLs; one bounded retry with the reference UA before the server is abandoned (CS3 keeps its verbatim single attempt, loopback/torrent/local rows excluded)
- Manga engine list showing dozens of copies of one install (the "Akuma (8)ÃÂ¢ÃÂÃÂ¦(15)" rows): reinstalls now drop legacy rows pointing at the same file, launch prunes rows whose extension file is gone, and one file publishing many same-named sources renders as a single expandable pack (bare name + count) instead of a wall of rows
- Tapping Manga (or any tab) bouncing back to Home, and double-tapping a tab landing on Home: re-tapping the active tab no longer re-navigates at all, and the WebView "go to app home" request is consumed once (keyed on the request itself, never re-fired by a later tab switch)

## 0.11.36 (continuous build only)

### Fixed
- Backups are kilobytes again (was: ~235MB for a few hundred extensions): repo-installed extensions now travel as small {path, url} references ÃÂ¢ÃÂÃÂ every provider row already remembers its source URL ÃÂ¢ÃÂÃÂ and only sideloaded files with no known source still carry bytes; Nuvio per-provider settings stay embedded (user data, tiny). Restores re-download the references in the background after reporting success, then reload the providers; old giant backups still restore exactly as before
- Aniyomi extension-server links (the extension's own localhost /m3u8 proxy, e.g. MissAV) playing "Server failed" while the same link plays in the reference apps: those URLs now play through the plain client ÃÂ¢ÃÂÃÂ no shared cookie jar, no Cloudflare-verifier interceptor ÃÂ¢ÃÂÃÂ matching the reference stack; a loopback address can never need either
- Same failure now leaves a `loopback diag` line in the shared log (real status + content type + first bytes of what the local server answered), so a still-failing link names its cause instead of another round of guessing

## 0.11.35 (continuous build only)

### Fixed
- False "Series" tags on films in every scraper engine (Aniyomi, AnyMex, Sora, CloudStream rows): catalog rows that carry no movie/series signal now report UNKNOWN instead of claiming SERIES ÃÂ¢ÃÂÃÂ no more Series chips on single videos (the MissAV/JAV class), no "Ep 1" pills, films stop opening onto an Episodes page; kind filters keep showing uncategorized rows, and each poster re-tags once its episode list is known (one row = movie, two or more = series)
- Detail page movie probe: a site-scraper title whose episode list comes back empty gets one bounded movie-style server lookup (shared with the page prefetch, so an answered title costs nothing extra) ÃÂ¢ÃÂÃÂ when it plays, the page corrects to movie, the Episodes (0) "couldn't load the episode list" error goes away and Play works on the first tap; a SERIES claim is only ever overturned by the title's own provider, and a genuinely broken series keeps its error + Try again UI
- Aniyomi last-resort movie path (AnymeX parity): when the episode list will not answer at all, the title page itself is asked for its videos ÃÂ¢ÃÂÃÂ a lone-video page plays instead of dying on "This title has no playable episode", while a series page still reports honestly
- Continue Watching: movie entries no longer print an "Episode 1" line under the title

## 0.11.34 (continuous build only)

### Fixed
- Aniyomi pipeline 1-to-1 with Yomi/Aniyomi (universal, all extensions ÃÂ¢ÃÂÃÂ MissAV class): the search lists every hoster uncapped and every hoster fetches in parallel with per-hoster isolation (one hung mirror costs only itself, never the episode), videos stay unresolved on the list instead of being mass-resolved then dropped, and the tap finishes the pick with one bounded resolveVideo + getVideoUrl fill (Yomi's getResolvedVideo) with failover to the next server; extensions serving video through their own local HTTP server get it started with the placeholder port rewritten, like the reference apps
- Player resolves Aniyomi taps before ExoPlayer sees them (preparing-stream cover only when slow, current-tap guard, failed taps walk on); downloads and external hand-off read the playing source so they inherit the resolved URL

## 0.11.33

Everything new and fixed since the last release (0.11.04) ÃÂ¢ÃÂÃÂ the builds in between were test builds and never went out:

### Added

- Poster hold menu: hold any poster for 1 second and a glass ring fans out with Details / Play / Library / Close ÃÂ¢ÃÂÃÂ slide without lifting, release to fire. Play starts instantly on the first server that lands
- Series start instantly too: hold-play and Resume fire the moment the continue episode (your progress) or the first aired episode is known, with the episode's servers prefetched ÃÂ¢ÃÂÃÂ no more sitting on the detail page while movies play
- Correct movie/series tags everywhere: one episode on a site-scraper plays and tags as a movie, two or more as a series ÃÂ¢ÃÂÃÂ films no longer wear "Series ÃÂÃÂ· Ep 1" and open an Episodes page
- Full-page Sources screen, like the reference client: fullscreen list instead of a small box, provider chips with live counts, engine sections with counts, rectangular cards with red size badge + filename + fact chips (1080p/HEVC/Hindi/MKV), real codec-logo badges (4K, Dolby, HEVC, Blu-ray, DTS) and country flags ÃÂ¢ÃÂÃÂ all parsed from what the provider states, never invented
- Servers land in seconds: the first server hands over after ~3s and the rest fill behind (meta providers took ~50s before), search waves run 12-wide with batched paints, and the player waits (bounded) while the title's own extension is still working instead of failing at 30s
- Manga without end: catalogues and searches never stop early ÃÂ¢ÃÂÃÂ failed pages hold the cursor with Retry instead of ending the list, every engine is asked at once with answers streaming in, results survive coming back from a detail page, and genre-chip taps run a real tag search with a Tag pill
- Manga reads right: native Webtoons chapters + pages (no JS needed), Comick across its hosts, Anymex/Mangayomi parity (envelopes, nested chapters, page-shaped keys, polyfills), honest empty instead of the same cover on every page, paid/external chapters opening the publisher page
- Reader up to 4K: new Ultra (150%) and 4K (200%) tiers (fresh installs start on Ultra), full colour on every tier, bounded sharpening on High/Ultra/4K so upscaled sources read crisp ÃÂ¢ÃÂÃÂ Low/Medium stay on the fast path
- Extension settings that actually apply: the settings dialog binds the extension's own store, so saved values (e.g. Comix content rating) reach the extension; any catalogue with its own settings opens them from its 3-dot; Aniyomi searches pass the extension's default filters
- WebView verification from anywhere: the reader's Verify button opens the site from the chapter/manga URL even when the extension won't load, and search headers carry the globe (single engine opens directly, All offers a picker)
- Video decoder choice (Settings ÃÂ¢ÃÂÃÂ Player, plus the player gear): Best/auto, Hardware only, Software only ÃÂ¢ÃÂÃÂ with one shift-to-Best prompt per server if a forced choice stutters
- SkyStream parity: 90s extraction budgets, 200 streams/call, protected-stream DRM carried to the player, bundle plugins installing one row per feed, mirror-domain picker as a base-URL override
- Nuvio same-pipeline: season from the episode's own field (opaque-id taps no longer pin to S1), episode numbers floored at 1, season-less series standing in S1E1
- AnymeX 1-to-1: movie taps resolve the extension's own first episode for getVideoList, with one bounded owned-credential retry before "no playable sources"
- Tracker manga where it belongs: tracker manga opens in the Manga tab across every installed manga engine (never "Episodes (0)"), and opened chapters push manga progress to AniList + MyAnimeList with chapter numbers in Sync history
- IPTV "More from this playlist" rail on channel pages (same group first, 24 max), and Group-by Country that sticks (Groups ÃÂ¢ÃÂÃÂ Language ÃÂ¢ÃÂÃÂ Category ÃÂ¢ÃÂÃÂ Country)
- Player comfort: opt-in pinch-to-zoom (1xÃÂ¢ÃÂÃÂ4x, resets per server), hold-for-speed pill at the top-center, top-icon size slider, PiP close silencing everything, and sheets that hide the controller + top bar and restore exactly what was there
- Profiles with pictures: gradient tiles or a storage photo through a crop sheet, wrapping tile rows, creation sheet with preview
- Backup is instant on big sets (wide parallel encode, no cache double-write, live progress) and restores skip identical files with background extension reloads
- Glass episode UI is ON by default (all three layouts), with Dub/Sub episode pills on posters once episodes are known
- TV toward the reference client: one-line home header (title + mouse/search/translate/site + provider + profile), Select Provider box with filter + hold-to-multi, Manage Home Screen Feed mixer, cinema-grid default with its own pref, compact hero with instant art, white Play pill + bookmark, ratings + studio plates on TV, Mark Season Watched + Anti-spoiler, tappable full overview, full-bleed/blur-merge art options, floating dark-glass rail and pills
- TV remote that behaves: cursor-only arrows with OK tapping under the cursor, global repeat guard + tap debounce so a held OK can never walk two screens, repo-folder bounce fixed
- One icon language: glassy line glyphs on every add-a-source row (Hikari torii, Stremio diamond-play, Vega TV, Aniyomi flower, SkyStream stacked-cloud, Anymex AÃÂ¢ÃÂÃÂZ, CloudStream cloud, Nuvio play triangle) plus theme tiles across Settings/ChoiceRow/TV/cards ÃÂ¢ÃÂÃÂ the 39 old PNGs (~3.4MB) are gone
- Repos with real icons (repo iconUrl, owner avatar fallback, letter last), vertical cards with counts, host-aware manga naming ("MangaDot ÃÂ¢ÃÂÃÂ¢ mangadot"), Vega-Next seeded, torrent pastes normalized with honest hints
- Network honesty: Terabox shares resolve only via the box API (sekey + sign/timestamp + shareid/uk, wider hosts/shapes, honest-empty with the errno logged ÃÂ¢ÃÂÃÂ never a fake share-page "server"), Diskwala/MDisk through the site's own signed file API, bare info-hashes magnetized with trackers, Playlist mode refusing torrent-shaped links

### Fixed

- "No playable sources" that plays after a restart: a wedged extension call held the provider gate and every later tap queued behind the corpse ÃÂ¢ÃÂÃÂ gates are bounded on both lanes, two consecutive no-answers trigger stall recovery (fresh lock, wedged instance evicted, current tap retries on the new runtime)
- Cold origins answering empty in milliseconds before their runtime comes up: warm pauses + retries, per-pass verdict stamping, full call budgets (Nuvio 60s), final-read retries
- Silent-fan-out empties (meta providers answering success-with-nothing on poisoned state): one bounded clean-room retry ÃÂ¢ÃÂÃÂ fresh lock, reloaded plugin (re-runs load/init), evicted title + episode caches, re-resolved episodes, full-budget extraction, cooldown-gated; walls and deserialization failures keep their own paths
- Stale episode payloads after silent overnight updates (MissingKotlinParameterException on LoadLinksData): episode cache keys stamped with the extension-build epoch, deserialization-shaped failures drop the stale list + cached title, re-resolve fresh and retry once
- Rotten caches replayed all day: title load cache is 10-minute TTL + capped like the reference app, blank/"[]"/"about:blank" data never reaches a plugin, plugin loadLinks budgets honored (declared in 5s..8min, 2-minute default)
- Phantom seasons (a season-1-only site painting all 4 seasons, Play sending a foreign id): scraper detail pages show ONLY the origin's own episode list, asked first and alone ÃÂ¢ÃÂÃÂ TMDB/Stremio/foreign lists can never paint over it, synthetic cache entries evicted
- Wrong episode/video plays: cross matches gated on season conflict, series taps re-resolve the origin's list at play time and match by season+number (number-only fallback for absolute anime numbering)
- Detail pages spinning for minutes: header + episodes paint within 3s on whatever answered (extension data when TMDB is slow), TMDB tail bounded, full meta repainting when it lands
- Signed expiring links 403ing (auth_key/expire hosts): signed-query hosts get the apex Referer like the hotlink set ÃÂ¢ÃÂÃÂ universally, not one host
- Sources sheet blank/freezing/lagging (counted servers over an empty list, invisible-until-touch, hide/show cycles, scroll fights): the never-blank invariant ÃÂ¢ÃÂÃÂ blank paints bypass the coalescer, same-frame recovery, anchor restore after synchronous measure/layout, clamped restores, in-place chip/row syncs, touch + scroll-settle deferring non-blank ticks, coalesced live ticks ÃÂ¢ÃÂÃÂ the box holds its rows at any depth
- Thin server rows: uniform details (quality ÃÂ¢ÃÂÃÂ¢ HDR ÃÂ¢ÃÂÃÂ¢ codec ÃÂ¢ÃÂÃÂ¢ audio ÃÂ¢ÃÂÃÂ¢ size) merged from parsed + provider facts, richer second lines, container/release enrichment
- Dual-audio second servers: embedded language picker applied to the audio-only player with a loud failure toast; seeks (buttons, gestures, bar, resume, skip) seek both players and never restart from the start; audio/sub picks write to the live player and re-assert until active
- Downloads: HTTP 429 honors Retry-After with backoff (segment parallelism 6ÃÂ¢ÃÂÃÂ4), HTTP 428 retries fresh without Range, 547-row chooser coalesced instead of freezing
- Manga "engine can't return chapters" / "Refresh Chapter List": deeper/wider scans, string-URL + slug/path/endpoint/chapterId shapes, legacy fallbacks, one fresh re-resolved retry, empty answers reporting honestly
- Manga detail crash on open (duplicate "ch-ÃÂ¢ÃÂÃÂ¦" keys): duplicates collapse at store + display, index-disambiguated row keys
- Extensions uninstalling themselves on failed updates: temp+validate+rename installs, per-source stamps, no ambiguous silent swaps, version-stripped lineage keys so versioned repos converge on Installed/Update, profile snapshots re-saved after provider changes
- App dying right after launch (PublicSuffixDatabase / applicationContext): OkHttp initialized first in onCreate
- Terabox errno=105 chain closed: share-page tokens/cookies first, sekey parsed + sent, sign+timestamp extracted and appended, shareid+uk on the list call, reference-exact requests, recursive id scans, canonical-host fallback ÃÂ¢ÃÂÃÂ then honest-empty
- IPTV live "ReconnectingÃÂ¢ÃÂÃÂ¦" on dead links: unrecoverable classified, own-playlist rotated link first, then an explicit "search my other playlists?" ask ÃÂ¢ÃÂÃÂ transients keep backoff re-opens, no silent channel swaps, no double toasts
- Telegram stall-looping: deeper RAM-only buffer + longer post-rebuffer cushion with prewarm (disk + quality untouched); channel headers show server-side photo/video totals
- Automatic Cloudflare/promo opens blocked: WebView/browser/custom-tab opens only on the explicit globe tap (manual path kept); extension settings allowed to open windows
- TV detail doubled (ratings + studios in hero AND page blocks): TV keeps the hero copy single, page keeps status/country/language/votes/release/credits
- TV pills/cards overflowing, server pills bleeding, rail wrapping, cramped provider box, episodeÃÂ¢ÃÂÃÂdetails crowding, hero/blur seams: clipped outlines, bounded ripples, wrapping rows, breathing gaps, melts to opaque
- Manga pages refused with no wall in sight: chapter-Referer (+Origin/UA) on page requests, site warm before retries
- Next-episode stuck on "Loading episode": same-server advance preferred, full pass bounded (~90s) with an honest timeout, label advancing only on adoption
- Globe "Couldn't determine this extension's site": one universal chain (extension site ÃÂ¢ÃÂÃÂ manifest/site URL ÃÂ¢ÃÂÃÂ stashed site ÃÂ¢ÃÂÃÂ open page host) behind all six buttons
- TV mouse dead, focus jumps, double activations, repo-tap ÃÂ¢ÃÂÃÂ Home bounce: covered above under TV remote
- Torrent gaps: `.tor` recognized as torrent everywhere, pasted links normalized, bare hashes named "Torrent ÃÂÃÂ· <hash>"
- Backup/restore failures: lazy streaming, finite-double guard, rename fallback, logged reasons
- Locked profiles: password asked on every selection (one-time gates re-lock), locked switch targets refused, launch picker-first, profile catalogues never leaking across switches, movies/series never typed off a single signal

## 0.11.32 (continuous build only)

### Fixed
- Add-a-source icons in the glassy line style: Hikari wears a line torii gate and Stremio a line diamond-play (motifs from the supplied art, drawn as strokes in the tile language) on phone + TV; Vega TV, Aniyomi flower, SkyStream stacked-cloud, Anymex AÃÂ¢ÃÂÃÂZ, CloudStream cloud, Nuvio phone unchanged
- Manga catalogues/searches never stop early (universal, all manga engines): a failed page (timeout, wall, exception) no longer counts as an empty page ÃÂ¢ÃÂÃÂ catalogues hold the cursor and offer Retry instead of ending the list, and searches retire an engine only after 3 consecutive failures; page 2+ also loads while slow engines still answer, and tag search rides the same path, so scrolling is unlimited everywhere
- WebView verification from anywhere (universal): the site chain now takes every URL the caller holds (chapter + manga pages first), so the reader's Verify button opens the site even when the extension itself will not load; global and tag search gain the globe (single engine opens directly, All offers an engine picker) and re-ask on return

## 0.11.31 (continuous build only)

### Fixed
- Add-a-source icons stay glassy line icons (phone + TV): Vega wears the TV outline, Aniyomi the flower, SkyStream the stacked-cloud, Anymex the AÃÂ¢ÃÂÃÂZ mark ÃÂ¢ÃÂÃÂ no image-look tiles anywhere; CloudStream cloud, Hikari puzzle, Nuvio phone and Stremio play unchanged
- Reader image enhancement (not just bigger decodes): every quality tier decodes full colour (the Low-tier RGB_565 banding is gone ÃÂ¢ÃÂÃÂ the pixel-budget cap already covers its memory saving), and High/Ultra/4K add a bounded unsharp-mask pass so upscaled sources read crisp; the warm loop carries the same pass, so prewarmed pages are still instant cache hits; Low/Medium stay on the fast plain path
- Vega-Next providers built in: the Vega-Next fork's provider repo (same bare-array manifest shape, verified live) seeds alongside the official Vega repo ÃÂ¢ÃÂÃÂ existing installs pick it up, nothing is pre-installed

## 0.11.30 (continuous build only)

### Fixed
- Extension settings now actually apply (Yomi 1:1): the schema dialog binds the extension's own Preference objects to the source's own `source_<id>` store ÃÂ¢ÃÂÃÂ the file its code reads at search/browse time ÃÂ¢ÃÂÃÂ instead of the app's default prefs, so saved values (e.g. Comix content rating up to pornographic) reach the extension. Display already read the right file; the save was the silent half
- Add-a-source icons per type (phone + TV): CloudStream cloud, Nuvio phone, Vega speaker; every other row keeps its glyph
- Reader image quality up to 4K: new Ultra (150%) and 4K (200%) tiers, fresh installs default to Ultra, short-page decodes capped at 2160px wide so a full-quality decode can never OOM; tall strips still region-decode at full resolution from disk

## 0.11.29 (continuous build only)

### Fixed
- Manga detail crash on open (`Key "ch-ÃÂ¢ÃÂÃÂ¦" was already used`): some engines return the same chapter URL twice (scanlator copies / paged-list overlaps ÃÂ¢ÃÂÃÂ e.g. manhuatop chapter-48 twice) and chapter rows were keyed by URL. Lists collapse duplicates at the store and at display, and chapter, genre and reader-sheet rows carry index-disambiguated keys
- One icon language everywhere, artwork deleted: every Settings folder, ChoiceRow, TV source card, add-a-source row (phone + TV), webview-sites folder, site row and repo letter now wears the accent theme tile (accent wash + hairline + accent glyph, TMDB/MDBList brand letters kept); the 39 `ic_set_*`/`ic_ext_*` PNGs (~3.4MB) are gone
- Manga WebView opens the page you are on: the site chain returns the full detail/chapter URL first (a Cloudflare wall can only be passed on the page that raises it), extension site and install URLs after
- Manga search pages without end: per-engine next-page cursors with a load-more footer that keeps asking every engine with pages left (one page per pass, streaming in like page 1); results, counters and cursors live in a view-model, so coming back from a detail page keeps the rows instead of re-asking every engine
- Extension gates honoured: Aniyomi search now passes the extension's own default filter list (content-rating gates and kin), the way the manga engines already did
- Catalogue 3-dot: any catalogue from an engine with its own settings opens that same schema-driven dialog (shared provider-settings file, also used by the Extensions screen) right from the catalogue header
- Player top icon size: its own slider above the bottom one (20ÃÂ¢ÃÂÃÂ44dp, back/favourite/download/PiP/options/lock), applied to the top pills on next open
- Torrent paste honesty: the add dialog normalizes pasted links (magnets verbatim, bare info hashes magnetized with trackers, https prefixing) and the hint names the bare info hash

## 0.11.27 (continuous build only)

### Fixed
- Server sheet scroll lag while servers load in the background: every background batch re-measured the whole list and restored scrollY on a 350ms tick, fighting the finger and dropping frames. The sheet now tracks touch (observed, never consumed) and scroll-settle (via the ViewTreeObserver, so the panel's own glass re-bend listener is untouched): non-blank ticks under the finger defer to one trailing settle paint, paints under the finger skip the synchronous measure and never call scrollTo, and blank states still paint immediately (never-blank invariant kept)
- Glassy 3D icons everywhere they were still flat: all Settings detail rows (ChoiceRow leading glyphs) now wear the deterministic-disc + white-glyph badge; extension inner rows converted to the same glass language ÃÂ¢ÃÂÃÂ repo cards (gradient tile + hairline, real icon fills the tile, letter fallback in white), webview-sites folder (badge full-bleed, flat tile behind it removed), individual webview sites (glass tile + white globe), install/action fallback tiles, and the TV extensions-installed header (badge artwork instead of a flat tint)

## 0.11.26 (continuous build only)

### Fixed
- Wrong movie/series tags everywhere (universal, no per-extension code): a film listed with one episode wore Series + "Ep 1" and opened an Episodes (1) page with Play E1 (and multi-episode titles could sit under Movie). New central `screenTypeFor` differential ÃÂ¢ÃÂÃÂ exactly one episode on a site-scraper (CloudStream/.hiki/SkyStream/Aniyomi/Vega/Sora/Anymex/universal) plays and tags as a movie, two or more as a series, unloaded/empty keeps the declared tag; Nuvio/Stremio/IPTV/TMDB/tracker rows exempt (their namespaces type correctly). Applied at the detail page (both episode loads), the Aniyomi meta (a film is a single-episode anime), the poster type chip (cache-only count, repaints when episodes land) and the Dub/Sub pills (a corrected movie wears none)
- Nuvio same-pipeline (from NuvioMobile cmp-rewrite): season now comes from the episode's own season field first (URL-text parsing pinned every opaque-id tap to S1, so S2E5 played as S1E5 or found nothing), episode numbers never drop below 1, and a series with no episode in hand stands in S1E1 like the Stremio addon instead of an unqueryable undefined season
- Hold-menu Close: the slide menu gains a fourth band ÃÂ¢ÃÂÃÂ Details / Play / Library / Close ÃÂ¢ÃÂÃÂ so an opened menu dismisses with no action instead of forcing a pick (discs + glass stadium resized for four, both gesture sites)
- Servers surface in big batches: cross waves start 12 wide with a 400/800ms stagger (device/TV/booster caps and the stall watchdog untouched) so answers arrive 20-30 together, and the Sources sheet paints everything pending per 350ms window (400ms trailing, blank still paints now) in one cheap in-place sync that never cancels an in-flight extraction

## 0.11.25 (continuous build only)

### Fixed
- Series hold-play just sat on the detail page while movies played: autoplay waited on the FULL episode lookup before firing. It now fires the moment the lookup settles with the continue episode (history progress) or the first aired episode ÃÂ¢ÃÂÃÂ and a lookup that never settles still opens the player after a bounded 8s wait, with episode 1 resolving behind the player's own title card. Continue-episode servers are additionally prefetched once episodes land (the page prefetch only warms the first), so Resume taps start instantly
- AnymeX 1-to-1 with the AnymeX app (engine-level, no per-extension code): the app always hands getVideoList an episode link, so a movie tap now resolves the extension's own first episode instead of feeding getVideoList the title URL (which answered nothing); an empty answer gets one bounded owned-credential retry (re-resolved list matched by season+number, number-only fallback) before "no playable sources"
- Instant servers everywhere: hold-play on series no longer stares at the detail page (player opens within seconds on the live feed's first server, the sweep keeps filling behind), continue taps are prefetch cache hits, and the first-episode page prefetch still covers fresh series

## 0.11.24 (continuous build only)

### Fixed
- Series "no playable sources" on site-scraper extensions while movies from the same extension play (universal, no per-extension code): a series tap could carry a foreign episode id (TMDB-synthetic row or another engine's borrowed list) that the extension fed its own loadLinks/getVideoList as its playback credential and found nothing on. The origin's own episode list is now re-resolved once at play time and matched by season+number (number-only fallback for absolute anime numbering) ÃÂ¢ÃÂÃÂ only a different id swaps, an unreachable list or no match keeps the tapped id, so this only rescues taps. Nuvio/Stremio untouched (their addons need the TMDB-shaped request)
- Poster hold-menu ring: the single upper arc is now a full glass stadium (upper + lower semicircle) enclosing hint + discs, painted from the taskbar floating-bar recipe (theme surface at near-full strength, top-light falloff, 1px hairline) with the crown glow kept ÃÂ¢ÃÂÃÂ menu and taskbar read as one material on any poster

## 0.11.23 (continuous build only)

### Fixed
- SkyStream parity with the reference app (universal, no per-extension code): one plugin call waits the reference 90s (a slow token+playlist+key extraction that plays there was cut here at 45s and read as "no playable sources"), origin attempts get the full 90s budget, per-call stream cap 200 like the reference, protected-stream DRM grants carried to the player instead of a black screen, bundle plugins (one JS, many feeds) install one row per feed with manifest.providerId injected plus a headless reconcile of older installs, mirror-domain picker in the extension's settings gear stored as a manifest.baseUrl override, cold detail/episode budgets 30s for the engine
- Poster hold-menu slider rebuilt toward the reference arc: labelled Details / Play / Library discs on a dark-glass fan with a crown glow and a "Slide to explore" hint, all three always visible (discs are sized from the poster's own width ÃÂ¢ÃÂÃÂ the Library button can no longer collapse off narrow shelf posters); Play starts playback directly through autoplay, Details opens the page
- Tracker manga (AniList / MAL / Kitsu / Shikimori / Simkl shelves): manga opens in the Manga tab searched across every installed manga engine ÃÂ¢ÃÂÃÂ never as a movie/series page stuck on Episodes (0), never "This manga engine is not installed" (a stale link gets a "Search installed manga extensions" button instead of the dead end); hold-menu Play on manga opens the manga search, on collection rows too
- Anymex folder: the repos above plus the installed Sora / Anymex extensions below, browsed and managed in the one folder like the Anymex home

## 0.11.22 (continuous build only)

### Added
- Poster hold menu: holding any poster for 1 second fans out a semicircle with info / play / add-to-library ÃÂ¢ÃÂÃÂ slide left-right without lifting to pick, release to fire. Play opens the detail page in autoplay so playback starts the instant the first server lands (existing live feed); info opens the detail page; library saves the title. On Home shelves, catalog grids and detail shelves; manga rows open the manga detail instead of video autoplay.

### Fixed
- Tracker "no confident match" for later seasons: extensions that number a season's episodes absolutely (donghua season 5 as episode ~130) excluded every season entry by total, so nothing could match. Season-known watches skip the total guard and prefer the candidate carrying the season marker. Manga pushed to a service without manga lists now says it doesn't track manga instead of "no confident match".
- SkyStream origins answering empty in under a second: episode links resolve against the plugin's own episode list first (exact id, then same season+number, then same number inside the same title ÃÂ¢ÃÂÃÂ anime sites listing a split season as their own season 1), with the plugin's load error and episode count in the log; a title link that yields nothing gets one bounded origin re-search (strict normalised-title equality only) before "no playable sources". StreamResult also carries the plugin's own name/size/isM3U8 flag through.

## 0.11.21 (continuous build only)

### Fixed
- Sources blank at the bottom-append for real (scrolled last, a server lands, box emptied): every scroll restore is clamped to the height just laid out (no blind Int.MAX_VALUE/stale keepY past the content), and engine chips sync in place instead of a removeAllViews strip teardown + full panel remeasure on every new-engine arrival ÃÂ¢ÃÂÃÂ scrolling/loading freely can no longer blank the box
- Mangayomi chapters + pages: site-relative page URLs resolve against the chapter's own origin when the install carries no site base (relative pages dropped while absolute headers survived ÃÂ¢ÃÂÃÂ the same-header-everywhere class), page arrays prefer page-shaped keys over header/cover arrays at every level, page items accept image/src/originalUrl shapes, bare top-level chapter arrays count as chapters, and the engine gains matchAll/flat/flatMap/fromEntries/padStart/padEnd/allSettled/any/queueMicrotask/localStorage/structuredClone (same missing-builtin engine-failure class as replaceAll/at/hasOwn)

## 0.11.20 (continuous build only)

### Fixed
- Sources never blank while servers exist (bottom-append class: rows on screen, a server lands, the box emptied while the footer kept counting): a paint that would leave zero rows over a non-empty list recovers on the same frame, and blank paints bypass the coalescer ÃÂ¢ÃÂÃÂ the box holds its rows no matter what lands while scrolled last
- Hold-speed badge at the top-center (reference 2x pill): centered pill just inside the top edge; hold-path only, hides on lift
- PiP close kills everything: the ÃÂ¢ÃÂÃÂ silences + finishes the player, so video and audio both die with the window on both callback orders; expand-back and plain backgrounding untouched

## 0.11.18 (continuous build only)

### Fixed
- Sources invisible-until-touch at fast loads and first overflow (PlayIMDb class): engine chips restyle in place instead of a full strip teardown per tick, scroll restores skip no-op targets and follow only after the taller layout lands ÃÂ¢ÃÂÃÂ same fast waves (8 parallel, 500/550ms paints), no slowdown, blank-again at any depth impossible
- Press-and-hold speed badge: new Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ "Show speed on player" toggle (ON by default); while the finger stays down a small pill (2xÃÂ¢ÃÂÃÂ4x + arrows) sits at the right edge above the centre, hides on lift; the manual speed pill never shows it
- Mangayomi/Anymex manga parity from the real module sources: detail envelope unwrapped ({ok,data}, nested list/data wrappers), warm + one retry before 0-chapters, scheme/site-relative page URLs resolved, document/inline/split-junk URLs dropped, and header/divider images repeating across 3+ chapters filtered as chrome ÃÂ¢ÃÂÃÂ same pages as the Mangayomi app
- Glass episode UI is ON by default (toggle in Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Episode UI still switches all three layouts)
- Backup speed on big sets ("Backing upÃÂ¢ÃÂÃÂ¦ 112/1303" class): 16-wide parallel encode, transient/hidden files skipped, bigger stream buffer ÃÂ¢ÃÂÃÂ same format, same restore

## 0.11.19 (continuous build only)

### Fixed
- Sources blank at the bottom + jump-to-top when a server lands while scrolled last (15-instant class): paints now measure + lay out synchronously (no post-vs-measure race) and restore an content anchor (the row being read re-seats exactly); bottom follows only when already there
- Engine chips never clip ("Nuvio 65" sliced class): pill width is measured with the drawn typeface + flags plus safety
- Sources box reads big (red-marked): tight halo geometry on the full-page panel
- Hold-speed badge sits middle-up at the right edge (was low); hold-path only, hides on lift
- Mangayomi runtime parity: replaceAll/at/hasOwn polyfills (missing built-ins killed catalog/detail/pages while working in the Mangayomi app), honest JS-error outcomes on pages, title-card chrome filtered from page 1
- IPTV channel pages gain "More from this playlist" (same group first, 24 max) like the reference app

## Unreleased (continuous build only)

### Fixed
- Sources rows blank while the footer counts servers (log-proven 24 adopted then chooser empty, sections=1, rows=0, no rowErr): the incremental append path is removed ÃÂ¢ÃÂÃÂ every paint now fully rebuilds (bounded by the 750ms coalescer), so on-screen rows always match the session; blank paints carry full diagnostics (visible/rendered/onScreen/child/builtSig/sig/keep/rowErr) and remeasure the scroller chain too
- Sources server box runs the red-marked length: full-page height (1.0, was 0.98) and a true edge-to-edge window (no halo oversize that clamped into side gaps), so the list reads as its own page
- Manga same 2 previews in every chapter of every title, universally (Ex-Love Review / My Meddler in Love class): any webtoons.com viewer chapter now prefers its own imageList strips regardless of owner engine (Tachiyomi engine gains the same native reader), preview/thumbnail URLs filtered at all layers, and a page set repeating verbatim for another chapter reports honest empty instead of painting repeats
- New-profile picture row clipped to a sliver (red-marked 7th tile): the tile row scrolls sideways now, so all 8 gradients + the storage tile are fully drawn on any width
- TV repo folder bouncing straight back to Home with focus on the Home rail button: the rail now fires on Down (tvPress) instead of Up (clickable), so the opening press's trailing Up can never activate Home; folder + repo pages already park focus on Back
- Sources invisible-until-touch fixed correctly (below-fold append class): stable row diff (steady ticks touch no view; tail appends never tear down), first-overflow no longer auto-follows to the bottom, scroll restores after the new measure (double-posted), and the hierarchy feedback repaint is removed ÃÂ¢ÃÂÃÂ a touch no longer finishes the layout
- Sources box runs the red-marked length: full-page status line is smaller (8.5sp, 2 lines locked) and the room keeps one halo + 4dp instead of two + 8dp, so the panel grows
- Manga empty chapters recover (primed details+chapters retry; empty answers report honestly instead of silent 0), same-cover pages collapse by query-stripped URL at engine + reader layers (signed-query covers report locked/walled), and page headers carry Referer + Origin + UA (hotlink 403 class)
- Anymex chapters scan deeper/wider (depth 4, 800 nodes, href/id fallbacks) so nested chapter arrays are not reported as no-chapters
- New-profile pictures wrap into two rows (no sideways scroll/sliver) and storage photos pass through a crop sheet (pinch 1x-4x zoom, drag to fit, circular preview, center-square crop saved device-local)
- Sources blank at ANY depth fixed (3rd page and beyond): the list now syncs in place ÃÂ¢ÃÂÃÂ rows/headers reused by stable key and moved, never torn down ÃÂ¢ÃÂÃÂ so a server landing in any section cannot blank the rest; scroll is preserved by position at every depth
- Servers surface sooner with no extra load: wider search waves (8 at once, 700ms gaps) with the same device-capped maximum and shorter head-starts only ÃÂ¢ÃÂÃÂ per-provider budgets untouched ÃÂ¢ÃÂÃÂ plus 500ms paint coalescing; bursts still collapse into one paint so big searches never freeze
- Manga paid/external chapters (MangaUp Global class): external chapters open the publisher page in the WebView with an honest "external chapter (paid)" outcome instead of a dead chapter
- Manga same heading image repeated in every chapter: at-home pages get the same single-image collapse guard as module pages, and Anymex modules accept string-URL chapters plus slug/path/endpoint/chapterId shapes so nested chapter arrays are no longer "no chapters"
- Tachiyomi chapter fallback: an empty combined update now tries the legacy chapter list directly before reporting empty
- Manga tracker sync: opened chapters push manga progress to AniList + MyAnimeList (other services honestly need those two), and Sync history also reports manga reading progress with chapter numbers; done lines read "chapter N"
- Player sheets never overlap the buttons behind them: opening any dialog hides the controller + top bar instantly and restores exactly what was there on close
- Version 288/0.11.17

## Unreleased (continuous build only)

### Fixed
- Sources rows invisible until touched even with servers in hand (log-proven on the fixed build: zero chooser-empty, 23 in session, 0 drawn): the list lives in the panel's ScrollView and paints did layout-only on the list ÃÂ¢ÃÂÃÂ the scroller kept the old content height so new rows sat at zero height until a touch scrolled. Every effective paint and the post-show sync now remeasure the parent too (requestLayout + invalidate, never layout-only), a blank screen bypasses the 750ms paint coalescer, and a paint whose signature matches never skips while the screen is blank
- Playback dying on `MissingKotlinParameterException ... LoadLinksData ... missing id` (Hindi class): a cached episode payload predating the installed provider build ÃÂ¢ÃÂÃÂ repaired universally before loadLinks by re-minting the missing identity from the episode/title being played (non-JSON payloads untouched, good payloads never rewritten); anything else missing still heals through the fresh re-resolve. The error panel also shows one human line now instead of raw `at ÃÂ¢ÃÂÃÂ¦` frames (full stack stays in the log)
- "Page parsed OK, but produced no stream links" failing the tap (TheMoviesFlix class): the clean-room retry was origin-only, so a non-origin CS3 provider answering pure empty-success never got its bounded fresh-runtime retry ÃÂ¢ÃÂÃÂ non-origin CS3 now gets the same single retry on pure empty-success only (walls and deserialization failures excluded, same per-provider cooldown)
- Comick catalogs stuck on "Comick API empty": the API host is tried across its known hosts (api.comick.fun ÃÂ¢ÃÂÃÂ api.comick.io) with the first JSON answer winning, so one dead host reads as a slower catalog instead of a permanently empty one
- Anymex manga catalogs blank with no Verify offered ("Unexpected end of JSON input" class): the module path never warmed the site ÃÂ¢ÃÂÃÂ an empty module answer now earns one offscreen browser warm (per-host spaced) plus a module retry before the failure is reported, and wall-shaped errors still mark the site for Verify
- Manga chapters painting the same image everywhere (webtoon class): any page equal to the detail poster is now dropped at all three page layers (Tachiyomi engine, Anymex module, reader) ÃÂ¢ÃÂÃÂ a covers-only module reports honest empty instead of serving the poster as every page
- Profiles picker and creation: every profile carries a picture ÃÂ¢ÃÂÃÂ 8 built-in gradient tiles or a photo from storage via the system picker (no storage permission needed; kept device-local at 512px, outside snapshots/backups) ÃÂ¢ÃÂÃÂ with a new creation sheet (preview + picture row + name) and avatar rows
- Version 285/0.11.14

### Fixed
- Sources sheet truly blank while the footer counts servers (log-proven: 24 adopted then "chooser empty", sections=1, rows=0): the incremental path only counted NEW rows, so a steady-state paint logged a false empty and stacked another Searching card ÃÂ¢ÃÂÃÂ and a paint that drew nothing became the layout future paints extended, a permanent blank. The empty branch now fires only when zero rows are actually on screen, row failures are captured into the log line (rowErr=ÃÂ¢ÃÂÃÂ¦), a true blank forces a full rebuild on the next tick plus a second traversal after measure
- Manga chapters showing the same images in every chapter: pages without their own image fell back to the chapter URL itself, so every page downloaded the same chapter/cover bytes ÃÂ¢ÃÂÃÂ Tachiyomi-engine, Anymex-module and reader layers now all drop blank/chapter-URL pages and de-duplicate by URL in story order; Anymex page search also reads nested shapes ({data:{pages}}, {images}, ÃÂ¢ÃÂÃÂ¦) instead of only top-level pages/list, and a covers-only answer matching the detail poster reports honestly (locked/walled) instead of painting repeats
- Real brand tiles for every settings option, not just sub-folders: TMDB dark-cyan tile, MDBList blue M, Anime purple, plus a fixed tile per family (player orange, TV indigo, network sky, privacy emerald, ratings gold, ÃÂ¢ÃÂÃÂ¦) on all section headers, all sub-folder rows, TV pane rows and every card heading ÃÂ¢ÃÂÃÂ original lettering in the reference tile language, deterministic per key
- Webtoons chapters all showing the same 2 covers: page scrape read every image on the viewer page (covers included) ÃÂ¢ÃÂÃÂ it now reads the episode's own `imageList` strip block in story order, so each episode gets its own pages; a locked episode (empty list) reports honestly instead of serving shared covers, and JS-module pages without headers now carry the chapter as Referer
- Manga pages refused with no Cloudflare wall in sight: hotlink guards check the chapter Referer, not the site root ÃÂ¢ÃÂÃÂ Tachiyomi-engine pages now send the page's own URL as Referer (resolved against the extension base when relative), site root only as the last resort
- Sources rows blanking again after every tick until touched: the settle guard compared sizes only, so same-count ticks still re-ran layout+invalidate+scroll and kept rows mid-layout on slow devices ÃÂ¢ÃÂÃÂ paints now hash the actual server set, and identical ticks touch no view at all
- TV server pills bleeding past their box: pill and card rows now clip to their own rounded outline and carry bounded (masked) ripples, so focused/pressed highlights can never paint outside the panel on TV or phone
- Provider picker hiding which install a row is ("5 sources ÃÂÃÂ· AniKoto ÃÂÃÂ· AniKoto ÃÂÃÂ· +1"): pack rows now append their repo(s) and every expanded member names its engine + repo ("CloudStream ÃÂÃÂ· Codegeasse Repo")
- Self-made colourful badges for every inner settings row (section headers, sub-folder rows, TV pane rows): navy ring + deterministic saturated disc + white glyph in the folder-badge language ÃÂ¢ÃÂÃÂ same row, same colour, everywhere
- Settings Stats row finally wears its round chart badge on phones (it was still drawing the old red-bars vector ÃÂ¢ÃÂÃÂ only the TV pane used the badge), and the Settings "596 installed" shortcut card wears the new installed-extensions folder badge instead of the generic puzzle glyph
- Logs & Diagnostics and Install-.cs3 badges re-cut centred with symmetric margins exactly matching the Stats reference (the shipped Logs badge filled edge-to-edge with no margin, which crowded its row's title; the .cs3 badge sat slightly small/off-centre)
- Webtoons manga for real (log-proven Cloudflare wall on the JS module): native chapters + pages need no JS at all ÃÂ¢ÃÂÃÂ one viewer fetch yields the whole episode sequence (verified 47/47 sequential on the live site) and every full-size strip inline, with the webtoons Referer on strip requests; the reader's "(js)" label leak is fixed at both error sites (chapter + next-chapter), so a listing outcome can never again pose as a page error
- Sources rows blanking ~1-2s after every live tick until touched: the sheet never settled during a search ÃÂ¢ÃÂÃÂ every watcher tick re-ran sync+rebuild+layout+scroll+rebend whether or not anything changed. A paint whose set matches the last one now touches no view, the hint tally ticks at 1.5s instead of 600ms, and every effective paint ends with an explicit invalidate (layout + draw, never layout-only)
- TV detail seam where the sharp hero art met the blur (a visible colour line): the hero melt now runs to fully opaque black at the boundary, dissolving the art completely into the darkened blur below
- TV release details crowding the episodes: the episodeÃÂ¢ÃÂÃÂdetails breathing gap grows 18dp ÃÂ¢ÃÂÃÂ 40dp and now applies to every TV series layout (was: poster-grid only), so the shelf and the details read as separate blocks on dense phone-width TV windows
- New round badges for TV & Remote, Stats and Webview Sites (same navy badge language, background-free, untinted) plus a fixed Nuvio badge: the shipped Nuvio art was a mis-cropped fragment rendering tiny in its row ÃÂ¢ÃÂÃÂ it now carries the supplied black play-mark badge, full-bleed like every other engine row
- Globe "Couldn't determine this extension's site": one universal chain behind all six buttons (extension site ÃÂ¢ÃÂÃÂ the install's own manifest/site URL ÃÂ¢ÃÂÃÂ a site stashed in extra ÃÂ¢ÃÂÃÂ the host of the open manga/chapter page), so an engine whose extension will not load still opens its real site; the toast stays only when every link is empty
- Manga chapters dying on walled sites and hotlink-guarded CDNs: the page list warms the site once before the stale-entry retry (the chapter list already did), and page requests always carry a Referer (the source's own, else the site root) so the plain-client fallback is not refused
- Next-episode drops to an unrelated mirror: the adopted list starts on the just-watched server when the fresh list carries the same row (same provider + name, else same URL), and the full cross-extension pass is bounded at 90s with an honest "took too long" instead of hanging on "Loading episode"
- TV episode shelf running straight into the release details with no air: a breathing gap between the poster-episode panel and the details below on TV series pages
- Round badge icons for every Settings folder and every Extensions add-a-source row: 37 user-designed artworks, cropped to the badge only (no scene background, no captions, transparent outside the rim) and drawn untinted ÃÂ¢ÃÂÃÂ Stats, Profiles, all 18 folders, all 17 engine/install rows, the Webview-sites folder; Nuvio + the spare moon badge keep their prior art until their designs arrive
- TV detail blur toggle that visibly did nothing: the sharp art was painted in the FIXED backdrop so it never scrolled away ÃÂ¢ÃÂÃÂ it now lives in the scrolling hero item (scrolls off like the reference client) over the blur-only fixed backdrop, with a gradient melt at the header's bottom edge
- Sources server rows hiding ~1-2s after every tally change until touched: the hint line was WRAP_CONTENT so each tally remeasured the whole panel ÃÂ¢ÃÂÃÂ its height is now locked at the 4-line cap, text swaps move nothing
- Manga genre-chip taps searching the TITLE instead of the tag ("Fantasy" listed titles with fantasy in the name): chips now arm a real tag search ÃÂ¢ÃÂÃÂ the extension's own genre filter runs with an empty keyword where one exists, "Search" scopes to the title's engine and "Global search" asks all, results keep only tag-holders (tag-less results are kept, never hidden for being unknown), and a Tag pill with a clear button shows the armed tag
- Server cards are rectangular full-page cards one-to-one with the reference Sources screen (was: round pills inside a rounded box): red provider line + red size badge on top, bold title, filename block, wrapped fact chips (1080p/HEVC/Hindi/MKV ÃÂ¢ÃÂÃÂ new ServerMeta.chipsOf, never invented), 14dp corners on phone and TV alike
- Manga genre/tag search hanging on "Asking your enginesÃÂ¢ÃÂÃÂ¦" forever: each engine's search is now bounded at 25s, so one hung site yields its (empty) share instead of holding the whole join hostage ÃÂ¢ÃÂÃÂ partial results still render
- Repo folders showing letter avatars (C/C/P/A/A/C) while the reference shows real icons: the repo file's own `iconUrl` is now stored (new Cs3Repo.iconUrl, persisted + merged) with the GitHub/GitLab owner avatar as fallback ÃÂ¢ÃÂÃÂ the letter is the last resort
- TV episodes not opening in cinema mode: TV keeps its own layout pref (Auto = cinema grid), so a phone-side List choice can never drag the TV back to rows; the first TV header cycle writes the TV pref and sticks
- TV episode-panel download button with no icon: material Download glyph (the drawable's fixed white fill vanished under some TV themes)
- TV ratings badges cut off with horizontal scroll ("PÃÂ¢ÃÂÃÂ¦" badge): the strip wraps now (FlowRow), so every badge is on screen with no swipe; the TV overview taps open to full text
- TV Select Provider box cramped with "Select Provider" wrapping ("R" on the next line) and a tall empty header: single-line title + compact global pill in one row, one-line subtitle, dark glass container, taller grid room
- TV rail "HIKARI" wrapping ("HIKAR/I"): single line, tighter tracking
- TV detail blur-merge art (Settings ÃÂ¢ÃÂÃÂ TV & Remote ÃÂ¢ÃÂÃÂ "Blur-merge detail art", off by default): fit image on top with its blurred copy filling and merging below ÃÂ¢ÃÂÃÂ no cropped full-bleed background
- Server list is a full-page Sources screen now, like the reference: fullscreen "Sources" page instead of the small floating box, provider chips with live server counts ("All 74", "HdHub 23"), engine sections with counts, file-size badges on rows that state one, and the live cross-extension status in the hint line. Download mode keeps its "Download from" title
- Meta-provider servers land in seconds, not ~50s (log-proven on CineStream/Unabomber: 248 servers in 52s while the reference app shows mirrors in under 3s): once the first plugin server is in hand and 3s have passed, the title's own extension hands it over immediately and the rest fill in through the background sweep ÃÂ¢ÃÂÃÂ universally, no per-extension code
- Signed expiring links 403ing in the player (Castle on img1.hsxcon.com `auth_key`/`expire` m3u8, "Playback failed [ERROR_CODE_IO_BAD_HTTP_STATUS] Response code: 403"): unknown hosts serving signed-query links now get the apex Referer like the known hotlink hosts instead of a bare request, and hsxcon/hsx joined the Referer-mandatory set ÃÂ¢ÃÂÃÂ universally, not one host's fix
- Terabox-family mirrors that never resolved (new hosts + `/sharing/` and `/share/` link shapes fell through the `/s/`-only key parse and the declared host list, log-proven errno=105 with sign=none on 1024terabox): the share-key parse covers all three shapes and the mirror list grows to teraboxapp/freeterabox/terashare/tbx; the shareid+uk parse scans the whole metadata answer recursively, the sign/timestamp parse accepts wider spellings, and a refused list falls back to the canonical backend hosts (bounded, same key+credentials) before reporting honest-empty
- Every extension's Home shows 5ÃÂ¢ÃÂÃÂ6 categories (trackers included ÃÂ¢ÃÂÃÂ some showed 1ÃÂ¢ÃÂÃÂ2): an extension with fewer than 6 live rows gets honest slices of its own items (Trending Now / Latest / Top Picks / Popular / Fresh Finds) with unique keys until 6 rows, so nothing looks bare and nothing is invented
- Catalogues endlessly page: up to 3 consecutive sparse empty pages are stepped over before a list is declared done (plus streak reset on success/refresh/search), so scrolling keeps loading instead of stopping at the first gap in a long catalogue
- Extension rows carry a country+language flag read from the repo listing itself ("ÃÂ°ÃÂÃÂÃÂ®ÃÂ°ÃÂÃÂÃÂ³ Hindi", "ÃÂ°ÃÂÃÂÃÂ¬ÃÂ°ÃÂÃÂÃÂ§ English", ÃÂ¢ÃÂÃÂ¦ ÃÂ¢ÃÂÃÂ Hindi/Tamil/Telugu/Malayalam/Kannada/Bengali/Desi, English, Spanish, French, German, Italian, Portuguese, Russian, Turkish, Arabic, Japanese, Korean, Chinese, Indonesian, Vietnamese, Thai); listings that name none show none ÃÂ¢ÃÂÃÂ never guessed
- Repo folders read like extension cards: name + plugin count on top in full width, Copy/Refresh/Delete in their own glass row beneath (was: three trailing buttons squeezing the name), with the repo's real icon (repo file iconUrl, else owner avatar) and the letter only as last resort
- Manga tags stay in the manga tab: tapping a genre chip opens the manga search inside the Manga tab instead of jumping to the global Search tab
- Manga chapters failing with "Refresh Chapter List" while the same extension reads fine in the reference app: the page list gets one retry on a freshly re-resolved chapter entry through the same combined call the chapter screen uses (old and Kei sources alike) before the failure is reported
- Multi-source manga extensions spamming the list with "MangaDot (7)" ÃÂ¢ÃÂÃÂ¦ "(14)": colliding source names are disambiguated with the site host ("MangaDot ÃÂ¢ÃÂÃÂ¢ mangadot") Mihon-style, numbered ("MangaDot (1)" ÃÂ¢ÃÂÃÂ¦) when the host is the same or absent, and host+suffix+number inside a shared host
- TV detail art goes full-bleed: the Settings ÃÂ¢ÃÂÃÂ TV & Remote toggle is now "Full-bleed detail art" and paints the art edge-to-edge, top-anchored (faces/title art stay in frame on tall art) instead of a fit strip with blurred bars down both sides; the default path keeps the cinematic blurred fill, also top-anchored for poster-only titles
- TV detail spacing tightened: slimmer poster-shelf padding, smaller hero-poster gap, wider non-poster text column, tighter episode-panel edge
- Sharper detail backdrops everywhere: wide art loads at w1280 instead of w780
- Manga "All engines" search streams in: every engine is asked at once, each bounded at 25s, and each answer appends the moment it lands (the grid fills while stragglers are still working ÃÂ¢ÃÂÃÂ footer counts "N engines still answering") instead of one hung site holding the whole join hostage
- TV home hero art drops instantly on provider switch (was: stale art lingered until the next load)
- Sources sheet hardening: explicit layout on open and every live append (no more blank-until-touched), guarded rebuild, fallback sections so the list always renders
- Real flag images in every provider chooser (Home picker, TV Select Provider, extension rows, collection packs/members): the country's actual flag over the network with the emoji flag as offline fallback ÃÂ¢ÃÂÃÂ never a broken tile, never guessed; Bangladesh split from Indian languages (Bangla/BD/Dhaka/BDIX ÃÂ¢ÃÂÃÂ ÃÂ°ÃÂÃÂÃÂ§ÃÂ°ÃÂÃÂÃÂ©), well-known names flagged by name, anything naming no country shows none
- Server rows draw real codec-badge logos (4K Ultra HD, Dolby Vision, Dolby Atmos, HEVC/x265, Blu-ray, DTS) from bundled artwork, with Atmos/DD+/TrueHD/DTS detection on the name/details/url ÃÂ¢ÃÂÃÂ text pills remain for facts with no logo
- TV detail follows the reference client when "Full bleed and blur detail" is on (Settings ÃÂ¢ÃÂÃÂ TV & Remote): the sharp art lives only in the header while everything scrolled to (cast, details, episodes) moves over its blurred background ÃÂ¢ÃÂÃÂ no more whole-page sharp image behind the cast list; the toggle genuinely changes the screen now
- Sources sheet no longer stacks "SearchingÃÂ¢ÃÂÃÂ¦" cards or freezes on big searches: the placeholder is a singleton, and the hierarchy listener paints through the same 750ms coalescer as the live watcher instead of a full rebuild per landed row ÃÂ¢ÃÂÃÂ servers appear instantly as found
- Image badges for every server fact (1080p/720p/480p/360p/HD, HLS/MP4/MKV, DD+/TrueHD) in the same pill language as the UHD/Dolby set ÃÂ¢ÃÂÃÂ text pills remain only for facts with no artwork
- "This extension only" searches that extension fresh: the warm-start from the last successful URL is skipped for a narrowed search (it used to replay the "My selected servers" pick instead of the extension's own results)
- Next-episode switch is bounded and honest: the origin fast path gives up after 45s into the full pass instead of hanging on "Loading episode" forever, and the episode line only advances when the new episode's servers are adopted (no more "Ep 3" label over the previous episode)
- Provider flags reach every row: substring matching ("donghua" in "DonghuaStream", "anime" in "AllAnime") behind the whole-word pass, short tokens staying word-only ÃÂ¢ÃÂÃÂ still matched from real tokens, never guessed
- Same extension from two engines folds into one row ("AllAnime" once, "Nuvio ÃÂÃÂ· Anymex" beneath): tapping it opens the engines to pick from (single tap picks one engine's copy, hold multi-selects as before)
- Manga chapters no longer show "24 titles (js)": nested chapter arrays are found by shape, empty lists get one fresh re-resolved retry, and the catalog outcome is never shown as the chapter error again

### Added
- File size badge API on ServerMeta (sizeOf) feeding the Sources screen rows

### Fixed
- Player no longer fails at 30s while the title's own extension is still working (log-proven: Unabomber's 248 CineStream servers landed 52s after the tap, 22s after "No playable sources received"): with nothing in hand and the origin unsettled, the player now waits on (bounded 150s total, "Still searching for serversÃÂ¢ÃÂÃÂ¦" on the cover) instead of failing, and sweep verdicts written while the origin works no longer fail it either ÃÂ¢ÃÂÃÂ a settled origin or a finished search still fails fast exactly as before
- Video decoder choice (Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls ÃÂ¢ÃÂÃÂ Video decoder, and the player gear menu ÃÂ¢ÃÂÃÂ Decoder): Best (auto, default ÃÂ¢ÃÂÃÂ hardware first with software fallback plus the existing automatic hardware rebuild on stutter), Hardware only (software decoders forbidden from the first frame), Software only (software preferred). A forced choice that stutters earns one prompt per server ÃÂ¢ÃÂÃÂ "Video is lagging (N dropped frames on <decoder> with <mode>). Shift to Best (auto)?" ÃÂ¢ÃÂÃÂ Shift rebuilds on Best at the same position, No keeps the pick for that server
- TV studio plates are logo-only now (no more "HBO HBO" double wordmark): the name text beside the logo is gone on TV; a studio without logo art still shows its initials tile, and the phone row below is untouched
- Terabox errno=105 on mirrors whose share pages carry no sign data (log-proven `sign=none` on 1024terabox): the list call now also sends the share's own `shareid`+`uk` from the metadata answer ÃÂ¢ÃÂÃÂ the web client's own identifiers ÃÂ¢ÃÂÃÂ alongside the short key instead of the short key alone; presence is logged for the next report
- "Same extension, same title, plays in the CloudStream app, no servers in Hikari" (universal, all CloudStream extensions ÃÂ¢ÃÂÃÂ reported on CineStream/Unabomber with VaPlayer+VegaMovies rows in CloudStream and "No playable sources received" in Hikari): the extension ANSWERED with zero servers ÃÂ¢ÃÂÃÂ the silent-fan-out-failure shape where a meta provider's internal sources all die on poisoned runtime state (an empty dynamic-URL table from a failed init at plugin load, a rotated domain, a transient upstream outage on the first run) and success-with-nothing is reported as the title's answer. The title's own extension now gets one bounded clean-room retry before anything is declared: fresh lock, reloaded plugin instance (re-runs the plugin's own load/init), evicted title + episode caches, re-resolved episodes for series, one full-budget extraction ÃÂ¢ÃÂÃÂ cooldown-gated per extension and origin-only, so a genuinely empty title costs one reload instead of one per sweep; a site wall the extension itself reported (refused/bot-check/dead page) and a deserialization failure (which keeps its own self-heal) never trigger it, and the honest "no servers" still stands when the retry is also empty
- TV ratings/production shown twice on the detail page (ratings strip + studio plates in the hero, then the same ratings line + production row again below): on TV the lower DetailsBlock hides its headline line and the lower ProductionRow is skipped ÃÂ¢ÃÂÃÂ the hero plates stay the single copy, while status/country/language/votes/release/director/writers below are kept
- TV glass toward the CloudStream-desktop reference (rail, top-bar pills, home header, hero chips, shelf headers, dialogs, settings cards share one frosted dark-glass + hairline-border language; phone UI untouched)
- Extension repo rows collapsing the name to "Re:ÃÂ¢ÃÂÃÂ¦" when an Update is available (AllForU-style listings): Test/Uninstall/Update/Install/settings moved into their own row below the name inside the glass card, so the name always has full width
- Pinch-to-zoom also driving timeline/volume/brightness: the pinch owns the surface ÃÂ¢ÃÂÃÂ multi-finger touches skip tap/scrub/vertical entirely, and scrub/vertical blocks only run single-finger
- Terabox hardening from code research (no new device evidence in the latest log): the share-page signature parse accepts wider spellings, 10ÃÂ¢ÃÂÃÂ13 digit timestamps normalized to seconds, and entries without download links are counted in the log; honest-empty kept
- Closing the PiP window left audio playing: dismissing PiP now pauses + releases the player (background PiP playback itself keeps working)
- TV mouse mode never clicked where it pointed ("mouse button does nothing ÃÂ¢ÃÂÃÂ the dpad still works normally"): the root key drive moved the circle cursor AND the focus on every arrow press, while OK fell through to the focused row. Arrows now move only the cursor and OK dispatches a real synthetic tap at the cursor position (the same DOWN+UP technique WebViewActivity's own cursor uses), repeat-guarded ÃÂ¢ÃÂÃÂ whatever is under the circle is what gets pressed
- Focus jumping to the Home rail + phantom double taps ("click anywhere and the dpad goes to Home; opening a repo bounces me back to Home"): a held OK re-fires Down and only the tvPress/tvToggle/hero handlers swallowed repeats ÃÂ¢ÃÂÃÂ plain clickables (rail rows, cards) answered every echo, so after any navigation the repeats landed on the new screen's focus (often rail Home) and one tap walked two screens. Repeats of the select keys are now consumed once at the root on TV (remotes and keyboards alike), taps debounce 350ms per control, and tab switches drop rapid duplicates
- TV home hero filling the whole screen: the banner is now about a third of the viewport (capped, matching the reference client's home) instead of over half ÃÂ¢ÃÂÃÂ shelves stay visible under it. The user's own hero-size setting still scales from there
- TV detail page, toward the reference layout: the IMDb/TMDB/MAL-style ratings strip and the studio/network production plates now render on TV (both were phone-only), Play is the solid white pill with a bookmark toggle beside it, and the episode panel header carries "Mark Season Watched" plus the Anti-spoiler toggle ÃÂ¢ÃÂÃÂ while on, episodes with no finished watch entry draw a blurred still with "Episode N" and "Hidden to avoid spoilers" instead of their title/overview (finished episodes always show). Phone + TV episode lists all honor it
- TV rail slimmed toward the reference icon rail (96dp ÃÂ¢ÃÂÃÂ 84dp); the focused tab still expands into its labelled pill
- Terabox `share/list errno=105` persisting on 1024terabox shares (log-proven: shorturlinfo errno=0, sekey=none, share-page Referer + browserid + dir/root already exact): the list call never carried the share page's own `sign`+`timestamp` (Baidu-family request signing ÃÂ¢ÃÂÃÂ public shares have no sekey at all, so the old missing-sekey theory was wrong). Both are extracted from the share page's embedded data and appended to every list call (folders included), their presence is logged, and the honest-empty report is kept when the API still refuses
- Player pinch-to-zoom (Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls ÃÂ¢ÃÂÃÂ Gestures, OFF by default): switching it on lets a two-finger pinch scale the video surface 1xÃÂ¢ÃÂÃÂ4x about its center (surface only, never the controls); the zoom resets on every server change and a pinch never toggles the controls on lift
- Telegram channel headers show the channel totals ("216 photos ÃÂÃÂ· 3783 videos", the same server-side totals the official clients print ÃÂ¢ÃÂÃÂ two limit-1 index reads, no messages fetched); public channels without an account show the loaded video count instead
- Installed extensions showing Install again in their own repo (Reanime installed from AllForU still offering Install, reported for many extensions on every device): versioned-build repos rename the file on every upstream bump (`Reanime-v24.cs3` ÃÂ¢ÃÂÃÂ `-v25` ÃÂ¢ÃÂÃÂ `-v26`), so the installed copy's key could never equal the listing's key. File identity now carries a version-stripped lineage key (`owner/repo/reanime.cs3`, trailing `-vN`/`_vN` only ÃÂ¢ÃÂÃÂ bare numbers like years are never stripped, so different files can't match or uninstall each other), and every install/update/uninstall/match check flows through it: the row converges on Installed, and on Update when the new build's hash differs
- Terabox `share/list errno=105` with `shorturlinfo errno=0` (verified byte-identical against the reference client's own calls: same app_id/channel/clienttype, same UA, no sekey anywhere in its flow ÃÂ¢ÃÂÃÂ the sekey added last round is kept but was never the gap): the requests now match the reference exactly (share page itself as Referer on the API calls, empty `dir=` alongside `root=1`, per-session `browserid` cookie), and ÃÂ¢ÃÂÃÂ the visible bug on the latest build ÃÂ¢ÃÂÃÂ a share page is no longer handed to the player as a fake "1 server" when the API refuses: the lookup reports no servers honestly with the errno in the log instead of dying CONTAINER_UNSUPPORTED on HTML
- App dying right after launch (`Unable to load PublicSuffixDatabase.list resource`, caused by `Platform applicationContext not initialized`): OkHttp 5 reads its suffix list through the application context, and nothing ever set it (androidx-startup is stripped/disabled in this build). `OkHttp.initialize` now runs first in `HikariApp.onCreate`, before any thread can issue a request ÃÂ¢ÃÂÃÂ every cookie-touching request on every dispatcher thread was throwing this
- Download server sheet freezing and getting the app killed on titles with hundreds of servers (547-row "Download from"): every landing server ran the full sync+sections+rebuild+layout pass, saturating the main thread. Live ticks are now coalesced ÃÂ¢ÃÂÃÂ at most one paint per 750ms with a trailing paint so the last servers still land; open still paints immediately
- Origin plugin handing loadLinks a dead page (BingeCloud ÃÂ¢ÃÂÃÂ aiometadata URL answering HTTP 404, "no stream links found on the page. The title page itself: gone"): the stale-payload self-heal now covers dead data pages too ÃÂ¢ÃÂÃÂ a 404/410 on the plugin's page url triggers one fresh re-load() plus one retried loadLinks (live pages, bot walls and timeouts are untouched, and an unchanged re-load retries nothing); the honest 404 note still stands when the retry also fails
- Network-stream Terabox shares playing nowhere ("no server found" on a link that plays on iteraplay): tokens and cookies are now read from the SHARE page first (/main is only the fallback ÃÂ¢ÃÂÃÂ most mirrors embed the jsToken in the share page, while /main no longer carries it), every API errno is written to the shared log so the next report says which call refused, and the stale-session retry re-reads the share page too
- Network-stream Diskwala/MDisk-class pages: Diskwala shares (/app/<id>) now resolve through the site's own file API with its Appicrypt request signature built on-device (canonical SHA-256, hex + base64 attempts) ÃÂ¢ÃÂÃÂ a refused signature falls through to the generic extraction stack silently, so a wrong guess costs nothing; MDISK_HOSTS was declared but never wired, and now it is
- Pasted bare info hashes (40 hex / 32 base32, no scheme) and trackerless magnets: the Add dialog used to prefix them into unplayable https URLs that listed as IPTV playlists, and trackerless magnets resolved to "server failed" for lack of peers. Bare hashes are magnetized on the way in with default public trackers (appended to any magnet that names none), show as "Torrent ÃÂÃÂ· <hash8>", and Playlist mode refuses torrent-shaped links with a pointer to Tor mode instead of saving an IPTV lookalike
- Audio/subtitle pick not sticking on some extensions ("selected Japanese but it wasn't, and the sheet still shows the old one"): the one-shot 400ms re-assert raced a player rebuild / unparsed tracks, and the override could be written to a swapped-out instance. Picks are now written to the live player and re-asserted until they read back as active (bounded, a few seconds), so a re-resolve mid-play converges instead of silently keeping the old language
- Server sheet blank until touched ("Found 128 servers" over an empty list that paints on touch): rows added after the dialog is on screen now get an explicit layout pass, on open and on every live append
- TV Select Provider box, in the reference shape: "All Plugins (Global)" is a pill at the title's right (no more full-width card eating the body), the grid collapses to its content instead of holding a fixed tall box (the bottom is just button room now), a Manage feed button opens the new Manage Home Screen Feed mixer (active providers with remove, available plugins with add, Save & Close applies the mix ÃÂ¢ÃÂÃÂ empty means the global feed), and the rail / tab headers / hero / shelves keep the desktop styling from the earlier passes. Phone UI and Settings untouched
- Site-scraper detail pages showed seasons the site never had (Attack on Titan opened from a CloudStream repo that scrapes season 1 only listed all 4 seasons, Play sent that foreign episode id to the extension and reported "no playable sources" ÃÂ¢ÃÂÃÂ reopening showed season 1 and played): for site-scraping engines (CloudStream, Hikari, Universal, SkyStream, Aniyomi, Vega, Sora, AnyMEX) the page now shows ONLY the origin extension's own episode list, asked first and alone ÃÂ¢ÃÂÃÂ TMDB's full-season list, Stremio lists and other engines' lists can never paint over it, old TMDB-synthetic cache entries under a scraper's key are evicted instead of painted, and an empty origin falls back to the borrow sweep / retry instead of a foreign list that could never play
- TV home header is one line now, CloudStream-desktop-style: title + mouse/search/translate/site buttons + provider pill + profile pill in a single row (no more pills-above-buttons stacking), and the redundant "Search providersÃÂ¢ÃÂÃÂ¦" field + provider strip below it are gone ÃÂ¢ÃÂÃÂ the top pill's Select Provider box (filter + hold-to-multi) is the one place providers are picked on TV. Phones unchanged
- "No playable sources" with a MissingKotlinParameterException about an extension's own LoadLinksData (reported on a CineStream title): the episode list was cached from the PREVIOUS build of that extension, and its provider-opaque episode payload no longer parses with the updated build the silent auto-updater installed overnight. Episode cache keys are now stamped with an extension-build epoch (every installer and auto-updater bumps it when it commits a new file), and when a provider's own error still says its loadLinks could not DESERIALIZE the episode payload, the app drops the stale episode list plus the cached title, re-resolves fresh, and retries the extraction once ÃÂ¢ÃÂÃÂ instead of reporting the old payload as "no servers"
- Server chooser empty while the cover counts found servers: one poison row in the player's handoff JSON used to void the whole list (now parsed row-by-row, one bad row degrades to one skipped row), a poison section degrades to one flat section instead of a thrown rebuild, and the open chooser now pulls the live session's current value into its list on every tick ÃÂ¢ÃÂÃÂ so whatever orphaned the feed, the list converges on the servers the search actually found; a chooser that still renders nothing while its session is non-empty logs both counts for the report
- Anymex repo folder stuck at "Invalid repo.json: JSONArray cannot be converted to JSONObject" with 0 plugins (kegareta-sauces): the repo was stored under a generic kind, whose parser only accepts a JSONObject, while Anymex indexes are bare JSON arrays. The folder now sniffs array content through the Anymex (and Vega) parsers regardless of stored kind, migrates the stored kind, and serves the plugins
- CloudStream-extension parity, proved against the CloudStream app's own pipeline (not one extension's fix): the title load cache is now 10-minute TTL + capped like CloudStream's instead of living for the whole process (a morning LoadResponse with yesterday's episode payloads was still replayed at night); a lookup that burns its attempts on a cached input gets one bounded freshness retry ÃÂ¢ÃÂÃÂ expired title load and stored episode list evicted, episode re-resolved fresh, extraction re-run, and the fresh list written back as the new cache (fires on a deserialization-shaped provider error OR when a cache actually fed the lookup ÃÂ¢ÃÂÃÂ a lookup that already ran fresh retries nothing); the plugin's own loadLinks budget is honored the way CloudStream honors it (declared value in 5s..8min, 2-minute default instead of Hikari's 30s cut, user's per-extension time still wins), including per-attempt room for the title's own extension, and blank/"[]"/"about:blank" data never reaches a plugin ÃÂ¢ÃÂÃÂ exactly like the CloudStream app, for every CloudStream extension at once
- TV top-right pills, like the CloudStream desktop client: a provider pill (icon + name ÃÂ¢ÃÂÃÂ "All providers" when nothing is picked) opening the new Select Provider box (filter field, "All Plugins (Global)", one card per installed extension with its engine), and a profile pill (avatar + name) opening the profile menu (switch between profiles, inline Add, Manage opens Settings). TV only; the phone keeps its floating pill and sheet
- TV home hero, closer to the reference: a solid white Play pill, a bookmark toggle that fills when the title is in the Library, and an expandable overview ([more] opens the full text, tap collapses). TV shelves grew ÃÂ¢ÃÂÃÂ¹ ÃÂ¢ÃÂÃÂº arrows beside Show All that page the row without moving focus
- Backup & restore are instant now: the backup streams straight into Downloads (no cache double-write) with parallel file encoding and live "Backing upÃÂ¢ÃÂÃÂ¦ N/M" progress, and a restore skips byte-identical files while changed extensions reload in the background instead of cold-loading every runtime before the success shows
- Glass box episode UI (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Episode UI): CloudStream-style frosted-glass cards for the list, the poster grid and the cinematic big cards alike ÃÂ¢ÃÂÃÂ one switch covers all three
- Dub / Sub + episode badges on posters (Settings ÃÂ¢ÃÂÃÂ Poster styling): latest "Dub Ep 12" / "Sub Ep 14" pills in the poster's top-center, like CloudStream ÃÂ¢ÃÂÃÂ printed only once a series' episodes are actually known, never guessed
- Manga reader chapter sheet opens fully expanded (the first drag scrolls the list at once) and reopens on the chapter being read ÃÂ¢ÃÂÃÂ pick chapter 50, reopen, and you are at chapter 50 instead of the top
- "No playable sources" for a title that plays after an app restart: one call into an extension never came back (a wedged runtime ÃÂ¢ÃÂÃÂ deadlocked, unbounded read, stuck init), and every later tap queued behind the corpse (its ProviderGate lock, its cached extension object), burned its whole budget on nothing, and reported the stall as "no servers". Every provider gate is now bounded on both lanes (a wait that outlasts the cap throws instead of queueing forever), two consecutive no-answers in a row trigger stall recovery ÃÂ¢ÃÂÃÂ fresh lock via the stall breaker, the wedged extension object evicted and lazily reloaded (HIKARI / CloudStream / Aniyomi / Manga; stateless bridges need no eviction), the "stopped responding" skip cleared ÃÂ¢ÃÂÃÂ and the CURRENT lookup spends one fresh full-budget attempt on the new runtime, so the tap that used to fail now plays. One slow answer is still just slowness (recovery needs a repeat, cooldown-gated); a genuinely empty extension still reports "no servers" honestly
- Browser repo links ("Open with ÃÂ¢ÃÂÃÂ Hikari"): Hikari now appears in Android's Open-with chooser for extension-repo links (any *.json over http/https, plus stremio: links), like CloudStream and Anymex do. Picking it installs the link into the section its own content says it belongs to (Stremio manifest ÃÂ¢ÃÂÃÂ Stremio, scrapers ÃÂ¢ÃÂÃÂ Nuvio, .sky entries ÃÂ¢ÃÂÃÂ SkyStream, .cs3 entries ÃÂ¢ÃÂÃÂ CloudStream, Aniyomi index ÃÂ¢ÃÂÃÂ Aniyomi, Vega array ÃÂ¢ÃÂÃÂ Vega, Anymex index ÃÂ¢ÃÂÃÂ Anymex) and opens that repo's folder; a file that fits two engines opens the manual add dialog prefilled instead of guessing wrong
- TV My Stuff flickering right-and-left: the sections lived in a HorizontalPager whose own D-pad handling turned pages while focus navigation also walked left/right ÃÂ¢ÃÂÃÂ the two fought, and at a page edge it was a bare overscroll spring-back. TV draws the section directly now (no pager at all); pills are the only switcher, phones keep swipe + animation untouched
- IPTV shelves (group / language / category / country tiles, All channels) draw cinema 16:9 cards by default on phones too ÃÂ¢ÃÂÃÂ channel logos on tall vertical posters looked broken; every other engine keeps the user's own poster setting
- Every IPTV shelf has its own in-place search box above the grid: same name/group match as the playlist's in-folder search but scoped to that shelf (searching inside Germany never offers another country's channel), paged like the grid, tap plays in place without leaving for the Search tab
- IPTV "Group by" Country never stuck: tapping Category computed Country next, but the saved-setting normalizer only knew language/category and silently reset it to Groups ÃÂ¢ÃÂÃÂ the normalizer accepts country now, so the cycle is Groups ÃÂ¢ÃÂÃÂ Language ÃÂ¢ÃÂÃÂ Category ÃÂ¢ÃÂÃÂ Country ÃÂ¢ÃÂÃÂ Groups
- IPTV dead live link never swaps channels silently anymore: the player shows the honest dead-link reason (unresolvable host / 404 / forbidden / not responding) with a "Search for this channel in your other playlists?" ask ÃÂ¢ÃÂÃÂ Search hunts the own playlist's rotated link first, then siblings, and plays what it finds (or the honest error when nobody has it); Close (or dismissing) shows the honest error in the player. No sibling hunt without an explicit tap, one ask per URL, nothing to search when only one playlist is installed, and the hunt never stomps a channel the user switched to meanwhile (this silent swap under the tapped name was the "tapped Disney JR, news played" class)
- Player controls now hide as one: media3 1.7 hides its controller in stages (bottom fades, whole view gone 2s later) and the custom top bar was never in its fade set, so the top buttons sat on screen ~2s after the bottom row ÃÂ¢ÃÂÃÂ the controller animation is off, so show/hide is a single synchronous change on the 3s timeout
- Player title badges (duration / quality / source) now wear the same pill metrics as the rest of the player chrome instead of small tags
- IPTV live channels stuck on "Reconnecting to the live streamÃÂ¢ÃÂÃÂ¦": a dead link (DNS unresolvable, 404/403/410, refused connection) burned all 6 re-opens on the same URL. The player now re-reads the channel's own playlist first (panels rotate these URLs), then tries the same channel in the other installed IPTV playlists, and only then shows the specific honest error; transient drops keep bounded re-opens with growing backoff, and the double reconnect toast is gone
- IPTV playlists group by Country too (Groups ÃÂ¢ÃÂÃÂ Language ÃÂ¢ÃÂÃÂ Category ÃÂ¢ÃÂÃÂ Country): the playlist's own `tvg-country` first, then name/group match ([BD], Bangla, USA, ÃÂ¢ÃÂÃÂ¦), else Others
- Telegram videos stall-looping: MTProto throughput dips under the bitrate mid-play and the 2s resume cushion re-stalled seconds later. Telegram playback keeps its 1s start but now resumes on an 8s cushion inside a deeper RAM-only buffer, and playing prewarms the file even when no tap preceded it ÃÂ¢ÃÂÃÂ disk cache and quality untouched
- Extensions uninstalling themselves (Nuvio + CloudStream reports): installs/updates are validated against a temp copy and only renamed in when they load ÃÂ¢ÃÂÃÂ a failed update no longer deletes the working extension; Nuvio files carry the same per-source stamp as CS3/Hiki so same-named providers stop sharing one file; ambiguous loose-identity matches are never used for silent auto-update swaps; and the active profile's snapshot is re-saved after provider changes so a switch/restore can't vaporize installs
- TV remote single-press guarantee (the repo-tap ÃÂ¢ÃÂÃÂ Home jump): a held OK key re-fires Down with a repeat count and every repeat ran the action again, so the first press opened a repo and the repeats landed on the new screen's back button/Home rail ÃÂ¢ÃÂÃÂ one tap walked two screens deep. Repeats are now swallowed in tvPress/tvToggle (stateless, no stranded flags), and the TV hero steps one title per press instead of two
- TV smoothness: the same repeat class that machine-gunned navigation is gone everywhere, the cinematic hero no longer double-steps or races full-bleed decodes on hold, and the TV engine/image budgets stay capped for 1GB sticks
- Nuvio plays like the NuvioMobile app now (all providers, not one server): installed scrapers auto-update from their repo manifests at most once a day (content-hash diff, validate-before-swap with backup restore, vendored patches re-applied content-gated ÃÂ¢ÃÂÃÂ the same staleness cure CloudStream got), and the bridge matches the reference request layer exactly (its short UA default, DELETE bodies, POST=form/PUT-PATCH-DELETE=json media-type defaults, comma-joined multi-headers, 60s fetch budget, binary ArrayBuffer bodies instead of "[object Uint8Array]", and json() resolving null on empty/invalid)
- TV server sheet never cuts rows and scrolls to the end: long hostnames get zero-width break opportunities so rows wrap inside the panel instead of overflowing its right edge, newly landed servers follow the list down only when already reading the end (no more yank-back while scrolling), and the list carries bottom breathing room
- Player top bar now wears the same pill language as the bottom row (icon + label pills with identical spacing/skins in a sideways-scrolling strip, title keeps a minimum width), and an External-player pill sits beside Enhance in the bottom-right slot on phone + TV skins, configurable from Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls

- Server rows squeeze more from what each provider states (resolution, HDR/DV, codec, WEB-DL/Blu-ray tag, container from the URL, audio, size) so thin rows gain a real second line instead of a bare host ÃÂ¢ÃÂÃÂ still never invented
- New Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Episode UI & descriptions folder: default episode layout (Auto / List / Poster grid / Cinematic big, applies to phone + TV and stays in sync with the header button), Episode size UI (renamed, works on phone + TV), and episode descriptions (moved out of TV & Remote)
- Nvidia Shield TV Pro black screen ("no video displayed"): Shield starts with the GPU video-effects pipeline off and any effects-armed no-picture failover disarms the pipeline and replays the same server before blaming the mirror
- Every server row now shows uniform details (quality ÃÂ¢ÃÂÃÂ¢ HDR/DV ÃÂ¢ÃÂÃÂ¢ codec ÃÂ¢ÃÂÃÂ¢ audio ÃÂ¢ÃÂÃÂ¢ size): Torrentio-style richness is kept as-is, while thin rows like Purstream gain a parsed line from their own name instead of a bare host ÃÂ¢ÃÂÃÂ no invented sizes, only what the provider already states
- Dual-audio Multi-Audio second servers get a language picker: the second stream's embedded Hindi / English / French tracks are listed and applied to the audio-only player (video stays on the first server), with a loud failure toast instead of silent "selected multi, no sound"
- Seeks no longer restart from the start: subtitle re-attach keeps the position explicitly, every user seek (buttons, gestures, seek bar, resume, skip-intro) seeks both players together, and a seek discontinuity re-aligns the dual-audio pair instantly
- CS3 exact playback parity (all CloudStream extensions): video now plays through CloudStream's own shared client (the exact extraction client, same cookies/TLS) + provider video interceptor, with the extractor's verbatim referer/headers and CloudStream's UA (Chrome/149) in ONE attempt ÃÂ¢ÃÂÃÂ no more forced trailing-slash Referer, no UA 131-vs-149 mismatch, no separate-client session loss, no header-strip retries manufacturing 403s on Fastream-class CDNs; non-CS3 engines untouched
- Settings-driven CloudStream installs (CNC M3UPlaylistPlayer et al): a clean load with zero providers + a settings screen now installs (kept file + setup row with settings gear, replaced by real providers after setup) instead of "Plugin loaded but registered no providers" + deleted file ÃÂ¢ÃÂÃÂ mirrors CloudStream, which gates install on load success, not provider count
- Download rate limits ("Failed - HTTP 429"): playlist/segment/file fetches honor Retry-After with exponential backoff (5 tries), segment parallelism lowered 6ÃÂ¢ÃÂÃÂ4 with 429-aware spacing, so throttled CDNs complete instead of failing
- Episode downloads failing "HTTP 428": resume/Range 428s retry once fresh without Range (direct + HLS text/bytes), so a precondition refusal no longer kills the episode
- m3u8 playlist live channels not streaming: `#EXTVLCOPT:http-*` / Kodi stream headers are now parsed per channel and played with playlist-origin Referer + UA fallback, and `.ts`/`.m3u` are detected as HLS ÃÂ¢ÃÂÃÂ headerless bare channel requests were the 403/stall class

- CloudStream extensions now follow CloudStream app logic (CS3 path only ÃÂ¢ÃÂÃÂ Nuvio, Hikari, Stremio and all other engines untouched): the plugin's own loadLinks is authoritative and waited out to its declared budget so the full server list lands instead of being cut off at first sight, the universal fallback and MovieBlast resolver only merge when the plugin finishes empty, and multi-page home catalogs fetch in parallel
- A locked profile now asks for its password on EVERY selection: switching re-locks every other profile, and passwords typed for rename/delete/re-lock are one-time gates that re-lock immediately
- I fixed MovieLinkBD still reporting "page parsed OK, but produced no stream links" on the current site layout: the player params (`data-s`/`data-r`) sit AFTER the blob tag's id, so the behind-the-tag search missed them and the safety net decoded nothing ÃÂ¢ÃÂÃÂ verified against today's live page (decodes to real MLBD CDN file urls). They are now read off the tag itself in any attribute order. Also from the CloudStream repo's own APIRepository: `load()` now fixes urls first, exactly like the CloudStream app
- CloudStream playback parity (CS3 sources only, all other engines untouched): the player honors each provider's own video interceptor (`MainAPI.getVideoInterceptor`, which the CloudStream player applies and Hikari never did) and plays through an interceptor-free client with the same pool/cookies/timeouts/DNS ÃÂ¢ÃÂÃÂ the CloudStream app plays video bytes through its plain baseClient, and a clearance-cookie mutation on a signed CDN URL is a 403-vs-play difference (the Fastream class of failures)
- Silent CloudStream plugin auto-updates (CS3-only): installed plugins are re-checked against their repos' manifests at most once a day, headless, and replaced only when the manifest pins a different sha256 that the download verifies ÃÂ¢ÃÂÃÂ a bad publish restores the previous file instead of deleting a working extension. Stale-plugin blindness (the MovieLinkBD/Pelispedia class) now heals itself instead of arriving as one report per site
- I fixed the "no playable sources, plays on the 9th tap" shape for every extension: a cold origin answered empty in milliseconds and burned both attempts before its runtime came up, and every tap wrote back the identical verdict string so the pass honesty check read it as "nothing changed" and declared the search finished. The origin now gets a warm pause between attempts (3 attempts), pass verdicts are stamped per-pass so a repeated identical verdict still counts as unfinished, Nuvio engines get their full 60s call budget instead of being cut at 45s mid-run, the final read retries up to 8 times, and a cold .hiki runtime is waited on briefly instead of believed empty
- Detail pages now show their header and episodes within 3 seconds: whatever meta/TMDB has answered by then is what paints (the extension's own data when TMDB is slow), the TMDB episode shortcut and enrichment tail share one 3s budget, and the full meta repaints the header when it lands
- Reanime specifically was the same hang class (cut at 45s, answering later in the background): covered by the Nuvio budget fix plus the universal origin fix above
- I fixed MovieLinkBD movies reporting "page parsed OK, but produced no stream links": the site rebuilt its watch pages around an encrypted player blob, which this build now decodes directly (per-quality MLBD CDN file urls with the page's own mg token) when the installed plugin's version cannot see them
- Profile passwords are now asked when a locked profile is SELECTED or OPENED, never just for opening the app: launching into a locked profile opens the profile picker first, the launch gate's switcher asks a locked target's password inline, and switching itself refuses a locked target any caller did not unlock
- Switching profiles no longer shows the previous profile's home catalogue: Home re-applies the store's own pick whenever a profile switch replaces it, so a profile only ever shows its own catalogue
- TV detail ratings + studios showing twice (hero strip AND the page blocks below): the page blocks below are phone-only now ÃÂ¢ÃÂÃÂ on TV the hero's own ratings strip and studio plates are the single copy, while the lower block keeps only status/country/language/votes/release date/director/writers
- TV glass redesign across every television surface, per the reference client: floating dark-glass nav pill with hairline edge and purple glow on the lit tab (expansion still overflows unclipped), frosted provider/profile pills with hairlines, hairline-framed cinematic hero with glass score chip, glass shelf cards, glass settings cards, glass extension cards ÃÂ¢ÃÂÃÂ rail width, focus walk, dialogs, shelves and phone UI untouched
- Extension rows collapsing the name to "Re:ÃÂ¢ÃÂÃÂ¦" when an Update was pending (AllForU-style repo listings): the row is a glass card now, like the reference provider cards ÃÂ¢ÃÂÃÂ name + description on top at full width, Test/Uninstall/Update/Install/settings in their own row below, so the buttons can never squeeze the name again (phone + TV)
- Two-finger pinch zoom also scrubbing the timeline and moving the volume/brightness sliders: the pinch owns the surface from its first step until it ends ÃÂ¢ÃÂÃÂ taps, scrub and brightness/volume drags neither start nor continue while two fingers are down, and anything one finger started is dropped instead of finished. Single-finger gestures work exactly as before
- Terabox shares still refusing (`share/list errno=105` with no sign on the call): the sign/timestamp reader only accepted 20+ hex signs and exactly-10-digit timestamps, so pages carrying millis timestamps or non-hex signs silently sent the call unsigned ÃÂ¢ÃÂÃÂ forever refused. It now reads the yunData blob, plain fields and URL query spellings, normalizes 10ÃÂ¢ÃÂÃÂ13 digit timestamps to seconds, accepts the wider sign charset, URL-encodes the jsToken (an unencoded token broke the whole query), and the log counts entries that arrived with no playable dlink. Shares the API still refuses report honestly with the errno instead of a fake server
- Closing the PiP window left the sound playing (the dismiss stops here without finishing on some devices, so neither the exit silence nor the destroy release ran): entering PiP now arms a dismiss guard that onStop honors ÃÂ¢ÃÂÃÂ main + dual-audio players are silenced when the stop comes from a PiP exit. Returning to fullscreen disarms it, and plain backgrounding never arms it, so PiP/background audio keep working

## 0.11.04

### Added

- Browser repo links open Hikari: tapping any extension-repo link (any *.json over http/https, plus stremio: links) now offers Hikari in Android's Open-with chooser, like CloudStream and Anymex. Picking it installs the link into the section its content belongs to (Stremio, Nuvio, SkyStream, CloudStream, Aniyomi, Vega, Anymex) and opens that repo's folder
- Silent daily plugin auto-updates for CloudStream and Nuvio: installed extensions are re-checked against their repo manifests headlessly and swapped only when the manifest pins a verified different build ÃÂ¢ÃÂÃÂ a bad publish restores the previous file instead of deleting a working extension
- Nuvio plays like the NuvioMobile reference app (all providers, matching request layer)
- CloudStream playback through CloudStream's own shared extraction client with each provider's verbatim referer/headers
- Uniform server-row details (quality ÃÂ¢ÃÂÃÂ¢ HDR ÃÂ¢ÃÂÃÂ¢ codec ÃÂ¢ÃÂÃÂ¢ audio ÃÂ¢ÃÂÃÂ¢ size) parsed from what each provider states ÃÂ¢ÃÂÃÂ never invented
- Dual-audio language picker for Multi-Audio second servers
- Episode UI & descriptions settings folder (default layout Auto / List / Grid / Cinematic, tile size, descriptions)
- IPTV shelves draw cinema cards on phones, every shelf has its own in-place search, playlists group by Country (Groups ÃÂ¢ÃÂÃÂ Language ÃÂ¢ÃÂÃÂ Category ÃÂ¢ÃÂÃÂ Country)
- TV My Stuff without flicker (no pager), player top/bottom bars hide as one, title badges in pill style, External-player pill beside Enhance
- Per-extension server-search timeout (20ÃÂ¢ÃÂÃÂ100s) in Playback & Servers settings, big single-column cinema episode cards, unreleased episodes badged and unplayable, per-profile locks

### Fixed

- "No playable sources" for titles that play after an app restart: a wedged extension call held the provider gate forever and every later tap burned its whole budget behind it. Gates are bounded now, two consecutive no-answers trigger stall recovery with a fresh runtime, and the failing tap itself retries instead of failing
- "No playable sources, plays on the 9th tap": cold origins are warmed with retries, pass verdicts are stamped per-pass, Nuvio gets its full 60s budget, the final read retries up to 8 times
- Detail pages paint header and episodes within 3 seconds even when TMDB is slow
- MovieLinkBD encrypted player pages decode directly; Fastream-class 403s gone via the interceptor-honoring client
- Dead IPTV live links show the honest reason with an explicit search-my-other-playlists ask ÃÂ¢ÃÂÃÂ no silent channel swaps, no endless "reconnecting"
- Telegram videos resume on a deeper RAM-only cushion instead of stall-looping
- TV remote single-press guarantee (a held OK no longer walks two screens deep), smooth TV navigation on low-RAM sticks, Shield black-screen failover
- Seeks keep position everywhere (no restart-from-start), subtitle re-attach included
- Downloads: HTTP 429 backoff, HTTP 428 fresh retry; `.tor` files recognized as torrents; backup and restore repaired
- Extensions can no longer uninstall themselves on failed updates; profile snapshots re-save after provider changes
- Locked profiles ask on every selection; switching profiles never shows the previous profile's catalogue; movies and series are never typed off a single signal again

## 0.11.03

### Added

- Trackers catalogue with login (AniList, Simkl, Kitsu and more)
- Anime, movie and series calendar
- Anymex and Sora extension support
- Manga support with reader
- Download all episodes at once, or hand off to an external download manager
- Play in external player
- Press and hold to speed video up to 4x
- Custom enhance presets
- Cinema and vertical poster types
- Episode tile size slider
- Pick which servers to search from in Playback and Server settings
- Ask where to play: own extension or chosen servers
- Profile lock
- In-player previous / next buttons with autoplay
- Dub / sub audio switch
- Episode titles, ratings and descriptions for all series and movies
- Torrent streams in the IPTV tab

### Fixed

- TV UI rework, TV lagging
- Home genre click now shows every result
- Telegram private videos not playing
- Subtitles
- Backup and restore
- Codec lag on some servers' videos
- App crashes

## 0.11.02

Everything new and fixed since the last release (0.11.01):

### Fixed

- I fixed tracker catalogue episodes still showing bare Episode 1 rows with no titles or descriptions ÃÂ¢ÃÂÃÂ the AniList rows carry romaji titles that TMDB can never match, the prequel lookup sent a malformed AniList query that always failed, and old wrong-show TMDB ids were trusted from the disk cache. AniList rows now carry their English title as the search key, TMDB is resolved through an AniList alias bridge, sequel seasons map through a fixed prequel chain, poisoned cache rows are never read or written again, and the three detail sources fill in parallel so one slow API cannot sink the rest
- I added episode descriptions to the TV episode grid, which used to print titles only
- I added an Episode descriptions switch in Settings TV, on by default ÃÂ¢ÃÂÃÂ turning it off shows episode titles only, on phone and TV alike

## 0.11.01

Everything new and fixed since the last release (0.11.00):

### Fixed

- I fixed tracker catalogue episodes showing bare Episode 1 rows with no titles, descriptions, dates or artwork while every extension showed full details ÃÂ¢ÃÂÃÂ tracker episode lists now enrich through the same TMDB path plus exact tracker sources (AniList streaming episodes, Simkl TMDB mapping with sequel-season support, prequel offsets, Jikan air dates), while the TMDB-id shortcut no longer reads a tracker id as a TMDB id so another show's episodes can never leak in
- I fixed Backup & Restore failing with a ~300 MB allocation OOM ÃÂ¢ÃÂÃÂ the backup now streams straight to a file instead of assembling one giant string in memory, the restore parses as a stream with staged file commits, the CloudStream import is size-capped, and Pair & sync streams its bundle from disk both ways so large setups transfer

## 0.11.00

Everything new and fixed since the last release (0.10.99):

### Fixed

- I fixed Anymex and Sora extensions having no settings ÃÂ¢ÃÂÃÂ every extension row now shows a gear that opens that source's own settings (language, site URL, quality and the rest, read live from the extension itself like the AnymeX app), saved into the extension's own store so the source actually uses them; Sora modules get the same through their own settings probe plus a per-module value the script can read
- I fixed the Finding servers box staying over a playing episode after switching from the player arrows ÃÂ¢ÃÂÃÂ the switch now settles the moment playback starts so a late search can never raise the box over video
- I fixed detail pages and catalogues taking seconds on Hikari, CloudStream and the rest while Nuvio loads instantly ÃÂ¢ÃÂÃÂ the origin's episode answer now ends the fan-out immediately, any row with a TMDB id reads its full episode list straight from TMDB with no scrape, the Stremio fallback races instead of walking one by one, script engines precompile on detail open, and catalogues paint from cache first exactly like before

## 0.10.99

Everything new and fixed since the last release (0.10.98):

### Fixed

- I fixed extension episodes showing titles without ratings, dates or descriptions while Nuvio rows showed everything ÃÂ¢ÃÂÃÂ the details fill did its own bare title search with none of TMDB's fallbacks, so any show TMDB indexes under a different translation never resolved. The fill now resolves through the same TMDB path as everything else first (alternate titles, IMDb fallback, cached), reading seasons straight by ID, with the old title search kept as backup
- I fixed multi-season lists losing every season after the first ÃÂ¢ÃÂÃÂ the TMDB read stopped as soon as the first season covered the local numbers, so season 2+ rows never got names or details and could even wear season 1's titles. Multi-season lists now read by absolute position with season-aware mapping

## 0.10.98

Everything new and fixed since the last release (0.10.97):

### Fixed

- I fixed anime metadata showing Chinese titles and missing descriptions by removing the AniList/Simkl/Bangumi layer entirely ÃÂ¢ÃÂÃÂ all titles, episodes, seasons and details now come from TMDB like everything else
- I fixed flat episode lists never splitting into seasons ÃÂ¢ÃÂÃÂ the split used to need 20+ episodes and skipped every Chinese-titled show, so a 19-episode list stayed as one season; every series list with 8+ episodes is now cut per TMDB's own season counts on all extensions
- I fixed the series download button downloading one episode with no choice ÃÂ¢ÃÂÃÂ it now offers Select episodes and Download all, with a server picker once and every episode queued from that same server
- I added download via external manager ÃÂ¢ÃÂÃÂ the download sheet has an External manager row that hands the stream URL to 1DM or any other download app

## 0.10.97

Everything new and fixed since the last release (0.10.96):

### Fixed

- I fixed picking a scope never starting playback ÃÂ¢ÃÂÃÂ the choice dialog dismissed before reading the pending play, so every pick was a no-op and Play had to be tapped twice. Choosing This extension only or My selected servers now starts instantly, and still respects the show-server-list toggle
- I fixed anime integration doing nothing for extension rows ÃÂ¢ÃÂÃÂ detection only recognized tracker rows, so AniList never ran for Anymex/Aniyomi/CloudStream anime (hence Chinese names and wrong years). Anime-native engines now count, every AniList first-hit is similarity-verified before its record is trusted, the header takes AniList's canonical year/overview/genres/artwork, episode names come from AniList plus a Bangumi fallback for CJK titles, and tracker detail search is verified the same way
- I fixed settings having no search ÃÂ¢ÃÂÃÂ the index now has a search bar that finds folders and individual options (try playback) and opens the exact page with the matching section expanded

## 0.10.96

Everything new and fixed since the last release (0.10.95):

### Fixed

- I fixed the anime metadata choices existing in code but never appearing on screen ÃÂ¢ÃÂÃÂ Integrations now has a real Anime Metadata page offering Simkl only, AniList only, AniList + Simkl, and AniList + Simkl + TMDB
- I fixed the player stepping down quality on heavy codecs ÃÂ¢ÃÂÃÂ nothing is ever degraded now: no rendition changes, no resolution caps, not even with battery saver on, with uncapped adaptive selection, hardware-first decoders plus software fallback, and a deep buffer so 4K/8K plays at its own quality
- I fixed Server search having no per-extension control while Tracker servers did ÃÂ¢ÃÂÃÂ every family row (Nuvio, Stremio, Hikari, CloudStream, Anymex, Aniyomi and the rest) now has its own scrollable Choose extensions box, and the search honors exactly the extensions kept selected when a family switch is off
- I fixed Play giving no scope choice ÃÂ¢ÃÂÃÂ Playback start has a new Ask where to play option, so Play asks between This extension only and My selected servers, with the whole lookup (not just the list) running narrow for that one tap
- I fixed IPTV playlists offering only group-title sections ÃÂ¢ÃÂÃÂ a playlist page can now group by Groups, Language (Hindi, English, Tamil, Spanish and more, from tvg-language or the name) or Category (Kids, News, Sports, Movies, Music, Entertainment, Documentary, Religious)
- I fixed torrent entries in the IPTV tab opening like grouped folders ÃÂ¢ÃÂÃÂ a saved torrent now goes straight to its channels and plays directly, with no All channels/Ungrouped tiles in the way
- I fixed double-tap seek flashing the whole player controls ÃÂ¢ÃÂÃÂ left/right double-tap now just skips 10s with the seek indicator and leaves the controls exactly as they were

## 0.10.95

Everything new and fixed since the last release (0.10.94):

### Fixed

- I fixed series detail putting the Play button in the wrong place on TV ÃÂ¢ÃÂÃÂ movies keep title, then Mark, then Play in the hero, while series now carry their Play line just above the episode list in both TV layouts instead
- I fixed anime metadata and tracker sync missing slightly-different names ÃÂ¢ÃÂÃÂ anime now resolves through AniList first (canonical titles, every alias, episode names and stills), in parallel with Simkl so two sources never cost twice the time, and tracker sync retries a miss against every AniList alias before reporting no confident match. The integration setting now offers Simkl only, AniList only, AniList + Simkl, and AniList + Simkl + TMDB
- I fixed search stopping at an arbitrary page count ÃÂ¢ÃÂÃÂ providers are now scanned page by page with no cap, streaming into the grid as results land, with the time budgets still bounding slow providers
- I fixed heavy codecs lagging although the video is fully loaded ÃÂ¢ÃÂÃÂ a software-decoded 4K stream decodes slower than realtime no matter the buffer. The player now watches dropped frames and steps down to the next rendition the stream carries until playback is smooth, Auto quality only, never overriding an explicit pick, and caps at 720p with effects off while Android's battery saver is on
- I fixed player boxes sometimes rendering cut off until reopen ÃÂ¢ÃÂÃÂ a skin change moves the panel outline without resizing it, so the clip kept cutting along the old shape. The outline now rebuilds on skin changes and whenever the size on screen disagrees with it
- I fixed Telegram playback growing app storage by gigabytes ÃÂ¢ÃÂÃÂ a played file's local bytes are now dropped from TDLib's store when the player moves on and when it closes, so storage stops growing with every video

## 0.10.94

Everything new and fixed since the last release (0.10.93):

### Fixed

- I fixed episode descriptions showing for a second and then vanishing ÃÂ¢ÃÂÃÂ the page paints the cached list first (which already has its descriptions) and every fresh provider list after it carried none, wiping what was on screen, and when the closing details fill found nothing they stayed gone. Details now only ever move forward: every list carries forward the richest description, air date, rating, runtime and still seen so far, and the finished list the cache stores keeps what it carried
- I fixed sub and dub episodes showing as two separate rows ÃÂ¢ÃÂÃÂ an extension listing both releases under the exact same episode name now folds into one row universally, and the player's Audio sheet offers each side: Sub/Dub when the rows or their servers say so, numbered Audio 1/2 when they name nothing, with the position kept when switching
- I fixed the TV detail screen burying the title under the buttons ÃÂ¢ÃÂÃÂ movies and series both now read title first, then the Mark row, then the Play line, with everything else unchanged below

## 0.10.93

Everything new and fixed since the last release (0.10.92):

### Fixed

- I fixed moving an enhance slider freezing the video for good ÃÂ¢ÃÂÃÂ every finger tick swapped the whole effect list, and on a heavy stream (4K) re-creating that chain stalls the decoder into a freeze that never recovers. Sliders now only update their labels while dragging and apply once on finger lift (one swap per gesture), and a stall watchdog follows every apply: a video that is supposedly playing but never advances gets its chain re-created once, which un-freezes it
- I fixed episode rows still showing no description on long-running shows ÃÂ¢ÃÂÃÂ the TMDB details read fetched every season one by one with no stop condition, so a show with many seasons blew the 15-second budget and the entire fill was thrown away. The read now stops as soon as every wanted episode is covered, so a single-season list usually costs one season read
- I fixed tapping Next/Previous taking forever on the loading box when the server chooser is on ÃÂ¢ÃÂÃÂ the switch waited for the whole cross-extension sweep before showing anything. It now asks the title's own extension first (seconds, not minutes), plays or lists those servers at once, and the full sweep keeps enriching the list live behind the open chooser without ever moving what is already there
- I fixed the detail header showing a 9:16 poster with blank bars on both sides ÃÂ¢ÃÂÃÂ the backdrop band behind the standing poster now always fills edge to edge (wide art crops as before, a portrait crops anchored at the top under a dark wash), so every detail screen reads 16:9

## 0.10.92

Everything new and fixed since the last release (0.10.91):

### Fixed

- I fixed episode rows still missing their description, air date, rating and runtime on the exact lists that needed them ÃÂ¢ÃÂÃÂ a provider that lists every episode twice failed the "duplicate numbers" guard, so the TMDB fill never ran on those lists at all. Twins now share one lookup and each gets the same details filled in, and a disk-cached list written before details existed gets filled and written back too
- I fixed moving an enhance slider restarting the video into buffering for good ÃÂ¢ÃÂÃÂ two real causes, not one: the saved presets load after playback starts so the arm check ran on an empty list, and a first-time preset author owns no saved presets by definition. The effects pipeline is now always armed before playback with a no-op that keeps Natural pixel-identical, so every slider move and preset pick is a live effect swap with zero restarts and zero re-resolves
- I fixed switching episodes inside the player landing on the wrong episode ÃÂ¢ÃÂÃÂ the pick now applies instantly to the top bar, subtitles and history, and every switch takes a generation so a slow search for an earlier pick can never overwrite a later one

### Added

- I added Previous and Next pills to the player for series, stepping through the episode list in row order without leaving the player, with an honest "first/last episode" stop at either end
- I added an Autoplay pill to the player (on by default) ÃÂ¢ÃÂÃÂ with it on, the next episode starts itself when one ends; autoplay always plays directly instead of popping a server chooser over the credits

## 0.10.91

Everything new and fixed since the last release (0.10.90):

### Fixed

- I fixed episode rows missing their description, air date, rating and runtime when the list comes from an extension ÃÂ¢ÃÂÃÂ the page now fills every blank from TMDB matched by episode number (the extension's own names, images and dates always win, and a show TMDB cannot resolve keeps what its source gave it), so extension rows read exactly like the reference app's, and the filled rows are cached for the next open
- I fixed the detail header sitting half-blank on some extensions ÃÂ¢ÃÂÃÂ a backdrop URL that fails to load (hotlink-guarded CDN, expired signed link) now falls back to the looked-up wide art and then the poster once the failure is certain, instead of leaving a black band
- I fixed the "Torrent stream" box sticking over a video that is already playing ÃÂ¢ÃÂÃÂ a stale resolve can no longer pop its dialog over, or hijack playback back to, a server you already left (its job is abandoned with the server and its late answer is ignored), and any new attempt plus the first rendered frame clears the box outright
- I fixed moving an enhance slider restarting the video into buffering ÃÂ¢ÃÂÃÂ the effects pipeline is now armed before playback whenever you own custom presets (with a visual no-op that keeps Natural pixel-identical), so every slider move is a cheap live effect swap: zero restarts, zero rebuffering, zero server re-resolves

## 0.10.90

Everything new and fixed since the last release (0.10.89):

### Fixed

- I fixed tapping a genre like Action sitting on a spinner for 4-5 minutes ÃÂ¢ÃÂÃÂ the screen used to read every shelf's first page plus every title's detail page before showing anything. It now paints the first shelf instantly, streams the rest in behind the grid, checks genres in small batches whose matches join as they land, and only pages deeper shelves when you scroll to the tail, with a live "Checking N titles" count while it works
- I fixed episode rows missing the rating and runtime the reference app shows ÃÂ¢ÃÂÃÂ rows now print a "Rated: 6.0 25m" line over the air date wherever TMDB supplies the numbers, carried through the dub/sub merge and the episode cache so it survives reopening the title
- I fixed the custom enhance preset editor covering the whole video ÃÂ¢ÃÂÃÂ the panel is a smaller box with a lighter dim now, so the picture stays visible around it while brightness, contrast and the rest move
- I fixed moving a custom enhance slider restarting playback into buffering and sometimes "server failing" ÃÂ¢ÃÂÃÂ the preview used to re-resolve the stream on every touch. It now re-opens the same already-playing URL at most once per editor session with no loading cover and no re-resolve, slider ticks apply through a debounced effect swap, and nothing restarts at all until the video is actually playing
- I added cross-server audio ÃÂ¢ÃÂÃÂ the player's Audio sheet has a Dual-server audio toggle, and with it on, tapping an audio server asks Audio only (Hindi sound under the English server's high-quality picture, kept in sync and pausing/seeking together) or Audio + video (a full switch to that server)

## 0.10.89

Everything new and fixed since the last release (0.10.88):

### Fixed

- I fixed the Home genre screen stopping after the first page or two ÃÂ¢ÃÂÃÂ a genre like Action showed ~25 titles while the extension holds hundreds. The sweep now reads the extension's FULL catalogue list instead of Home's head rows, and every shelf keeps paging on its own until it answers empty (no scrolling needed), up to a 3000-title session cap; the genre check behind the grid grew with it, so matching titles keep joining while it works, and the count tells how many titles are still being checked
- I fixed episode rows showing a bare title with no way to tell mid-list episodes apart ÃÂ¢ÃÂÃÂ rows now print the episode number, the air date and the episode's own description (TMDB, Stremio and extension overviews all flow into the row), so finding the episode you were watching no longer means playing each one
- I added hand-off to an external player ÃÂ¢ÃÂÃÂ the player options menu has a "Play in external player" row that sends the playing video (correct format, title and Referer attached) to VLC or any installed player, pausing Hikari first so the two never talk over each other, and Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ External player hides the row when you never use it

## 0.10.88

Everything new and fixed since the last release (0.10.87):

### Fixed

- I fixed Anymex videos answering "No playable sources" while the AnymeX app plays the same titles ÃÂ¢ÃÂÃÂ the extension runtime now matches the AnymeX app's own bridge call for call: a missing page element answers empty instead of throwing the whole video list away (one changed card on a video page no longer kills every server), fetch answers carry the statusCode/request shape scripts read, and the packer, AES-CryptoJS, jsfuck-password and date-list helpers extensions decrypt and unpack embeds with are all present, backed by real AES in the engine where they used to hit a missing bridge
- I fixed embed answers never becoming playable ÃÂ¢ÃÂÃÂ when an extension's video list holds no directly playable file, every link now goes through the universal extraction engine with the answer's own Referer attached, keeping the extension's server label, so watch/player/embed links the extension did not extract itself still resolve to something the player can start
- I fixed the Home genre "Only this extension" screen showing nothing for extensions like 1Shows and 123AV ÃÂ¢ÃÂÃÂ catalogue cards never carry genre tags (only each title's detail page names them), so the screen now reads those details a few titles at a time and matching titles join the grid as their genres land, with a running count while it checks; typing in the search box above now also matches the titles already on that genre grid, not just the site's own search

## 0.10.87

Everything new and fixed since the last release (0.10.86):

### Fixed

- I fixed the player Enhance menu having nowhere to keep your own look ÃÂ¢ÃÂÃÂ there is a Create custom preset row now, with the five sliders the filter panels use (brightness, saturation, contrast, gamma, hue) applied live to the picture while they move; your presets sit in the same menu and in Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Video enhance, travel with your setup to another device, and gamma is an honest midtone lift because media3 has no true gamma curve
- I fixed anime episodes showing twice when an extension lists sub and dub separately ÃÂ¢ÃÂÃÂ the One Piece run of I'm Luffy! / I'm Luffy! (Dub) pairs is one row per episode again, the folded dub streams are still reachable from the player's Audio sheet as Sub/Dub rows that switch without losing your place, and only rows that strip down to the same name ever fold so genuinely different same-numbered episodes keep their own rows
- I fixed the 123AV-style Anymex categories showing blank cards, wrong details and no videos ÃÂ¢ÃÂÃÂ relative posters, links and stream URLs are resolved against the site now, the extension's own filter lists are exposed as browsable catalogues (Most viewed today, Recent Update and every category), imageless navigation links no longer open as titles, and a bare one-word catalogue title no longer resolves to an unrelated TMDB entry (Today is not the NBC morning show)

## 0.10.86

Everything new and fixed since the last release (0.10.85):

### Fixed

- I fixed the 0.10.85 build failing to compile ÃÂ¢ÃÂÃÂ the scope filter read the tracker switches off the main thread, one query string interpolated instead of escaping, the header slider used a width call this Compose version does not have, and the homepage scraper chained nullable attribute reads the compiler cannot resolve

## 0.10.85

Everything new and fixed since the last release (0.10.84):

### Fixed

- I fixed the same poster framing differently everywhere ÃÂ¢ÃÂÃÂ the Home rail showed it perfectly while Show All, search, collections and the detail banner each cropped it their own way; every cinema frame now uses the one shared crop anchor, so a poster's heads stay in frame on all of them
- I fixed Fastream failing after a good lookup ÃÂ¢ÃÂÃÂ the signed stream URLs are bound to the embed page that minted them, so they now carry that page as their Referer (the way CloudStream's own extractor sends it) instead of the site root that the CDN rejects
- I fixed servers leaking across the scope switches ÃÂ¢ÃÂÃÂ remembered and cached server lists outlived the lookup they were gathered under, so a sibling extension's servers showed up even with its family switch off; every read of those lists is now filtered to the current scope, for every engine family
- I fixed Anymex catalogues reporting the site moved when it is alive ÃÂ¢ÃÂÃÂ when an extension's own catalogue paths 404 but its site loads (the globe view proves it), the front page is scraped for title cards so the catalogue shows titles instead of the error
- I added manga to the tracker libraries ÃÂ¢ÃÂÃÂ AniList, MyAnimeList, Kitsu, Shikimori and Simkl manga lists now show as their own shelves, and tapping one searches it across every installed manga engine

### New

- I added a Header size slider to Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Featured banner ÃÂ¢ÃÂÃÂ one slider for the whole Home header image, in single-percent steps from 50% to 150%, so it can be shrunk when it eats the page or grown when it is the page
- I put the Profiles page behind the app-lock password ÃÂ¢ÃÂÃÂ creating, renaming, deleting or opening a profile now asks for the same password the app lock uses, so only the person who set it can touch the setups

## 0.10.84

Everything new and fixed since the last release (0.10.83):

### Fixed

- I fixed genre taps showing nothing ÃÂ¢ÃÂÃÂ a genre picked with an empty search never asked the catalogues, only the titles already on screen; the catalogue sweep runs for genre narrowings too now, and matching ignores accents and language ("AcciÃÂÃÂ³n" answers "Action", "Ciencia ficciÃÂÃÂ³n" answers "Science Fiction") in Home, the overlay and the Search filters alike
- I fixed Anymex extensions reporting no titles ÃÂ¢ÃÂÃÂ the capability check and the install inspection only saw the extension class when it hung off the global object, which normally-written modules never do; both read it through the scope chain now, like catalogue calls already did
- I fixed the TV mouse arrows doing nothing ÃÂ¢ÃÂÃÂ the cursor overlay sat beside the focused content so its key handler never fired; the arrows are driven at the root now, on key-down only, and the overlay just draws the ring
- I fixed TV taps bouncing back to Home ÃÂ¢ÃÂÃÂ the WebView's go-home request was never consumed, so a stale request could yank a later repo open back to Home; it is cleared after handling, and every Extensions sub-page parks the remote on its own Back button
- I fixed Fastream failing after a good lookup ÃÂ¢ÃÂÃÂ session cookies set by the /dl handshake never reached the player, so the CDN's playlist request fell over; they are captured and sent with the stream now
- I fixed poster cropping ÃÂ¢ÃÂÃÂ cinema art sits a touch higher so faces stay in frame, phone cinema grids are two wide columns, and the card rounding no longer bites into the title and year lines

## 0.10.83

Everything new and fixed since the last release (0.10.82):

### Fixed

- I fixed My Stuff crashing the moment it opened ÃÂ¢ÃÂÃÂ every tracker shelf carried the same list key, so two shelves collided and the grid threw; each shelf has its own key now
- I fixed the internet subtitle search freezing into "Hikari isn't responding" ÃÂ¢ÃÂÃÂ every site and addon was fetched on the main thread, so one slow site held the whole panel past the timeout; the fetches run concurrently in the background now and only the progress repaint touches the main thread, with extra taps ignored while a search is in flight

## 0.10.82

Everything new and fixed since the last release (0.10.81):

### Fixed

- I fixed cinema cards showing a narrow poster floating between blank sides ÃÂ¢ÃÂÃÂ every cinema frame on phone and TV is a full-bleed 16:9 crop again, anchored at the top so faces and title art stay in frame instead of blank bars
- I fixed the detail header reducing a full-character poster to a strip of hair ÃÂ¢ÃÂÃÂ the side layout's band now shows the whole poster adaptively instead of a cropped middle slice
- I fixed Fastream still failing ÃÂ¢ÃÂÃÂ a bare Fastream link handed to the resolver now gets the full /dl handshake instead of nothing, unrecognised /dl answers are probed as media, and the player itself sends the site-root Referer its hotlink check wants no matter which path the source arrived through
- I fixed Anymex extensions dying with the generic "no titles" line ÃÂ¢ÃÂÃÂ lazy-loaded poster attributes resolve through data-src, catalogue calls report what the site actually did (dead domain, HTTP status, script error) instead of overwriting it with the generic line, and later empty pages stay quiet as end-of-catalogue

## 0.10.81

Everything new and fixed since the last release (0.10.80):

### Fixed

- I fixed season-tied tracker matches giving up ÃÂ¢ÃÂÃÂ when several seasons tie (Jade Dynasty Season 4 against Jade Dynasty and Jade Dynasty Final), the raw title now breaks the tie instead of reporting no confident match, a watched episode that cannot fit inside a candidate's total no longer matches the wrong season, tracker searches also try the title's other spellings (Zhu Xian and friends), and the history report says each line once
- I fixed private Telegram channels showing nothing ÃÂ¢ÃÂÃÂ a channel the account is in now resolves through the joined-chat index (its supergroup's own handle) instead of the public lookup only, so its videos list and play like any other chat
- I fixed Fastream still failing ÃÂ¢ÃÂÃÂ the /dl post now matches CloudStream's own extractor exactly (embed page as Referer, no Origin), packed player configs with either packer signature unpack, and unicode-escaped stream URLs are decoded before scanning so the player never gets a truncated link
- I removed Mangayomi repo adding ÃÂ¢ÃÂÃÂ its index never serves a catalogue any installed extension can list, so the folder, the add button and the seeded index are gone while installed extensions keep working
- I fixed Anymex extensions loading empty catalogues ÃÂ¢ÃÂÃÂ Home now shows their real reason instead of the generic message, an extension's own headers() are honoured on every request like upstream AnymeX does, and catalogue/search/detail/video shapes match the reference bridge
- I fixed subtitle addons appearing as browsable extensions ÃÂ¢ÃÂÃÂ subtitle-only addons (OpenSubtitles v3, SubDL) answer no search and no catalogue anywhere, only inside the player
- I fixed the player's subtitle search freezing ÃÂ¢ÃÂÃÂ a failing result row can no longer kill the whole search, the panel always lands on either results or an honest error, the sync shift re-asserts the picked track instead of hiding it, and the Sync row says plainly that shifting moves downloaded subtitles while stream-built tracks stay as they are
- I fixed backup restores failing ÃÂ¢ÃÂÃÂ files from older backups are accepted when they carry the backup's own keys, and one unreadable setting no longer fails the whole restore
- I fixed cinema cards and detail headers cutting heads off ÃÂ¢ÃÂÃÂ portrait art in a wide frame no longer sits on a cropped zoomed copy of itself, wide banners anchor near the top so faces stay in frame, and a detail page with no wide art automatically uses the side layout instead of a cropped banner

## 0.10.80

Everything new and fixed since the last release (0.10.79):

### Added

- Poster type is a choice now ÃÂ¢ÃÂÃÂ Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Poster styling ÃÂ¢ÃÂÃÂ Poster type offers Auto (cinema cards on TV, posters on phone, as before), Cinema 16:9 everywhere and Vertical 2:3 everywhere, and every shelf, catalog, search and collection grid on both layouts follows it

### Fixed

- I fixed cinema cards beheading portrait posters ÃÂ¢ÃÂÃÂ a card with no wide art draws the whole poster (top-anchored) over a dimmed full-bleed wash instead of centre-cropping it, on TV and on phones using cinema mode alike
- I fixed the Movies calendar listing 1959ÃÂ¢ÃÂÃÂ1989 films and the Series tab filing 2011/2019 shows under 2026 ÃÂ¢ÃÂÃÂ the adult-content gate re-asks upcoming as a dateless discover query, so that query is pinned to the next 90 days, old films are filtered no matter which endpoint answered, and the airing lists are one honest "On the air now" / "Airing today" bucket instead of fabricated dates
- I fixed tracker sync giving up on sequel and alias titles ÃÂ¢ÃÂÃÂ searches run with the season/movie tail off too, AniList answers are scored with their synonyms, and scoring knows the same-show spellings (Jade Dynasty ÃÂ¢ÃÂÃÂ Zhu Xian Final, Battle Through the Heavens ÃÂ¢ÃÂÃÂ Fights Break Sphere ÃÂ¢ÃÂÃÂ Doupo Cangqiong, Renegade Immortal Movie 2 ÃÂ¢ÃÂÃÂ Renegade Immortal Movie), while distinct shows like Naruto and Shippuden still stay apart
- I fixed Fastream (Pelispedia) links 403ing while CloudStream plays them ÃÂ¢ÃÂÃÂ the player sent the numbered CDN host as Referer/Origin instead of the site root, so Fastream gets the site root with no Origin exactly like CloudStream, the fallback keeps every header the jar extractor attached, and its own Fastream resolver finally matches /embed-CODE.html links
- I fixed Mangayomi/Anymex extensions with a half-implemented catalogue call showing nothing ÃÂ¢ÃÂÃÂ Popular falls back to Latest and vice versa on anime and manga alike, with a clearer reason when the site truly returns no titles (Dart-only entries still need the Mangayomi app and stay refused at install)

## 0.10.79

Everything new and fixed since the last release (0.10.78):

### Added

- The release calendar is three tabs now ÃÂ¢ÃÂÃÂ Anime (Simkl, as before), Movies and Series swipe and tap like My Stuff, with Movie / TV / TV Episode chips and a country picker for upcoming releases grouped by day like the reference
- A remote-mouse cursor for television ÃÂ¢ÃÂÃÂ the new mouse button before the Home search icon drops a D-pad-driven ring over every screen (arrows move it and the focus follows), and inside web pages OK taps the page at the ring, so the Cloudflare "I'm not a robot" checkbox can be pressed from the sofa
- Repo pages match the redesign on TV ÃÂ¢ÃÂÃÂ All Sources and every repo folder open on the cinematic header with 20dp gutters, bigger accent-tinted cards and larger back targets
- The Home provider search is a proper search field now ÃÂ¢ÃÂÃÂ rounded tonal container, accent search badge, live match count and a clear button on TV

### Fixed

- I fixed the Settings folder back button doing nothing on TV ÃÂ¢ÃÂÃÂ with no sub-folder open it left Settings instead of sitting dead, and it answers the remote like every other TV control now
- I fixed tapping a calendar release going nowhere useful ÃÂ¢ÃÂÃÂ the + button opens the title's detail page, which resolves servers through the installed addons

## 0.10.78

Everything new and fixed since the last release (0.10.77):

### Added

- Television is a full redesign now, not a header pass ÃÂ¢ÃÂÃÂ Home shelves, Catalog, Search results, Library and collection grids all draw cinema-style 16:9 landscape cards on TV (phones unchanged), and the home hero keeps its cinematic backdrop with larger living-room section titles
- Extensions on TV matches Settings now ÃÂ¢ÃÂÃÂ the Add-a-source list is a two-column grid of large rounded Settings-style cards (icon, name, subtitle, chevron) with the same D-pad focus as the Settings panes
- TV search opens on its own cinematic header with the active source in the subtitle, and the results grid is three-across cinema cards

### Fixed

- I fixed the movie detail burying Play below the ratings ÃÂ¢ÃÂÃÂ on TV the Play, Trailer, Download and Save row sits right below the Mark / Watching chips for movies now, while series keep the description-first order
- I fixed the age rating living far from the scores ÃÂ¢ÃÂÃÂ PG-13, R, TV-MA and the rest draw as a chip beside the review-score badges in the TV hero for movies and series alike

## 0.10.77

Everything new and fixed since the last release (0.10.76):

### Added

- Every tab screen opens on the same cinematic TV header now ÃÂ¢ÃÂÃÂ Extensions (with installed/repo/enabled counts), Catalog, Library strip, Search and IPTV share one large title shape with wider 20dp gutters, and section titles grow to match
- The TV detail hero carries the studio row with the title block ÃÂ¢ÃÂÃÂ compact logo chips above the ratings ÃÂ¢ÃÂÃÂ for movies and series alike

### Fixed

- I fixed the ratings showing twice on TV ÃÂ¢ÃÂÃÂ the badges live only in the hero now, and the details block below keeps its year, certification, director and writers without repeating them
- I fixed the movie layout putting actions last ÃÂ¢ÃÂÃÂ movies lead with Play, Trailer, Download and Save above the description now, while series keep the description first like before
- I fixed the production row sitting buried below the page ÃÂ¢ÃÂÃÂ it moved up just above the ratings in the hero, and the old row below is gone on TV

## 0.10.76

Everything new and fixed since the last release (0.10.75):

### Added

- The TV detail hero follows the reference layout now ÃÂ¢ÃÂÃÂ the watch state (Watching / Watch later / Change) sits above everything, the review-score badges lead into the actions, and a Trailer button plays the title's trailer beside Play, Download and Save, for movies and series alike
- The TV rail is slimmer and the home header packs tighter, so the catalog starts closer to the taskbar instead of behind a blank band

### Fixed

- I fixed servers leaking in from sibling extensions when "search every provider" is off ÃÂ¢ÃÂÃÂ playing from one Hikari extension listed every other Hikari extension's servers whenever the origin was slow; the fallback that asked them now honours the engine's own family switch (Nuvio and Stremio behave exactly as before, tracker titles are untouched)
- I fixed the TV detail header beheading poster-only titles ÃÂ¢ÃÂÃÂ with no wide art the zoomed fill kept a forehead/hair strip, so it is anchored to the top now and keeps the title art and faces like the home hero does
- I fixed the TV episode shelf floating narrow with a finger-gap above it ÃÂ¢ÃÂÃÂ it spans the full width edge to edge now and sits right under the hero actions

## 0.10.75

Everything new and fixed since the last release (0.10.74):

### Added

- The TV navigation rail works like a streaming box now ÃÂ¢ÃÂÃÂ it rests as compact icons, and the row the D-pad sits on expands into a labelled pill while every other row stays compact, so the current position is always visible from the sofa
- The TV home hero is cinematic ÃÂ¢ÃÂÃÂ a full-bleed backdrop with a big title, rating and meta line, overview and Play / View Details actions, with Left/Right stepping through featured titles instead of an auto-playing carousel
- Settings on TV is two panes ÃÂ¢ÃÂÃÂ categories (plus Stats and Profiles) on the left, the open folder's cards on the right, reading the same folders as the phone so the two can never disagree

### Fixed

- I fixed the TV detail header missing what the reference layout has ÃÂ¢ÃÂÃÂ it now carries a Save button beside Play and Download (mirroring the phone row's library toggle) and the rating leads the meta line
- I made the TV interface cheaper to draw ÃÂ¢ÃÂÃÂ the new hero and rail are static gradients and plain surfaces with no blur, no glass and no auto-advance repainting, on top of the performance mode that already drops poster effects on television boxes

## 0.10.74

Everything new and fixed since the last release (0.10.73):

### Fixed

- I fixed the MangaTime catalog coming up empty ("Nothing here right now") while the site itself loads ÃÂ¢ÃÂÃÂ the extension path can answer with no titles even though the site is up, so Popular, Latest and search now fall back to the site's own catalog query (the same `search.searchSeries` call the extension makes) and list its titles directly, with details, chapters and pages still going through the extension unchanged
- I fixed AnimeOnline.Ninja posters staying blank while its titles loaded ÃÂ¢ÃÂÃÂ its pages keep the real poster in `data-src` and serve a blank placeholder in `src`, so every image lookup (script extensions, scrapers, video posters) reads the lazy attributes first and skips placeholder values, the anime engine re-reads the catalog it just loaded to repair posters matched by title URL, and error lines keep the full reason instead of cutting it off
- I fixed posters failing on sites that need the verification cookie ÃÂ¢ÃÂÃÂ image requests now carry the clearance the verify WebView earned, like every other request already did

## 0.10.69

Everything new and fixed since the last release (0.10.68):

### Added

- The Anymex folder is one catalog now ÃÂ¢ÃÂÃÂ installed Sora and Anymex extensions sit in a single Browse card at the top (Anymex anime opens Popular with Latest one tap away, manga opens its own shelves, Sora jumps straight into its search), with every Sora and Anymex repo and every installed script extension listed together underneath, instead of two subfolders
- I added the video extractors AnymeX itself ships (dood, streamwish, filemoon, mp4upload, okru, voe and the rest) ÃÂ¢ÃÂÃÂ an extension calling one now resolves it through this app's own extractor stack, so sites like VIVAMAXph that play through an extractor actually play

### Fixed

- I fixed Test on Anymex extensions saying "Script failed to load: ReferenceError: MProvider" ÃÂ¢ÃÂÃÂ the check ran every script through the Sora engine first and Sora has no MProvider, so the Sora error won before Anymex was ever tried; Mangayomi-format scripts go to the Anymex check first now, and installing falls back to the other engine when a script lives under the wrong repo kind
- I fixed Anymex catalogs going blank on extensions whose settings were never seeded ÃÂ¢ÃÂÃÂ the host now reads each extension's own defaults (site mirror, language, cover quality) exactly like AnymeX does, and I added the string helpers (substringAfterLast, substringBeforeLast, substringBetween) and date helper upstream scripts call
- I fixed the My Stuff tabs sticking halfway when tapped ÃÂ¢ÃÂÃÂ the tap fired its own page animation while the section change fired a second one, and the two cancelled each other mid-scroll; the tap just picks the section now and the one animation follows it, while swiping works exactly as before
- I fixed the library category drag running away to the end ÃÂ¢ÃÂÃÂ a move can only happen once every 140 ms and only into the row the finger actually reached, the edge auto-scroll is gentler with a single scroll job, and the same fix covers the collection editor's drag

## 0.10.68

Everything new and fixed since the last release (0.10.67):

### Added

- Extensions grew an Anymex folder holding the Sora and Anymex subfolders, so both script engines live in one place
- I added movie & show Sora modules ÃÂ¢ÃÂÃÂ the installer took anime modules only, so Movie2K, Kinoger and Moflix ("shows/movies") were rejected; video modules of any kind install now, and a github.com/owner/repo page pastes as a Sora repo directly (its manifests are discovered through the GitHub API, since repos like Movie2K publish no index file) ÃÂ¢ÃÂÃÂ Movie2K's repo ships as a default

### Fixed

- I fixed Anymex extensions failing with "Extension script failed to load" ÃÂ¢ÃÂÃÂ the inspector demanded a `mangayomiSources` constant, but repos like kegareta-sauces name it differently (AnymeX itself ignores the name and reads the repo listing instead), so validation now accepts any `DefaultExtension`, the repo's own name/baseUrl/language back it, manga-vs-anime falls back to what the script implements, and the host seeds each extension's own settings defaults (123AV's site mirror and language) exactly like AnymeX does ÃÂ¢ÃÂÃÂ plus the missing page-search methods AnymeX scripts call (`getElementsByClassName`, `getElementsByTagName`, `getElementById`, `children`, siblings, `hasAttr`) so catalogs actually load
- I fixed the Library category manager's reorder ÃÂ¢ÃÂÃÂ the arrow buttons drew as garbage glyphs on your font and the grip did nothing, so both arrows are gone and the grip is a real long-press handle that lifts the row and drops it where you drag, like the collection editor

## 0.10.67

Everything new and fixed since the last release (0.10.66):

### Added

- I added Anymex/Mangayomi extension repos (anime_index.json, index.json, novel_index.json) with JavaScript anime and manga extensions that install, search and play like every other engine
- I added a TV poster-size slider (Settings ÃÂ¢ÃÂÃÂ TV & Remote, 70ÃÂ¢ÃÂÃÂ150% in 1-point steps, remote-friendly)
- I added a TV details-screen switch (Settings ÃÂ¢ÃÂÃÂ TV & Remote) that draws the title art big like the reference TV app
- I added a provider search box above the TV provider strip so a long extension list narrows as you type
- Servers now show a details line under the host (quality, size) wherever the extension provides it
- Library categories can be moved up and down from the category manager
- Sora sources now say on Home that they are search-only instead of showing a couldn't-load card, and movie/show Sora modules install ÃÂ¢ÃÂÃÂ the installer took anime modules only, so Movie2K, Kinoger and Moflix ("shows/movies") were rejected, and a github.com/owner/repo page pastes as a Sora repo directly now (its manifests are discovered through the GitHub API, since repos like Movie2K publish no index file) ÃÂ¢ÃÂÃÂ Movie2K's repo ships as a default

### Fixed

- I fixed Test on uninstalled extensions so it validates the actual source (script entry points, a live search probe for Sora, package checks for APKs) instead of only saying the download worked, and Test all is always shown for the installed ones
- I fixed Home search going permanently blank after opening a result ÃÂ¢ÃÂÃÂ the overlay's extension scope was dropped when the title screen pushed (only the query text survived), so coming back searched nothing and retyping searched nothing either; the scope survives now and the search re-runs

## 0.10.66

Everything new and fixed since the last release (0.10.57):

### Added

- I added an app lock just for My Stuff (Settings ÃÂ¢ÃÂÃÂ Privacy & Browsing), so your library, history and downloads can have their own password while the rest of the app stays open
- I added our community links ÃÂ¢ÃÂÃÂ Telegram, Reddit (r/HikariApp) and Discord ÃÂ¢ÃÂÃÂ in the popup and in Settings ÃÂ¢ÃÂÃÂ About, the popup comes back once per update even if you ticked don't show again
- I added swipe-to-seek with its own on/off switch, and the timeline stays on screen while you scrub so you can see where you'll land
- I added a volume booster that actually boosts (up to 200%, works on every phone) and subtitles on by default
- I added per-extension updates (pick one, two or all), a Test button on every extension, and personal provider folders you can save and tap once
- the gear button on an extension now opens that extension's real settings (Stremio, Vega, Aniyomi, CloudStream), and IPTV playlists got a delete button

### Fixed

- I fixed Telegram channels showing no videos (videos only showed in Saved Messages and bots) and archived chats now show up too
- I fixed Vega only showing one audio and one server ÃÂ¢ÃÂÃÂ all audios and all servers are listed now, and picking a season shows that season's episodes instead of season 1's
- I fixed deleted extension repos coming back on their own after some time ÃÂ¢ÃÂÃÂ a repo you delete stays deleted now
- I fixed going back landing you at the top ÃÂ¢ÃÂÃÂ back now takes you to where you were
- I fixed extensions that installed fine but showed nothing, CloudStream rows showing wrong items, and poster-only catalogues coming up empty
- I fixed the audio choice reverting (Hindi switching back to English), live IPTV channels stuck searching instead of re-opening, and TV playback fighting background loading
- I fixed repo names getting cut off, installed-extension cards blowing up on small phones, and the ÃÂÃÂ±10s buttons sitting off-centre
- TV remote focus now shows on every player control, the TV home hero stands still, and TV search results and posters fit the screen properly
- plus a bunch of crash fixes (duplicate-key crashes) and memory hardening across the lists

## 0.10.65

### Added

- **Subtitles on by default (Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Subtitles).** ON is the long-standing behaviour ÃÂ¢ÃÂÃÂ the first (English-preferred) track shows without asking. OFF starts every video with captions hidden instead; anything chosen explicitly (a track or Auto in the player's Subtitles menu, an added file) still shows, because an explicit pick outranks a default.

### Fixed

- **Installed-extension cards fit again.** Five 48dp action targets beside the names squeezed the text column to about one letter per line on a 360dp phone, blowing each card up to a third of the screen. The card is a header row now (icon, names, switch, caret) with the actions on their own line underneath ÃÂ¢ÃÂÃÂ five or six extensions per page, on any width.
- **Remote highlight on every player control, on any box.** Boxes that report themselves as phones never became the TV layout, so every player focus gate skipped them while the app's own ring (remote-driven) worked ÃÂ¢ÃÂÃÂ the remote moved a focus nobody could see over Source, Subtitles and the sheets. The player now follows the remote, not the hardware verdict: clickables are focusable whenever a remote is in use, late and async rows are re-walked as they land, the controls re-walk every time they appear with focus parked on the first pill, and the focused control grows as well as rings.
- **The ÃÂÃÂ±10s figure sits in its circle.** The media3 amount style carries its own gravity, font padding and compound drawables, which parked the "10" low in the 34dp slot. The buttons now force centred gravity, no font padding and no side drawables, at a size that fills the circle.
- **Aura ring reads on any art, any version.** The ring was a lone 2dp hairline breathing down to 0.42 alpha ÃÂ¢ÃÂÃÂ invisible over busy posters on small phones (it draws with plain borders on every Android version, so the OS was never the cause). A soft outer spill sits under it now, the ring itself is thicker, and it never dips as far; it also draws steady if the animation clock is ever absent.
- **Three more lists deduped against the duplicate-key crash.** The reported `stremio|ÃÂ¢ÃÂÃÂ¦ was already used` crash is from 0.10.57 and was already fixed in 0.10.61 ÃÂ¢ÃÂÃÂ updating clears it. The same class is now closed in the TMDB collection search, the collections shelf and the search-history chips, which keyed raw lists that an extension or a stored duplicate could repeat.

## 0.10.64

### Added

- **Slide-to-seek switch (Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls ÃÂ¢ÃÂÃÂ Gestures).** The horizontal scrub drag has its own toggle, on by default; turning it off leaves the brightness/volume swipes exactly as they were.
- **My Stuff lock (Settings ÃÂ¢ÃÂÃÂ Privacy & Browsing).** A second, independent password guarding only the My Stuff tab (library, history, downloads): the app can stay open while that section asks for its password once per launch. The secret is stored exactly like the app lock's and is device-local with it ÃÂ¢ÃÂÃÂ a backup file or a pairing payload never carries it, and restoring one never changes this device's lock.
- **Scrub shows the timeline.** The bottom time bar stays up for the whole slide-to-seek drag and follows the finger, with its clock label, so the landing point is visible next to the centre preview before the lift commits it.

### Fixed

- **The ÃÂÃÂ±10s buttons sit centred again.** The rewind/forward buttons kept their platform Button minimum size (48dp) inside a 34dp slot, so the visible circle overflowed and parked above the play button's line. They now measure the slot they are drawn in.
- **The volume booster is a real boost.** The old platform effect is refused by devices whose audio HAL has none, so on exactly the phones that needed it the switch only relabelled the number (200% at the same loudness). The gain is now a software stage inside the player's own audio pipeline ÃÂ¢ÃÂÃÂ 2ÃÂÃÂ on every decoded sample, clippable at full scale ÃÂ¢ÃÂÃÂ which no device can refuse.
- **Kind browse pages to the true end.** Picking Series/Anime/Movies with an empty query filled only page 1 of each catalogue (the "6 series", the empty anime wall) and stopped. The overlay now pages every catalogue as the grid is scrolled ÃÂ¢ÃÂÃÂ a few catalogues per round, retiring each when it answers empty ÃÂ¢ÃÂÃÂ with the "N titlesÃÂ¢ÃÂÃÂ¦" count keeping its ellipsis until all of them do.
- **TV search posters clear the cropped edge.** Sets that overscan cut whatever the results grid drew against the frame. The grid now keeps the overscan setting clear of every edge on TV only (phones unchanged).

## 0.10.63

### Added

- **Community links: Telegram, Reddit and Discord.** The first-run dialog returns once per update with three joins ÃÂ¢ÃÂÃÂ Join Telegram, Join Reddit (`r/HikariApp`), Join Discord ÃÂ¢ÃÂÃÂ each opening the matching app or the browser, never Hikari's WebView. The same three joins live in Settings ÃÂ¢ÃÂÃÂ About & Updates (link rows + About card).
- **TV provider strip, CloudStream-style.** Television Home now shows every enabled extension as a chip row under the header: one OK press watches that extension alone, holding OK half a second adds it to a multi pick, All resets, and ÃÂ¢ÃÂÃÂ¦ opens the full sheet. Holding OK inside the picker sheet also multi-picks on TV now (the press used to fire on key-down, so a hold was just a tap).
- **Swipe to seek.** A horizontal drag scrubs the timeline ÃÂ¢ÃÂÃÂ the longer the drag, the further the jump ÃÂ¢ÃÂÃÂ with the target clock time and ÃÂÃÂ±seconds previewed live; the single seek commits on lift. Same gates as the vertical gestures (never locked, never with swipes off, never on live streams).
- **Genre tap asks where.** Tapping a Home genre chip with extensions picked asks "Only this extension" (in-place overlay of that extension's catalogues narrowed to the genre, removable chip) or "Everything" (the TMDB grid as before).
- **Back button on every player panel (TV).** Every glass sheet (servers, subtitles, audio, quality, episodes, searchÃÂ¢ÃÂÃÂ¦) carries an explicit ÃÂ¢ÃÂÃÂ¹ Back pill beside the ÃÂ¢ÃÂÃÂ, reachable from the focus walk.

### Fixed

- **Empty-query kind browse shows the whole catalogue.** Picking Series/Anime/Movies with no query used to filter only the rows Home had already loaded (7 series, 0 anime in the report). It now scans the picked providers' catalogues (fed instantly from loaded rows, merged from the network as it lands), and items from anime catalogues count as anime even when the item itself carries no genre tag.
- **TV focus highlight everywhere.** The ring is now white-outside/accent-inside so it reads on accent-filled selected pills (accent-on-accent was invisible ÃÂ¢ÃÂÃÂ "shows up top, not on the bottom row"), phone HUD rings went white for the same reason, engine chips and late-landing server rows are focusable and ringed at birth, and every dialog rebuild re-runs the focus pass.
- **Audio pick no longer reverts (HindiÃÂ¢ÃÂÃÂEnglish).** The sticky re-assert matched name+position strictly, so after a track-list rebuild (provider subtitles attaching) it found nothing and ExoPlayer fell back to English. It now retries loosely (same name/language wherever it sits).
- **Volume readout reflects the booster.** With the 200% booster on, the HUD scales to 200% at full device volume instead of stopping at 100%.
- **Repo names read in full.** The kind chip moved to the subtitle line and the action buttons went compact, so the name owns its own full-width (two-line) row in every repo list.
- **Provenance for every URL-installed provider.** `extra` index suffixes are stripped for all engines, and when no added repo matches, the row falls back to the file's `owner/repo` (else its host) instead of a bare engine name ÃÂ¢ÃÂÃÂ covering bundle-imported providers and removed repos.
- **TV playback no longer fights the background sweep.** On television hardware the held extension sweep releases 20s after the first frame (phones: immediately) so a 1GB stick renders video first and cold-starts plugin runtimes after; failover still releases instantly.
- **Duplicate-key hardening.** Repo listing keys are namespaced and deduped; the reported `stremio|ÃÂ¢ÃÂÃÂ¦ was already used` crash is from 0.10.57 and was already namespaced in 0.10.61 ÃÂ¢ÃÂÃÂ updating clears it.

## 0.10.62

### Added

- **Test button on every extension + Test all per repo.** Each repo row has Test: on a listing it downloads the file and verifies it (size + declared sha256), on an installed extension it runs the full path ÃÂ¢ÃÂÃÂ catalogues, then the first page ÃÂ¢ÃÂÃÂ and prints Working with the title count or the stage that broke. The repo page has Test all, which probes every installed extension from that repo with a live TestingÃÂ¢ÃÂÃÂ¦/n-m count.
- **Kind chips in the Home search overlay (All, Movies, Series, Anime, Movies & series).** The Home magnifier now searches in place for one extension, several, a saved folder, or All ÃÂ¢ÃÂÃÂ no more detour to the Search tab ÃÂ¢ÃÂÃÂ and picking a kind with an empty query browses the already-loaded rows instead of the network.

### Fixed

- **Anime filters actually find anime.** TMDB catalogue items carried no genres at all, so the Anime chip filtered on empty lists and could never match (the endless Looking further spinner); items now carry their TMDB genre names, Movies/Series chips exclude anime everywhere (no more Doraemon in Movies), Anime covers anime, animation and cartoon, and extension results fall back to the provider itself (Aniyomi = anime sources, anime plugin paths) since scrapers tag nothing per item. The grid also stops spinning once the catalogue is exhausted and says Nothing matches this filter.
- **Provider tick/untick works every time.** The picker's gesture handler kept calling the first composition's tap handler, which closed over a dead selection snapshot ÃÂ¢ÃÂÃÂ taps 3+ computed from stale state (deselect a no-op, reselect silently lost). It now always calls the current handler.
- **Catalogues that fail first paint retry once by themselves** (cold plugin, DNS, late host) instead of parking on Retry; the empty state also covers multi-picks now, and the single/multi null-map crash guard is in.
- **Personal catalogues live under one collapsed parent row** instead of scattered among providers.
- **Uninstall flips the button back to Install.** Uninstall paths never rebuilt the provider list, so the installed-URL set stayed stale until anything else refreshed the screen.
- **Backup carries every profile** (all snapshots + registry), not just the active setup; restore writes them back and reports the count.
- **App icon option shows on TV too.** Safe because the TV launcher entry is a separate always-enabled alias the icon switcher never touches.
- **Torrent dialog only appears when resolving actually takes time** (1.2s grace, cancellable) instead of flashing on every torrent source.
- **Subtitle addons are asked in parallel and a failed-to-reach pass no longer latches** as the title's final word ÃÂ¢ÃÂÃÂ the menu and newly listed sources retry it ÃÂ¢ÃÂÃÂ so OpenSubtitles/SubDL tracks land in the subtitle box instead of a permanent silent empty.
- **Search genre row never truncates** (caption column + wider field that fits its placeholder).

## 0.10.61

### Added

- **Updating extensions one at a time is possible now.** The Extensions tab's update card opens a picker listing every extension with an update available: tick one, two, or all of them. The card itself is the button, and its count now counts distinct extensions instead of repository listings.
- **Personal provider folders.** The provider picker (Home and Search) has a "Save as folder" action: tick the extensions used daily and save them under a short name. The folder then sits in the provider list ÃÂ¢ÃÂÃÂ one tap ticks everything in it ÃÂ¢ÃÂÃÂ and a folder can be deleted from the same place.
- **A search box for the Search tab's genre row**, matching the one on Home: typing narrows the genre chips, and an empty match says so instead of showing a blank strip.
- **Kind chips under the search bar of a genre page.** Opening Action (or any genre) from Home now offers All, Movies, Series, Anime and Movies & series, so a mixed catalog can be narrowed to one kind without leaving the page.

### Fixed

- **Back navigation returns to the same position.** Extension folders, the all-repos/installed/sources pages and Telegram chats keep their own saved scroll state, so going back lands where the user was instead of at the top. Settings unwinds one page at a time (Player controls, Logs, Stats, Pair, Profiles) and the Stats page's back button returns to Settings instead of the Home tab.
- **TV search results fit the screen.** The results grid on television uses two extra columns of compact cells (single-line titles, no per-cell provider line) with additional bottom clearance, so a full row of posters is visible instead of one oversized row cut off at the bottom edge. Phone layout is untouched.
- **D-pad focus is visible in the player.** Every controller button and pill is focusable, draws a deliberate accent ring (circle for the round buttons, stadium for the pills) when focused, and the framework's own default highlight ÃÂ¢ÃÂÃÂ the stray oval drawn over the focused control that never went away ÃÂ¢ÃÂÃÂ is switched off for these controls. The pill row no longer blocks its own children from receiving focus on television.
- **Unticking a provider in multi-select works.** A partially ticked extension row (the normal state after picking one source out of a pack) used to re-tick everything on the first tap; the first tap now unticks the whole row.
- **The duplicate-key crash is gone.** The Stremio source-folder list held addons and installed extensions in one list keyed by bare provider id, so an addon that is also an installed extension crashed with `Key "stremio|ÃÂ¢ÃÂÃÂ¦ÃÂ¢ÃÂÃÂ" was already used` ÃÂ¢ÃÂÃÂ repeatedly, until the restart loop exhausted the heap. Keys are namespaced per section now, and the Downloads lists dedupe defensively for the same reason.
- **Out-of-memory hardening.** The Home feed cache is now bounded (eldest rows evicted past 80), and a critical memory warning clears the poster cache on every device, not just televisions ÃÂ¢ÃÂÃÂ previously only televisions dropped anything, so a phone in a crash loop had nothing to give back.
- **The TV Home hero stands still.** Auto-advance was already disabled on television, but the banner still rebuilt every time another provider's rows arrived, visibly jumping sideways while Home loaded. On television the hero now freezes the first non-empty set; phones behave exactly as before.

### Notes

- Subtitles from subtitle addons (OpenSubtitles v3, SubDL): the player already asks every enabled subtitle addon for the title automatically once servers are listed, merges the tracks into the subtitle menu, and re-lists them if the menu is open ÃÂ¢ÃÂÃÂ and the bundled SubDL addon needs no account. An OpenSubtitles addon installed as a bare URL with no choices made answers empty for every title; opening its gear in the Extensions tab and completing its own configuration page (which reinstalls the configured copy) is what makes it answer. No app change was needed here beyond verifying the whole path.

## 0.10.60

### Added

- **The gear on an extension now opens that extension's REAL settings ÃÂ¢ÃÂÃÂ whatever kind of extension it is.** Every engine Hikari supports declares its settings its own way, so the button asks the extension itself instead of guessing:
  - a **Stremio addon** whose manifest declares a configuration page (`behaviorHints.configurationURL`, or `configurable: true`) opens that page ÃÂ¢ÃÂÃÂ the exact page the Stremio app opens for the same addon. OpenSubtitles v3 has one (which subtitle languages to fetch), AIOMetadata has one (your TMDB/RPDB keys and which catalogues it publishes), and so do the debrid addons. When that page hands back the configured addon, the addon is installed in its place, so the choices just made are the ones Hikari then uses. An addon whose manifest declares no such page says so in those terms, and an addon already known to have none no longer shows a gear at all.
  - a **Vega provider** opens the settings screen its own `settings.js` declares (`getSettingsSchema`) ÃÂ¢ÃÂÃÂ quick download, preferred server, skip timings, and whatever else that provider offers. The values are written into the provider's own `kv.json`, the store its own modules read, so the screen and the provider always agree.
  - an **Aniyomi or Manga extension** opens the preference screen that extension declares itself (`ConfigurableSource.setupPreferenceScreen`): domain overrides, logins, image quality, preferred dub language ÃÂ¢ÃÂÃÂ the same fields the Aniyomi app shows. Every value is written back **through the extension's own preference objects**, so an extension whose text field is really a number, or whose one switch rewrites another, still behaves exactly as its author intended.
  - a **CloudStream plugin** keeps its own settings screen, as before.
  - extensions whose format has no settings screen at all (a `.hiki` bundle, a universal scraper, a SkyStream extension) get an honest line naming the extension, its kind and its source ÃÂ¢ÃÂÃÂ and no gear, rather than a button that answers with nothing.
- **A delete button on every IPTV playlist in the IPTV tab.** A tile's trash button asks first, then removes the playlist ÃÂ¢ÃÂÃÂ its channels disappear from Home, from search and from the player's server list ÃÂ¢ÃÂÃÂ and deletes the app's own stored copy of a playlist file when nothing else still uses it. A playlist added as a link has nothing local and leaves no trace.

### Fixed

- **A CloudStream extension that lists its catalogue in CloudStream shows it in Hikari too.** The catalogue identifier the `.hiki` bridge hands the app is `row:<page>:<row>`, and the bridge parsed both numbers with one helper that read the first ÃÂ¢ÃÂÃÂ so the "row" it then looked for was really the page, and every Home row was taken from position 0 of its page. A row that was not the first one therefore returned another tray's items, or an empty list, which is why the very same extension worked perfectly in CloudStream. The two numbers are parsed separately now, rows are matched by their own name (these plugins re-read their whole home page on every request, so a mirror's tray order is not stable between reads) with the stored position only breaking ties, and a row that still looks empty is re-read once ÃÂ¢ÃÂÃÂ past the cache ÃÂ¢ÃÂÃÂ before Hikari says anything about it.
- **Extensions whose catalogue cards carry no title are no longer emptied out.** Some plugins build their entire home page with an empty title on purpose ÃÂ¢ÃÂÃÂ they mean "draw this as a poster card", and nothing else (CNC Verse's NetflixMirror does exactly this; its search passes the real title, which is why search worked while the catalogue did not). Both CloudStream hosts dropped every item whose name was blank, so a catalogue that HAD loaded correctly reached the screen as zero rows. Only a blank **link** is dropped now: without one there is nothing to open, but a poster-only card is content the extension deliberately published.
- **When a row really is empty, the message now says which of the two things happened** ÃÂ¢ÃÂÃÂ `No items in <row>` (the row exists on the page and returned nothing), `"<row>" is no longer on its home page ÃÂ¢ÃÂÃÂ refresh Home` (the tray is gone from the page ÃÂ¢ÃÂÃÂ the page is re-read before either is said), or, for a Hikari extension, `"<row>" came back empty ÃÂ¢ÃÂÃÂ refresh Home`.

## 0.10.59

### Fixed

- **A Hikari, CloudStream or "Vega"/Nuvio extension from any source lists its catalogues again ÃÂ¢ÃÂÃÂ and this time the fault was in the app, not in the extensions.** Every extension whose plugin is compiled against Hikari's own stub class failed to load with `NoSuchFieldError: No field Companion of type Lcom/hikari/app/HikariApp$Companion; in class Lcom/hikari/app/HikariApp`, which is what Home was printing under *Couldn't load AllWish (Phisher)*, *AnimeSuge (CNC Verse)*, *Animesalt (Phisher)* and the rest. A dump of the shipped APK's dex shows exactly why: the release build runs R8 in full mode, and full mode *staticises* a Kotlin `companion object` ÃÂ¢ÃÂÃÂ it moves the companion's methods onto the host class, deletes the `Companion` field and removes the companion class altogether. That is invisible to the app's own code (R8 rewrites every one of its call sites) but an extension's plugin is already-compiled bytecode that names `HikariApp.Companion.getMainActivity()` directly, and nothing told R8 that this class is part of an API other people compile against. The bridge had therefore never worked on a release build ÃÂ¢ÃÂÃÂ the extension engine threw at plugin load, and the reader saw an extension that installed fine and then produced nothing. `proguard-rules.pro` now keeps `HikariApp` and `HikariApp$Companion` with their members, so the companion survives obfuscation and shrinking exactly as the extensions' stubs declare it. This is the same class of rule the project already had for the engines' entry points; this one was simply missing.
- **An IPTV channel that has not started after its timeout is re-opened instead of being declared dead and searched around.** A live channel is one link in a playlist, so the player's normal answer to "this server did not respond" ÃÂ¢ÃÂÃÂ blacklist the host, walk to the next server, and while a search is still running wait for it to hand over a replacement ÃÂ¢ÃÂÃÂ can only ever walk off the end of a one-item list and then wait for a server no playlist can produce. That is what "it keeps searching instead of playing" was; raising the 20-second budget would only have made the same wrong move later. The player now recognises a live source (an `iptv|` provider, or media3's own `isCurrentMediaItemLive` for any other provider's live HLS), gives it its own budget, and on expiry **re-opens the stream** ÃÂ¢ÃÂÃÂ a fresh connection is the actual cure for a live feed whose first segment never arrived ÃÂ¢ÃÂÃÂ up to six times before it says plainly that the channel looks offline. The live host is never blacklisted and the cross-extension search is never consulted for it, on the start path or on the error path.
- **Telegram channels show their videos again.** Opening a channel listed the *newest 60 messages* and kept only the ones that happened to be videos, which for any channel that mostly posts text and links meant an empty page ÃÂ¢ÃÂÃÂ while Saved Messages and a bot chat, where the user posts videos themselves, looked fine. That is exactly the reported "videos only show in Saved Messages and the bot, never in channels". The chat's video list is now built from **Telegram's own media index** (`searchChatMessages` with a video filter and an empty query ÃÂ¢ÃÂÃÂ the server-side Shared Media ÃÂ¢ÃÂÃÂ Videos list the official clients show) merged with the raw history walk, so a channel with a million text posts and one video still shows that video; history is kept as the second reader because it is the only one that sees a video posted as a file. Paging now uses the index's own cursor and keeps asking while the cursor moves back, so a page that happens to contain no new video no longer ends the list, and the "Search further back" button is offered even on an empty page.
- **Channels you are in but that never appeared, and your Archived chats, are both listed now.** Loading the chat list used a single `loadChats(ChatListMain, 100)` call, which loads at most 100 chats and ÃÂ¢ÃÂÃÂ because TDLib signals "list fully loaded" with error 404 rather than an empty batch, and `loadChats` is a paged call ÃÂ¢ÃÂÃÂ silently stopped there. The list was then filtered on "has a position in the main list", so a chat TDLib had not positioned yet, and every chat in the archive, was dropped even though the account was plainly a member of it. The list is now loaded page by page (both `ChatListMain` and `ChatListArchive`), records positions from `updateChatLastMessage` as well as `updateChatPosition` ÃÂ¢ÃÂÃÂ TDLib's own documentation says the former is sent *instead of* the latter, so a chat whose position arrived that way was never recorded at all ÃÂ¢ÃÂÃÂ and falls back to the chat's own list membership when it has no position yet, with an explicit removal always winning over that fallback. A scope pill at the top of the chat list switches between Chats and Archived, and archived rows are labelled as such.

### Added

- **A volume booster in Settings ÃÂ¢ÃÂÃÂ Player.** A film whose dialogue was mixed quiet has a ceiling the phone's volume keys cannot lift ÃÂ¢ÃÂÃÂ they are already at 100%, and the level that is too low is the file's own. The switch attaches the platform's `LoudnessEnhancer` to the player's audio session at **+6 dB, i.e. twice the amplitude (200%)**, which is applied after the decoder and therefore stacks on top of the device's own volume. It is off by default (a boosted track is a changed track), is one fixed, understandable step rather than a slider, and is attached to whichever audio session the player is actually using ÃÂ¢ÃÂÃÂ re-attached when the session changes and released when the player closes. Devices whose audio HAL has no loudness enhancer simply play unboosted.

## 0.10.58

### Fixed

- **A CNC Verse, Phisher or Anime Hikari extension lists its catalogue again ÃÂ¢ÃÂÃÂ and when one really cannot be read, Home says why, in the extension's own words, instead of pointing at a verification page that was never involved.** Two separate faults were behind the empty rows. First, the `.hiki` bridge asked every extension for one flattened shelf ÃÂ¢ÃÂÃÂ a single catalogue literally named "Home" whose id and requested page were the hard-coded string "Home" rather than the extension's own home page ÃÂ¢ÃÂÃÂ and a CloudStream/Hikari provider matches `getMainPage` against the page and row it was asked for, so a request for a page that does not exist came back with nothing. On top of that the bridge turned every local failure it had (the archive carries no plugin, the plugin's `load()` threw, it registered no provider, the page parsed to nothing) into the same silent empty list, and the `.hiki` engine had no entry in Home's failure chain at all ÃÂ¢ÃÂÃÂ so the reader got the generic "Nothing came back from this extension. Retry, or open its site in the WebView to check whether it is up", which sent them hunting a Cloudflare check for a bundled-plugin extension that never performs one. The bridge now publishes one catalogue per home row, passes each row's own page name and data through (`row:<page>:<row>`), and throws a specific reason when it fails; that reason is recorded per provider and Home and the catalogue screen show it verbatim.
- **An extension already installed can receive this fix.** The repository index never carried a `fileHash`, and the update check skips any entry without one ÃÂ¢ÃÂÃÂ so no `.hiki` in the Hikari repository could ever be offered an update, and a fix could never reach a device that already had it. The build now writes a `sha256-ÃÂ¢ÃÂÃÂ¦` hash for every `.hiki`, `.jar` and native `.cs3` entry it publishes.

## 0.10.57

Everything added and fixed since 0.10.42.

### Added

- **Profiles.** More than one Hikari on the same device, from Settings ÃÂ¢ÃÂÃÂ Profiles. A profile is a whole setup of its own ÃÂ¢ÃÂÃÂ the extensions you have installed, your Library and its categories, your history, your accounts, your collections and every setting ÃÂ¢ÃÂÃÂ so you can hand the phone to someone else, or keep a separate setup for the TV, without either one touching the other. Nothing is deleted to do it: the first profile saves what you already had, and the picker shows what each one holds. Your app lock and this device's layout belong to the device, so every profile keeps them.
- **Vega.** The whole Vega provider ecosystem installs and plays here now, as a source kind of its own. A Vega provider's catalogue, search, detail page, episode list and servers all work like any other extension. Its repo is already in Sources on a fresh install, and typing `vega` finds it in Add repository.
- **Network streams on the IPTV tab.** A link to a file on a hosting site ÃÂ¢ÃÂÃÂ an m3u8, a Terabox or Telebox share, Google Drive, Pixeldrain, and any host an installed extension can open ÃÂ¢ÃÂÃÂ can be added as a Network stream beside a playlist, and plays like any other source.
- **Telegram, finished.** The tab has three sections ÃÂ¢ÃÂÃÂ My chats, Added channels and Video links ÃÂ¢ÃÂÃÂ that you can tap or swipe between. The + adds either a channel or a single `t.me` video link; a saved link keeps playing months later; adding one leaves you on the section you added to; and Back steps out of a chat or a channel before it leaves the tab.
- **A genre strip on Home and on Search.** One shared list ÃÂ¢ÃÂÃÂ TMDB's film and television names plus 99 anime and manga tags like Isekai, Shounen, Mecha and Slice of Life ÃÂ¢ÃÂÃÂ that you can pick from before searching, multi-select, with the counts of what it hid. Search also has an Anime chip beside Movies and Series.
- **Recent searches.** The Search tab remembers the queries that actually ran, newest first. Tap one to run it again, ÃÂ¢ÃÂÃÂ to forget it, Clear all for the lot.
- **Narrow a search that asked every source down to one engine**, without searching again ÃÂ¢ÃÂÃÂ a chip per engine that answered, carrying its number of hits, sits above the results.
- **Narrow the player's subtitle search to one language**, remembered for next time.
- **Extensions now say which repository they came from** ÃÂ¢ÃÂÃÂ `AniKoto ÃÂÃÂ· Hikari ÃÂÃÂ· CNC Verse` instead of `AniKoto ÃÂÃÂ· Hikari` ÃÂ¢ÃÂÃÂ in the installed list, the Home picker and every repo listing.
- **A repo's row can be copied with one tap** on the Extensions screen, so its URL can be shared or pasted on another device.
- **The Home search box searches without leaving Home**, over whatever is on screen, using the provider Home is already showing.
- **One switch hides every explanation line in the app** ÃÂ¢ÃÂÃÂ Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Explanations.
- **The WebView's ÃÂ¢ÃÂÃÂ¯ menu can allow the redirect it just blocked**, one tap putting that host on the allowed list and opening the page; and an allowed redirect can now be a single word (`filester`) as well as a host.
- **New sources ready to go:** the Anime-Nuvio and Hindi-Nuvio bundles join the other Nuvio repos on a fresh install, and one Stremio subtitle addon is set up so the player's subtitle search has somewhere to look from the start.
- **Catalogue pages look the way Nuvio lays one out** ÃÂ¢ÃÂÃÂ three columns on a phone, a card per tile, the title and a quieter year-and-genre line under each poster, and a skeleton grid while the first page arrives.

### Changed

- **A new install opens in AMOLED Black.** True black draws nothing behind the UI, so on the OLED screen every phone and television Hikari runs on, every pixel that is not content is off. Hikari Dark, Dark Glass UI and Hikari Light are all still in Settings ÃÂ¢ÃÂÃÂ Appearance & Theme, and a theme you have picked stays picked.
- **A new install's player wears the Minimal UI**, and the Telegram tab is shown from the start. Both can be changed back in Settings.
- **Nothing is installed for you on a fresh install.** The repos are seeded; which providers and extensions to install is your choice.

### Fixed

- **Servers arrive much sooner.** A search no longer asks the same extension twice for one title, and a CloudStream extension's servers appear as soon as it hands the first one over instead of when its whole extraction has finished. A stream lookup is also no longer held behind a background search ÃÂ¢ÃÂÃÂ it waits two seconds at most.
- **The Extensions tab no longer stutters, and a fast scroll no longer drags the app down with it.** Repository labels, the update check and row icons are no longer redone while the list is being drawn, and opening the provider picker on Home is instant.
- **Tapping the settings gear on an extension whose settings screen uses CloudStream's own API no longer kills the app.**
- **Manga chapters load again.** Details and chapters are now asked for the way a modern extension answers them, so the "HTTP error 404" chapter list is gone ÃÂ¢ÃÂÃÂ and a manga catalogue, search or chapter list that needs a browser session now gets one by itself, instead of waiting for you to open the site once by hand.
- **Aniyomi/Mihon repos that publish only a protobuf index now list their extensions.**
- **On a television, a detail page no longer takes the app down with it.** Engines are sized to the box, so a TV stick with 1ÃÂ¢ÃÂÃÂ1.5GB of RAM stops freezing and being killed while a detail page's episodes load; the poster cache is actually handed back when the TV asks for memory; and a television no longer inherits a phone's video-enhance preset, which is what made the picture stutter.
- **A television remote reaches everything again:** the rows of the Extensions tab, with the highlight showing where you are; every "pick one" panel, starting with the app language; and a provider on Home and on the Read tab.
- **"Could not save the file" in Settings ÃÂ¢ÃÂÃÂ Logs & diagnostics is gone.** Logs save into Downloads/Hikari like every other file the app saves, and a failure now says why.
- **Telegram no longer claims a group or a channel has no videos.** Those are read with your own account when you are signed in, which is the only reader that sees every post ÃÂ¢ÃÂÃÂ and the chat list now loads all of your chats instead of the first hundred.
- **The Add to library sheet is tappable on a phone** ÃÂ¢ÃÂÃÂ tapping a category ticks and unticks it, instead of only answering a TV remote.
- **A crash while scrolling a list of extensions is gone.**
- **Restoring a backup no longer drops settings** ÃÂ¢ÃÂÃÂ hidden tabs, switched-off extensions and the sources you allow come back with everything else.
- **The bundled YTS extension is gone.** It never had a catalogue or anything to browse, so it was a row that could only waste a tap.
- **The player's subtitle and colour panels fit a short screen again.** They are measured against the room the window actually has and scroll when there is more, instead of being cut off at the bottom in landscape ÃÂ¢ÃÂÃÂ and dragging on the colour picker's square or its strips changes the colour instead of scrolling the box.
- **A folder tile is one box again, and its corner can no longer cut into the cover's lettering**, so a wordmark cover reads whole.

## 0.10.56

### Added

- **An extension repo's row can be copied with one tap.** The Extensions screen's repo cards ended in a decorative chevron that repeated what the card's own highlight already says, and there was no way to get a repo's URL back out ÃÂ¢ÃÂÃÂ to share it, or to paste it into another device ÃÂ¢ÃÂÃÂ without opening the repo's page in a browser. The chevron is gone and a copy button takes its place beside Refresh and Remove; it puts the repo's URL on the clipboard and says so. The trailing cluster stays at three real actions, which is also what keeps the repo's name readable on a phone: four items squeezed it to a few characters (worse with the in-app UI scale up).
- **A fresh install comes with one Stremio addon already installed.** The player's "Load from internet" for subtitles had nowhere to look until the user found and pasted an addon URL, which is the wrong first experience for the one addon that needs nothing configured. SubDL's subtitle addon is now added on first run, guarded by its own one-way flag so a user who removes it keeps it removed ÃÂ¢ÃÂÃÂ and skipped entirely when the same addon is already installed under any spelling, because the provider id is now derived from the addon's BASE url (`https://api3.subdl.com`, `ÃÂ¢ÃÂÃÂ¦/manifest.json` and `ÃÂ¢ÃÂÃÂ¦/` are one row, not three; the add-an-addon flow derives it the same way).

### Changed

- **A new install's player now wears the Minimal UI.** Hikari still ships Default and still lists it first in the picker, but the default for an install that has never chosen ÃÂ¢ÃÂÃÂ and for any stored value that is not one of the four skins ÃÂ¢ÃÂÃÂ is Minimal: no bar backgrounds, no glow, nothing over the picture but the controls. It is the look a first run should have, on a phone and on a television alike, and the cheapest to draw. An explicit choice always wins, and the pre-picker `glass` value still resolves to Default, so the people who picked the curved glass in the older build keep exactly what they picked.
- **The Telegram tab is shown on a new install.** The bottom navigation's Telegram tab was hidden until the user found its switch in Settings, which is a strange place for the only feature that needs no setup to sit. It is on by default now ÃÂ¢ÃÂÃÂ an install that never touched the switch gets the tab, and turning it off still sticks.

### Fixed

- **Choosing a subtitle colour no longer throws the choice away when the picker is closed.** The picker kept a local draft and only handed it over on the Apply button, so the ÃÂ¢ÃÂÃÂ ÃÂ¢ÃÂÃÂ the obvious way to close a picker that has already shown you the colour in a live caption preview ÃÂ¢ÃÂÃÂ discarded what the user had just picked, and the subtitles came back in the old colour. Every change is now applied the moment it is made (the live preview was already telling the user it was), ÃÂ¢ÃÂÃÂ and Apply both simply put the picker away, and Cancel is a real undo that hands back the colour the picker was opened with. The picker is also reachable with a remote now ÃÂ¢ÃÂÃÂ its chips, its ÃÂ¢ÃÂÃÂ and its two buttons are all made focusable with a focus ring, and the D-pad walks the square, the hue strip and the transparency strip.
- **The subtitle panel's last rows are no longer sliced off in the landscape player, and a panel that outlives its window is re-measured.** The panel's height was capped at a fixed fraction of the window (0.66, or 0.76 for the taller sheet), which on a 1080p phone in landscape leaves about 233dp for a sheet whose content is about 291dp ÃÂ¢ÃÂÃÂ so the bottom row was simply cut, with no scrollbar to say anything was missing. The cap is now the room the window actually has: the window's height minus the measured height of the hint line above the panel and the halo around it, so the whole sheet fits however short the screen is, and anything longer still scrolls. Separately, the player is not orientation-locked and manages its own rotation, but a dialog window keeps the layout it was shown with ÃÂ¢ÃÂÃÂ every size was measured against a window that could no longer exist, which is the panel that showed only as far as the old edge "sometimes, and reopening the player fixes it". The panel now watches its window and re-measures itself whenever the window changes size.
- **The colour picker fits a landscape window instead of hanging off the bottom of it.** The picker is roughly 390dp tall and the landscape player's window is about 393dp, so on a window marginally shorter than that its buttons sat past the screen edge with nothing scrolling and no way to reach them. The panel is now measured first and its window capped against the window it is in, with a scroller around it, so every part of the picker is reachable however short the screen is.
- **The Home search overlay actually covers the feed, and so does the app-lock screen.** The Dark Glass theme's `background` is TRANSPARENT by design ÃÂ¢ÃÂÃÂ its page colour is a gradient drawn behind the whole app ÃÂ¢ÃÂÃÂ so a full-screen overlay painting the scheme's background painted nothing: the search box showed the feed's hero banner and its "View Details" pill behind it, and the lock screen let the locked content be read through it. Full-screen overlays now ask for `pageBackground()`, which is the scheme's own background when it has one and the solid page colour when it does not.
- **Back from a search result returns to the search, not to the feed.** The search box at Home opened an overlay whose open/closed flag was a plain `remember`, so pushing a result's detail page ÃÂ¢ÃÂÃÂ which takes the Home screen out of composition ÃÂ¢ÃÂÃÂ destroyed it: Back landed on the feed with the query gone. The flag is saved state now, and it is deliberately NOT cleared when a result opens, so Back returns to the search the user was reading; the overlay's own ÃÂ¢ÃÂÃÂ and Back button are what close it, and they close it for real.
- **An extension row's "Show all" no longer opens a personal catalog's folder grid.** A "Show all" is about the row in front of the user ÃÂ¢ÃÂÃÂ the catalog it belongs to ÃÂ¢ÃÂÃÂ but the row's key was inspected for a collection prefix and routed to the collection's grid when it matched, and a plain extension row inside a personal catalog carries one too. The route is taken only when the collection really is the row's owner; otherwise the row's own catalog grid opens, which is what the row says it will do.
- **A collection's "Show all" page says what Home says, and a collection with nothing to list hands over to its folders instead of dead-ending.** The page showed only the "All" pass over every source of every folder, so a collection whose sources are structured for Home's shelf view reported "0 titles ÃÂÃÂ· 0 catalogs" above "this collection's catalogs returned no content" ÃÂ¢ÃÂÃÂ while Home, on the same collection, showed plenty ÃÂ¢ÃÂÃÂ and it offered no way onwards. The page now falls back to exactly what Home shows for that collection (its own shelf rows), and when neither pass has anything it hands over to the collection's folder tiles, which are the way in to its catalogs; a collection with no folders gets that page's own empty state. An id that names no collection says "Collection not found" and nothing else, instead of blaming extensions for a page that has nothing to do with them.
- **A collection screen can no longer sit on "LoadingÃÂ¢ÃÂÃÂ¦" for ever when none of its sources answer.** The three collection flows published only non-empty results, so a collection whose catalogs all answered nothing never emitted at all ÃÂ¢ÃÂÃÂ and the screen's loaded state is a non-null list, so "loading" was indistinguishable from "nothing came back" and the page waited indefinitely with a spinner. Each flow now ends with a forced publish once every source has answered, so the screen always reaches a real state; intermediate publishes stay non-forced, because an early empty list would read as "loaded and empty" while the first source is still working.

## 0.10.55

### Changed

- **A television is now given the memory its own settings were never allowed to reclaim, so a detail page stops taking the app down with it.** Every open detail page asks all of a title's matched extensions for their meta and their episode lists at the same time, and each of those asks can boot a whole native QuickJS engine ÃÂ¢ÃÂÃÂ so the engines are what the app holds most of, and nothing sized them to the box. An engine's own ceiling was 256MB of NATIVE memory (invisible to the Java heap cap, and therefore exactly what the low-memory killer counts), and a phone's search widths were used on hardware with 1-1.5GB of RAM, so one burst could ask for several times the app's whole address space: the UI froze on the GC and then the process was killed mid-load ÃÂ¢ÃÂÃÂ "when the app loading detail screen data and episode its start freezing and crashed". Television HARDWARE is now told apart from television *settings* (`PerfMode.tvDevice`, mirrored from `TvMode.deviceIsTelevision` by `HikariApp.syncTvDeviceFlag`, beside every `TvMode.detect`), and the difference is spent only where it matters. An engine may hold `min(64MB, process heap ÃÂÃÂ· 4)` instead of 256MB. The engine pools run 4 engines wide for Nuvio, 2 for Vega and 3 for SkyStream instead of 12/8/6 ÃÂ¢ÃÂÃÂ whatever the performance switch says, because a 1GB box has 1GB of RAM with every switch off. The cross-extension fan-out is `cores ÃÂÃÂ 2` (8 on the four-core SoC in every Android TV stick) instead of `cores ÃÂÃÂ 6`, with 10 extractions and 12 meta/episode fetches in flight instead of 20 and 32. And Coil's poster cache is a twelfth of the heap (floored 16MB, capped 64MB) instead of an eighth. None of it is reachable from a phone build: every one of those branches is keyed on what the hardware says it is, not on the layout or the performance preference, so a phone ÃÂ¢ÃÂÃÂ even one whose user turned the television layout on to look at it ÃÂ¢ÃÂÃÂ keeps the phone's full budgets, unchanged.

### Fixed

- **The poster cache is actually handed back when a television asks for memory.** `onTrimMemory` logged what the process held and deliberately dropped nothing, on the reasoning that the app's caches are all bounded already ÃÂ¢ÃÂÃÂ true on a phone, and beside the point on a 1-1.5GB box that has just asked a FOREGROUND app to give memory back, which is a box about to kill it. On television hardware the callback now also clears Coil's memory cache, the largest thing the app can give away without touching work in flight (an evicted poster costs a decode on the next scroll; a killed process costs the user the page they were on), and the log line records it. Off a television the callback is exactly what it was: a pure log line, no cache dropped.
- **A folder tile is one box again, and its corner can no longer reach the cover's own lettering.** Two faults, both visible on the same screen. First, the cover drew a glass hairline of its own ÃÂ¢ÃÂÃÂ the poster style's `glass` ÃÂ¢ÃÂÃÂ inset inside the tile panel's hairline, so every tile was a glass box inside a glass box; the cover now draws no surface at all and the panel's single hairline is the only one. Second, the panel's radius was the app's flat 26dp whatever the tile's width, and a folder tile is 102-150dp wide: at that size a quarter of the tile is corner, the panel reads as a pill, and the arc sweeps through the artwork's bottom corners ÃÂ¢ÃÂÃÂ which is where a wordmark cover (every category cover imported from the reference app) keeps its letters, the reported "glasy corner is cutting some name". The radius is now a fraction of the tile's own width (a sixth, capped at the same 26dp, so a television's larger grid cells are unchanged) and the cover's corner is that radius minus the panel's 7dp padding ÃÂ¢ÃÂÃÂ the concentric-corner rule ÃÂ¢ÃÂÃÂ so the two arcs run parallel instead of fighting. 0.10.54's fix is still in force: the panel is painted, never clipped.

## 0.10.54

### Added

- **A search across every source can be narrowed to one engine without searching again.** When the Search tab is set to All providers ÃÂ¢ÃÂÃÂ or to any more than one source ÃÂ¢ÃÂÃÂ a strip of chips now sits above the results, one per engine that actually answered ("All", "CloudStream", "Hikari", "Nuvio", "Vega", ÃÂ¢ÃÂÃÂ¦), each carrying the number of hits it has. Tapping one keeps only that engine's results, so a search for "black clover" can be read as just the CloudStream plugins' hits, or as every Hikari extension's at once, with no second search and without opening the provider picker. The strip is computed from what has already landed, so the scan is never re-run and the counts never change when a chip is picked ÃÂ¢ÃÂÃÂ the way back ("All") stays in the same place, first. It appears exactly when it can do something: two or more engines with hits in the results as filtered by the kind/year/genre strips, which are untouched. A single selected source still searches on its own and shows no strip. A pick whose engine loses its last hit under those strips stops filtering and is forgotten, and while a chip is in force the strip stays up whatever the counts are, so the grid can never be left empty with no chip left to undo it.

### Fixed

- **A Vega series lists its episodes again ÃÂ¢ÃÂÃÂ the whole of 0.10.53's Vega work is rolled back to 0.10.52.** 0.10.53 reworked how a Vega title's season packs are matched to the episode lists they answer with: the provider answers `getEpisodes` once per `linkList` entry carrying an `episodesLink`, in list order, and those answers were matched to packs by their POSITION in that list instead of by the season number the pack carries, so that two quality packs of one season ("Season 1 480p", "Season 1 1080p") stop overwriting each other. On the providers in the field that change left the episode list empty for shows that had listed episodes the release before ÃÂ¢ÃÂÃÂ the detail page then reads as a movie and shows nothing but Play ÃÂ¢ÃÂÃÂ so the provider, the bridge asset and the runtime call it added are restored to their 0.10.52 state, byte for byte. That restores 0.10.52's matching and its known symptom (two rows of one season showing the same pack's episodes, twice), which is the behaviour this release ships. Everything else about Vega is 0.10.52's and unchanged: the patched cheerio, the one-engine detail view, the parallel season fetches, the "Loading episodesÃÂ¢ÃÂÃÂ¦" state for a title whose kind is not yet known, and the season-list caching.
- **A Vega movie is resolved from its own first link again, as in 0.10.52.** The other half of 0.10.53 ÃÂ¢ÃÂÃÂ resolving every quality row of a post's `linkList` in one engine and merging their servers ÃÂ¢ÃÂÃÂ is part of the rolled-back set, so it goes with it rather than being left half-applied: a movie's stream lookup is once again the single `getStream` call 0.10.52 made. It was built as a self-contained change and can come back on its own once series are confirmed healthy again, without touching the episode path it is being separated from here.

## 0.10.52

### Fixed

- **Vega providers' page parsing now works the way it does in the Vega app.** Every Vega provider scrapes its site with cheerio, and the cheerio bundle both apps ship (0.20.2, the React-Native build) returns its result sets as array-LIKE objects with no iterator ÃÂ¢ÃÂÃÂ so `for (const el of $('a').filter(ÃÂ¢ÃÂÃÂ¦))`, which is ordinary code in these providers, threw `TypeError: value is not iterable`. The Vega app's own bundled cheerio is patched for exactly this: its bundle contains, verbatim, `Cheerio.prototype.splice = Array.prototype.splice; Cheerio.prototype[Symbol.iterator] = Array.prototype[Symbol.iterator];`. Unpatched, the first such loop fails the whole extraction, and Movies4U reported precisely that for every title ÃÂ¢ÃÂÃÂ `Movies4u stream failed: HubCloud extract <url> failed: value is not iterable`. Hikari's cheerio now carries the same two lines, applied once to the shared base prototype so it covers every later `load()` (including one a provider captured before the patch ran), on both provider runtimes. The `providerContext` handed to Vega providers also gained the `getBaseUrl(providerValue)` the Vega app provides, answered from the repo's own `urls.json` and cached per engine, which was previously `undefined` for any provider that destructured it.
- **A CloudStream extension's settings gear no longer kills the app.** Tapping the gear on an extension whose settings screen touches `MainActivity.Companion` ÃÂ¢ÃÂÃÂ CloudStream's own static API, which Hikari's `MainActivity` shadow provided without its companion ÃÂ¢ÃÂÃÂ died with `NoSuchFieldError: No field Companion of type Lcom/lagradost/cloudstream3/MainActivity$Companion;`, thrown on the main thread from the plugin's own `Settings.showSettingsDialog` (the crash log names BingeCloud's `BingeCloudPlugin.load$lambda$0$0`), which is a process kill. The shadow's companion now exists and mirrors the jar's `MainActivity$Companion` member for member ÃÂ¢ÃÂÃÂ the same names and erasures (`activityResultLauncher`, `lastError`, `nextSearchQuery`, `filesToDelete`, the `ÃÂ¢ÃÂÃÂ¦LoadedEvent`/`reload*Event` observers, `deleteFileOnExit`, `centerView`, and `handleAppIntentUrl` with the defaults its generated `$default` bridge needs) ÃÂ¢ÃÂÃÂ read off the shipped jar's own class file. The launcher is not a stub either: Hikari's MainActivity registers a real `StartActivityForResult` launcher and publishes it to the runtime, so an extension's file/folder picker opens instead of dereferencing null one line later.
- **A Vega series shows that its episode list is loading, instead of nothing but a Play button.** Vega's catalogue rows carry no movie/series flag ÃÂ¢ÃÂÃÂ the provider's own meta does, and reading it is the slow half of opening the page ÃÂ¢ÃÂÃÂ so for those seconds the page drew no episode area at all, which reads as "this show has no episodes". An item whose kind is still unknown on a Vega provider now shows the ordinary "Loading episodesÃÂ¢ÃÂÃÂ¦" state from the first frame and collapses to the truth when meta answers. Items from other engines already know their kind, so nothing changes for them.
- **A multi-season Vega series' episode list arrives in one round trip's time instead of one per season.** The season links are independent fetches but were issued one after another; they now run together, so the list lands when the slowest season answers rather than after all of them in turn. The same change applies to the fallback per-season fetch used when a title is opened straight into the player.
- **A link added to the IPTV tab as a network stream now carries the headers a browser would send.** These hosts hotlink-protect what they serve: the CDN checks the request's `Referer` and `User-Agent` and answers 403 without them, which the player showed as `ExoPlaybackException [ERROR_CODE_IO_BAD_HTTP_STATUS] 403` on an HLS playlist that plays fine in the browser it was copied from. Every resolved source now carries a browser `User-Agent` and a `Referer` of the origin of the link the user pasted ÃÂ¢ÃÂÃÂ the page the stream came from, or the stream's own origin when the stream address itself was pasted, which is what these hosts check for ÃÂ¢ÃÂÃÂ while headers an extractor chose itself (the box hosts' user agent, referer and session cookie) are left untouched. Nothing that already worked can break: the player drops headers one step at a time when a server rejects them.

## 0.10.51

### Added

- **A link pasted into the IPTV tab can be added as a NETWORK STREAM, and it plays ÃÂ¢ÃÂÃÂ m3u8, Terabox, Telebox, MDisk, Diskwala and the rest of them.** Until now the IPTV tab could only take a playlist: an M3U/M3U8/Xtream link, whose channels are already URLs the player opens as they stand. A link to a *file* on a hosting site is the other half of what people actually have, and it needed a place to be added, a name to be given and, above all, something that works out what is behind it. The add dialog now has two modes ÃÂ¢ÃÂÃÂ **Playlist** and **Network stream** ÃÂ¢ÃÂÃÂ and a stream entry is saved exactly as the user typed it ("it is resolved when you press play", as the dialog says), listed in the tab as one tile and played like any other source. Pressing play runs the resolution, cheapest and most certain first: a link that already names a media file (`.m3u8`, `.mp4`, ÃÂ¢ÃÂÃÂ¦) is handed over with no request at all; Google Drive and Pixeldrain links are rewritten to their direct-download forms; a **Terabox/Telebox/1024tera/4funbox-class share** runs the host's own web API in order ÃÂ¢ÃÂÃÂ the home page for the `jsToken` anti-bot token and cookies, `/api/shorturlinfo`, then `/share/list` for the per-file `dlink`s (folders inside a share are entered one level deep, so a packed season lists its episodes) ÃÂ¢ÃÂÃÂ and the resulting links carry the box user agent, the host as Referer and the session cookie, because a `dlink` answers a bare request with an error page; and everything else goes through Hikari's own extraction stack, which fetches the page, unpacks packed player JavaScript, scans for HLS/MP4, probes extensionless HLS and finally hands the URL to CloudStream's whole extractor registry ÃÂ¢ÃÂÃÂ that last step is what covers "and many more": any host an installed CloudStream extension can open works here too. A link nothing could open is still handed to the player as the user wrote it, rather than answered with "no playable sources", because the player is the thing that can say *why* a page will not play.
- **Home's genre row now has a search box, so a genre is typed instead of scrolled to.** The strip carries every genre the app knows ÃÂ¢ÃÂÃÂ TMDB's film and television names plus the 99 anime/manga tags ÃÂ¢ÃÂÃÂ which is more than a screen width holds, and reaching "Isekai" or "Comedy" meant dragging the row until it appeared. The field sits beside "Browse by genre", filters the chips as it is typed, and matches both the name a chip prints and the name the vocabulary files it under, so a translated chip is still found by its English word; the row jumps back to the first match, says so plainly when nothing matches, and the field is cleared when a chip is picked.

### Fixed

- **Home no longer lists the same title twice when Nuvio and Stremio are both feeding it.** With the provider pill on "All", two engines can be looking at the same catalogue of the same thing ÃÂ¢ÃÂÃÂ a Nuvio engine reads TMDB itself, and a Stremio addon hands back the same films and series under its own ids ÃÂ¢ÃÂÃÂ so a title arrived two or three times and pushed the rows below it off the screen. The feed now collapses a repeat: rows are walked in the order Home places them, the first engine to carry a title keeps it, and a later row loses the card it repeated (and disappears when every card in it was a repeat). The identity is deliberately conservative, because a wrong collapse deletes a title the user asked for: an exact TMDB or IMDb id when the item carries one, and otherwise the *normalized name plus the year plus the kind*, with the year required on both sides ÃÂ¢ÃÂÃÂ an item whose year is unknown is never matched by name, and a name that normalizes to nothing (a CJK title) is never matched at all. Only Nuvio and Stremio rows take part: scraper engines index different sites and their copies are the servers a title is watched through, so a CloudStream/Hikari/Aniyomi row and its manga/IPTV neighbours are left exactly as they were. A title the adult-content switch is about to hide never claims an identity either, so a film that IS allowed on one engine cannot be removed by a hidden copy of it on another.
- **A folder's name is no longer sliced by its tile's rounded corner.** The tile drew its name inside a container CLIPPED to the app's 26dp corner radius, and on a small tile the corner curve reaches further in than the text's own inset ÃÂ¢ÃÂÃÂ so the bottom of the last letters of a long name (and of the "Empty folder" line under it) was cut away, which read as the name losing characters ("in nuvio it's cutting some alphabet of name because of round corner around it"). The rounded panel is now painted (fill and border in the same shape) rather than enforced as a clip, and nothing inside needed clipping: the artwork rounds itself, exactly as the note on `PosterCard`, `LibraryCard` and `TmdbCatalogCard` has said since the same bug was fixed there.
- **A Vega provider's detail page opens in one engine boot instead of two.** The detail page cost two: one to read the provider's meta document (`getMeta`), and a second to read the episode list out of the season links that document carries (`getEpisodes`). Booting is the expensive half ÃÂ¢ÃÂÃÂ a fresh QuickJS VM, the polyfills, 450KB of cheerio, nuvio's harness and the provider's own module, all over again ÃÂ¢ÃÂÃÂ and the season list is *inside* the meta document, so there was never anything to parallelise: the page was paying twice for one question. `getMeta` and `getEpisodes` are now one job behind a single engine that asks both, and the header still fills in the moment the meta half answers (it is delivered first, while the same engine is still fetching the seasons), so the meta document and the episode list each appear at the time they used to and the second boot is simply gone. Playing afterwards costs no extra boot either (the stream module is a third call, and the info is already in hand). The job also survives its callers: each of the page's two fetches is bounded by its own timeout, and the engine one of them started keeps going and lands its answer in the cache either way ÃÂ¢ÃÂÃÂ so a page whose meta fetch timed out still gets its episodes from the same work rather than starting a third engine for them. A share that fails before producing anything falls back to the single-meta call the provider always made, so a page can never lose its header to the combined call's own failure.

## 0.10.50

### Added

- **Home's genre row offers every genre the app knows, anime included.** Home's "Browse by genre" used to carry only TMDB's film names, so the whole anime/manga vocabulary ÃÂ¢ÃÂÃÂ Isekai, Reincarnation, Regression, Villainess, Otome Game, Harem, Reverse Harem, School Life, Slice of Life, Shounen, Shoujo, Seinen, Josei, Mecha, Mahou Shoujo, Martial Arts, Cultivation, Transmigration, Dungeon, Idol, Delinquents, Time Travel, Cooking, Gourmet, Webtoon, Manhwa, Manhua, Ecchi and the rest ÃÂ¢ÃÂÃÂ was pickable in the Search tab and simply absent at home, and the television names were missing there too (Reality, Soap, Talk, Kids, News, Sci-Fi & Fantasy). Both strips now draw ONE list: TMDB's film names, TMDB's television names, and 99 anime/manga tags ÃÂ¢ÃÂÃÂ so the two screens cannot disagree again, and Search gains nothing to lose by sharing it. A name TMDB has a genre id for opens the grid for films AND series at once (both namespaces' ids are sent, and TMDB answers each namespace with the one it knows ÃÂ¢ÃÂÃÂ verified against the live API), and an anime tag TMDB has no genre id for opens the grid for its TMDB keyword instead, since that is the only filter TMDB can apply to it. Every tag's keyword was checked against the live API before shipping: 97 of 99 resolve, and every one of those answers titles in at least one namespace; the two that had no keyword of their own ("Guilds", "Crossdressing") now point at the keyword TMDB actually uses ("adventurer", "cross dressing" ÃÂ¢ÃÂÃÂ TMDB spells it with a space). A tag whose keyword resolves to nothing no longer silently drops the filter and answers with the whole popular catalogue: it shows an empty page, which is honest, where a page of unrelated titles was not.

### Fixed

- **The Extensions tab no longer stutters, and a fast scroll no longer drags the whole app down with it.** Three separate things were being redone on the draw path, and they compounded. First, the "which repository is this extension from?" label was answered by scanning the entire repo list for each of the ~500 installed providers, and re-parsing each repo's URL inside that scan ÃÂ¢ÃÂÃÂ hundreds of thousands of regexes, run the moment the list was drawn; it is now answered from a repo index built once per change, so a lookup is a hash map hit. Second, the update check (it hashes every installed extension file) and the 18+ adoption pass ran again on EVERY repo listing arrival ÃÂ¢ÃÂÃÂ and the listings arrive one repo at a time, so a load re-hashed the whole library dozens of times while the user was scrolling it; both are now coalesced in the ViewModel to run once, after the arrivals settle. Third, every row re-probed its icon whenever it scrolled back into view ÃÂ¢ÃÂÃÂ a plugin load for a CloudStream one, an extension load for an Aniyomi/manga one ÃÂ¢ÃÂÃÂ and the gear's "does this plugin have a settings screen?" probe loaded the plugin just to answer; the settings probe now consults only the already-loaded cache (tapping the gear still loads it on demand), a provider with no icon is remembered as having none for a few minutes instead of being re-probed, and an icon is resolved only after its row has stayed on screen for a moment, so a fling never triggers a probe for the rows it flies past. The URL-identity parse (the branch / jsDelivr / `github.com` blob spellings of one file) is memoised as well, which is on the same path. Net effect: scrolling the installed list is drawing work only ÃÂ¢ÃÂÃÂ no file hashing, no plugin loading, no URL parsing.
- **Opening the provider picker on Home is instant.** The sheet labels each row with the repository its extension came from, and that map used to be computed the moment the pill was tapped ÃÂ¢ÃÂÃÂ over the same ~500-provider ÃÂÃÂ repo-list match described above, which is the second of delay between the tap and the sheet. Home now computes the map while idle (remembered on the provider and repo lists) and hands it to the sheet, so a tap only opens the sheet; the Search tab's own picker keeps computing it locally, from the same code.
- **A manga catalogue, search or chapter list that needs a browser now loads one itself, so the globe button is no longer the thing that makes a chapter list appear.** The reported shape was a manga extension whose catalogue (and chapter list) came up empty ÃÂ¢ÃÂÃÂ with no verification prompt offered ÃÂ¢ÃÂÃÂ until the site was opened once in the WebView by hand and closed again. That is the signature of a site that wants a real browser session: the extension's own client only clears a challenge it can RECOGNISE, and a source that answers a refused request with an empty 200 (or builds its own HTTP stack so the app's interceptor never sees the challenge) leaves nothing to recognise ÃÂ¢ÃÂÃÂ while the globe DID work, because that WebView earned the site's cookies and the next request went through with them. The manga engine now does that itself: a catalogue (page one), a search or a chapter list that comes back empty or fails loads the site ONCE in the offscreen WebView, spaced per host so it cannot become a page load per request, and asks again with the session it earned ÃÂ¢ÃÂÃÂ nothing opens on the user's screen. A retry that also fails reports the retry's reason, not the first failure's. And a real bot wall (403/429/503, Cloudflare, "just a moment") is now recorded as one, the way the anime half has always done it, so the walled site is named to the UI and left out of a cross-extension search instead of quietly answering nothing on every lookup.

## 0.10.49

### Added

- **Vega is a source kind of its own ÃÂ¢ÃÂÃÂ the whole Vega provider ecosystem installs and plays here now.** [Vega](https://github.com/Zenda-Cross/vega-providers) publishes its providers as a **bare JSON array** at `manifest.json` ÃÂ¢ÃÂÃÂ not a `repo.json` with a `plugins` key ÃÂ¢ÃÂÃÂ and each entry names a provider whose code is a folder of CommonJS modules under `dist/<value>/{catalog,posts,meta,stream,episodes,settings}.js`. Those files expect a `providerContext` holding axios, cheerio, the repo's shared desktop-Chrome headers, a per-provider key/value store and a bot-wall solver, none of which is a file you can download: a Vega provider is a *program*, not an extension archive. Hikari now runs it as one. The repo is registered on first run (and `vega`, `vegarepo`, `zendacross` all resolve to it in "Add repository"), "Vega repos" is a row in Sources beside CloudStream/Hikari/Nuvio/SkyStream/Aniyomi, and a Vega provider is a full citizen of the app: its `catalog`/`genres` lists become Home rows and catalogues, `getSearchPosts` answers search, `getMeta` fills the detail page, `linkList`/`getEpisodes` build the episode list and `getStream` supplies the servers. The runtime recreates the provider's world honestly ÃÂ¢ÃÂÃÂ an axios over the same OkHttp bridge nuvio uses (including `validateStatus`, `params`, `maxRedirects: 0` and `responseType: 'arraybuffer'`, so a provider that branches on `error.response.status === 403` behaves exactly as it does upstream), the real cheerio bundle, the repo's own `headers.js`, and a `kvStore` persisted to the provider's folder ÃÂ¢ÃÂÃÂ and it loads **one module per call** (the published files are self-contained bundles, with no cross-file `require` anywhere in `dist`) compiled once to QuickJS bytecode and reused. A provider that exports no catalogue (they exist ÃÂ¢ÃÂÃÂ a search-only scraper) says so instead of failing, and uninstalling removes its folder.
- **A genre strip on Home, under the banner.** Choosing a genre from the row starts browsing everything tagged with it ÃÂ¢ÃÂÃÂ films, series and anything else a source said carries that tag ÃÂ¢ÃÂÃÂ so a genre is something you can *pick* rather than something you have to type into a search. It is the same genre list (and the same multi-select behaviour) as the Search tab's strip, so the names match by construction.
- **Every installed extension now says which repository it came from.** Four "AniKoto" rows labelled only "Cs3" told nobody which repo each one was: the engine is what the app knows, and the repo is what the user needs. The installed list, the extension picker on Home and the "Choose an extension" sheet now draw `AniKoto ÃÂÃÂ· Hikari ÃÂÃÂ· CNC Verse` instead of `AniKoto ÃÂÃÂ· Hikari`, and the rows of a repo's listing carry their repo's name too, so a search that flattens the groups still says where each entry lives. The match is made through the URL's GitHub `owner/repo` (see `RepoProvenance`) because the install remembers the extension *file* while the repo list remembers the repo's *index* ÃÂ¢ÃÂÃÂ two strings that never agree literally ÃÂ¢ÃÂÃÂ and an extension installed by hand or from a since-removed repo simply shows its engine, as before.
- **The Home search box searches on Home.** Tapping the magnifier beside the globe used to hand you to the Search tab; it now opens the box in place, over whatever is on screen, and searches with the provider Home is currently loading its catalogue from ÃÂ¢ÃÂÃÂ the same scope the catalogue behind it uses. Its results are the provider's own, debounced, with the engine's own failure line under an empty result, and Back closes the box rather than navigating.

### Changed

- **The catalogue screen is laid out the way Nuvio lays one out.** Three columns on a phone (the old adaptive 84dp grid gave four cramped ones), 16dp gutters and a real gap between rows so every tile is its own card, the list's own name drawn at heading size with the engine under it rather than squeezed into a toolbar row, the title under each poster plus a second, quieter line (year and first genre) the way Nuvio prints the release date, and a skeleton grid while the first page arrives instead of a lone spinner. The column count grows by screen width ÃÂ¢ÃÂÃÂ four, five, six, seven ÃÂ¢ÃÂÃÂ and on a television it is still the living-room cell size that decides it, not this number. Corner rounding and "Show titles" still come from Settings ÃÂ¢ÃÂÃÂ App Layout, so a user who asked for label-free artwork keeps it.

### Fixed

- **The bundled YTS extension is gone.** "YTS" shipped as a demo Hikari extension and is not needed: it never answered with a catalogue or anything to browse ÃÂ¢ÃÂÃÂ tapping it showed nothing at all ÃÂ¢ÃÂÃÂ so it was a row that could only ever waste a tap. Its provider class is removed and a first launch after this update sweeps the row once, leaving every other extension alone.
- **Aniyomi/Mihon repos that publish only a protobuf index now work.** The extension list a Mihon repo serves is not one fixed file name, and the important discovery is that there are now three shapes in the wild: the official Aniyomi repo publishes `index.min.json`, keiyoushi publishes `index.json` (with `index.min.json` reduced to a two-entry "update your app" placeholder), and repos that have moved to Mihon 0.20.1+ publish `index.pb` ÃÂ¢ÃÂÃÂ **protobuf, no JSON at all**. A `.pb` index is bytes, so it takes its own fetch and decode (gzipped, since the published file is `1f 8b`); the decoder reads the same fields Mihon's own extension store reads and answers in the JSON shape every other index uses, so nothing downstream changes. Decoding was verified against the real keiyoushi `index.pb` (1377 entries, store name "Keiyoushi", 365 NSFW-tagged, no empty APK URLs), and every candidate name is still tried in order, with a placeholder or empty index skipped rather than installed from.

## 0.10.48

### Fixed

- **Manga chapters load again ÃÂ¢ÃÂÃÂ the chapter list is now asked for the way a modern extension actually answers it, so "chapters failed: HTTP error 404" is gone.** Reading a series from a source like Comix showed its artwork and its name and then no chapters at all, with a red `HTTP error 404` line where the list should be ÃÂ¢ÃÂÃÂ while the same source listed its chapters perfectly in another app. The cause was the *call*, not the source: Hikari asked for details and chapters through `getMangaDetails`/`getChapterList`, which are the old extensions-lib 1.5 entry points. A source built against extensions-lib 1.6 (every source in the keiyoushi ecosystem now, Comix included) does not implement those at all ÃÂ¢ÃÂÃÂ it implements one combined call, `getMangaUpdate(manga, chapters, fetchDetails, fetchChapters)`, and leaves the two old ones to the base class, whose request is built as "the source's base URL plus the manga's url". Comix's catalogue hands out `/12345-slug` (the extension itself turns that into `comix.to/title/12345-slug`), so the old call asked for `comix.to/12345-slug` ÃÂ¢ÃÂÃÂ a page that does not exist, hence a 404 ÃÂ¢ÃÂÃÂ and its chapter list is in any case an API reply the extension can only sign inside its own combined call. Details and chapters now go through that combined call, exactly as the app's anime half has always read episode lists (`getAnimeEpisodeUpdate`) and as the reference reader drives every manga extension, with one flag per call so each screen costs exactly the requests it used to. A source that predates the combined call is unaffected: the app's own base class bridges the combined call straight back to the two old ones.
- **A television remote can pick from every list again ÃÂ¢ÃÂÃÂ starting with the app language.** On a TV, opening Settings ÃÂ¢ÃÂÃÂ App language (or any other "pick one" panel) and pressing the D-pad did nothing useful: the panel's dimmed backdrop and its tap-catching card are both tappable, and a tappable thing is also something the remote can land on ÃÂ¢ÃÂÃÂ so the first press of the D-pad put the cursor on the full-screen backdrop, and centre press ran the backdrop's "close" action. The picker shut instead of picking. Those two containers no longer take the remote's cursor (touch is untouched ÃÂ¢ÃÂÃÂ tapping outside still closes the panel), and a picker now places the cursor on its first row as it opens, so the very first arrow press walks the list of languages rather than the panel's own chrome. This is one shared panel, so it fixes the app language, the fonts, the TMDB language, the DNS resolver, the loading-effect and poster pickers and every other choice list at once.
- **A television no longer inherits a phone's video-enhance preset, which is what made the picture stutter on a TV stick.** The video-enhance presets are real GPU colour grades ÃÂ¢ÃÂÃÂ the picture itself is processed, which is the point ÃÂ¢ÃÂÃÂ but that costs a graphics pass on every single decoded frame, and on a TV stick, which is already busy decoding, that pass is visible as a video that stutters. It costs nothing on the default preset (Natural applies nothing at all), so this only ever hurt a television whose preset had arrived from somewhere else: the choice travelled with the account from a paired phone. The preset is now a per-device setting like the TV layout and the performance mode are, so one device's picture processing cannot be put on another, and a TV that has not chosen a preset for itself is put back on Natural once. The "this device cannot run video effects" note is per-device for the same reason: a phone whose graphics stack refused the pipeline must not tell a television that it cannot run one.

### Added

- **Every anime genre is in the Search tab's genre strip, not just the film and television ones.** Isekai, School Life, Slice of Life, Shounen, Shoujo, Seinen, Josei, Mecha, Harem, Reverse Harem, Ecchi, Mahou Shoujo, Martial Arts, Super Power, Samurai, Idol, Delinquents, Reincarnation, Time Travel, Cooking, Gore, Survival, Parody, Kids, Music, Sports, Supernatural, Psychological, Military, Mythology, Historical, Vampire, Demons, Space, Game, Magic, Tragedy, Racing, Detective, Police, Gender Bender, Boys Love, Girls Love, Iyashikei, Gourmet, Award Winning, Workplace, Villainess and Crossdressing are offered beside the TMDB names (which already carried Romance, Action, Comedy and the rest), matched case-insensitively against what a source said about itself ÃÂ¢ÃÂÃÂ so an anime/manga source's own tags are now a filter the strip can actually narrow to.
- **Two more Nuvio bundles, and they come with the others.** Typing `nuvio` into "Add repository" adds the whole set of bundled Nuvio provider repos at once; **Anime-Nuvio** (AllAnime, AnimeKai, AnimePahe, Anime-Sama, AnimeWorld and the rest of the anime sources) and **Hindi-Nuvio** (4KHDHub, VegaMovies, HDMovie2, CineStream, FlixIndia and the rest of the Hindi/Indian sources) are now part of that set and part of the first-run seeding, so both are in the Nuvio folder of the Extensions tab on a fresh install. They also answer to their own short names (`animenuvio`, `hindinuvio`, `hindi`).

### Changed

- **Hikari no longer installs any Nuvio provider for you ÃÂ¢ÃÂÃÂ only the repos.** A fresh install used to arrive with three providers already installed (vixsrc, moviebox, showbox), which is a choice the app should not make on the user's behalf: the repos are still seeded, so every one of those scrapers is one tap away in the Extensions tab, but which are installed is the user's to decide. An install that already has the pre-installed ones has them removed once ÃÂ¢ÃÂÃÂ and only those, matched on the exact file inside the repo they came from, so a provider of the same name the user installed themselves (MovieBox also ships in the Hindi bundle) is left alone.

## 0.10.47

### Added

- **The Telegram tab's three sections swipe.** "My chats", "Added channels" and "Video links" are pages of one screen, so they now answer the gesture every other page of this app answers ÃÂ¢ÃÂÃÂ swipe left and right ÃÂ¢ÃÂÃÂ exactly as My Stuff's sections do. The pill the user taps and the page a swipe settles on are the same state in both directions: tapping a pill animates the pager over (so the move reads as a page turning), and a swipe that lands on a section lights that pill up.
- **A genre strip on the Search tab, and Anime beside Movies and Series.** The genre strip is a scrollable row of every genre there is ÃÂ¢ÃÂÃÂ the union of TMDB's film and television genres, which are the names a TMDB-sourced catalogue carries and the names extension tags most often match ÃÂ¢ÃÂÃÂ and it is multi-select ("action, comedy" keeps both). The list is fixed rather than built from the results, so a genre can be picked before the search has found anything. Choosing one keeps only results whose source said that genre, and the count of results hidden because their source said no genre at all is shown next to "N shown ÃÂÃÂ· M found", so the strip can never look like it did nothing. **Anime** is the fourth kind chip: no provider has an "anime" media type, so it counts a result as anime when the addon's own type string says so (an anime catalogue is the type `anime`), when a genre is "Anime", or when it is TMDB's "Animation" ÃÂ¢ÃÂÃÂ which is the genre every TMDB-sourced anime title carries.
- **The Search tab remembers what you searched for.** The queries that actually ran are kept, newest first, under a "Recent searches" heading above the empty state ÃÂ¢ÃÂÃÂ shown while the search box is empty, so results are never pushed down by a list of old queries. Tapping a chip re-runs that search; the ÃÂ¢ÃÂÃÂ on a chip forgets just that one; "Clear all" forgets the lot. Searching for the same thing again moves its entry to the top rather than adding a second copy, the list is capped at twenty, and a one-letter box is never recorded (it is a search the user has not finished typing).

### Fixed

- **Back out of a settings sub-folder no longer throws you to the top of the folder you came from.** The index, an open folder and a sub-folder were sharing scroll positions ÃÂ¢ÃÂÃÂ so the page that came back had to be scrolled to its own top on every step (a page opening half-way down looks broken), which is what also threw the page you returned to up to the top. The report was Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Poster styling, then Back, and landing at the top of App Layout instead of on the row that was tapped. Each page now keeps its own scroll position and only a page you are *opening* is placed at its top ÃÂ¢ÃÂÃÂ "back" simply leaves the page you return to exactly where you left it, at every depth.
- **A television remote can now land on the rows of the Extensions tab, and the remote's highlight shows which row it is on.** Rows were plain containers: the D-pad's focus search skipped straight past them and could only ever stop on the small button at the far right end of a line, so on a TV it was not possible to see which option the remote was on ÃÂ¢ÃÂÃÂ the reported "I press the button on the remote and nothing on screen shows where I am". Every row of a repo (the extension entries you install from), every installed extension and every website in Sources is a focus target now, wearing the same focus ring as the rest of the app, and pressing one does what the row's own button says ÃÂ¢ÃÂÃÂ install, update or uninstall in a repo; the switch on an installed extension; open for a website. A row's press answers *after* its own buttons have had the key, so pressing Uninstall uninstalls and only a press nothing else claimed belongs to the row.

## 0.10.46

### Fixed

- **The Telegram tab's "Video links" section was off the screen, so that half of the tab looked like it did not exist.** The row of sections was laid out with the screen's 16dp edge inset as *layout* padding, which made the strip 32dp narrower than the screen, and once the two section pills carried their counts the third ("Video links") sat entirely past the right edge ÃÂ¢ÃÂÃÂ on a row with no scrollbar, nothing said it was there. The strip now spans the full width with that inset as *content* padding, so the next pill runs under the screen edge and stays genuinely visible at rest, and the pills are a step more compact (a smaller icon, the type scale down a step, tighter padding) so a good slice of it shows. Swiping to the section always worked; the point is that you can now see there is one.
- **Adding a channel or a video link now leaves you on the section you added to.** A public channel put you back on "My chats", so the row you had just created was in a section you then had to go and find; a video link went to a section most users had not yet seen at all, which read as the add having done nothing. The add now switches to "Added channels" or "Video links" respectively, with the new row in front of you.
- **Back out of a Telegram chat, channel or section no longer left the tab.** The Telegram tab's screens are navigation destinations and nothing there answered the back button, so the press fell through to the app and backing out of a chat landed on Home. Back now steps out of what is open ÃÂ¢ÃÂÃÂ an open chat, then an open channel or video, then a section other than "My chats" ÃÂ¢ÃÂÃÂ and only the next press leaves the tab.
- **Back out of a settings folder no longer jumps the folder list to the top.** The index and an open folder shared one scroll state, and a folder had to be forced back to its own top on every switch (a folder opening half-way down would look broken) ÃÂ¢ÃÂÃÂ which also threw the index to the top, so leaving Settings ÃÂ¢ÃÂÃÂ Playback put you at the top of Settings instead of on the row you opened it from. The two pages keep a scroll state each now: a folder still opens at its top, and the index is left exactly where you were.
- **The explanation paragraph on Profiles kept showing with "Explanations" switched off.** It was drawn outside the sheet's own list, where the setting is not in scope, so it was the one line in the app that ignored the switch. It obeys it now like every other explanation.
- **A television remote could not select a provider on Home, so a catalog could not be loaded.** The "Choose an extension" rows handle their own taps ÃÂ¢ÃÂÃÂ a tap opens a provider, a half-second hold multi-selects ÃÂ¢ÃÂÃÂ through a raw pointer gesture, and a raw pointer gesture is invisible to Compose's focus system: the D-pad walked straight past the whole list and a centre press did nothing at all. Those rows now also carry a focus target and a centre-press handler (`Modifier.tvPress`, applied alongside the gesture rather than instead of it, so touch still behaves exactly as before): the remote can walk the list, land on a row with the same highlight a focused button gets, and open it. The manga engines on the Read tab had the very same defect and the same fix.
- The "Playback start" radio choices in Settings were the same kind of unreachable target ÃÂ¢ÃÂÃÂ a small radio button alone on a full-width row ÃÂ¢ÃÂÃÂ and the row itself now takes the press; the search box's translate button, the reader's auto-scroll-speed slider and the reader's page scrubber (one page per press) now answer the D-pad too.

### Added

- **The player's "Load from internet" panel can be narrowed to one subtitle language.** Searching a title brought back every language the sites held at once ÃÂ¢ÃÂÃÂ an English release, three Portuguese, a Hindi, and whatever else ÃÂ¢ÃÂÃÂ in one list, so the track you wanted sat somewhere in the middle of fifty rows. A scrollable bar now sits above the title box: All (the default), your own language, then the ones this app is asked for most ÃÂ¢ÃÂÃÂ English, Hindi, Arabic, French, Spanish, Portuguese, Indonesian, Bengali, Tamil, Telugu, Malayalam, Urdu, Russian, Chinese, Japanese, Korean. Picking one shows only that language's tracks; the two spellings a site may use ("Arabic" and "ara") count as the same language; the per-source counts beside the status line follow the choice; and the pick is remembered for next time. Changing it re-filters what is already on the screen instead of searching the sites again, so the list answers instantly rather than after a second wait. The sites are still asked in full ÃÂ¢ÃÂÃÂ none of them narrows by locale, so the filter is applied here ÃÂ¢ÃÂÃÂ but the request now carries the chosen language, which the sites that order by language use to put it first.
- The "Hold any provider for half a second to select more than one." line now stays put even with explanations switched off: it is the only place the gesture is written down, and hiding it made multi-select undiscoverable exactly for the user who had tidied the interface.

## 0.10.45

### Fixed

- **"Could not save the file" in Settings ÃÂ¢ÃÂÃÂ Logs & diagnostics ÃÂ¢ÃÂÃÂ on every log, every time.** The save wrote into Android's Downloads collection with a name and a type and nothing else, and Android 11 and later refuses exactly that: without a folder on the entry it resolves to the root of shared storage, which an app is not allowed to write to, so the system rejected the insert and the page could only report a failure with no reason. Saves now go into `Downloads/Hikari` the way Android asks for them (a pending entry inside a folder, then published), which is the path the app's own download exporter has used all along ÃÂ¢ÃÂÃÂ and if a save still fails, the message says why instead of nothing.
- **A Telegram group full of videos said "This channel has no videos on its public page".** Telegram publishes a web page for public channels and for nothing else: a public GROUP's page carries no posts at all, and that was read as an empty chat. A chat is now read with your own Telegram account whenever you are signed in ÃÂ¢ÃÂÃÂ the only reader that sees every video post (Telegram withholds the file from a browser for large uploads and for channels with saving restricted) and the only reader a group has. The account read walks back through the history until it finds videos, so a chat whose films are a few hundred messages back no longer reads as empty. Signed out, the page now says what is actually going on instead of claiming there are no videos.
- **Signed in, only 100 of your chats were in the list.** Telegram's chat list arrives in pages and Hikari asked for one of them: an account in 200 channels saw 100 of them, with no way to reach the rest. The list now loads until Telegram says it is finished.

### Added

- **The Telegram tab's + now offers two things: a channel, or a single video link.** A channel is a feed to browse; a video link (`t.me/channel/123` ÃÂ¢ÃÂÃÂ what Telegram's own "Copy link" gives a post) is ONE video, and the two are read differently, so the + asks which one you are adding instead of guessing. Added links live in a "Video links" section beside "Added channels", and tapping one plays it in Hikari's own player: the link is resolved with your Telegram account when you are signed in (the only reader that sees a post whose file Telegram withholds from browsers, and the only one that can read a private `t.me/c/ÃÂ¢ÃÂÃÂ¦` link), and from the post's own public page when you are not. The link itself is what is stored ÃÂ¢ÃÂÃÂ not the file reference Telegram returned when it was added, which expires within days ÃÂ¢ÃÂÃÂ so a saved video keeps playing months later.
- **The Telegram tab has sections now ÃÂ¢ÃÂÃÂ "My chats", "Added channels" and "Video links", as pills you can swipe across.** With a couple of hundred joined chats the public channels you had added were at the bottom of a scroll nobody reaches; they have their own section now. The + that adds one sits above the list, so it stays reachable while you scroll.
- The provider picker ("Choose an extension") says how to multi-select, right under the Providers heading: hold a provider for half a second to select more than one.
- A chat added from a link that carried only its @handle now picks up the name Telegram actually knows it by.

## 0.10.44

### Added

- **Profiles: more than one Hikari on the same device.** Settings ÃÂ¢ÃÂÃÂ Profiles. A profile is a whole setup of its own ÃÂ¢ÃÂÃÂ the extensions you have installed, your Library and its categories, your watch history, your accounts, your collections and every setting ÃÂ¢ÃÂÃÂ so a new profile starts out looking like the app the day it was installed (nothing installed, an empty Library, an empty history), and choosing an older one brings all of it back exactly as it was. Nothing is deleted to do it: the first profile saves the setup you already have, switching back and forth is one tap, and the picker shows what each profile holds ("12 extensions ÃÂÃÂ· 34 saved ÃÂÃÂ· 120 watched"). Extension files and films already downloaded stay on the device and are shared, so installing the same extension in another profile costs no second download ÃÂ¢ÃÂÃÂ and uninstalling one profile no longer removes a file another profile still uses. Your app lock and this device's layout (phone or TV, interface scale) belong to the device, so every profile keeps them.
- **One switch to hide the explanation lines.** Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ "Explanations". Off removes the small grey notes that explain a setting ÃÂ¢ÃÂÃÂ the caption under a row, a sheet's note, a dialog's paragraph, the line under a folder's name ÃÂ¢ÃÂÃÂ everywhere in the app at once, leaving the titles, the controls and the values. The settings themselves are untouched; turn it back on for the full text.

### Fixed

- **Adding a title to the Library could not be changed once it was open.** In the "Add to library" sheet, tapping a category did nothing at all on a phone, so a ticked category could not be unticked and an unticked one could not be picked ÃÂ¢ÃÂÃÂ only the (decorative) checkbox was drawn, and the row answered the television remote alone. Every line in that sheet is now a real, tappable toggle.
- **A Telegram channel whose videos play in Telegram showed "This channel has no videos on its public page".** Telegram's public web page publishes the *posts* of a channel but deliberately withholds the video FILE for a large upload (and for channels with saving restricted) ÃÂ¢ÃÂÃÂ those posts arrive carrying Telegram's own "media not supported, view in Telegram" block, and Hikari read that as an empty channel. Those channels are now read through your own Telegram account (sign in above): the same videos, in the same player as every other Telegram video, with the same layouts. If you have not signed in, the empty state now says what is actually going on instead of claiming the channel has no videos.
- **A crash while scrolling a list of extensions.** Compose refuses to draw a list with a repeated key, and two installed-provider rows carrying the same id produced exactly that ("Key \"stremio|1617974660\" was already used") on a flick through Extensions, a search or the collection editor. Duplicate rows are now pruned from the installed list at the source, and written back so the repair sticks ÃÂ¢ÃÂÃÂ every screen that lists extensions is safe from it.
- Restoring a backup (or switching profile) no longer drops "set" settings ÃÂ¢ÃÂÃÂ the tabs you hid, the extensions you switched off, the sources you allow ÃÂ¢ÃÂÃÂ which were written to the file as a list and read back as a shape the store rejected.

## 0.10.43

### Fixed

- **"Searching your extension for serversÃÂ¢ÃÂÃÂ¦" for about a minute, and then it plays.** The extension a search starts with was being asked TWICE, and the second ask could not even begin until the first had finished on its own: Hikari lets only one call into an extension at a time, so the abandoned first attempt held it while the retry queued behind it. An extension whose answer takes longer than the 12-second probe therefore paid probe + abandoned call + the whole second call ÃÂ¢ÃÂÃÂ the same episode extracted twice, which is exactly the wait that was reported, and it is also why the same episode played immediately after a restart (no abandoned call was still running inside the extension). The probe is gone: every attempt now gets the provider's real budget ÃÂ¢ÃÂÃÂ the same one CloudStream gives it ÃÂ¢ÃÂÃÂ and the retry only happens after a call really came back with nothing.
- **Servers from a CloudStream extension now appear the moment it hands the first one over**, instead of when its whole extraction returns. The merge loop was written to start on the first link ("the plugin is still working, but it has already handed us servers") but the check that fed it could only be true once the extraction had FINISHED, so that branch was dead code ÃÂ¢ÃÂÃÂ a provider that keeps resolving mirrors for another half a minute held the entire server list back with it.
- **A stream lookup no longer waits out a page that is loading a *different* extension.** Holding background extension work off while the user is waiting on a page is right, but the check was app-wide and parked a lookup for up to 20 seconds even when nothing was competing for its own extension ÃÂ¢ÃÂÃÂ which the player's "finding servers" wait sat behind. It is two seconds of courtesy now, and a page waiting on the SAME extension still goes first.

### Added

- **Allowed redirect links now take a single word as well as a host.** Add `filester` and every link that contains it is allowed, whatever stands behind it ÃÂ¢ÃÂÃÂ filester.com, filester.me, filester.gg, filester.sh. A host (`net77.cc`) still matches itself and its subdomains.
- **The WebView's ÃÂ¢ÃÂÃÂ¯ menu can allow the redirect it just blocked.** When a navigation is refused, the menu ÃÂ¢ÃÂÃÂ beside "Open in player" and "Open in browser" ÃÂ¢ÃÂÃÂ offers "Allow redirect to <host>": one tap puts that host on the allowed list (the same list Settings edits) and opens the page that was refused. The blocked-redirect toast says where the way out is.
- Extension log lines now record how long each extension's own answer took, and why a background call started late ÃÂ¢ÃÂÃÂ so a slow search can be told apart from a slow extension.

## 0.10.42

Everything added and fixed since 0.10.25.

### Added

- Telegram, built in. Sign in with your own account, your chats and channels in their own tab, add a channel by `@name` or a `t.me` link, search inside a chat, and play the videos in Hikari's own player.
- Trackers: AniList, MyAnimeList, Kitsu, Simkl, Shikimori and Trakt. What you watch is sent to the account you already keep, signed in from the app or through your browser.
- App lock: a PIN or password (fingerprint and face too) asked when Hikari opens, a keypad to type it on, lock when the screen turns off, and a "lock after leaving" wait of Instant to 60 minutes.
- One search can ask every installed extension, and every repo of the same engine, with a switch for each and a list of exception extensions that are always asked.
- Extensions tab: search across every repository you have added, and across every installed extension, from one box.
- Pairing by QR code, and the other device is found on your Wi-Fi by itself - no address to type.
- TV and remote: navigation rail, a focus ring on every control, the player's own menus walkable with the D-pad, screen-edge padding, and the television's own performance mode.
- Aniyomi and SkyStream episode lists load in one request instead of seven, and a page you are waiting on is never queued behind a background search.
- Clear App data in Settings, with a warning and a confirm before anything is deleted.

### Fixed

- Pairing no longer carries your app lock or your layout to the other device. The lock stays on the device it was set on, and phone or television layout is worked out by each device for itself.
- Tapping the settings gear on a CloudStream extension no longer crashes the app.
- Playback starts the moment one server is found, instead of holding for the first one or waiting for more of them.
- A server that loads but never draws a picture is skipped instead of sitting on the loading screen - the "55 servers and nothing playing" case.
- Extensions on sites that refuse to be read inside another app work again (THE BLANK's chapters), including sites that answer a chapter request with a plain 403.
- Catalogue pages, episode lists and detail pages come back straight away on a second visit, from a cache on the device.
- Telegram: videos play on the first tap, a tag post is read whole, a search inside a chat walks the whole chat, and Saved Messages works like any other chat.
- Trackers: a sign-in finished in the browser comes back into the app, and a refused app id is explained instead of opening a password box.
- App lock: the "wrong password" that appeared for the right password is gone, the dots match your password's length as you type, and the unlock survives leaving the app and coming back.
- Manga: a failed chapter list now says why, and a chapter that a site serves behind a wall is read instead of failing.
- Stremio addons: series play, magnet links play as a torrent, and a server that answers with nothing can no longer end the search.
- TV: the focus ring is visible on every box, every control a remote is expected to reach works, and the screen-edge gap defaults to 0.
- Installing an extension no longer stutters, and installing twenty at once no longer ends in a crash.
- 18+ extensions you already installed are hidden while the adult switch is off, and come back when it is on.
- The player's fit / crop button also stretches the picture.

### Changed

- "Search every extension" is now explicit: a switch per engine, an exception list, and "only this extension" really means only the extension you opened the title from.
- The phone and television interfaces are one APK, and the layout follows the device it is installed on.
- "Clear all data" moved into its own Settings folder, behind a confirmation.

Many other things were also added and fixed. Just download the app and see.

## 0.10.41

### Fixed

- **Tapping the settings gear on a CloudStream extension crashed the app.** The
  report came with the crash log, and the log names the exact frame:
  `java.lang.NoSuchMethodError: No static method
  getDrawable(Landroid/content/res/Resources;ILandroid/content/res/Resources$Theme;)Landroid/graphics/drawable/Drawable; in class Landroidx/core/content/res/ResourcesCompat`
  at `com.cncverse.Settings.getDrawable(Settings.kt:47)` ÃÂ¢ÃÂÃÂ `makeTvCompatible` ÃÂ¢ÃÂÃÂ
  `onViewCreated` ÃÂ¢ÃÂÃÂ the extension's OWN settings screen calling an androidx method
  that this build had deleted. It is not the extension's fault, and it is not a
  version mismatch: `ResourcesCompat` really does have that method in the pinned
  androidx.core 1.13.1 (confirmed by reading `ResourcesCompat.class` out of the
  AAR ÃÂ¢ÃÂÃÂ 19 methods, `getDrawable(Resources,int,Theme)` among them), and
  androidx.core's own consumer ProGuard rules do not keep it. It was **R8**.
  Hikari's release build shrinks with `-dontobfuscate` plus a keep list
  (`app/proguard-rules.pro`), and that list kept the plugin APIs
  (`com.lagradost.**`, `eu.kanade.**`, `com.hikari.ext.**`) and the androidx
  namespaces *Hikari's own UI* uses ÃÂ¢ÃÂÃÂ but not `androidx.core`. So a member nothing
  in this APK calls was removed even though the class itself survived (a kept
  class, AppCompatResources, references it): the plugin's call is a string in
  somebody else's bytecode, which R8 cannot see. That is precisely the failure mode
  the keep file's own header warns about, and it is why the gear crashed with
  "No such method" for a method that exists in the library. Because only the
  *release* build shrinks, this could only ever happen on an installed APK ÃÂ¢ÃÂÃÂ never
  in a debug build ÃÂ¢ÃÂÃÂ which is also why it looked like one broken extension.
  `app/proguard-rules.pro` now keeps `androidx.core.**`, and ÃÂ¢ÃÂÃÂ so the same report
  cannot come back from the next support library a plugin's screen touches ÃÂ¢ÃÂÃÂ the
  rest of the androidx surface plugin code can link against: legacy,
  localbroadcastmanager, mediarouter, palette, customview, cursoradapter,
  interpolator, vectordrawable, documentfile, dynamicanimation, transition,
  constraintlayout, coordinatorlayout, drawerlayout, slidingpanelayout,
  swiperefreshlayout, viewpager, viewpager2, emoji2, autofill, savedstate,
  arch.core, tracing, startup, profileinstaller, resourceinspection,
  versionedparcelable, collection, print, loader, asynclayoutinflater, window,
  exifinterface, graphics and media. That list is not guesswork:
  `app/libs/cloudstream3.jar` ships the `androidx.**.R` classes of CloudStream's
  own build, so those are the namespaces a plugin author had on their compile
  classpath and can therefore be calling ÃÂ¢ÃÂÃÂ and each is on Hikari's classpath too
  (transitively via appcompat/material/preference/recyclerview/media3).
  Compose, Navigation, DataStore, Room, SQLite and Work stay shrunk: no plugin or
  extension touches them, and that is where the ~10 MB the shrinking saves lives.

### Changed

- **"Clear all data" moved out of the settings list and behind a confirmation.**
  It was a bare red text link at the very foot of the settings index ÃÂ¢ÃÂÃÂ the one
  irreversible action in the app, sitting exactly where a scroll could reach
  it, and it wiped everything the instant it was tapped, with no warning at
  all. Settings now has a **Clear App data** folder whose page spells out what
  goes (every setting, signed-in account, catalog, favorite and history entry
  the app has stored), says that it cannot be undone, and puts the action
  behind a warning dialog: a red **Clear** to delete everything, **Cancel** to
  do nothing. The old links ÃÂ¢ÃÂÃÂ the one on the index and the one at the bottom
  of About & Updates ÃÂ¢ÃÂÃÂ are gone, and About's subtitle no longer advertises a
  "reset" it does not carry.

### Notes

- The rule this project has followed since shrinking was turned on ÃÂ¢ÃÂÃÂ *every API a
  plugin or an extension can touch is kept WHOLE, because their references are
  strings R8 cannot see* ÃÂ¢ÃÂÃÂ was being applied to the plugin SDKs but not to the
  AndroidX surface a plugin's own fragment inevitably uses. That gap is closed,
  and the reasoning plus the crash that proved it are written up in
  `app/proguard-rules.pro` section 5b, which is where the next
  `NoSuchMethodError` / `NoClassDefFoundError` with an `androidx.` frame should
  send the reader.

## 0.10.40

### Fixed

- **"55 servers loaded and it still won't play" ÃÂ¢ÃÂÃÂ the last two mechanisms that
  could do that are gone.** The screenshots that came with the report settle which
  one was firing: the cover reading "Found 53 servers ÃÂ¢ÃÂÃÂ still searchingÃÂ¢ÃÂÃÂ¦", no
  picture, no spinner. (1) **The cover was describing the SEARCH, not the
  playback.** Playback commits the instant one server exists (`playSource` sets
  `playbackCommitted`), but the one line on the title card was whatever
  `StreamsLive.statusFlow` published last ÃÂ¢ÃÂÃÂ the search's own running count ÃÂ¢ÃÂÃÂ so a
  player that had already committed to a server was indistinguishable from one
  that had not. There is now a `coverPlaybackLine`: the moment a server is
  committed the cover says which one (`Starting <name>ÃÂ¢ÃÂÃÂ¦`), then what actually
  happens to it (`Server failed ÃÂ¢ÃÂÃÂ trying next`, `That server isn't responding ÃÂ¢ÃÂÃÂ
  looking for another oneÃÂ¢ÃÂÃÂ¦`), and the search's count goes back to being what it
  is: progress of a search running in the BACKGROUND, which is exactly what was
  asked for ÃÂ¢ÃÂÃÂ *"keep server loading in player sources in background, just play
  instantly as soon as 1st server found"*. (2) **A probe could hold the first
  picture for as long as it liked.** `probeAndPlay` awaited `StreamProbe.resolve`
  before handing ANYTHING to ExoPlayer, and resolving a wrapper URL can mean
  walking a queue of dead hops ÃÂ¢ÃÂÃÂ minutes of it, during which the player held
  servers, had committed, and was showing the search's count. The walk now runs
  DETACHED and is awaited with a 2.5 s deadline (`firstProbeWaitMs`): past it the
  RAW url goes straight to ExoPlayer (which follows the redirect chain and sniffs
  the container itself ÃÂ¢ÃÂÃÂ the behaviour that has always made wrapper pages play)
  and the walk's answer is re-applied if it lands while that server is still the
  one on screen and no frame has been drawn. See docs/SEARCH.md invariant 18.
- **A server that reached READY and never drew a picture was unrecoverable for
  every source without a known mime.** The no-first-frame watchdog was armed
  `if (mime != null || drmManager != null)`, so a plain progressive server that
  prepared cleanly and then produced no picture had *nothing* watching it ÃÂ¢ÃÂÃÂ the
  title card simply stayed up with the search's count ticking on it. That is the
  one state that reads exactly as "it found N servers and it never plays". The
  watchdog is now armed for EVERY source, and re-arms every 4 s while the player
  is not READY yet, recovering through a new `recoverNoPicture()`: the URL and its
  HOST are marked dead for the session, the next UNTRIED server is walked to, one
  restart of the same server is allowed, and if there is nothing else yet the
  player waits for the search to hand one over
  (`awaitReplacementForStalledServer`) instead of declaring the video dead. Each
  recovery logs a `FAILSAFE:` line with the state that got there. Two related
  holes fixed in the same task: the "one restart" guard was reset by the very
  restart path it was meant to guard, so a frameless server was restarted every
  20 s for as long as the player stayed open (it now resets only when the walk
  moves to a different server); and a READY player whose video track had not been
  reported yet was treated as audio-only and dropped on the floor (now re-checked
  a bounded three times).
- **Failover walked the servers in ARRIVAL order.** `nextUntriedIndex` now has a
  first pass over the servers a PROBE has already resolved ÃÂ¢ÃÂÃÂ links the app has
  been to and seen a video (or an HLS/DASH manifest) come back from ÃÂ¢ÃÂÃÂ before
  falling back to arrival order. The search warms every server as it arrives
  (`StreamProbe.warm`), so on a title with dozens of servers the verified ones are
  already known by the time a failover happens; walking in arrival order spent one
  full probe + prepare + error cycle per dead row, which is what made a 60-server
  list feel like it "never plays".
- **"Server too slow" is no longer a question while nothing has played yet.**
  With the search still delivering and no frame drawn, a stalled server is now
  SKIPPED SILENTLY (bounded by `maxSilentSkips = 6`) instead of putting up a modal
  with its own 3-second countdown ÃÂ¢ÃÂÃÂ the modal is precisely the "it keeps loading
  servers instead of playing" that was reported. The question still appears once
  the silent skips are spent, or after something has played.
- **The app lock asked for the password on a launch the user had switched off.**
  The screenshots show "Lock when I leave the app" OFF ÃÂ¢ÃÂÃÂ with the app's own
  subtitle saying so ("Leaving the app does not lock it") ÃÂ¢ÃÂÃÂ and yet removing
  Hikari from the background and opening it again drew the unlock card. Cause: the
  gate's `unlocked` flag was a `remember { mutableStateOf(false) }`, i.e. it died
  with the process, and dismissing an app from recents kills its process on
  essentially every launcher ÃÂ¢ÃÂÃÂ so a fresh process was indistinguishable from "the
  app was left". The unlock is now STORED (`APP_LOCK_SESSION_OPEN` /
  `APP_LOCK_SESSION_AT`) and the first frame decides from it plus only the
  triggers that are actually switched ON: with leaving not a trigger, an unlock
  stays an unlock however the process ended; with a grace period the stored
  timestamp is compared, so the deadline survives the device sleeping and the
  process being killed (and the timestamp is refreshed at the moment of leaving,
  so the grace means what it says). Two further holes in the trigger logic fixed:
  a screen-off that happens AFTER the app is already backgrounded never fired
  another `ON_STOP` and `ON_START` reset the screen-off flag, so the screen-off
  trigger was silently ignored in that order ÃÂ¢ÃÂÃÂ `ACTION_SCREEN_OFF` now locks on
  the event itself; and the seed consulted only the leave switch, so a
  screen-off-only lock could be lost across a process death. See
  docs/APP_LOCK.md.
- **Aniyomi / SkyStream took ~15 seconds to load the episode list and the whole
  detail page.** Two independent causes, both in the app. (1)
  `AniyomiProvider.metaLocked` asked for the EPISODES first ÃÂ¢ÃÂÃÂ through a walk of up
  to three call shapes ÃÂ¢ÃÂÃÂ and for the details second, and a shape that answered
  EMPTY triggered a details-then-retry pass on top of that: up to ~7 serial
  requests for one episode list, on the page that is waiting for it. It now makes
  ONE combined call (`getAnimeEpisodeUpdate(anime, emptyList(), true, true)` ÃÂ¢ÃÂÃÂ
  details AND episodes) whenever the source implements it, decided by DECLARATION
  through reflection (`combinedSupported`, cached per provider) so an
  extensions-lib 14/16 source never pays a failed call; `episodesLocked` gained
  `preDetailed` so the details-then-retry pass is skipped when the caller has
  already enriched the title; and `fetchEpisodeList` tries only the two shapes it
  needs, the implemented one first. (2) `ProviderGate` was a plain FIFO mutex, so
  the page's meta/episodes queued behind whatever background work had asked the
  same extension first ÃÂ¢ÃÂÃÂ including the page's own stream prefetch, which for an
  Aniyomi source walks up to eight hosters. The gate now has LANES: INTERACTIVE
  work (the page the user is waiting on) is never overtaken, and BACKGROUND work
  (stream lookups, cross passes, prefetches) only takes a lock when no interactive
  caller is waiting and no page is loading at all. `ContentRepository.metaFor` /
  `episodesFor` open an interactive window; `AniyomiProvider`, `MangaProvider` and
  `HikariProviderAdapter` `getStreams` run in the background lane. Background work
  can never be starved: after `BACKGROUND_MAX_HOLD_MS` (20 s) it proceeds anyway.
  See docs/PERFORMANCE.md.

### Changed

- **The detail page's stream prefetch is a tracked, cancellable job.**
  `DetailViewModel` gained `prefetchJob` / `startPrefetch()` / `cancelPrefetch()`.
  It no longer starts for a series whose episode list is still loading (there is
  nothing to prefetch yet), and the first thing a real Play tap does is cancel it
  ÃÂ¢ÃÂÃÂ a prefetch must never be in flight against the provider the player is about to
  ask, which is the second half of the Aniyomi story above.
- **The first-frame watchdog's budget is unchanged (20 s).** The change is that
  every source is watched now, not that a merely-slow server gets less time.

### Notes

- The two playback reports in this release are the same report for the fourth and
  fifth time ("N servers found and it is still not playing"). The previous three
  releases each removed a WAIT ÃÂ¢ÃÂÃÂ the origin hold, the "wait for more servers"
  grace, the last-played-server hold ÃÂ¢ÃÂÃÂ and each time the real culprit turned out
  to be something else on the same screen. This release removes the remaining
  non-wait causes: the cover line that described the search instead of the
  playback, the unbounded probe in front of the first picture, and the watchdog
  that only watched sources with a known mime. The rule the user has stated since
  the beginning ÃÂ¢ÃÂÃÂ *"play instantly as soon as 1st server found; keep loading
  servers in the background"* ÃÂ¢ÃÂÃÂ is now enforced by three separate mechanisms
  (`tryStart` on the first server, the 4 s `START_FAILSAFE_MS` poll, and a
  first-frame watchdog armed for every source), so no single condition can leave a
  server list sitting on a cover with nothing playing.

## 0.10.39

### Fixed

- **The video starts the moment ONE server is found ÃÂ¢ÃÂÃÂ now structurally, in every
  playback mode.** The report was the same for the third time, and this time with
  the number that settles it: *"see still not playing when server found but see 56
  servers have found and its still not playing"*, with the player's cover reading
  "Found 53 servers ÃÂ¢ÃÂÃÂ still searching the remaining extensionsÃÂ¢ÃÂÃÂ¦ (29s)". The cause
  was the ONE thing that could still hold a start while servers were in hand: the
  hold for the extension the title was opened FROM. It was 45 seconds in "wait for
  more servers first" mode (and 20s + a 3s head start in the instant mode until
  0.10.38 cut it to 0) ÃÂ¢ÃÂÃÂ so on a build whose setting was the patient one, a full
  server list sat on the cover until the window ran out. It is now **gone in both
  modes**: `originGraceMs` and `originHeadStartMs` are 0 on the launch intent,
  `tryStart` starts playback on the first server that arrives, and the same
  20-second "wait for the server this was last played with" hold the detail screen
  applied on a replay is gone with it. What those waits protected is kept as
  ORDER, not as waiting: the origin is still asked first and its servers still
  sort to the top, and a replay's remembered server is still placed ahead of the
  rest. On top of that, a **failsafe** now guarantees the rule rather than
  assuming it: if any servers sit on the list for four seconds with playback not
  committed (`START_FAILSAFE_MS`), the player starts the first one anyway and logs
  `FAILSAFE: ÃÂ¢ÃÂÃÂ¦ playback had not started` with the state that was holding it, so
  this class of bug can never come back silently. "Wait for more servers first"
  still works ÃÂ¢ÃÂÃÂ it waits for a COUNT of servers, never for one provider. See
  docs/SEARCH.md invariant 2.
- **"Lock when the screen turns off" now actually locks.** It could read the
  display state before the platform had settled it, decide this was an ordinary
  "user left the app", and consult the *leave* switch instead ÃÂ¢ÃÂÃÂ so with the
  screen-off switch on and the leave switch off, turning the screen off and back
  on returned to an unlocked app. The gate now also listens for `ACTION_SCREEN_OFF`
  / `ACTION_SCREEN_ON` (the event itself, which cannot be raced) and treats either
  signal as "the screen went off". Separately, the gate used to render the app's
  own content for a frame on every cold start while the stored lock state was
  still loading (`initial = false`); it now draws a blank card until the state
  arrives, so a locked app never flashes its screen. See docs/APP_LOCK.md.

### Changed

- **Every engine has its own "search the whole family" switch, and "search all
  installed extensions" is now OFF by default.** One row per engine on the Server
  search card (`Search every CloudStream`, `Search every Hikari`, `Search every
  SkyStream`, `Search every Aniyomi`, ÃÂ¢ÃÂÃÂ¦) beside the Nuvio and Stremio ones that
  already existed. Defaults: **Nuvio and Stremio ON, every other engine OFF** ÃÂ¢ÃÂÃÂ
  which is what the user asked for in as many words (*"by default make search all
  extension turn off, and only keep nuvio and stremio toggle on"*). So, with the
  scope switch off: a title opened inside one CloudStream repo plays from that repo
  alone, unless the CloudStream switch is on ÃÂ¢ÃÂÃÂ in which case every installed
  CloudStream repo (and no other engine's) is asked beside it. Turning the family
  on for an engine only ever adds repos of THAT engine. `SearchScope.engineFamilies`
  is the one value behind it; Nuvio's and Stremio's stored choices are read from
  their existing keys, so nothing an existing install has set is lost. See
  docs/SEARCH.md invariant 17 for the exact rule and the log line that records when
  a family was skipped.

### Notes

- The two playback-mode waits that this release removes were both added to serve a
  real report ("it selected XFree and played the wrong video instead of the MRDS
  server") and neither is being replaced by nothing: server ORDER still puts the
  origin first and a replay's remembered server next, and the failure that
  motivated them ÃÂ¢ÃÂÃÂ playing the wrong video ÃÂ¢ÃÂÃÂ is now handled at the point the link
  is chosen rather than by delaying the start.
- "Lock when the screen turns off" locks the app's own screens. A video that is
  playing when the screen goes off keeps playing deliberately (background audio),
  and the device's own lock screen is what stands between a stranger and the
  player; the app lock takes over again as soon as you are back in the app.
- The failsafe's log line is the thing to look for if this is ever reported again
  (`Player` ÃÂ¢ÃÂÃÂ `FAILSAFE:`); it names the server count, the "wait for N" setting and
  the ask-mode flag at the moment it had to fire.



### Fixed

- **A video starts playing the moment ONE server is found, instead of waiting for
  the extension the title came from.** The report was exact: *"i told you to make
  play instantly as soon as 1 server find ÃÂ¢ÃÂÃÂ see it showing 12 servers found and
  still the video didnt start playing, it was still finding more servers"*, with
  "search all installed extensions" off and the Nuvio switch on. Servers were
  already streaming to the player as they arrived, but the player's own auto-start
  still held the first one behind the origin's (the extension the title was opened
  from) answer: in the default "play as soon as the first server is found" mode
  that hold was a three-second head start (`ORIGIN_HEAD_START_MS`), and it was the
  last thing between a full server list and a picture. It is gone ÃÂ¢ÃÂÃÂ the head start
  and the instant-mode backstop are both 0 now, so `originReady` is true the moment
  anything playable is in hand and playback starts on it. "Wait for more servers
  first" is untouched (that is the full 45-second window, still ended early the
  moment the origin answers ÃÂ¢ÃÂÃÂ `StreamsLive.settleOrigin`). The origin is not
  punished for it: it is still asked first, still gets the first engine slot, and
  its servers still sort to the top of the list and to the front of the player's
  own server list. See docs/SEARCH.md invariant 2.
- **THE BLANK's chapter list ÃÂ¢ÃÂÃÂ and any extension whose first XHR is answered by a
  Cloudflare wall ÃÂ¢ÃÂÃÂ now actually gets solved.** The report: *"in nekoread it shows
  chapters but in hikari it shows http error"*. Two separate things were true, and
  both are dealt with:
  - The URL that 403s is `/serie/<slug>`: the extension fetches its chapter list
    as an Inertia XHR (`Accept: application/json`, `X-Inertia: true`), and
    theblank.net guards that path with Cloudflare (a live probe answers `403
    Attention Required! | Cloudflare`). `ExtensionCloudflareInterceptor` ÃÂ¢ÃÂÃÂ the
    interceptor on the client every extension uses ÃÂ¢ÃÂÃÂ required the response BODY
    to contain an HTML interstitial before it would call a 403 a wall, and an XHR
    is answered under a JSON content type, which it rejected before reading the
    body. So the offscreen solve never ran, no `cf_clearance` was ever earned for
    the host, and the extension was handed the raw 403 ÃÂ¢ÃÂÃÂ which is the
    `HttpException: HTTP error 403` on screen, the app's own exception from
    `HttpSource.fetchChapterList`, NOT the `Exception: HTTP Error 403` that the
    site-root GET used to throw before 0.10.37. It now takes the same view as the
    app's other client and CloudStream's own `CloudflareKiller`: a 403/503 served
    BY Cloudflare is a bot wall whatever its body looks like, so the solve runs
    and one clearance is earned for the host.
  - The site's own extension had a chapters bug. `keiyoushi/extensions-source`
    fixed The Blank's chapter parsing on 2026-09-16 ("support reader v2 attestation
    and ece pages" ÃÂ¢ÃÂÃÂ *"Fixes chapters on Epsilon Scan, Soft Epsilon Scan and The
    Blank"*), shipped as The Blank `versionCode 54`. An installed copy older than
    that fails on chapters in ANY reader, which is why Nekoread shows them and
    Hikari did not. If a chapter error appears for this source again, update the
    extension first (Extensions ÃÂ¢ÃÂÃÂ the engine's row). See docs/MANGA.md.
- **Catalogues, episode lists and detail pages inside aniyomi/skystream ÃÂ¢ÃÂÃÂ and
  every other engine ÃÂ¢ÃÂÃÂ now open fast on the second look.** The report: *"clicking
  any anime or series in an aniyomi and skystream extension takes too much time to
  show the catalogue, and their episodes take much more time to show"*. Those
  reads were never slow because of the network: an Aniyomi extension pays an APK
  class load before its first request, a CloudStream/.hiki plugin boots its runtime
  and its site session, a nuvio engine starts a QuickJS VM ÃÂ¢ÃÂÃÂ and every one of
  those answers was thrown away at the end of the process, so the next visit paid
  the cold start all over again. A new on-disk cache (`data/MetaCache.kt`, one
  small JSON file per key under `filesDir/metacache/`) now paints what the last
  visit got while the engine is asked again in the same breath: an extension's
  catalogue page appears at once and is replaced by the fresh page a moment later,
  an episode list appears at once and then refreshes, and a title's enriched meta
  (overview, backdrop, genres, a plugin's corrected TYPE) is served outright. The
  cached catalogue page is also the fallback when the fresh read comes back empty,
  so "it worked yesterday" no longer depends on the process still being alive, and
  a series whose engine is unreachable right now shows the list it served before
  instead of "no episodes". Freshness windows (6 h catalogue, 12 h episodes, 3
  days meta) decide only what is on screen while the refresh runs. See
  docs/PERFORMANCE.md.
- **A title opened from a Stremio addon is now searched in every installed
  Stremio addon even with "Search all installed extensions" off ÃÂ¢ÃÂÃÂ with its own
  switch, the same as the Nuvio one.** Every Stremio addon is handed the item's
  own imdb/tmdb id, so they all resolve the same video: one addon's answer is not
  evidence about another's, and the real client asks them all for a catalogue id.
  A Stremio origin now gathers its whole family (`SearchScope.stremioFamily`,
  default on) ÃÂ¢ÃÂÃÂ only Stremio addons, so no CloudStream/Aniyomi/SkyStream repo is
  dragged in ÃÂ¢ÃÂÃÂ with the origin first. The "Search every Stremio addon" switch sits
  on the Server search card, right under "Search every Nuvio provider", and off
  means off. See docs/SEARCH.md invariant 16.

### Changed

- **The app lock's leaving trigger can be switched off too.** "Lock when the
  screen turns off" already had its own switch; leaving the app now has one as
  well ÃÂ¢ÃÂÃÂ **"Lock when I leave the app"** (on by default, which is what the lock has
  always done). With it off, switching to another app never draws the unlock card;
  only a screen-off (when that is on) or a fresh start of the app locks it. The
  grace-period slider is still there and applies to whichever triggers remain on.
- **The Trackers card no longer opens with a paragraph of explanation** ÃÂ¢ÃÂÃÂ the
  heading goes straight to the services list.

### Notes

- **A hard WAF block still cannot be solved by anyone.** If a site answers every
  request to a host with `403` for the app's traffic (a datacenter-style block, not
  a challenge), no WebView can earn a clearance either. The honest outcome there is
  the per-host verification nudge, never a silent "this repo has no chapters".
- **The media cache stores nothing the user owns.** Library, history, progress and
  watch state live in their own stores; the cache directory is a re-fetch away from
  empty, which is why losing it (or trimming it) costs nothing.
- **"Search every Stremio addon" is stronger than the exception-extensions
  collapse rule, for Stremio origins only** ÃÂ¢ÃÂÃÂ same shape as the Nuvio switch, and
  for the same reason: the user asked for the family in as many words, and this
  switch is the thing that turns it off.

## 0.10.38

### Fixed

- **A video starts playing the moment ONE server is found, instead of waiting for
  the extension the title came from.** The report was exact: *"i told you to make
  play instantly as soon as 1 server find ÃÂ¢ÃÂÃÂ see it showing 12 servers found and
  still the video didnt start playing, it was still finding more servers"*, with
  "search all installed extensions" off and the Nuvio switch on. Servers were
  already streaming to the player as they arrived, but the player's own auto-start
  still held the first one behind the origin's (the extension the title was opened
  from) answer: in the default "play as soon as the first server is found" mode
  that hold was a three-second head start (`ORIGIN_HEAD_START_MS`), and it was the
  last thing between a full server list and a picture. It is gone ÃÂ¢ÃÂÃÂ the head start
  and the instant-mode backstop are both 0 now, so `originReady` is true the moment
  anything playable is in hand and playback starts on it. "Wait for more servers
  first" is untouched (that is the full 45-second window, still ended early the
  moment the origin answers ÃÂ¢ÃÂÃÂ `StreamsLive.settleOrigin`). The origin is not
  punished for it: it is still asked first, still gets the first engine slot, and
  its servers still sort to the top of the list and to the front of the player's
  own server list. See docs/SEARCH.md invariant 2.
- **THE BLANK's chapter list ÃÂ¢ÃÂÃÂ and any extension whose first XHR is answered by a
  Cloudflare wall ÃÂ¢ÃÂÃÂ now actually gets solved.** The report: *"in nekoread it shows
  chapters but in hikari it shows http error"*. Two separate things were true, and
  both are dealt with:
  - The URL that 403s is `/serie/<slug>`: the extension fetches its chapter list
    as an Inertia XHR (`Accept: application/json`, `X-Inertia: true`), and
    theblank.net guards that path with Cloudflare (a live probe answers `403
    Attention Required! | Cloudflare`). `ExtensionCloudflareInterceptor` ÃÂ¢ÃÂÃÂ the
    interceptor on the client every extension uses ÃÂ¢ÃÂÃÂ required the response BODY
    to contain an HTML interstitial before it would call a 403 a wall, and an XHR
    is answered under a JSON content type, which it rejected before reading the
    body. So the offscreen solve never ran, no `cf_clearance` was ever earned for
    the host, and the extension was handed the raw 403 ÃÂ¢ÃÂÃÂ which is the
    `HttpException: HTTP error 403` on screen, the app's own exception from
    `HttpSource.fetchChapterList`, NOT the `Exception: HTTP Error 403` that the
    site-root GET used to throw before 0.10.37. It now takes the same view as the
    app's other client and CloudStream's own `CloudflareKiller`: a 403/503 served
    BY Cloudflare is a bot wall whatever its body looks like, so the solve runs
    and one clearance is earned for the host.
  - The site's own extension had a chapters bug. `keiyoushi/extensions-source`
    fixed The Blank's chapter parsing on 2026-09-16 ("support reader v2 attestation
    and ece pages" ÃÂ¢ÃÂÃÂ *"Fixes chapters on Epsilon Scan, Soft Epsilon Scan and The
    Blank"*), shipped as The Blank `versionCode 54`. An installed copy older than
    that fails on chapters in ANY reader, which is why Nekoread shows them and
    Hikari did not. If a chapter error appears for this source again, update the
    extension first (Extensions ÃÂ¢ÃÂÃÂ the engine's row). See docs/MANGA.md.
- **Catalogues, episode lists and detail pages inside aniyomi/skystream ÃÂ¢ÃÂÃÂ and
  every other engine ÃÂ¢ÃÂÃÂ now open fast on the second look.** The report: *"clicking
  any anime or series in an aniyomi and skystream extension takes too much time to
  show the catalogue, and their episodes take much more time to show"*. Those
  reads were never slow because of the network: an Aniyomi extension pays an APK
  class load before its first request, a CloudStream/.hiki plugin boots its runtime
  and its site session, a nuvio engine starts a QuickJS VM ÃÂ¢ÃÂÃÂ and every one of
  those answers was thrown away at the end of the process, so the next visit paid
  the cold start all over again. A new on-disk cache (`data/MetaCache.kt`, one
  small JSON file per key under `filesDir/metacache/`) now paints what the last
  visit got while the engine is asked again in the same breath: an extension's
  catalogue page appears at once and is replaced by the fresh page a moment later,
  an episode list appears at once and then refreshes, and a title's enriched meta
  (overview, backdrop, genres, a plugin's corrected TYPE) is served outright. The
  cached catalogue page is also the fallback when the fresh read comes back empty,
  so "it worked yesterday" no longer depends on the process still being alive, and
  a series whose engine is unreachable right now shows the list it served before
  instead of "no episodes". Freshness windows (6 h catalogue, 12 h episodes, 3
  days meta) decide only what is on screen while the refresh runs. See
  docs/PERFORMANCE.md.
- **A title opened from a Stremio addon is now searched in every installed
  Stremio addon even with "Search all installed extensions" off ÃÂ¢ÃÂÃÂ with its own
  switch, the same as the Nuvio one.** Every Stremio addon is handed the item's
  own imdb/tmdb id, so they all resolve the same video: one addon's answer is not
  evidence about another's, and the real client asks them all for a catalogue id.
  A Stremio origin now gathers its whole family (`SearchScope.stremioFamily`,
  default on) ÃÂ¢ÃÂÃÂ only Stremio addons, so no CloudStream/Aniyomi/SkyStream repo is
  dragged in ÃÂ¢ÃÂÃÂ with the origin first. The "Search every Stremio addon" switch sits
  on the Server search card, right under "Search every Nuvio provider", and off
  means off. See docs/SEARCH.md invariant 16.

### Changed

- **The app lock's leaving trigger can be switched off too.** "Lock when the
  screen turns off" already had its own switch; leaving the app now has one as
  well ÃÂ¢ÃÂÃÂ **"Lock when I leave the app"** (on by default, which is what the lock has
  always done). With it off, switching to another app never draws the unlock card;
  only a screen-off (when that is on) or a fresh start of the app locks it. The
  grace-period slider is still there and applies to whichever triggers remain on.
- **The Trackers card no longer opens with a paragraph of explanation** ÃÂ¢ÃÂÃÂ the
  heading goes straight to the services list.

### Notes

- **A hard WAF block still cannot be solved by anyone.** If a site answers every
  request to a host with `403` for the app's traffic (a datacenter-style block, not
  a challenge), no WebView can earn a clearance either. The honest outcome there is
  the per-host verification nudge, never a silent "this repo has no chapters".
- **The media cache stores nothing the user owns.** Library, history, progress and
  watch state live in their own stores; the cache directory is a re-fetch away from
  empty, which is why losing it (or trimming it) costs nothing.
- **"Search every Stremio addon" is stronger than the exception-extensions
  collapse rule, for Stremio origins only** ÃÂ¢ÃÂÃÂ same shape as the Nuvio switch, and
  for the same reason: the user asked for the family in as many words, and this
  switch is the thing that turns it off.

## 0.10.37

### Fixed

- **Extensions now work on sites that refuse to be read inside another app (THE BLANK: `catalog
  failed: Exception: HTTP Error 403` while the same extension loads its catalogues in Nekoread).**
  The extension's own source names the failing request: the Pam multisrc base that THE BLANK is
  built on GETs the site root first (to read the Inertia `version`, the `csrf-token` meta and the
  `XSRF-TOKEN` cookie its signed API calls need) and throws `Exception("HTTP Error ${code}")` when
  that request is not a 200 ÃÂ¢ÃÂÃÂ the exact wording on screen. It was not a Cloudflare wall the app had
  to pass; the site was answering 403 because of the User-Agent Hikari presented. The lock's own
  effective WebView UA (used as the default UA for EVERY Aniyomi/Mihon extension request) is the
  STOCK Android WebView string, which carries the WebView-only tokens `; wv` and `Version/4.0`, and
  theblank.net refuses anything marked as an embedded reader ÃÂ¢ÃÂÃÂ its block page says so ("You are
  reading from inside another app. Our reader needs a real browser to display pages"), and that is
  the page the verification view showed too, which is why tapping Verify site could never earn a
  clearance either. Probed against the live site: the stock WebView UA gets HTTP 403 (the 2.7 KB
  block page) and the same string with `; wv` / `Version/4.0` removed gets HTTP 200 (the real
  112 KB page). The UA is now stripped of both markers before it is used anywhere
  (`HikariApp.withoutWebViewMarkers`), and since that one value is what the extension client sends,
  what the verify WebView advertises and what the offscreen solver advertises, a `cf_clearance`
  still matches the requests that follow it. This is one function, so it fixes every extension, not
  just this one ÃÂ¢ÃÂÃÂ and it explains the whole family of "this source works in other apps and not
  here". Nekoread/Mihon work because their reader installs a plain browser UA into the WebView it
  solves in, so nothing they send carries the marker. See docs/MANGA.md.
- **A title opened from a Nuvio provider is now searched in every installed Nuvio provider, even
  with \"Search all installed extensions\" off ÃÂ¢ÃÂÃÂ with its own switch to turn that off.** The nuvio
  engines all resolve the same `(tmdbId, mediaType, season, episode)` tuple from the item, so the
  family is one source of servers rather than a cross-search of unrelated sites: a reader who
  browses a nuvio catalogue wants their nuvio servers gathered for the title, which is what the
  real nuvio app does. It has its own flag (`SearchScope.nuvioFamily`, read once per lookup like the
  scope switch) rather than riding on the exception-extensions list, and the switch lives on the
  same Server search card (Settings ÃÂ¢ÃÂÃÂ Playback & Servers): \"Search every Nuvio provider\", on by
  default. Off, \"only this extension\" means exactly that for nuvio too. It deliberately outranks
  the exception-collapse rule for a NUVIO origin (see docs/SEARCH.md invariant 15).
- **The app lock can now lock on the screen turning off, and can wait before locking at all.**
  Turning the screen off stops the activity exactly like switching apps does, so the lock could not
  tell the two apart: it now reads the power state at that moment and honours a new **\"Lock when the
  screen turns off\"** switch (on by default ÃÂ¢ÃÂÃÂ what the lock already did). And a new **\"Lock after
  leaving\"** slider sets a grace period of Instant, 1, 2, ÃÂ¢ÃÂÃÂ¦ up to 60 minutes with one step per
  minute; inside it the app is simply shown again, past it the unlock card is drawn. Instant is the
  default and is exactly today's behaviour. The deadline is a wall-clock timestamp compared when the
  app comes back, not a running timer, so a grace period survives the device sleeping and a killed
  process (which starts locked anyway).

### Notes

- **The User-Agent change re-earns any clearance earned before it.** A `cf_clearance` is bound to
  the exact UA that minted it, and the old one was minted for the marked (WebView) string ÃÂ¢ÃÂÃÂ so a site
  the user had already verified may ask once more. Every part of the app now agrees on the clean
  string, so it cannot lapse back into challenging (which is what the old comment was protecting
  against).
- **\"Search every Nuvio provider\" is stronger than the exception-extensions collapse rule, for nuvio
  origins only**, because the request for it was explicit and this switch is the thing that turns it
  off. A non-nuvio origin with nuvio exception engines marked behaves exactly as before.
- The lock's grace period applies to both triggers (leaving the app and the screen turning off).
  With the screen-off switch OFF, putting the phone down and picking it up again never asks for the
  password; actually leaving the app still does (after the grace period, if one is set).
## 0.10.36

### Fixed

- **A series now plays on a Stremio addon that lists dozens of servers for it in Stremio itself.**
  The report was exact: *"movies play, but any series episode says no playable source ÃÂ¢ÃÂÃÂ the same
  PenguPlay addon in Stremio shows 79 servers"*. The addon was not at fault; three protocol
  mistakes in `StremioAddon.getStreams` were, and every one of them only bites a series.
  The `type` segment of `/stream/{type}/{id}` was tried with the item's own `rawType` first ÃÂ¢ÃÂÃÂ which
  for a title browsed from Hikari's own Home is TMDB's `tv`, a spelling PenguPlay does not serve
  videos from (its `tv` resource is IPTV-only), so a series' whole fan-out was spent on a request the
  addon answers with nothing while a movie's spelling happened to work. The segments the addon
  actually declares *for the id in hand* now come first (matching each resource's own `idPrefixes`,
  not just the manifest's), ordered by the item's kind. The walk also used to STOP at the first
  non-empty answer, and a Stremio "link" row (`externalUrl`/`ytId` ÃÂ¢ÃÂÃÂ "watch it on the site") parses
  as a stream: a spelling that answered only with a link ended the search before the spelling that
  carries the servers was ever asked, which is where *"Found 1 link in your extensions, but none
  could be turned into a video"* came from. The walk now goes past a link-only answer and keeps
  only a row that can actually play. Last, the id the addon is asked about was not translated into a
  namespace it knows: the numeric part of a `tmdb:ÃÂ¢ÃÂÃÂ¦` id (what an addon's own catalogue rows carry)
  was read with `takeWhile { it.isDigit() }` on the RAW id, which sees no digits at all, so an addon
  declaring only `tt` (Torrentio, Cinemeta) was asked about a namespace it does not know; both
  spellings are now built and offered, round-robin across the type segments. A series with no
  episode list at all (normal for a stream-only addon) also plays now: the addon is asked for season
  1 episode 1, and the `/meta` fallback for a `tmdb:` id asks TMDB for the list the addon never
  published.
- **Playback starts the instant ONE working server is found.** The player deliberately held for the
  title's own extension for a couple of seconds before starting (so "if I'm on MovieBox, play
  MovieBox's server first"), and that hold did not know the difference between "waiting for the
  right server" and "a server has already been probed and answered with a real video stream". It
  does now: a source whose URL a probe has already resolved to a video/HLS/DASH manifest ends the
  hold, so the fastest working server starts the video immediately while every other server keeps
  arriving in the background and remains in the player's server list to switch to. Row choice also
  prefers a probe-verified server over one that merely looks most promising.
- **Installing an extension no longer leaves the app heavy for a while afterwards.** The download
  behind an install was a blocking OkHttp call inside the install's own 20-second budget: when the
  budget ran out (or the install was cancelled, e.g. by starting the next one), the timeout
  abandoned the WAIT but the read kept running on its IO thread to its own 30-second timeout, so a
  cancelled or overrunning install left a leaked download competing with the install that replaced
  it. Extension downloads are now enqueued and actually CANCELLED when the coroutine that owns them
  ends (`Http.fetchBytesCancellable` / `downloadBytesCancellable`), and the between-attempt pause is
  a cancellable `delay` instead of a `Thread.sleep`. The Nuvio first-run provider seeding uses the
  same path.
- **"Nothing here right now" on a catalogue that plainly has items.** A catalogue host answers HTTP
  200 with an empty list while its upstream is rate-limited or cold-starting (StremioLabAR's
  Trakt/MDBList lists do exactly this, and say so in an `error` field), so a row full of posters on
  Home could be followed by "Show all" showing nothing a second later ÃÂ¢ÃÂÃÂ the two reads were of the
  same catalogue and the second one believed a transient empty answer.
  `ContentRepository.loadCatalogPage` is now the one funnel every catalogue read goes through, for
  every engine: the page the user is LOOKING at re-asks once after a short pause before believing an
  empty answer, and page 1 falls back to the last non-empty answer that catalogue gave (from a
  process-wide cache, because Home's row and the catalogue's own page are different repository
  instances). The addon's own words are shown when it has any (`error`, `totalItems: 0`, a non-JSON
  body, a timeout ÃÂ¢ÃÂÃÂ each its own sentence instead of "returned no items"), and a catalogue that can
  only be answered WITH a query is no longer offered as a Home row, since such a row is empty by
  construction (`StremioAddon.homeCatalogs`; it is still searched globally, and `search()` now skips
  catalogues that declare extras and no `search`).
- **The whole TV layout answers the remote.** The TV layer was in place, but a bare
  `Switch`/`Slider`/`Checkbox` at the far end of a full-width row is skipped by Compose's focus
  search, so a handful of settings could not be reached or flipped from a D-pad at all. Every
  remaining one is now wrapped in the app's own `tvToggle`/`tvAdjust` (Settings, Collections,
  Extensions, History, Player controls, the library-category picker and the reader's settings sheet),
  which makes the control focusable, flips a toggle on centre/left/right and steps a slider with the
  same commit a drag-release runs.

### Notes

- The series fix is Stremio-protocol-specific by nature: the other engines (nuvio, CloudStream,
  Aniyomi, SkyStream, universal scrapers) address their own site's API and have no `type` segment or
  id-namespace handshake to get wrong, so there is nothing analogous to change in them. What is
  shared ÃÂ¢ÃÂÃÂ the catalogue funnel above, the id-resolving engines being asked for a title that came
  from Hikari's own rows (0.10.35, `docs/SEARCH.md` invariants 10-11) and the episode-list fallback
  through TMDB ÃÂ¢ÃÂÃÂ applies to all of them.
- The reader's live chrome keeps its own remote handling on purpose: left/right on the page scrubber
  and the auto-scroll panel is page navigation, so those two sliders were deliberately left alone
  (the reader's settings sheet, which is where settings belong, is covered).
## 0.10.35

### Fixed

- **A title opened from Hikari's own Home/Search is now searched by the playback addons ÃÂ¢ÃÂÃÂ PenguPlay,
  Torrentio, the nuvio engines ÃÂ¢ÃÂÃÂ instead of by nobody.** Titles browsed from Home, Search,
  Collections and the nuvio catalogue imports carry `providerId = "tmdb"` (`TmdbMeta`), and
  `manager.byId("tmdb")` names no provider at all. Every target list in `streamsForInner` was built
  from "the origin", so for such a title `origin` was null and the pass asked **nobody**: with
  "Server search: only this extension" on there was not even a cross pass to fall back on, and the
  app reported "no playable server found" over a Stremio addon that lists dozens of servers for the
  same title in Stremio itself. (An origin the user has since uninstalled or switched off is the
  same case.) The id-resolving engines ÃÂ¢ÃÂÃÂ Stremio addons and nuvio engines, the ones that take the
  item's own `tmdb:`/`tt` id and need no title search ÃÂ¢ÃÂÃÂ are now asked for such a title, whatever the
  scope switch says: exactly what the real client asks for a catalogue id. A title opened from an
  extension is unaffected (its own repo is still the only thing "only this extension" asks).
- **An addon's "link" rows are turned into servers as they arrive, not six of them at the end of a
  pass.** Stremio's protocol lets a stream be a `ytId` (a YouTube video) or an `externalUrl` (the
  addon's "watch it here" page), and `DetailScreen.playableEvery` filters both out of playback while
  the source sheet lists them ÃÂ¢ÃÂÃÂ so an addon answering in those shapes showed a full server list and
  then reported "no playable server found". The resolution pass ran once, at the end of a lookup, on
  the first six rows and inside a twenty-second budget; anything past that stayed unplayable forever,
  and nothing arriving through the live feed was resolved at all. Link rows are now resolved in the
  background the moment they are seen (any number of them, six at a time, per-row timeout), and the
  servers they resolve to are pushed back through the same live feed, so they join the list and
  reach an already-open player like any provider's own links. A row whose resolution genuinely finds
  nothing is retried on the next lookup instead of being written off.
- **A Stremio addon's `magnet:` stream URL is played as a torrent.** The protocol names a torrent
  either by `infoHash` or by a `magnet:`/`torrent:` URL in `url`, and addons use both ÃÂ¢ÃÂÃÂ the magnet
  form was read as a plain direct link, so ExoPlayer was handed `magnet:ÃÂ¢ÃÂÃÂ¦` and every row of such an
  addon failed. The `xt=urn:btih:` hash, the `index=` file and the `tr=` trackers are parsed out and
  it goes to the same torrent engine `infoHash` rows use.
- **"No playable server found" is no longer printed over a list of servers.** The verdict text was
  built purely from `playableEvery(found).isEmpty()`, so a search whose rows were all links it could
  not resolve said "no playable server found after searching 517 extensions" while the sheet showed
  those very rows. The note now says what actually happened ("Found N links in your playback addons,
  but none could be turned into a video"), a title from Hikari's own catalogue says which playback
  addons were asked instead of blaming "the extension this title came from" (there is none), and the
  player fails fast on that wording too instead of calling it a cut-short search.
- **The "asked 3 ÃÂÃÂ· 2 don't carry it" tail of that note can no longer describe a different search.**
  `crossSummary()` reads the newest published pass tally, and a pass with nothing to search returns
  without publishing ÃÂ¢ÃÂÃÂ so the numbers under THIS title's verdict could belong to another title's
  search entirely. The tally now records the title it describes and the summary refuses to print for
  a different one.
- **Telegram: a tag post's whole batch of videos is found, not the first 20 messages / 40 videos.**
  A tag in Saved Messages is a word written once and then a batch of uploads under it ÃÂ¢ÃÂÃÂ the reported
  case is 200+ videos under one word ÃÂ¢ÃÂÃÂ but the walk forward from the hit asked TDLib for 20 newer
  messages at most and stopped at 40 videos, so a fifth of the batch was listed and the rest could
  not be reached from any page. The walk now pages forward properly (100 messages a page, ~5 900
  messages at most per post) until the post's own tail ends, and it does not stop dead at a sticker
  or an uncaptioned photo in the middle of a batch. Each chat-text hit is also no longer cut at the
  page size with the cursor moved on to the NEXT hit, which was what made "search further back"
  return the same first rows forever.
- **Telegram: "That is the whole chat." is only said when the chat really was walked to the end.**
  The history walk treated a page shorter than the requested 100 as the end. TDLib's own
  documentation for `GetChatHistory` (and `SearchChatMessages`) says the number of returned messages
  "is chosen by TDLib and can be smaller than the specified limit", so a short page is normal ÃÂ¢ÃÂÃÂ and
  the walk declared the chat finished at 181 posts with the user's 200+ videos unfindable from there
  on. The walk now ends on a page with nothing new in it, which is what the end of a chat looks like.
- **Telegram: "Look in: Both" now means both places.** It ran only the file-name walk, so on the
  reported case ÃÂ¢ÃÂÃÂ one word written once with 200 videos posted under it, two of which are also named
  after it ÃÂ¢ÃÂÃÂ "Post text" found the batch and "Both" found less than it did, where "Both" should be
  the two sets added together (the count the user expected). It is now the union of Telegram's own
  post-text search (each hit expanded to the videos under it) and the file-name walk, deduped by
  message. A caption is post text, so it belongs to the text half.
- **Telegram: a chat search walks the whole chat by itself.** It loaded one page and put the rest
  behind a "Search further back" button under the list, so a tag with hundreds of matches showed a
  fraction of them until the user found and tapped that button. It now pages until the chat is really
  exhausted, showing the results as they fill in and a live "Looking through this chatÃÂ¢ÃÂÃÂ¦ N post(s) so
  far" line, and the footer reports the real number of posts looked at and videos found. The button
  remains for the page ceiling only.

### Notes

- **"Only this extension" cannot mean "only PenguPlay" for a title from Home.** The setting scopes a
  lookup to the repo the title was OPENED FROM; a Stremio addon like PenguPlay has no catalogue of
  its own (`"catalogs": []`), so no title can ever be opened *from* it. What the switch does for a
  Home-browsed title now is ask the playback addons that can resolve it by id (see above) ÃÂ¢ÃÂÃÂ if the
  intent is "play from this addon and nothing else", that is the thing to use instead: mark the
  addon under Settings ÃÂ¢ÃÂÃÂ Playback & Servers ÃÂ¢ÃÂÃÂ Exception extensions, which is asked for every title
  opened anywhere else.

## 0.10.34

### Fixed

- **Telegram: tapping a channel or a group now opens it.** The "which chat is open" state used `-1`
  as its "nothing open" value and tested it with `openChat > 0`, but a channel or a supergroup id is
  NEGATIVE ÃÂ¢ÃÂÃÂ Saved Messages is the only chat on that screen with a positive id ÃÂ¢ÃÂÃÂ so tapping a channel
  stored its own negative id and the test then read as "nothing open": the page stayed on the list and
  only Saved Messages ever worked. The sentinel is `0` now (no chat has that id) and the test is
  `!= 0`, so every row in the list opens what it names.
- **Telegram: searching a tag inside a chat finds the videos that were posted under it.** A tag is
  usually not the video: the user sends the text ("iviroses"), then posts the videos beneath it (or
  attaches them as an album whose first message carries the caption). The search asked TDLib for
  VIDEO messages whose text matched, and those videos carry no text at all ÃÂ¢ÃÂÃÂ so a tag that finds its
  video in Telegram found nothing here. The search now asks for the POST (`SearchMessagesFilterEmpty`)
  and resolves each hit to the videos that belong to it: the message itself when it is a video, plus
  the run of videos that follows it, stopping at the first message that is not one of them. Each
  video found this way is labelled with the tag post's own text, the "Look in" scope reads "Post text"
  instead of "Chat text" (that is what it was always doing), and the empty-state sentence says so too.
- **Installing one extension, or twenty at once, no longer stutters and no longer ends in a crash.**
  Four things, all in the same chain. Every install asked for the provider list to be rebuilt, and a
  bulk run rebuilt it after every single extension ÃÂ¢ÃÂÃÂ one instantiation per installed extension, over
  and over, on a machine already downloading and dex-loading (quadratic work: twenty or thirty
  extensions was the crash). A bulk run now owns its own single rebuild, and an install's request is
  ignored while one is running. The update check re-read EACH installed extension's whole file into
  memory and hashed it on every provider-list change; it streams the file and remembers
  `(size, modified, sha256)` per path, so an unchanged file is never hashed twice. A provider-list
  rebuild whose configs are identical to the last one is now skipped instead of re-emitting a new
  list (which re-ran the screens' effects and threw away live extension instances), and an install
  set that has not changed is no longer published as a change.
- **Stremio addons: YouTube and "external" streams play instead of reporting no playable source.**
  Stremio names a stream in three ways ÃÂ¢ÃÂÃÂ a direct URL, a torrent, or a `ytId` / `externalUrl` ÃÂ¢ÃÂÃÂ and
  the last two were filtered out one screen later, so an addon whose streams are all of those kinds
  answered the search and then played nothing ("no playable source found" from an addon that plays in
  Stremio itself; every trailer row is a `ytId`). Both are resolved at the end of a lookup now:
  `ytId` through NewPipeExtractor (which had never been initialised in this app ÃÂ¢ÃÂÃÂ `NewPipe.init`
  needs a downloader and nothing had ever called it, so the jar's YouTube extractor could not have
  worked in any path), and `externalUrl` through the same fallback engine every other embed uses.
  Only MUXED YouTube formats are offered (progressive, then HLS for a live stream, then YouTube's own
  DASH manifest, which carries its audio inside the one document) ÃÂ¢ÃÂÃÂ NewPipe's video-only renditions
  need a separate audio track this player cannot attach yet, and a silent video is a worse answer
  than an honest one. The pass is bounded: at most six rows, twelve seconds each, twenty seconds
  overall, and a row that resolves to nothing is left exactly as it was.
- **Trackers: a refused app id is explained instead of opening a username/password box.** MyAnimeList
  answers an authorize request whose client id it does not know with HTTP 401 plus an
  `WWW-Authenticate: Basic realm="OAuth"` challenge, so the browser (and the WebView) render the
  device's own "Sign in" dialog ÃÂ¢ÃÂÃÂ the credential prompt that "does not even feel like the real login
  page", and that cannot work whatever is typed into it. The dialog now asks the service FIRST (the
  same request as a plain GET, which comes back as a status code and a readable error body) and says
  what was actually refused ÃÂ¢ÃÂÃÂ for MyAnimeList, that the Client ID is the 32-character value and not
  the Client Secret, and that the app's redirect URL must be exactly `hikari://oauth`. The WebView
  also cancels an HTTP-auth challenge outright and reports it, as a backstop.
- **Trackers: a sign-in finished in the browser now completes in the app.** A `hikari://oauth` link
  was only ever finishable by the dialog that started it, because the `state` the service echoes back
  is generated there ÃÂ¢ÃÂÃÂ and for MyAnimeList that same value IS the PKCE `code_verifier` the token
  exchange needs. So a link that arrived after the app was closed (or after Android reclaimed it)
  ended in "paste it into the code field". The pending sign-in (service, client id, state) is
  persisted when the login page opens and cleared when the sign-in finishes, and MainActivity
  completes the code exchange itself, checking the echoed state against the stored one first.

### Notes

- **AnimeOnline.Ninja (Aniyomi) ÃÂ¢ÃÂÃÂ no defect found on Hikari's side.** The poster and the episode list
  were checked point by point against the extension's own code and against the live site: the site's
  inner pages still serve the DooPlay markup the extension selects (`div.sheader div.poster img` with
  the real URL in `data-src`, `div#seasons > div.se-c`, `ul.episodios > li`), `abs:` attributes
  resolve because the document is parsed with its base URI, Hikari ships a working
  `app.cash.quickjs` bridge (the class the extension's VRF interceptor links against), the
  `wsidchk` interstitial family is solved, and the `Injekt` singletons an extension reaches for
  (`Application`, `NetworkHelper`, `JavaScriptEngine`) are all registered. The extension's own repo
  rewrote this source on 2026-08-31 ("migrate to `ParsedAnimeHttpLegacySource`", plus "fix 6
  top-voted broken sources"), so an installed build older than that ÃÂ¢ÃÂÃÂ or one whose requests hit the
  site's challenge ÃÂ¢ÃÂÃÂ is what to check first: update the extension from its repo (or reinstall it) and
  try again, and the app's own reason line for the source will say what the extension reported.

## 0.10.33

### Fixed

- **Telegram: the video that never started downloading now plays ÃÂ¢ÃÂÃÂ and starts instantly.** The
  previous release made the data source wait only for the bytes a read needs, which was the right
  shape, but the readiness question itself was being asked of the wrong number. TDLib's local file
  reports two sizes, and this code took the LARGER of them as "on disk": `downloadedPrefixSize`,
  which is measured from `downloadOffset` (so it answers 0 for a seek into the middle of a film
  however much of the file is really there), and `downloadedSize`, which TDLib's own documentation
  says is "only for calculating download progress ÃÂ¢ÃÂÃÂ the actual file size may be bigger, and some
  parts of it may contain garbage". A read that was told its bytes were ready then read a file that
  did not have them yet, returned zero, and ExoPlayer treated a zero as "no data at all" and sat in
  buffering until its watchdog blamed the server ÃÂ¢ÃÂÃÂ the reported "still buffering after 60s". Three
  things change. Readiness is now `GetFileDownloadedPrefixSize`, TDLib's own
  `FileNode::downloaded_prefix`, which walks the file's downloaded-parts bitmask and answers for an
  ARBITRARY offset, seeks included. The download is asked for once per read position and left alone
  for 24 MiB at a time, because a `downloadFile` with a different offset CANCELS the range TDLib is
  already fetching (`FileNode::set_download_offset` ÃÂ¢ÃÂÃÂ `update_downloaded_part`) ÃÂ¢ÃÂÃÂ renewing every
  2 MiB was restarting the download just ahead of the playhead, so it could never run ahead of it.
  And `read` may no longer return 0: it re-asks, and only a real failure throws.
- **Telegram: a refusal is reported instead of waited out, and an expired file link is repaired.**
  `downloadFile`'s RESULT is where TDLib reports that it will not do the download at all ÃÂ¢ÃÂÃÂ an expired
  file reference (`Can't download file: have no valid file reference`), a file from a torn-down
  session ÃÂ¢ÃÂÃÂ and the result handler was `null`, so the failure was invisible and the download simply
  never started. It is recorded per file now, and the player is told the reason in about a second
  instead of buffering for a minute. The URI also carries the post the video came from
  (`hikari-td://file?id=ÃÂ¢ÃÂÃÂ¦&chat=ÃÂ¢ÃÂÃÂ¦&msg=ÃÂ¢ÃÂÃÂ¦`), so a download that fails is retried once after re-reading
  that post ÃÂ¢ÃÂÃÂ which is exactly how TDLib is handed a fresh file reference. Finally, tapping a video
  starts the download immediately (before the player activity exists), so the cold start ÃÂ¢ÃÂÃÂ resolving
  the reference and pulling the first part out of Telegram ÃÂ¢ÃÂÃÂ happens while the player is still being
  built.
- **Stremio addons: a fake server can no longer end the search, and a series is walked in every id
  spelling it was asked for.** An addon that cannot serve a request answers with a ROW rather than an
  empty list ÃÂ¢ÃÂÃÂ `{"name":"PenguPlay","title":"You must sign in","url":"ÃÂ¢ÃÂÃÂ¦/signin.mp4"}` ÃÂ¢ÃÂÃÂ which parses
  as a perfectly ordinary direct stream. The search stopped at the first non-empty answer, so a
  series it could not resolve ended on that fake row (reported as "no playable server found" when the
  row was then rejected downstream). Rows that are a message rather than a video are filtered out and
  remembered as the reason, and the walk continues. The id walk is also round-robin across spellings
  now (`tmdb:ÃÂ¢ÃÂÃÂ¦:s:e` and `ttÃÂ¢ÃÂÃÂ¦:s:e`, each with its most likely type segment before either gets its
  second), because walking one spelling to exhaustion first is what left the other ÃÂ¢ÃÂÃÂ the one some
  addons can actually resolve ÃÂ¢ÃÂÃÂ never tried at all when the fan-out was capped.
- **Television: the page is no longer inset by a navigation rail that is not on screen.** The rail's
  width was subtracted from EVERY television page, but the rail itself is drawn only on the tab
  routes ÃÂ¢ÃÂÃÂ a detail page (`showBar == false`) was pushed away from an edge with nothing on it,
  leaving a rail's width of bare backdrop down the side of the page. That is the band of empty screen
  beside the detail page on a television.
- **Television: every control a remote is expected to reach now works.** Three separate symptoms, one
  cause: a toggle is not a D-pad target (Compose's focus search walks past the small switch at the
  end of a full-width row, so the focus "skipped straight to the next option"), a slider has no drag
  on a remote, and a text field eats the arrow keys ÃÂ¢ÃÂÃÂ the caret is already at the end, so the focus
  cannot leave the box and the remote appears to stop working. Switches now answer the D-pad
  themselves (select presses, left/right flips), sliders step with left/right through the same commit
  a drag's release runs (so the setting is really saved), and text fields hand the arrows to the
  focus system ÃÂ¢ÃÂÃÂ always up/down, and left/right once the field is empty. This is applied across the
  app: settings, extension and repo URL fields, IPTV fields, dialogs, search bars, and the manga
  reader's zoom slider.
- **Television: the screen-edge gap defaults to 0.** Modern Android TV, Google TV and Fire OS boxes
  draw the whole frame; the ones that crop it can raise it in Settings ÃÂ¢ÃÂÃÂ TV & Remote.

## 0.10.32

### Fixed

- **Telegram videos play on the first tap instead of "Server is not responding (still buffering
  after 20s)".** The data source that streams a video out of TDLib made ExoPlayer's first read wait
  until a FULL 2 MiB chunk was on disk ÃÂ¢ÃÂÃÂ half a minute on a 76 KB/s phone connection, and on a
  slower one it never arrived ÃÂ¢ÃÂÃÂ while the player's watchdog wrote the server off after 20s. It now
  waits only for the bytes the read in front of it actually needs (a faststart video's header is a
  few dozen kilobytes), asks TDLib for a 2 MiB window aligned to that read and KEEPS the window so
  the download still runs ahead of playback, and a Telegram source gets a 60s budget instead of the
  20s an HTTP server is held to (a TDLib fetch has no CDN in front of it, and resolving the file
  reference is itself a round trip). Seeking is honest too: TDLib counts only bytes actually
  written and a range download does not advance the file's prefix, so a jump into the middle now
  measures that window's own coverage instead of waiting for the prefix to reach it.
- **Stremio addons: series play, not just movies.** A series is always asked for as a video id
  (`ttÃÂ¢ÃÂÃÂ¦:season:episode`), and the id it is asked WITH is now one the addon declared ÃÂ¢ÃÂÃÂ both spellings
  when it declares both, `tmdb:` first because that is the id the item already carries. TMDB's
  `/tv/{id}/external_ids` has no `imdb_id` at all for a large share of shows (most anime, most
  non-English series) while a movie's nearly always has one, so an IMDb-only translation left those
  series being asked with a bare numeric id that an addon like PenguPlay ÃÂ¢ÃÂÃÂ which declares `tt` and
  `tmdb:` ÃÂ¢ÃÂÃÂ answers with nothing. A series whose episode list could not be loaded is also played as
  season 1 episode 1 rather than with no episode at all, and the `/stream/{type}/` segments the
  manifest declares are tried before the guessed ones. Reported as "movies play, series say no
  playable source found".
- **Manga: a failed chapter list now says WHY.** The extension's own RxJava-1 HTTP path hangs an
  `OnNextValue` marker off the END of the cause chain, so walking to the deepest cause printed the
  wrapper ÃÂ¢ÃÂÃÂ "x chapters failed: OnNextValue: OnError while emitting onNext value: okhttp" ÃÂ¢ÃÂÃÂ and the
  line was then cut at 72 characters, before the actual reason. The wrappers are skipped now and the
  real error is reported; a linkage error (an extension built against a different version of the
  app's HTTP library) is called out in plain words, because that is a compatibility problem and not
  the site being down. The row has room for the whole sentence.

## 0.10.31

### Fixed

- **Trackers: the sign-in finished in your BROWSER now comes back to the app.** The dialog's own
  WebView catches the redirect itself, which is why signing in inside the app worked ÃÂ¢ÃÂÃÂ but the
  button beside its paste field ("Open the login page in your browser") exists for the services
  whose Cloudflare check refuses a WebView, and the browser had *nobody to hand the link to*: it
  reaches the end of the sign-in with an access token in the URL and the app had never declared
  that it can receive `hikari://oauth`, so the page simply sat there. The app claims that URL now,
  the window is `singleTask` so the link lands in the window that is already running (the dialog
  that started the sign-in is still there, holding the `state` the service checks ÃÂ¢ÃÂÃÂ MyAnimeList's
  `code_verifier`), and the dialog finishes it through the paste path it already had. With no
  dialog on screen the app finishes what it can on its own ÃÂ¢ÃÂÃÂ AniList's token flow needs nothing but
  the stored client id ÃÂ¢ÃÂÃÂ and says where to paste the link for the code-based ones instead of
  pretending nothing arrived.
- **Trackers: the login page now FITS, and whatever does not fit can be reached.** A WebView lays
  a desktop-width page out at its natural width inside a phone-width box and then does not let you
  pan sideways, so AniList's page (its sign-in form plus the Turnstile widget) ran off the right
  edge with no way to get to the other half ÃÂ¢ÃÂÃÂ including the "verify you are human" box and the
  sign-in button themselves. The page is laid out at its own width and scaled to the box
  (`useWideViewPort` + `loadWithOverviewMode`), pinch-zoom is on, the box is taller, and the
  guidance now names the `https://anilist.co/api/v2/oauth/pin` redirect for the accounts that
  would rather read the token as text.
- **Extensions: the empty catalogue, for real this time.** The newer keiyoushi/Aniyomi sources
  build their own client out of the one the app hands them and, before using it, assert *by class
  name* that it contains a `CloudflareInterceptor` ÃÂ¢ÃÂÃÂ Hikari's Cloudflare handling lived under a
  different name, so that assert threw on the first request of the first catalogue and the
  extension returned nothing: no titles, no verification page, nothing on screen to explain it,
  for a whole family of sources at once. The client now carries one under the name they look for.
  The same family also compiles against **OkHttp 5** (`okhttp3.CompressionInterceptor`,
  `okhttp3.brotli.Brotli`, `okhttp3.zstd.Zstd`, `com.squareup.zstd.okio`), and against a jsoup
  newer than the 4.x one this app shipped ÃÂ¢ÃÂÃÂ referencing a class the host does not have is a
  `NoClassDefFoundError` in the extension, which is also an empty catalogue with nothing on
  screen. OkHttp is 5.4.0 with brotli and zstd, jsoup is 1.22.2, and the zstd packages are kept
  whole in the release build's shrinking rules (external bytecode calls them by name, so R8 cannot
  see the reference and would remove them).
- **Catalogues now say WHY they are empty.** Every provider already records a one-line outcome
  (`ÃÂ¢ÃÂÃÂ HTTP 403`, `ÃÂ¢ÃÂÃÂ Cloudflare challenge`, `ÃÂ¢ÃÂÃÂ the site answered, but it came back with no titles`)
  and the empty screen threw it away, so a broken extension and an extension with nothing to show
  looked identical. The reason is drawn under the empty-state text now, and an empty page is
  recorded as "the site answered but its markup may have changed" instead of as a success with
  zero titles. The load also no longer swallows `CancellationException` ÃÂ¢ÃÂÃÂ a cancelled load used to
  be recorded as a *finished* one, clearing the spinner while its replacement was still running.
- **Telegram: videos in Saved Messages played for nobody** ÃÂ¢ÃÂÃÂ "Playback failed ÃÂ¢ÃÂÃÂ
  `ExoPlaybackException [ERROR_CODE_IO_UNSPECIFIED]` Telegram is not available". Nothing was wrong
  with the id or the network: TDLib only tells the app about a file once a download exists, and a
  video the user has never watched has never been downloaded, so the app knew nothing about it ÃÂ¢ÃÂÃÂ
  and the `getFile` fallback it used instead can never answer, because TDLib's synchronous
  `execute` only serves queries that need no database. Every Telegram video therefore failed on
  the first tap. The file is now *asked* for properly (an asynchronous `getFile`, cached), so
  playback starts on the first tap.
- **Telegram: searching inside a chat, without leaving it.** Every chat and Saved Messages now has
  a search button in its header, and the results appear in that same chat page ÃÂ¢ÃÂÃÂ nothing jumps to
  the app's Search tab, which is a different question entirely ("which engine has this title").
  The search has three scopes, picked right there: **Chat text** (the caption a batch of videos was
  posted under ÃÂ¢ÃÂÃÂ Telegram's own index, so it searches the WHOLE chat and is complete), **Video
  names** (the file name, which Telegram cannot index, so the chat's history is walked and the
  footer says exactly how many posts it looked at, with "Search further back" to continue), or
  **Both**. That is the "I captioned that batch abc, show me the batch" case working as a tag.
- **Telegram: real thumbnails, and three ways to read a chat.** Rows drew the tiny inline
  *minithumbnail* that plenty of posts do not carry ÃÂ¢ÃÂÃÂ which is why the list was a wall of black
  boxes. The video's actual TDLib thumbnail is fetched now (with the inline preimage as the instant
  placeholder). And the chat's videos can be read as a **list**, as **tiles**, or as **posters** ÃÂ¢ÃÂÃÂ
  the choice is one tap in the chat header and is remembered.
- **Player: the fit/crop button also stretches.** The fullscreen-adjacent resize control cycled
  between fit and crop; it now also cycles to **stretch** (fill the screen, ignoring the aspect
  ratio) for the sources whose bars are worse than a slightly wrong shape, and the menu entry names
  all three.
- **Television: the player's own menus can be walked with the remote.** A D-pad can only land on a
  control that is *focusable*, and `setOnClickListener` makes a view clickable while leaving it
  unfocusable ÃÂ¢ÃÂÃÂ which is the state of every pill, chip, swatch, header icon and ÃÂ¢ÃÂÃÂ in the player's
  panels, and of the whole bottom pill row, whose scroll container additionally declared
  `descendantFocusability="blocksDescendants"` ("no descendant of mine may EVER take focus"). So on
  a television those menus could be seen and not selected. Anything clickable is now reachable, each
  one wears a focus ring drawn inside its own bounds, the pill row can hand focus to its pills, and
  a menu that opens takes the focus itself so the first arrow press walks it. A television box's
  virtual remote (which reports itself as a touch device) gets `focusableInTouchMode` too, or the
  remote would still find nothing on those boxes.

### Changed

- **OkHttp 5.4.0, jsoup 1.22.2**, with `okhttp-brotli` and `okhttp-zstd` ÃÂ¢ÃÂÃÂ the versions the
  current extension ecosystem is actually compiled against. This is also what the app's own
  extension client now presents to sources that inspect it.
- **App window is `singleTask`** so an external-browser sign-in returns into the running window
  (see the tracker fix above).
- **compileSdk 36, Android Gradle Plugin 8.10.1.** OkHttp 5's Android artifact (`okhttp-android`,
  pulled in by `com.squareup.okhttp3:okhttp`) declares `minCompileSdk = 36` in its AAR metadata, so
  a project compiling against 35 cannot depend on it at all ÃÂ¢ÃÂÃÂ AGP fails the build with "Dependency ÃÂ¢ÃÂÃÂ¦
  requires ÃÂ¢ÃÂÃÂ¦ version 36 or later". 8.10 is the oldest AGP that supports API 36 and the newest that
  still runs on this project's Gradle 8.11.1, so the wrapper did not have to move. It is a
  COMPILE-time level only (`targetSdk` is untouched, so no runtime behaviour changed), and CI's SDK
  step now installs `platforms;android-36`.

## 0.10.30

### Fixed

- **Trackers: every sign-in reported "no connection (network error)" on a device that was
  online.** The tracker requests were issued from a Compose coroutine scope, and that runs on the
  main thread ÃÂ¢ÃÂÃÂ where a socket throws `NetworkOnMainThreadException`, an exception with no
  message at all. That is the entire reason the card could only say "no connection": the request
  never left the device. Every request in `TrackerApi` now runs on the IO dispatcher, at the one
  point all of them pass through, so sign-in, search, sync and reporting are safe no matter which
  thread called them.
- **AniList: the login page's "verify you are human" wall now has a way around it.** AniList's
  login page sits behind Cloudflare, and a WebView is exactly what that check is suspicious of ÃÂ¢ÃÂÃÂ
  it can sit on "Verification failed" forever, never reaching the redirect the app is waiting
  for. The dialog now offers **Open the login page in your browser** beside the paste field: a
  real browser passes the check, and the redirect it ends on (which carries the token) is in the
  address bar to copy into the field, which is what the line above it already asks for.
- **Telegram: Saved Messages now appears in "Your chats" ÃÂ¢ÃÂÃÂ and can be searched for.** It is the
  chat with yourself, and TDLib only places it in the account's chat list once that account has
  actually saved something, so a user who opened Hikari before ever forwarding a message to
  themselves had no Saved Messages row at all ÃÂ¢ÃÂÃÂ and therefore nothing for the search above the
  list to find ("No chat matches that name" for the one chat everybody has). It is created
  explicitly now ÃÂ¢ÃÂÃÂ `createPrivateChat` with our own user id, which is what TDLib's own
  documentation prescribes ÃÂ¢ÃÂÃÂ classified as Saved Messages from that id, and pinned to the top of
  the list.

## 0.10.29

### Fixed

- **App lock: this is the real reason every password said "wrong".** The stored secret
  interpolated a raw `ByteArray` into the string (`"$algo:$salt:${derive(...)}"`), and a bare
  `ByteArray` in Kotlin prints as its *identity* ÃÂ¢ÃÂÃÂ `[B@1f2e3d` ÃÂ¢ÃÂÃÂ which is a different string on
  every call and contains no hash at all. So the blob could never be reproduced, and every
  password, from every build that ever set a lock, was refused. The derivation is hex-encoded
  now. A lock written by one of those builds cannot be verified by anything (the hash is simply
  not in it), so it is recognised as unreadable and the unlock screen says so and offers the one
  honest way out ÃÂ¢ÃÂÃÂ **Forgot password?** turns the lock off behind a confirmation that says
  plainly what that means. Nothing about the check itself changed otherwise: the same PBKDF2,
  the same constant-time comparison, and a wrong password still costs one derivation.
- **App lock: the screen now tells you what it is doing.** The dots match the password's
  recorded length (a 4-digit PIN was drawn as six empty dots, which read as "it wants six
  digits"), the check shows **CheckingÃÂ¢ÃÂÃÂ¦** and freezes the input while 120k PBKDF2 rounds run off
  the main thread, a wrong answer buzzes and clears itself once the red has been seen, the error
  is shown in text mode too, and a value typed while a check was already running is verified next
  instead of being dropped on the floor.
- **Telegram: an api_id/api_hash that look fine but are refused as "not a valid pair" are now
  caught before they are sent.** Telegram compares the hash as a *string*, so one pasted in
  uppercase, or with a space, a dash or a leftover newline from the page it was copied off, is
  refused as a mismatched pair ÃÂ¢ÃÂÃÂ which reads as "your credentials are wrong" and sent users
  hunting for a new pair that was never the problem. Both fields are validated as you leave
  them, the hash is reduced to its 32 hex characters (lowercased) and the id to its digits, and
  the sanitised pair is what is stored and sent.
- **Telegram: the button next to "Send code" now actually goes back to the keys.** It said
  "Start over" and appeared to do nothing: the saved pair was still in place, so the tab
  re-entered the same state with the same credentials. It is now **Change API keys**, which
  clears the stored pair, closes the client running on it, and opens the api_id/api_hash fields
  again (with the previously saved values shown back, so the mistake is visible).
- **18+ extensions that are already INSTALLED are hidden now too, and come back when the
  switch goes on.** With the adult-content switch off, Hikari filtered the store listings but
  not the installed rows ÃÂ¢ÃÂÃÂ the 18+ tag lives in the repo listing, and a row that was already
  installed never carried it. Two things fix that: the listing's own tag is adopted onto the
  rows installed from it (persisted, so it survives the repo being removed), and for the
  extensions that declare adult content per *title* rather than per *extension*
  (CloudStream/Hikari/SkyStream/Nuvio plugins) the extension is asked once which it is, with the
  answer written onto the row. The provider list is built through that flag, so while the
  switch is off an installed 18+ extension is not listed, not instantiable, not searched, and
  cannot reach Home ÃÂ¢ÃÂÃÂ and switching the switch back on restores it, with nothing deleted in
  between.

### Added

- **Trackers (Settings ÃÂ¢ÃÂÃÂ Trackers): AniList, MyAnimeList, Kitsu, Simkl, Shikimori and Trakt.**
  Sign in to the services you already keep a list on, and what you watch in Hikari is reported
  there automatically ÃÂ¢ÃÂÃÂ episode by episode, when the episode has been watched through, the same
  way CloudStream does it. Progress is reported once per episode and never removed from your
  list, and marking something watched from a detail page reports it too.
  - **Matching is careful on purpose.** A tracker list is something you have kept for years, so
    a title is only reported when its match is confident: titles are normalised (punctuation,
    articles, release tags, season numbers and years all dropped) before comparison, a film is
    only ever reported to a film entry, an episode to a series entry, and a search whose top two
    candidates cannot be told apart is reported as *unmatched* rather than guessed at. Every
    result is written down on the card ÃÂ¢ÃÂÃÂ including "no confident match for ÃÂ¢ÃÂÃÂ¦".
  - **Each service's app id is your own.** These APIs only accept a login from an app registered
    with them, and Hikari does not ship somebody else's registration. The card walks you through
    creating one (the exact page, and the exact redirect URI to paste ÃÂ¢ÃÂÃÂ `hikari://oauth`), and
    keeps it on the device. Signing in is then that service's own flow: AniList's token page in
    an in-app WebView, MyAnimeList and Shikimori by authorization code, Kitsu with the account's
    own credentials, Simkl and Trakt by a short code you confirm on their site.
  - **Sync watch history** brings the last dozen watched titles over on demand, **Test
    connections** shows whether each sign-in still works, and a **Report what I watch** switch
    turns the whole thing off without signing anything out.
  - Watch history now remembers the episode and season *numbers* (not just the name), which is
    what lets progress be reported exactly ÃÂ¢ÃÂÃÂ a "1" parsed out of "Season 1 E12" would have
    marked the wrong episode watched.

## 0.10.28

### Fixed

- **Telegram sign-in: "Send code" now tells you what happened.** TDLib reports every
  refusal ("PHONE_NUMBER_INVALID", "FLOOD_WAIT_34", "API_ID_INVALID", "PHONE_CODE_INVALID")
  as the *result* of the request, and those results were being thrown away ÃÂ¢ÃÂÃÂ so the button
  did nothing at all and the screen stayed on the phone number forever. Every login step now
  reads its result, says what Telegram refused in plain English under the field, and shows
  a spinner while the step is in flight.
- **The phone number is sent the way Telegram wants it** ÃÂ¢ÃÂÃÂ in international format, with the
  `+`. Spaces, dashes and brackets are stripped, and a leading `00` becomes `+`. This was the
  most likely reason a correct number was refused: a phone-number keyboard without a `+`
  handed Telegram a number it does not accept.
- **A corrected api_id/api_hash now actually reaches Telegram.** They are sent once, at the
  start of a session, so a client already running on a bad pair kept failing with it forever.
  Saving a different pair now rebuilds the client on the new pair, and a **Start over**
  button sits in every login step (and next to the saved credentials) to restart the login
  from scratch ÃÂ¢ÃÂÃÂ the way out of a wrong number, a stuck variant, or a session Telegram has
  revoked.
- **The tab can no longer get stuck.** If a login step is ever left unanswered the button
  re-enables itself after 30 seconds, the code step says which number the code went to and
  offers "Use a different number", and a login variant this build cannot finish (e-mail,
  QR-confirmation) says so instead of showing an empty card.
- **App lock: the unlock screen shows as many dots as your password has.** A 4-digit PIN was
  drawn as six empty dots, which read as "it wants six digits". The length is now recorded
  with the password, the dots match it, and the PIN is submitted on the last digit. A lock
  set by an older build (whose length was never written down) still works, and is checked at
  every prefix of four or more digits as it is typed.
- **App lock: a wrong password is never silent again.** Verifying takes a moment (120k PBKDF2
  rounds), and the screen used to accept the tap and show nothing ÃÂ¢ÃÂÃÂ no spinner, and in text
  mode not even an error, because the message only existed on the keypad. The check now shows
  "CheckingÃÂ¢ÃÂÃÂ¦", the field shows the error too, a wrong answer buzzes and clears itself, and
  the typed digits are frozen while the check runs.
- **App lock: a password that will not verify can no longer lock you out of your own app.**
  Verification now accepts both stored formats (the current `algo:salt:hash` and the older
  `salt:hash`), and tries the password exactly as typed before the trimmed form, so a lock
  written by an older build is accepted instead of refused forever. And after a failed
  attempt the screen offers **"Forgot password?"**, which turns the lock off behind a
  confirmation that says plainly what that means.
- **Television: the remote's focus is finally visible.** The focus ring was drawn on the
  component's outer edge and scaled up 1.06ÃÂÃÂ, but nearly every card in the app clips itself
  to its rounded shape before the clickable ÃÂ¢ÃÂÃÂ so the clip painted the whole ring away, and
  pressing the D-pad moved a cursor nothing showed. The ring is now drawn *inside* the
  component's bounds (inset past half its stroke, never scaled), so no clip can remove it,
  and the focused item is unmistakable: the accent tint over the card, a soft wide halo and a
  crisp ring. Pressing Enter brightens it.
- **Television: the focus ring appears on a remote that reports itself as a phone.** The ring
  was installed only when the device was detected as a television; a box that says it is a
  phone drew no cursor at all. Any D-pad/Enter/media key now turns the ring on app-wide (and
  a touch turns it back off on a touch device), so the layout a box reports can no longer
  leave the remote walking invisible buttons.

### Notes

- The app lock is unchanged in what it stores: a PBKDF2 derivation and a random salt, never
  the password. What the fix adds is the length beside it (for the dots) and a way out of a
  lock that can no longer be opened.

## 0.10.27

### Added

- **A real Telegram client** (Telegram tab ÃÂ¢ÃÂÃÂ "Your Telegram"). Sign in with your own
  account (an api_id and api_hash from my.telegram.org) and the tab lists your chats:
  Saved Messages, private channels and groups, chats with people, with the unread
  counts. Open any of them and its videos are listed a page at a time, all the way
  back through the history, and play in Hikari's own player ÃÂ¢ÃÂÃÂ streamed out of TDLib,
  so seeking into the middle of a film starts downloading at the middle. Public
  channels still work with no account at all, as before.
- **The unlock screen has a keypad** (Settings ÃÂ¢ÃÂÃÂ Privacy & Browsing ÃÂ¢ÃÂÃÂ App lock): the
  padlock, the dots and 1ÃÂ¢ÃÂÃÂ9 with the fingerprint in the corner, as in every messenger's
  app lock ÃÂ¢ÃÂÃÂ plus "Enter password instead" for a password that is a word rather than
  a PIN.
- **Changing or removing the app lock now asks for the current password** before it
  changes anything.

### Changed

- **The quality tag on posters fills in from the extension's own data.** A site-scraping
  extension (CloudStream) states the quality of every catalog row, so those posters now
  carry the badge (4K / 1080p / HDR / Web / DVD / CAM) the moment they are drawn, without
  opening the title and without playing it. Addons that resolve streams instead of
  scraping a catalog (Nuvio, Stremio) still show nothing until a stream is picked,
  because nothing is known about them before then.
- **A catalog folder opens with its own artwork as the header** ÃÂ¢ÃÂÃÂ with no hero image
  set, the folder's cover is what fills the space above the title (it is the artwork
  the user tapped to get here). An image that fails to load no longer leaves a blank
  band: the header falls back to the title text.
- **The unlock password is trimmed and entered through a real password keyboard.** The
  unlock field used the plain text keyboard, whose autocorrect/capitalisation could
  change what was typed ÃÂ¢ÃÂÃÂ which is what made a correct password report "wrong password".

## 0.10.26

### Added

- **Telegram tab** (off by default ÃÂ¢ÃÂÃÂ Settings ÃÂ¢ÃÂÃÂ Taskbar buttons ÃÂ¢ÃÂÃÂ Telegram). Add a public channel by its `@name` or a `t.me` link and the channel's videos are listed in the app and play in Hikari's own player, with seeking, subtitles and audio tracks as usual. Older posts load a page at a time. Private channels and Saved Messages are not readable without a Telegram login, which this build does not do.
- **App lock** (Settings ÃÂ¢ÃÂÃÂ Privacy & Browsing ÃÂ¢ÃÂÃÂ App lock). A password is asked when Hikari opens, and the fingerprint or face can be used too. The password is always required ÃÂ¢ÃÂÃÂ the fingerprint is only a quicker way in ÃÂ¢ÃÂÃÂ and it is stored hashed, so a forgotten one cannot be recovered.

### Changed

- **My Stuff** sections can be swiped: Library, History and Downloads are now pages you can slide between, and the pills above them follow the swipe.
- **A folder tile no longer prints the name of whatever is inside it** ("Recent +2") in the Personal Catalog creator ÃÂ¢ÃÂÃÂ the tile says the folder's name, and an empty folder says it is empty.
- **Inside a folder, the folder's own name is not repeated over every row** ÃÂ¢ÃÂÃÂ the header already says which folder you are in. The "All" tab still labels each row, because there the rows really do come from different folders.

## 0.10.25

Everything added and fixed since 0.9.8.

### Added

- Manga reader: paged left-to-right, paged right-to-left and webtoon, with a chapter picker, page slider, zoom, page fit, saved progress and continue reading.
- Manga tab: installed engines, browse, search, Popular/Latest lists, and a search box inside a repo's index.
- Manga extensions install the same way Aniyomi ones do (same files, same repos).
- Stats: watch time, items consumed, day heatmap and your top titles. Every row opens what it is about.
- Codec details in the player (stats for nerds): resolution, codec, bitrate, dropped frames.
- Performance booster in Settings: one switch that drops the poster blur and the animated effects and searches fewer providers at once, for a phone that stutters or heats up.
- Pin button on a source, to keep it at the top of Home's picker.
- Year filter, and a Movies / Series / Both filter, on the search screen - no second search needed.
- Advanced filters for a custom source: genres, release dates, rating, votes, language, country.
- Title logo on the detail screen and on the loading screen, each with its own size slider.
- Episode order filter: first to last, or last to first.
- Mark as watched, watching and watch later on the detail page, drawn on the poster too.
- Pair and sync with another device: one shows a code, the other types it.
- Collections and folders: pin to Home, reorder, browse as rows or tabs, folder cover art and logo, hide the name, animated covers, export and import as JSON.
- IPTV tab, with the playlist dialog right there and groups drawn as folder tiles.
- Android TV, Google TV and Fire TV support in the same APK: rail layout, remote controls, TV settings folder and a TV banner.
- Pick several sources at once in the provider picker.
- Subtitles from the internet: five sites built in, search from inside the player, and auto-find in your language.
- Franchise row, production companies, the full release date, and film/series and quality tags on posters.
- 20 languages fully translated.

### Fixed

- Player dialogs and panels: no more cut off text or buttons, correct size in portrait and landscape, every box scrolls.
- Lag and jitter while installing extensions, and while nothing is happening on screen.
- Nuvio providers not showing all their servers: engines boot faster, run together instead of queueing, are no longer cut off mid-pass, and say why when they come back empty.
- Aniyomi extensions loading again, including ones behind Cloudflare and ones that use the JavaScript engine.
- Manga pages breaking: pages are drawn with the same renderer Nekoread uses, and preloaded around the page you are on.
- Reader page slider landing on the page you tapped, and the chapter arrows going to the next chapter instead of another group's copy of the same one.
- Subtitle box opening with the original title, and results that could never download are gone.
- Home going back to "all providers" after coming out of the player.
- Stats counting real time and the right day.
- Importing a collections JSON file, and the titles it carries.
- IPTV channel logos loading however the playlist wrote them.
- R-rated titles leaving the catalogues while the adult switch is off.
- The interface language changing on the spot.
- The extension that listed itself nine times is one row now, with its sources underneath.
- No crash on a device without a WebView.

### Changed

- The Manga tab is on by default.
- Webtoon is the default reading mode.
- Poster effects and loading-screen effects default to NONE.
- The background extension search waits until the video is playing.
## 0.10.24

**The lag, the cut-off nuvio engines, and the diagnostics to prove both ÃÂ¢ÃÂÃÂ plus
the Manga tab on by default and clickable Stats rows.**

### Fixed

- **Nothing gets "cut off" without being heard from.** The pass's wall-clock
  ceiling used to cancel a nuvio engine that was still working, and the teardown
  then handed it to the background sweep ÃÂ¢ÃÂÃÂ a SECOND VM boot and a second round of
  fetches for the same answer (the reported "some providers are cut off, they
  show servers in the nuvio app"). The pass now waits up to 25s past its ceiling
  while a nuvio engine is still in flight; its own 60s call budget is the real
  bound.
- **A nuvio engine boots roughly twice as fast.** Each fresh engine used to
  execute ~440KB of cheerio before the provider ran a single line. It is now
  evaluated only for a provider whose own source mentions cheerio (or `$(`) ÃÂ¢ÃÂÃÂ
  most engines are fetch + JSON + a deobfuscation step ÃÂ¢ÃÂÃÂ and a provider that
  turns out to need it is retried once WITH the bundle rather than failing.
- **Every engine has a memory ceiling (256MB).** Nothing bounded the JS heap
  before: one runaway provider could allocate until the OS low-memory killer took
  the whole app. That is the "it almost crashes while the sources load" half of
  the report.
- **The request fan-out is sized to the device.** A four-core phone and an
  eight-core tablet were both given the same 96-way fan-out, which is why the app
  froze while the servers loaded: searches, their parsing, the QuickJS engines
  and the UI were all fighting for the same handful of cores. The wave ceiling
  and the search gate now scale with the core count (24..96) ÃÂ¢ÃÂÃÂ nothing is
  skipped, the queue still drains in waves, and the tail lands sooner because the
  head is not thrashing.

### Added

- **The log now answers "why did this provider have nothing?"** Every nuvio
  provider that comes back empty gets one line: the exact TMDB id, media type and
  season/episode it was asked with, the verdict, and the HTTP trail from that
  call (`no HTTP request at all` = it gave up before touching its own site, i.e.
  wrong arguments; a 403/404 = the site refusing it; a 200 = its own parsing
  found nothing).
- **Memory is in the log.** Startup prints the device's Java heap class, its
  large-heap class, total/free RAM and what the process holds; every search pass
  ends with `java used/max MB ÃÂÃÂ· native ÃÂ¢ÃÂÃÂ¦MB`; `onTrimMemory` logs the level
  Android chose. "It gets laggy" is now measurable instead of a feeling.

### Changed

- **The Manga tab is ON by default** (Settings ÃÂ¢ÃÂÃÂ Taskbar buttons switches it off
  for anyone who does not read comics).
- **Poster effect and loading-screen effect default to NONE** ÃÂ¢ÃÂÃÂ the gallery
  frame, aura ring, edge light, sheen and glow are all opt-in now, so a fresh
  install draws plain artwork and a plain loading card.
- **Every row on the Stats page opens the title it is about** ÃÂ¢ÃÂÃÂ the "Items
  consumed" / "Time spent" rows, the day lists, and the favourite-title card
  (a video row reopens its detail page, a manga row its chapter list, and a row
  with no provider behind it opens Search on the name).

## 0.10.23

**The nuvio engines are now asked the way the app they come from asks them.**
The fetch bridge was a *synchronous* native call ÃÂ¢ÃÂÃÂ JS got its answer only once a
request was over ÃÂ¢ÃÂÃÂ and every provider request in the app went through a fixed
pool of **four** threads. That is why the same engines that list their servers in
a couple of seconds in the reference client took tens of seconds here, and why
one hung site could take the whole nuvio tab down with it. The bridge is now
asynchronous and cancellable (each engine's requests really run in parallel, and
a cancelled search really cancels its HTTP), background sweeps no longer compete
with a search you are waiting on, and a provider that *crashed* is no longer
filed away as "no servers".

### Fixed

- **Nuvio sources in seconds, not a minute.** The bridge is an `asyncFunction` over
  OkHttp's own dispatcher, exactly like the reference client's `__native_fetch`:
  a provider that fires ten requests at once gets all ten in flight, and every
  engine's fetches run together instead of queueing behind four threads. A single
  site that hangs no longer eats a quarter of the phone's capacity ÃÂ¢ÃÂÃÂ and it can no
  longer hold a VM slot for 90 seconds after the search it belonged to is over.
- **"No servers" now means no servers.** A nuvio provider that threw inside its
  own JS, or failed to resolve a TMDB id, was recorded as the *answer* "no
  servers" ÃÂ¢ÃÂÃÂ so it was never asked again and the report read as if the engine had
  looked and found nothing. Those cases are now reported as what they are
  ("provider failed: ÃÂ¢ÃÂÃÂ¦"), and are re-asked in the background like any other
  non-answer. The per-provider line also prints the provider's own reason
  ("no sources for this title", "couldn't resolve a TMDB id") instead of a
  blanket "no servers".
- **The quality badge shows up for titles you have actually played.** The badge
  is fed by completed source searches, but the recording was skipped whenever the
  answer came from the cache, from the live feed, or from the player ÃÂ¢ÃÂÃÂ which is
  most plays. The player now files the best quality of every server list it holds,
  the detail page files it for cached and fallback answers too, and the lookup
  itself no longer depends on a catalogue row carrying the same year as the one
  that filed it. (Settings ÃÂ¢ÃÂÃÂ Poster styling ÃÂ¢ÃÂÃÂ "Quality tag on posters".)
- **Leaving the player no longer leaves the app heavy for a few seconds.** The
  title's background sweep is stopped as before, but every other background
  search now stands down for the moment the app needs to rebuild its own screens,
  and a sweep's nuvio calls can no longer hold the engines the just-opened screen
  is waiting for.

### Changed

- **A search you are waiting on always wins.** Background sweeps (the "keep
  asking every installed extension" half of a pass) now park while a pass is
  running, and their own budget clock pauses with them, so nothing they never got
  to is lost. This is what stops the reported "Nuvio 12 ÃÂÃÂ· 11 still searching"
  while every engine sits queued behind work for another title.
- **Background nuvio calls take a small pool of their own slots** (3), so a sweep
  re-asking engines for a title you are no longer watching can never crowd out
  the engines for the title you are.
- **At most two background sweeps run at once** (was three), which with 8 workers
  each was 24 extensions being searched at once beside a pass.

## 0.10.22

**Episodes now run newest-first with one tap, posters say whether a title is a
film or a show, the pinned title logo finally obeys its own size setting, and
Stats answers for the day you tapped.** The two behind-the-scenes fixes are the
ones you will feel: nuvio engines were being asked for anime titles as *movies*,
so a whole category of titles came back empty, and the search budget cut the
engine pass off at 55s while nuvio's own plugins are allowed 60.

### Added

- **Episode order arrow** (Detail page ÃÂ¢ÃÂÃÂ beside "Episodes (N)"). One tap flips
  the list to newest-first and the arrow flips to match; tap again and it is
  oldest-first, episode 1 at the top, the way it always was. It applies *before*
  paging, so on a 600-episode donghua "newest first" means the newest 30 make up
  the first page. The season picker and the page picker both follow the order,
  and the choice survives a rotation.
- **A film / series tag on posters** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Poster styling ÃÂ¢ÃÂÃÂ
  "Movie / series tag on posters", on by default). A small "Movie" or "Series"
  chip in the poster's top-left corner, so a grid tells a film from a show
  without opening it ÃÂ¢ÃÂÃÂ the same white-on-dark pill the quality chip uses, so the
  two stack cleanly when both are on.
- **A quality tag on posters** (same card ÃÂ¢ÃÂÃÂ "Quality tag on posters", **off by
  default**). Prints the best quality Hikari actually knows a title comes in ÃÂ¢ÃÂÃÂ
  read from the title's own name ("ÃÂ¢ÃÂÃÂ¦ 1080p WEB-DL") or from the servers found the
  last time you opened it. A title Hikari has never seen shows nothing rather
  than a guess.
- **Every figure on Stats is now a door.** Tap **Time spent** for what was
  watched and for how long, **Items consumed** for every item that made the
  count up, **Days active** for the day-by-day list ÃÂ¢ÃÂÃÂ and tap any of those days
  to open it. Whichever day the heatmap has picked scopes the first two figures,
  so tapping the 19th and then "Time spent" answers "what did I watch on the
  19th" instead of repeating the all-time total. The sheet opens in the page,
  and its own "All time" action puts the whole log back.

### Fixed

- **Anime titles now reach the nuvio engines as series.** Every nuvio provider
  we ship does `mediaType === "tv" ? "tv" : "movie"` ÃÂ¢ÃÂÃÂ none of them understands
  "anime" ÃÂ¢ÃÂÃÂ so an anime asked for as `anime` was looked up as a *movie* and came
  back with an empty list (or a 404). Anime items are now asked for as "tv", and
  films as "movie", which is what the providers expect.
- **The nuvio engine pass is no longer cut off at 55 seconds.** The providers get
  60 seconds each (nuvio's own number), but the pass they run inside gave up at
  55 ÃÂ¢ÃÂÃÂ so the tail of a full engine set was cancelled mid-run and had to be
  re-asked from scratch in the background sweep, paying a second engine boot plus
  a second round of network work for the same answer. A pass that is asking nuvio
  engines now gets the longer ceiling, and twelve engines run at once rather than
  ten, so a twelve-engine install stops queueing its last two behind the cap.
- **The title logo obeys its size setting once it is pinned.** Raising "Title
  logo size" used to enlarge the wordmark only while the header art was on
  screen; the moment it scrolled up the title came back at the same small size,
  which read as the setting doing nothing. The setting is now a plain size
  multiplier applied at *both* ends ÃÂ¢ÃÂÃÂ 130% is 1.3x the usual size over the header
  image and 1.3x the usual size as the pinned title. At the default 100% nothing
  changes for anyone who never touched the slider.
- **Stats counts the day you actually tapped.** The heatmap read out the same
  time and the same numbers whichever square was picked, because a day's bucket
  held a time and nothing else. Each day now carries its own per-title
  breakdown, so picking the 19th shows the 19th's own time, episodes and
  chapters, and the titles that made them up.
- **"Items consumed" can now list what it counted.** Opening a chapter and
  closing it again is an item consumed, but it used to leave no title row at
  all, so a count of 9 sat next to a list that could account for none of them.
  Every event now records its title.

## 0.10.21

**Nuvio engines actually finish, so the server list stops at 2-3, the reader's
page slider lands where you tap it, and Stats finally counts your time.** The
Nuvio one is the big one: with 20+ nuvio providers installed the search ran out
of budget before most of them had even booted, which is why the list looked
nothing like the same list in the Nuvio app.

### Added

- **A nuvio report in the sources sheet.** Under the server list (and in the
  "no playable sources" state) there is now a line per installed nuvio engine:
  what it answered ÃÂ¢ÃÂÃÂ "3 sources", "no sources", an error, or "never ran ÃÂ¢ÃÂÃÂ no
  engine slot before the search ended" ÃÂ¢ÃÂÃÂ plus a count of how many engines
  answered at all. When a plugin's servers are missing, this says which plugin
  and why instead of leaving you to guess.
- **Title logo size** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Details header). A slider that
  sizes the title artwork drawn over the detail page's header image, 50% to
  160%, moving one percent at a time.

### Fixed

- **Nuvio providers no longer lose their turn.** Three things were stopping most
  of a 20+ provider install from ever answering: every provider call re-compiled
  the ~550KB runtime (boot + cheerio + harness) from source in a brand-new
  QuickJS engine (nuvio compiles it to bytecode once and reuses it ÃÂ¢ÃÂÃÂ we now do
  the same), only 6 engines ran at once (nuvio runs 10), and a provider had 45
  seconds (nuvio gives 60). All three are now nuvio's numbers, so the tail of
  the provider queue gets to run and its servers reach the player.
- **The server list stops stuttering while servers are still arriving.** Bursts
  of new servers rebuilt every open chooser (and re-created its whole chip
  strip) once per server; they are now gathered and rebuilt at most four times a
  second, and a rebuild that would produce the same chip strip is skipped.
- **The app no longer stays heavy for a few seconds after leaving the player.**
  Leaving used to hand the title's background search straight back to the
  system, so a fresh nuvio sweep (one QuickJS engine per provider) started
  exactly while the player was being torn down and the previous screen was
  rebuilding. The sweep is now stopped and held when you leave the player, and
  resumes the next time you play that title (or shortly after, on its own
  backstop).
- **The reader's page slider lands where you tap.** Tapping or dragging the
  bottom bar jumped the chapter but the knob stayed on the old page until the
  next scroll; it now follows your finger immediately and only waits for the
  reader if the reader settles somewhere else.
- **Stats counts real time.** Two separate leaks kept "time spent" at 0m while
  items piled up: the player's final flush of watched seconds was written in the
  activity's own scope, so it was cancelled the moment the player closed (losing
  the last part of every watch, and all of a watch shorter than a minute), and
  the manga reader's clock restarted on every chapter change ÃÂ¢ÃÂÃÂ a reader who
  flipped chapters, or whose webtoon strip walked across them, was credited no
  time at all. Both now write through the app's own scope and one continuous
  clock, so time spent, XP, the rank ladder and the favourite title's "spent"
  figure follow what you actually watched and read.

## 0.10.20

**Two devices can now set each other up, the source list can be pinned, and the
subtitle search box is finally the size it should be.** The pairing is the big
one: a QR code and a six-character code move your whole setup to a new phone or
television over your own Wi-Fi, with no file and no account.

### Added

- **Pair & sync** (Settings ÃÂ¢ÃÂÃÂ Backup & Restore ÃÂ¢ÃÂÃÂ Pair & sync). The device that
  is already set up taps **Show the code** and shows a QR code plus a six-
  character code; the new device either **scans the QR** with its camera or
  **types the code**. Your settings, installed extensions, sources, repos,
  collections and history then travel straight from one device to the other over
  the local network ÃÂ¢ÃÂÃÂ nothing is uploaded anywhere, and the receiving device
  asks before it replaces anything. What it sends is a **backup**, byte for
  byte: the same payload the "Back up Hikari data" button writes to a file, so
  the transfer cannot get right what a file restore gets wrong. A device with no
  camera (a television) simply types the code, which is why the code is six
  unconfusable characters shown large enough to read across a room, and why the
  typed path finds the other device by itself (a Wi-Fi broadcast, so no IP
  address ever has to be read off one screen and typed on another). The code is
  the only key: nothing is listening once you leave the screen, and every
  request without the right code is refused.
- **Pin a source to the top of Home's picker.** Every row in "Choose an
  extension" now carries a pin ÃÂ¢ÃÂÃÂ tap it and that extension floats to the top of
  the list (and above everything pinned before it), tap again to let it go. With
  a hundred extensions installed, the two you actually use were otherwise as
  hard to find as any other two. The pin is remembered across restarts, and it
  is a pin on an extension's ID, so an extension update cannot drop it.

### Fixed

- **The subtitle search box ("Load from internet") now opens as a proper box**
  ÃÂ¢ÃÂÃÂ 86% of the screen's width and 72% of its height, with the results scrolling
  inside it ÃÂ¢ÃÂÃÂ instead of a nearly-empty panel that grew from whatever rows it
  happened to hold. Two things were wrong: the box was sized from its contents
  (and its contents arrive one subtitle site at a time, so it opened at the
  height of its empty search row and stayed there), and its width was capped on
  the window's *height* axis, which in the landscape player is about 41% of the
  screen. The 0.10.19 attempt ÃÂ¢ÃÂÃÂ re-applying the window's layout whenever the
  panel grew ÃÂ¢ÃÂÃÂ could not have worked: a dialog window is measured when it is
  SHOWN, and re-measuring it is a race with rows that are still landing. The box
  is now given a definite size and simply keeps it. See docs/PLAYER_PANELS.md.

## 0.10.19

**A Stats page, a pinnable codec readout, a lock icon that gets out of the way,
and the two player panels that were still misbehaving.** Four requests, plus the
subtitle search box that opened at the height of its empty search row.

### Added

- **Stats.** Settings ÃÂ¢ÃÂÃÂ Stats, and an off-by-default **Stats taskbar button**
  (Settings ÃÂ¢ÃÂÃÂ Taskbar buttons switches it on). The page counts what you watched
  and read: time spent, items consumed, days active, an Otaku rank with XP and
  level progress, daily averages for episodes and chapters, the current and
  longest streak, your favourite title and a twelve-week activity heatmap whose
  squares can be tapped for a day's total. The numbers come from a small
  per-day/per-title document (`WatchStats`) that the player and the reader write
  as they go ÃÂ¢ÃÂÃÂ the player adds wall-clock seconds of real playback every minute
  and one "item" per session, the reader counts each chapter opened and the time
  the reader is on screen ÃÂ¢ÃÂÃÂ so nothing here is guessed from the watch history
  (which holds one row per video and cannot report time spent at all).
  Everything is in the same preferences store, so a backup carries it.
- **Codec details** ("stats for nerds"), in the player's gear menu: the live
  video and audio codecs, resolution, frame rate, bitrate, HDR range, languages,
  the frame actually on screen, the decoder's rendered/dropped counters, the
  stream type and host, the buffer and the playback state. It is a **pinnable**
  overlay ÃÂ¢ÃÂÃÂ pin it and it stays over the video and keeps updating once a second;
  leave it unpinned and it goes away with the controls.
- **Brightness & volume swipes can be switched off** in Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ
  Player controls (the layout editor). ON by default; off means a vertical drag
  on the video is not a gesture at all.

### Fixed

- **The subtitle search box ("Load from internet") opens at its proper size
  immediately.** A `WRAP_CONTENT` dialog window is measured when it is SHOWN and
  is not measured again when the rows inside it arrive, so the box kept the
  nearly-empty height it opened with until an unrelated relayout (the screen
  going off and on) sized it ÃÂ¢ÃÂÃÂ which is exactly the report. The panel now
  re-applies its window layout whenever `fitToContent()` resizes it
  (`refitWindowOnResize`, opted into by this panel alone, so no other box
  changes). *(Superseded in 0.10.20: the re-measure did not take on the device,
  because a dialog window is measured once when it is shown ÃÂ¢ÃÂÃÂ the box is now
  given a definite size instead. See the 0.10.20 section.)*
- **The search button says "SearchingÃÂ¢ÃÂÃÂ¦" while a search is in flight**, and goes
  back to "Search" when it finishes. The panel's status line already said so, but
  the button the user tapped never changed.
- **The lock icon is no longer parked on the picture for the whole film.** It
  appears for two seconds when the controls are locked and again on any tap on
  the screen while locked (that is how it is found), then fades out.

## 0.10.18

**The player's boxes are the 0.9.8 boxes again, and the reader's chapter title is
the chapter you are actually in.** Two reports, both traced to code rather than to
another guess: the panel height caps of 0.10.6ÃÂ¢ÃÂÃÂ0.10.17 are DELETED (the user
pointed at the 0.9.8 APK ÃÂ¢ÃÂÃÂ the build whose panels work ÃÂ¢ÃÂÃÂ and they were right, so
that geometry is back verbatim), and the reader's "it says Chapter 4 while I am
reading Chapter 6, and ÃÂ¢ÃÂÃÂ¶ loads the same chapter again" turned out to be four
`derivedStateOf`s that had captured the FIRST chapter's `remember(chapter)` state
objects and therefore reported the chapter the reader was opened on for the rest
of the session.

### Fixed

- **The player's dialog panels are the 0.9.8 implementation.** `presentGlass`
  takes the height the caller expects (in dp) again, clamps it to the window,
  gives the panel that definite height and puts ONE plain `ScrollView` inside it
  with `weight = 1`; `fitToContent()` shrinks the panel onto its rows afterwards.
  A definite panel height with a weighted scroller cannot produce a box that is
  one row tall and unscrollable, which is what every build of the cap family
  shipped. `MaxHeightScrollView`, `visibleRoomPx`, `screenHeightPx`,
  `screenWidthPx` and the whole `applyHeightCap` pass are deleted, and
  `windowSize()` is back to its 0.9.8 form. All five call sites pass a height
  again: `showGlassMenu` derives it from its rows, the server chooser passes
  700dp, the subtitle sheets 620dp. Callers gained nothing else ÃÂ¢ÃÂÃÂ the
  `headerActions` gear/search buttons and the sideways strips are kept. See
  [docs/PLAYER_PANELS.md](docs/PLAYER_PANELS.md).
- **The reader's chapter title, page counter, saved progress and ÃÂ¢ÃÂÃÂ ÃÂ¢ÃÂÃÂ¶ buttons now
  follow the chapter the viewer is in.** `streamPosition`, `activeChapterUrl`,
  `currentPage` and `pageTotal` were `remember(isWebtoon)` while the states they
  read are `remember(chapter)` ÃÂ¢ÃÂÃÂ a Compose closure captures the state OBJECT, so
  once a chapter change recreated those states the derived values kept reading
  the first chapter's for the rest of the session. The title froze on the chapter
  the reader was opened on, `prevChapter`/`nextChapter` kept resolving the same
  neighbour, and the progress debounce kept writing the wrong `chapterUrl`. They
  are now keyed on the chapter too, and `viewerPos` is seeded by the seed effect
  so the first frame is right even when a chapter is prepended above the reader.
- **A chapter change lands at the TOP of the chapter it goes to.**
  `openChapter` compares against the chapter the viewer is in (not the one the
  screen was seeded with, which made the button a no-op for a chapter the strip
  already held) and a chapter opened from inside the reader no longer restores its
  old saved page; only the chapter the reader was opened on does.
- **The strip is continuous in BOTH directions.** The webtoon viewer reports
  `nearStart` as well as `nearEnd`, so scrolling up to the top of the first
  streamed chapter streams the previous chapter in ABOVE the reader ÃÂ¢ÃÂÃÂ the reader
  can now be scrolled from the chapter it opened on all the way back to chapter 1
  and forward to the last chapter without leaving the strip. A prepend shifts
  every adapter position, so the viewer remembers the page under the reader and
  puts the scroll back on it, and the shell asks for each previous chapter at most
  once.
- The reader's chapter sheet opens ON the chapter being read instead of always at
  chapter 1.


**Two things this project had "already fixed" were fixed by guesswork, and this
release is what happens when the guess is checked against the code.** The player's
server and subtitle panels were re-derived from the same two window figures three
times; the third look found the real shape of the bug: the cap was MONOTONIC ÃÂ¢ÃÂÃÂ it
could only ever shrink from the first number it ever computed ÃÂ¢ÃÂÃÂ so a single early
measurement pass with a wrong room fixed the list at that height for the dialog's
whole life, which is a box one row tall with a scrollbar beside it and no drag that
can ever reveal the rest. And "Nekoread's image loading, copied full to full" was
half true: the viewer, the page cache and the page download were a line-for-line
copy, while the fetcher layer that loads an image THROUGH an extension's own client
ÃÂ¢ÃÂÃÂ Nekoread's `ExtensionPageImageFetcher` ÃÂ¢ÃÂÃÂ was never ported at all. Both are now in.

### Fixed

- **The player's panels are sized from measured numbers only, and the cap can
  never be stuck.** `visibleRoomPx` is now the dialog frame's own measured height,
  bounded by the configuration's screen height in the current orientation;
  `getWindowVisibleDisplayFrame` and `windowSize()` ÃÂ¢ÃÂÃÂ both of which report a
  floating window's area from the display's natural metrics, and can also answer a
  band one row tall while a window is still being placed ÃÂ¢ÃÂÃÂ are no longer consulted
  at all, and the panel's WIDTH comes from the configuration too. The ceiling is
  re-derived on every pass and the correction that trims it is per-room
  (`lastAvail`), so a cap that was fixed at a wrong size recovers instead of
  staying wrong; the ceiling is also clipped by what the rows actually measure, so
  a three-row sheet is three rows tall rather than a wall of glass; the correction
  stops at its floor; and `applyHeightCap()` refuses to re-enter, because a layout
  pass it scheduled must not run it a second time inside one frame. See
  [docs/PLAYER_PANELS.md](docs/PLAYER_PANELS.md).
- **Nekoread's image-loading layer, ported whole.**
  `reader/source/ExtensionPageImageFetcher.kt` is Nekoread's own file: a Coil
  `Fetcher` + `Keyer` for `ExtensionPageImage` (a page loaded through
  `HttpSource.getImage`) and for `ExtensionCoverImage` (a cover loaded with the
  source's own headers, plus a Referer fallback, through a short-timeout clone of
  the extension's client so a cover can never queue behind a burst of page
  requests). Both are registered on the app's Coil loader. The one addition is
  `ExtensionCoverRef`, which names the provider and resolves it on Coil's
  dispatcher ÃÂ¢ÃÂÃÂ this app loads extension classes on demand rather than keeping
  Nekoread's start-up registry, and that load must never happen while a grid is
  composing ÃÂ¢ÃÂÃÂ with a fallback to the plain URL so a cover can never be worse than
  before. `MangaSource` carries Nekoread's members again (`userAgent`,
  `getPageImageModels`, `coverImageModel`), and manga covers now go through the
  extension's client (`PosterLoader.model(url, providerId)`, used by
  `Artwork.model`, `MangaPosterCard`, `ContinueCard` and the manga detail header).
- **The Play button looks like it did.** The mark check that sat beside it in the
  same row stole a quarter of its width, so "Resume S1 E5" wrapped and Play came
  out as a tall pill. The row is Play + Download + Library again, exactly as it was.

### Added

- **The mark state is drawn on the detail page.** Every mark a title carries ÃÂ¢ÃÂÃÂ
  Watched, Watching, Watch later ÃÂ¢ÃÂÃÂ is now a chip in a strip under Play, so the
  answer to "have I marked this?" is on the page instead of hidden behind a tap on
  the button that sets it. The strip also carries the way into the sheet (`Mark`
  when nothing is set, `Change` when something is), which keeps the actions that
  are not a plain on/off ÃÂ¢ÃÂÃÂ mark every episode, remove from history ÃÂ¢ÃÂÃÂ one tap away.
  See [docs/DETAIL_HEADER.md](docs/DETAIL_HEADER.md).

### Performance

- **An animated cover's still is decoded SAMPLED** (bounds pass, then
  `inSampleSize` to 512px in `RGB_565`) instead of at full size: it used to be a
  multi-megabyte bitmap per animated cover, held for the session, which is exactly
  the allocation that gets a low-memory device killed while a grid scrolls.
- **Installing an extension streams** instead of holding a second full copy of the
  package in memory when the temp file has to be copied rather than renamed.
- **The panel's cap pass cannot nest inside its own layout**, which removes the
  "the box shudders while I scroll it" shape of jank.
- [docs/PERFORMANCE.md](docs/PERFORMANCE.md) is new: it records the main-thread,
  decode-size, layout-pass and install-path rules the app is built to, each with
  the symptom that breaking it produced.

### Notes

- Continuous channel only. Nothing is published to the main release.

## 0.10.16

**The player's server and subtitle boxes were sized off numbers that do not
describe the room they are in.** Every height cap on the glass panels was
derived from `visibleRoomPx`, and that function took the smaller of the panel's
own frame height and `getWindowVisibleDisplayFrame().height()` ÃÂ¢ÃÂÃÂ both of which a
floating dialog's WINDOW reports from the display's *natural* orientation, so in
a landscape player they answered the portrait height (the same quirk the
fullscreen helper already documents: `currentWindowMetrics` answering
`1080x2460` inside a `2460x1080` window). Every cap was therefore about 2.3x the
real room, the panel grew past the bottom of the video, and the rows below the
fold could not be scrolled to no matter what the caps said ÃÂ¢ÃÂÃÂ which is why
several rounds of re-deriving the caps from those same two figures changed
nothing. The bound that actually follows rotation is the configuration's
`screenHeightDp`, so the caps are now taken against that, the scroll view clamps
its cap against the measure spec it is handed, and the "is it still too tall"
correction compares the *truthful* list height (hint + scroll + chrome +
padding) against the allowance instead of against the clamp ÃÂ¢ÃÂÃÂ the old
comparison could never disagree with itself, so it never fired. Alongside it:
manga pages are fetched through the extension's own `getImage(page)` exactly as
the reference reader does, the reader defaults are the user's screenshotted
states, and a mark button sits beside Play.

### Fixed

- **The server box and the subtitle box fit the screen and scroll.** See the
  thesis above: `player/PlayerActivity.kt` gains `screenHeightPx()` (the
  configuration's `screenHeightDp` times density ÃÂ¢ÃÂÃÂ the only height figure that
  rotates with the device), `visibleRoomPx` and the opening panel cap are both
  bounded by it, `MaxHeightScrollView.onMeasure` clamps the cap against the
  incoming spec so the scroll view can never be handed more room than the panel
  has, and the correction now measures `hint + scroll.height + chrome + padding`
  against the allowance (with the panel's own padding read from
  `paddingTop/paddingBottom`, the old `panel.height - scroll.height` kept only as
  a fallback). Nothing else about the panel geometry changed.
- **A manga page is downloaded through the extension, by the book.** The page
  loader now does exactly what the reference reader's HTTP source adapter does:
  build a `Page` carrying the page's own URL and its resolved image URL, call
  `ext.getImage(page)`, check `isSuccessful`, copy the body to the page cache
  and close it in a `finally`. That is the half that matters ÃÂ¢ÃÂÃÂ the extension's
  `getImage` is where the per-page `Referer`, the site's headers and any
  descrambler live, and the hand-rolled request that skipped it is why chapters
  kept breaking. `MangaProvider.getStreams` now records each page's URL on the
  stream (`StreamSource.pageUrl`, new and defaulted so every existing producer
  compiles untouched) and writes the resolved image URL back onto the page, the
  reader hands its source to the loader (`MangaProvider.httpSource()`), and the
  descriptors carry `pageUrl` instead of an empty string. The old header-replay
  path survives only as the fallback for a source that is not an HTTP source.

### Changed

- **The reader's defaults are the user's screenshots.** Double-tap zoom, pinch
  zoom and tap-to-change-pages are now off; keep-screen-on, page transitions,
  smooth auto-scroll, edge tap zones, the stock (Default/none) invert, webtoon
  fit-width scale, zero side padding, the Normal hide threshold and High (sharp)
  quality were already what the screenshots showed. A stored settings blob is
  left alone, so an existing reader keeps what it has ÃÂ¢ÃÂÃÂ "Reset to defaults" in
  the reader chrome applies the new set.

### Added

- **A mark button beside Play on the detail page.** It opens a sheet: mark as
  watched, mark as unwatched, mark as watching (which never clobbers a saved
  playback position), add to / remove from watch later, mark every episode of a
  series as watched, and remove the title from history. "Watch later" is an
  ordinary Library category found by name and created on first use, so it can be
  renamed or deleted like any other.

### Notes

- Continuous channel only. Nothing is published to the main release.

## 0.10.15

**The manga reader is Nekoread's reader, ported whole** ÃÂ¢ÃÂÃÂ its two native viewers,
its on-device page cache, its Coil decoder and its chrome with every option on
it. That is what the user asked for ("port whole nekoread reader ÃÂ¢ÃÂÃÂ¦ full copy
means full copy"), and it is also the fix for what they were looking at: pages
drawn in pieces, a blank gap between pages, and "fit screen" options that did
nothing at all. Alongside it: every dialog in the player now really scrolls both
ways, and the adult-content switch finally reaches the movie LIST endpoints.

### Fixed

- **A manga page is drawn by Nekoread's renderer, from a file, region-decoded.**
  `ui/screens/MangaReaderScreen.kt` is now the shell and the reading is done by
  `reader/ui/YomiWebtoonReader` (the continuous strip: a `RecyclerView` of
  subsampling page frames, a chapter divider where each streamed chapter begins,
  a trailer that reports the next chapter's loading/error/end state) and
  `reader/ui/ChimahonPagerReader` (the paged modes: a `DirectionalViewPager` of
  the same frames, so it can page vertically too). Both render every page from a
  file in `reader/cache/WebtoonPageCache`, fetched **through the source's own
  client** (`reader/source/HikariPageSource`, which replays the page's request
  headers ÃÂ¢ÃÂÃÂ this is the half that makes a hotlink-protected CDN answer) and
  region-decoded from disk by `SubsamplingScaleImageView`. The old path ÃÂ¢ÃÂÃÂ one
  hand-decoded bitmap per page ÃÂ¢ÃÂÃÂ and the sliced/chunked renderers with it are
  **deleted** (`manga/PageBitmaps.kt`, `manga/MangaPageLoader.kt`,
  `manga/MangaEnhance.kt`); that path is what drew the page as a grid of
  fragments with grey seams, which is the user's screenshot.
- **The strip is drawn at fill-width, always, and the page-fit setting is a PAGED
  setting.** The "blank screen between images" was a paged fit (`Fit height`)
  being applied to a continuous webtoon: every page was scaled to the screen's
  height, leaving a screen-sized black band between pages. A strip is now always
  fit-width (Nekoread's own rule ÃÂ¢ÃÂÃÂ a strip fitted to the height leaves two thirds
  of a phone screen empty beside every page), and what changes its look is the
  Webtoon section's scale type / smart scale / side padding. In the paged modes
  the fit picker now genuinely drives the renderer
  (`SubsamplingScaleImageView.SCALE_TYPE_*`), and a change re-binds the page you
  are on instead of waiting for a page turn ÃÂ¢ÃÂÃÂ the report "clicking any option
  from fit screen not doing anything" was both halves: the option was applied to
  the wrong mode and, in the mode that ignored it, nothing was listening.
- **Every reader option the reference app has is wired, and it persists.**
  `reader/ui/YomiReaderChrome.kt` is yomi/chimahon's chrome copied in: reading
  mode, page fit, orientation, crop borders (per mode), tap zones and their
  inversion, smaller tap zones, side padding, page scale + gap smart scale, zoom
  (double-tap and pinch), page transitions, auto-scroll and its speed, the
  menu-hide threshold, custom brightness, colour filter, grayscale / inverted
  colours / image enhance, image quality (50/75/100%, with RGB_565 for strips at
  50%), the backdrop, the chapter list with a per-row thumbnail, and the
  per-series mode override. All of it lives in **one JSON blob**
  (`AppStore.MANGA_READER_SETTINGS` ÃÂ¢ÃÂÃÂ `reader/ReaderSettings`), and the old
  per-key preferences are read once through `ReaderSettings.fromLegacy` so an
  existing install keeps the mode/fit/backdrop/page-number it had picked.
- **The player's boxes scroll, vertically and sideways ÃÂ¢ÃÂÃÂ and only where there is
  something to scroll.** The outer `HorizontalScrollView` ("the reach") is gone:
  it claimed EVERY sideways drag anywhere in the panel the moment the finger
  moved, because that is what the platform class does on touch slop ÃÂ¢ÃÂÃÂ it does not
  first ask whether it has anything to scroll to. Its own range was zero, so the
  gesture went nowhere: the engine chip strip (All / CloudStream / Hikari / Nuvio
  / Stremio / SkyStream) and every other sideways row never saw a drag. That is
  the "I can't scroll horizontally to select Nuvio" report. `PanelReach` and
  `fitContentToPanel` went with it, and the content is now the vertical
  scroller's `MATCH_PARENT` child ÃÂ¢ÃÂÃÂ a bounded width by construction, so labels
  ellipsize and the trailing pills sit inside the glass with nothing pinned by
  hand. A row that genuinely needs to move sideways owns a `SidewaysScrollView`,
  which calls `requestDisallowInterceptTouchEvent(true)` once a motion is clearly
  horizontal so nothing above it can take the gesture away.
- **The panel's height cap is corrected against what the frame actually laid
  out.** The silhouette's padding is derived from its own size, so a fixed
  prediction of it drifts as the panel grows, and every pixel it drifts by is a
  pixel below the bottom of the video where no drag can reach it ÃÂ¢ÃÂÃÂ the
  "subtitle box is unscrollable" report. `applyHeightCap` now compares the DIALOG
  ROOT's measured height (hint line plus panel) with the room the dialog was
  given and takes the excess off the list, re-running on every layout change of
  the frame, the panel, the scroll view and the root, and bounded so the passes
  can only ever shrink and so cannot chase each other.
- **R-rated films leave the catalogues while the adult-content switch is off.**
  The switch filtered items it could JUDGE, and a catalogue row carries no
  certificate to judge ÃÂ¢ÃÂÃÂ but only `/discover/movie` can be told to leave R-rated
  films out, and Home's rows do not ask it: `/movie/popular`, `/movie/top_rated`,
  `/movie/now_playing`, `/movie/upcoming` and the `/trending/all|movie/*` family
  are plain LISTS that take no `certification` parameter at all (TMDB drops it).
  So those rows came back identical with the switch on and off ÃÂ¢ÃÂÃÂ exactly "I turn
  off nsfw 18+ toggle, but still r rated movies showing". `NsfwGate.restrictRequest`
  now REWRITES each of them into the equivalent `/discover/movie` query with
  `certification_country=US&certification.lte=PG-13` and the same ordering (with a
  `vote_count.gte=300` floor under a vote-average sort, so a "top rated" row is
  not a wall of one-vote titles), and `rewritesToMovies` tells a rewritten MIXED
  row's parser that the answer is movies. `/trending/person/*` is deliberately
  left alone ÃÂ¢ÃÂÃÂ its answer is people, not titles.

**A webtoon page is drawn as ONE image again** ÃÂ¢ÃÂÃÂ which is what the reference
reader does, and the only shape that has ever come out right on these phones.
Everything else here is the list from the last round of reports: the player's
boxes are bounded and scrollable, the adult-content switch reaches the
catalogues themselves, and four features asked for by hand (a light you place on
your posters, a search box with pins over your manga engines, a search box inside
a studio's catalogue, and Popular/Latest inside a manga engine's own page).

### Fixed

- **The manga reader draws the whole page as one bitmap, and the chunked renderer
  is deleted.** 0.10.13 ported Nekoread's `WebtoonChunkedImageView`, and the
  reference app's OWN log says what that renderer does with a real webtoon strip:
  it comes out black ("page 6, path=TALL_CHUNKED ÃÂ¢ÃÂÃÂ¦ one solid black field"). That is
  why the reference app only ever hands it a strip whose single decode cannot fit
  its 48MB per-bitmap budget ÃÂ¢ÃÂÃÂ for everything else it decodes the ENTIRE strip once,
  at display width, as SOFTWARE memory, and draws it with an ordinary `ImageView`.
  The platform's render thread splits such a bitmap into as many tiles as it needs,
  silently and correctly, and because the bitmap is stable for the page's whole life
  there is nothing to re-decode while scrolling. That is now exactly what
  `PageBitmaps` does (`TALL_PAGE_BYTES` 48MB, width reduced by halving only when a
  monster strip needs it, never below 256px, `inPreferredConfig = ARGB_8888` so the
  decode is software and not a hardware texture) and there is one drawing shape for
  every page. `ChunkedPageView`/`NekoPageView` are gone, the reader's tall-page
  guard is gone, and a page is one bitmap or it is a failed page with a retry.
- **The reader's "Page fit" choice now applies in the continuous (webtoon) mode**,
  which is the mode that ignored it. `Fit width` keeps the strip shape (each page at
  the full width, at its real height, in one continuous column, exactly as before);
  `Fit height` and `Fit the screen` now give every page a whole viewport of its own
  with the page scaled inside it. This is the piece that was reported as "clicking
  any option from fit screen does nothing": `WebtoonRunBody` was never passed the
  setting at all, so all three choices drew the same thing.
- **The players' server and subtitle rows fit inside the glass.** A
  `HorizontalScrollView` measures its child with an UNSPECIFIED width on its own
  axis ÃÂ¢ÃÂÃÂ that is what makes a sideways drag possible at all ÃÂ¢ÃÂÃÂ so the width the panel
  pinned on its content was IGNORED: every row was measured against no width, its
  weighted text column was handed the label's full intrinsic width instead of
  shrinking, the content came out wider than the panel, and each row's trailing pill
  (the HLS/DASH badge, the checkmark) landed past the curved edge. `PanelReach` is
  that missing half: a child that has been given an explicit width is measured at
  exactly that width, so the rows are bounded by the panel, the labels ellipsize and
  the pills sit inside the glass. The old hand-written walk that pinned every nested
  scroller to the panel's FULL inner width is gone with it ÃÂ¢ÃÂÃÂ that is wider than the
  space a strip actually has once the row's own padding is taken off, which is why a
  chip strip ran out under the glass by exactly that padding.
- **Every player box scrolls, vertically and sideways.** The panel's height cap is
  now corrected against the panel's own MEASURED height instead of a predicted
  padding: the silhouette's padding is derived from its size, so a guess drifts as
  the panel grows and every pixel of drift is a pixel of the panel below the bottom
  of the video, where no drag can reach it ("the subtitle box is unscrollable").
  The excess comes off the list and the next pass lays out again, once per measured
  height so the passes cannot chase each other. The vertical scrollbar still appears
  exactly when the list can move.
- **R-rated films leave the catalogues while the adult-content switch is off.** The
  switch filtered items it could JUDGE, and a catalogue row carries no certificate to
  judge: a `/discover/movie` answer is a title, a poster and a year. Every row, browse
  grid, preset and Production/Network/Person catalogue in this app IS a discover
  query, so the ceiling is now asked of TMDB itself (`certification_country=US`,
  `certification.lte=PG-13`) in the one place every TMDB request passes through ÃÂ¢ÃÂÃÂ
  `TmdbResolver.apiGet`. TV is deliberately not capped (TV-MA is not in the adult
  set, see `docs/CONTENT_FILTERS.md`), a query that names its own certification is
  left alone, and Home drops its cached feed and rebuilds the moment the switch
  moves, so the change is visible on the screen the user is looking at rather than on
  the next launch. The cost, documented there too: TMDB will not match a film it has
  no US certificate for, so a niche row comes back shorter than with the switch on.

### Added

- **Poster styling ÃÂ¢ÃÂÃÂ Edge light: a light you place.** The new `LIT` treatment lights
  the card from a point the reader chooses and takes it down towards shadow
  everywhere else ÃÂ¢ÃÂÃÂ which is what makes a flat poster read as a lit object, and what
  the reference look in the screenshots is doing. Two radial gradients, no image, no
  blur, nothing cached: a soft pool of light centred on the point, plus a shadow that
  grows with distance from the same point. Settings draws the real thing in a
  draggable preview (point at the place, or drag the dot) plus a strength slider; the
  point is stored as two fractions of the card, so it lands in the same place on a
  90dp grid cell and on a 400dp hero.
- **Manga ÃÂ¢ÃÂÃÂ Browse: the engine search box is always there, and a 0.5s hold pins an
  engine to the top.** The box used to appear only past six engines ÃÂ¢ÃÂÃÂ with four
  installed and a name to find, the reader had no way to filter at all. A hold on an
  engine row (the same 0.5s hold, timed by the same helper, as the Home picker's
  multi-select) reveals a pin; a pinned engine is drawn above every other one, wears
  the accent and a pin mark so the top of the list explains itself, and the choice is
  stored by engine id.
- **A manga engine's own page now offers Popular and Latest as tabs**, so switching
  between the two lists happens where the reader already is instead of by going back
  and pressing the other pill.
- **A studio's (or network's, list's, person's) catalogue has its own search box.**
  It filters what is loaded AND walks further into the catalogue (up to eight more
  pages) until the title is found ÃÂ¢ÃÂÃÂ and it stays on the page: it does not hand the
  name to the app's Search tab, which is what it used to feel like. "Looking further
  into this catalogÃÂ¢ÃÂÃÂ¦" says so while it works.

---
## 0.10.13

The reader is the ported one FOR REAL this time, the player's server/subtitle
rows fit inside their box, and there is a single switch for adult content.

### Added

- **Settings ÃÂ¢ÃÂÃÂ Content & Filters ÃÂ¢ÃÂÃÂ Adult content (on by default).** On, the app is
  exactly as it has always been. Off, adult and R-rated titles leave every
  catalogue, shelf, search result, collection grid and "Continue watching" row, and
  18+ extensions disappear ÃÂ¢ÃÂÃÂ installed ones stop being used at all (they are not
  even instantiated), and store listings stop offering them for install. Nothing is
  deleted or rewritten: flip it back on and everything is there again. What counts
  as adult is deliberately specific ÃÂ¢ÃÂÃÂ an explicit marker (TMDB's `adult`, a
  provider's own `TvType.NSFW`), an 18+/adult genre tag, a whole-word title match,
  and the film certificates the trade calls adults-only (`R`, `NC-17`, `X`, `18`ÃÂ¢ÃÂÃÂ¦);
  TV-MA is excluded on purpose, because hiding every TV-MA show would empty the
  shelves of someone who only meant to turn off adult material. `docs/CONTENT_FILTERS.md`
  is the whole rule.

### Fixed

- **The reader is Nekoread's real chunked renderer, ported ÃÂ¢ÃÂÃÂ their `WebtoonChunkedImageView`, not a token fix.** 0.10.12's routing rule was right and the file it routed to was worthless: `WebtoonSubsamplingItem` is dead code in Nekoread (nothing in that app calls it), and an ordinary comic page (~1.8ÃÂ¢ÃÂÃÂ2ÃÂÃÂ its width) never matched `h > 3w` anyway, so the user saw literally no change. This build ports the file Nekoread actually draws strips with: the page's FILE is region-decoded into chunks of at most 2048px, nearest-to-the-viewport first (two workers per page, three decodes at once across all pages), decoded chunks are kept for the page's lifetime, only the far ones are recycled past a 64MB budget, and `onDraw` draws just the chunk range overlapping the viewport plus one chunk of margin. Nothing it hands the compositor is ever bigger than one chunk, however tall the page is ÃÂ¢ÃÂÃÂ which is the one property the page-sized bitmaps never had. A chunk that fails is retried once when it enters the window, and a chunk the reader is looking at that fails reports the page broken, so a damaged file becomes the reader's Retry row instead of a black band. The short-page half was brought down to Nekoread's own budgets too (`1_000_000` px, `2048` on either axis ÃÂ¢ÃÂÃÂ the old 11M-pixel budget permitted a 1080ÃÂÃÂ10000 page, which is still not a texture), and the now-unused `SubsamplingScaleImageView` dependency is gone from the build.
- **The player's server and subtitle pills fit inside the panel, with no sideways drag to find them.** Each row is `[marker][label, weight 1][pill][chevron]`, and a weighted label only shrinks when it is measured against a BOUNDED width ÃÂ¢ÃÂÃÂ but the panel's reach measures its content with an unspecified width (that is what makes a horizontal drag possible at all), so every row was measured at its label's full intrinsic width, the trailing pills landed past the panel's right edge, and a sideways drag inside a vertically scrolling list was the only way to reach them. `applyHeightCap` now pins the content to the panel's inner width (and bounds the nested chip strip from the same call), so labels ellipsize and the pills stay in the glass on every row.

### Notes

- Nothing is published to the main release: this build is on the **continuous** release, like every push to `main`.
- `docs/READER.md` section 4a is rewritten around the chunked renderer (and lists all five shapes that were tried); `docs/PLAYER_PANELS.md` gains the content-width rule; `docs/CONTENT_FILTERS.md` is new. Read them before touching those paths.

## 0.10.12

The reader is the ported one now, the player's boxes are the ones you screenshotted
as correct, and the detail page draws its title the way the reference client does.

### Fixed

- **The reader IS Nekoread's reader, ported ÃÂ¢ÃÂÃÂ the two-shape rule and the subsampling view, with that app's own settings.** The honest version of what was wrong: Nekoread's source has been in this repo's workspace for days, I read it, and then I reimplemented a reader anyway ÃÂ¢ÃÂÃÂ three times ÃÂ¢ÃÂÃÂ instead of porting the one that works on your phones. So now it is ported, and the port is the rule that makes the difference: **a page taller than 3ÃÂÃÂ its own width is a strip and is never decoded into a bitmap at all.** It goes to `NekoPageView`: `SubsamplingScaleImageView` (the Tachiyomi fork, `com.github.tachiyomiorg:subsampling-scale-image-view`, commit `66e0db195d` ÃÂ¢ÃÂÃÂ the same artifact and commit Nekoread uses) inside an `AndroidView`, given the page FILE, region-decoding a base layer plus the tiles the viewport needs. Every setting is theirs, unchanged: FIT_WIDTH, pan-inside, minimum tile DPI 180, minimum DPI 1, zoom off, eager loading off, a `FileInputStream` provider, and a view that ignores touch so the reader's list keeps every gesture. Everything at or under 3ÃÂÃÂ the width is an ordinary page and stays one bitmap ÃÂ¢ÃÂÃÂ and 3ÃÂÃÂ is not taste, it is arithmetic: at the screen's own width that is at most 3ÃÂÃÂ1080 = 3240px tall, under the 4096px texture limit every phone reports. `PageBitmaps` now holds exactly that (never wider than the screen, never taller than 3200px), refuses a strip outright, and logs the size it produced (`page 800x1600 ÃÂ¢ÃÂÃÂ bitmap 800x1600 (sample 1)`) so the next report can say which shape a page took. `Enhance images` applies to short pages (the filter is a Compose colour filter and the view has no equivalent).
- **The player's panels are back to the geometry you screenshotted as correct.** 0.10.6, 0.10.9 and 0.10.11 each tried to get the panel's width by MEASURING the layout instead of computing it, and each of them produced the same wrong box: ~72% of a 2460px screen, sitting left of centre, with the right of the video empty ÃÂ¢ÃÂÃÂ because the window is sized FROM the panel, so the panel's width cannot be asked of the layout. The width is the smallest of three ceilings again: the window less the glow's margins, the window's HEIGHT ÃÂÃÂ 0.93 (the term that binds in landscape, and what makes the box a floating pane rather than a wall), and 560dp ÃÂ¢ÃÂÃÂ floored by 140dp but never over the room that exists. The panel goes straight into the dialog's root and the WINDOW is `panelW + 2*halo` wide, `MATCH_PARENT` tall and centred, with its width re-asserted on every layout pass so a rotation or a split-screen resize cannot leave it wrong. The layout-measuring host is deleted. Its height cap is unchanged: the panel itself stays wrap-content and the list inside it is capped against the room the frame really has, so a long list scrolls INSIDE a box that is always fully on screen.

### Added

- **The detail page draws the title as ART over the header, and keeps it on screen as the art scrolls away** ÃÂ¢ÃÂÃÂ the reference client's header, which is what you asked for: the title is the title's own transparent wordmark from TMDB (`logo_path`, one cached request per title, the best-voted English logo with the language-neutral ones as fallback), drawn on the lower part of the header art; as you scroll, the art scrolls up and away while the wordmark does NOT move with it ÃÂ¢ÃÂÃÂ it rises to the top of the page, shrinking a little, and stays there acting as the title. The title is never printed twice: the text title is drawn only for a title TMDB has no wordmark for, so this can only ever add to a page, and a back button takes over from the art's own once the art is mostly gone. `docs/DETAIL_HEADER.md` has the geometry and the rules.

### Notes

- Nothing is published to the main release: this build is on the **continuous** release, like every push to `main`.
- `docs/READER.md` section 4a is rewritten around the two-shape rule; `docs/PLAYER_PANELS.md` around the restored width arithmetic. Read them before touching either path.

## 0.10.11

Both of the things in the screenshots, fixed at the root this time: the reader no
longer draws a page in PIECES of any kind, and a player panel's width no longer
comes out of a number.

### Fixed

- **The reader draws a page as ONE whole bitmap, and every "draw it in pieces" path is gone for good.** Two builds tried to draw a page in pieces ÃÂ¢ÃÂÃÂ 0.10.9 cut a decoded page into 2048px slices and stacked them, 0.10.10 handed the file to a region-decoding subsampling view (the Tachiyomi/yomi "tall strip" reader) ÃÂ¢ÃÂÃÂ and on your phone both came out as the same thing: artwork scattered in displaced blocks across a white field. The lesson is not that the tile size was wrong. A page drawn in pieces depends on the PLATFORM getting tile placement, texture limits and region rectangles right, and that is not something this app can verify or promise on someone else's phone; a whole bitmap depends on none of it, because there is nothing to mis-place when the pixels arrive in one piece. So `manga/PageBitmaps` decodes the file ONCE ÃÂ¢ÃÂÃÂ at most at the width the screen can show (an ~800px source is never upscaled to a 1080px screen) and at most ~44MB, which for a page bigger than that means the next power-of-two reduction down: a 1080ÃÂÃÂ20000 manhwa strip becomes 540ÃÂÃÂ10000, the sharpest COMPLETE copy a phone can hold ÃÂ¢ÃÂÃÂ and the page is drawn by an ordinary Compose `Image`, the same thing every poster in this app is drawn with. The subsampling library, its JitPack dependency and the view that used it are deleted, so there is no second drawing path left to reach for.
- **A page starts drawing a few hundred milliseconds sooner, because the page the thumb is heading for is now DECODED ahead, not only downloaded.** The loader's preload window still warms the bytes of ten pages ahead (that is the slow half ÃÂ¢ÃÂÃÂ seconds), and the reader warms the PIXELS of exactly the next page (`PageBitmaps.prefetch`): one page, because a decoded page is worth a few hundred milliseconds on an ordinary page and megabytes of heap on a big one, and warming ten of them would evict the page on screen to make room for pages nobody is looking at. The pre-warm gives up rather than queue in front of a decode that is already running, so it can never make the page under your thumb slower.
- **A player panel is as wide as the room the dialog is actually standing in.** The panel's width used to be computed from a number ÃÂ¢ÃÂÃÂ first the window metrics, then the configuration, then a fraction of the screen height ÃÂ¢ÃÂÃÂ and all of those can be right about the WRONG AXIS: in the landscape player they answer 1080ÃÂÃÂ2460 inside a 2460ÃÂÃÂ1080 window, which is why every panel came out ~915px (330dp) wide on a 2460px screen with half the picture empty beside it and the right-hand column of each row beyond the edge. A dp cap alone could not fix it either: 620dp is a width whose pixel value depends entirely on the density a device reports, and where that is small the panel is a narrow box on a wide screen. There is no number any more. The panel sits in a one-child `PanelWidthHost` that is `MATCH_PARENT` in the dialog's root, so the width it is measured with IS the width the window gave the dialog ÃÂ¢ÃÂÃÂ any orientation, any insets, any device ÃÂ¢ÃÂÃÂ and the panel takes that room, up to 95% of it (97% for the flat skins) and up to the ceiling the rows were designed for. Nothing re-measures it afterwards; the layout pass does it, by itself, on every layout change there is.

### Notes

- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.
- Section 4a of `docs/READER.md` is the full story of why a page is one bitmap, including the two shapes that were tried and failed ÃÂ¢ÃÂÃÂ read it before touching the reader's image path.

## 0.10.10

Two things were still wrong after 0.10.9, and both are fixed at the root this time.

### Fixed

- **The reader draws pages with the subsampling reader (the same one Nekoread uses), and that is what finally ends "the image is breaking".** 0.10.9's fix ÃÂ¢ÃÂÃÂ decode the page, cut it into 2048px slices, stack the slices ÃÂ¢ÃÂÃÂ was a recipe that had to guess the device's texture limit, and a page is not "smaller than the limit" just because it was cut up: a webtoon page is still 1600ÃÂÃÂ8000, the phones that report a 2048 limit are exactly the ones the slices have to satisfy, and anything that still ends up over the limit goes straight back to the tiled draw that scatters the artwork. So the page is no longer drawn from a bitmap at all. A new `SubsamplingPageView` (the Tachiyomi fork of `SubsamplingScaleImageView`, the artifact Nekoread draws with) opens the page's file and **decodes it as tiles**: a downsampled base layer about as sharp as the screen can show, plus the higher-resolution tiles the viewport actually needs, and never the page at its own size. There is no page height, no page width and no device that can make it break, because nothing in the drawing path depends on a texture limit any more ÃÂ¢ÃÂÃÂ the tile ceiling is pinned at 2048px for exactly that reason. The loader keeps doing what it is good at (the extension's own headers, a complete image of a known format, ten attempts, a file per fetch) and stops at the file; the decode-it-into-a-bitmap-and-cache-it half is gone with it, so a page now costs its compressed bytes instead of up to 20MB of pixels.
- **A dialog's panel is measured from the dialog's own frame, so it is the right width on every device.** The width was taken once from `windowSize()` ÃÂ¢ÃÂÃÂ which on some devices answers in the display's natural orientation ÃÂ¢ÃÂÃÂ and never re-checked, so a wrong answer stayed wrong for the life of the panel: the box came out a third of the screen wide (915px of 2460px) with the right-hand column of every row beyond its edge and nothing to drag. `applyPanelWidth` now re-derives it from the frame's own measured width on every layout pass, which is the width the window really got, in whatever orientation the device is in. `windowSize()` is only the opening estimate now.
- **A panel can no longer be pushed off the bottom of the player.** 0.10.9 sized the dialog window's height itself from `windowSize()`; when that number came back in the wrong orientation the window was asked for a height taller than the screen, the platform kept its top on the display, and the panel ÃÂ¢ÃÂÃÂ centred inside a frame taller than the screen ÃÂ¢ÃÂÃÂ was drawn from the middle downwards with its last rows below the fold. The window is `MATCH_PARENT` in both axes again and left to the window manager, which is the only thing that knows the screen's real rect; every cap comes from the frame and the display area actually visible to it.

### Notes

- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.
- The reader's drawing path is now the same code as this app's manga sibling Nekoread (same `SubsamplingScaleImageView` artifact and commit), which is where the shape of this fix comes from.

## 0.10.9

Two reports, both fixed at the root: **a manga page that is drawn as a wreck**
(displaced bands of artwork, the same piece repeated at an offset, white seams,
the page running off both screen edges) and **player boxes whose content is cut
off and will not scroll, sideways or down**.

### Fixed

- **A page is drawn as GPU-legal SLICES, and that is what was breaking the reader's images.** The bytes were never the problem ÃÂ¢ÃÂÃÂ and that is why fetching them again, validating them harder and retrying ten times changed nothing. A drawn image is uploaded to the GPU as a texture, and a texture cannot be larger than the device's `GL_MAX_TEXTURE_SIZE`; an image bigger than that is not drawn by Skia, it is drawn as a **grid of tiles**, and that fallback mis-places the tiles' source rectangles on the drivers these phones have. The result is exactly the report: bands of the page displaced sideways, the same artwork repeated at a fixed offset, a white seam at every tile boundary, and the whole thing enlarged past both screen edges. 0.10.8's own change made it worse ÃÂ¢ÃÂÃÂ the loader started decoding pages up to 8K tall and handing them straight to the compositor, which is over the texture limit on most phones. A decoded page is now **cut into slices no taller than 2048px** (half the smallest maximum texture size any GLES2 device may report, so a slice is a legal texture everywhere) and the reader stacks them inside a box of the page's aspect ratio, so a strip still reads as one image ÃÂ¢ÃÂÃÂ edge to edge, uninterrupted, and cheaper to upload than the single huge one was. The paged modes that scale the whole page into the viewport ask for a decode that already fits the viewport, so they keep arriving as one piece.
- **Player boxes are the size of the box again, and they scroll in both directions.** The panel was being sized from the display's *portrait* metrics inside the landscape player: `windowSize()` fell back to the window metrics before the decor had been laid out, those answer in the display's natural orientation, and the cross-check with the configuration could only ever *shrink* an axis ÃÂ¢ÃÂÃÂ so the axes could not be put back the right way round. The panel came out a third of the screen wide (915px of 2460px), which is why the right-hand column of a long row was cut off with no way to reach it, and every height cap was measured against the wrong axis. Now the raw figure is turned to the orientation the configuration reports before anything is compared with it, so the width is real.
- **A long list can no longer end up with nothing to scroll.** The height cap used the dialog frame's own measured height as "the room", which is not the same as the room that is actually on screen: a window laid out taller than the display measures a room that runs off the bottom of it. The cap is now the smallest of the frame, the area of the display that is genuinely visible to this window, and the rotation-corrected window size ÃÂ¢ÃÂÃÂ and it is **always applied**. The old rule lifted the cap entirely whenever the rows were judged to fit, and if that judgement was wrong (a long list measured short) the scroll view was given no ceiling at all: it grew to the full height of its content, the panel grew with it past the bottom of the video, and because the view was then exactly as tall as what it held there was nothing left to scroll ÃÂ¢ÃÂÃÂ the last rows sat below the screen and no drag could bring them up. A `WRAP_CONTENT` scroll view with a ceiling shrinks onto short rows by itself, so nothing was ever gained by removing it.
- **A box's content can be dragged sideways when it does not fit.** The rows hang inside a horizontal scroll (which fills its viewport, so nothing changes when they fit) and the panel's curve-bend follows the drag instead of fighting it. Its scrollbar appears only when there is really something out there to reach, exactly as the vertical one now does ÃÂ¢ÃÂÃÂ both are driven by whether the view can actually scroll, rather than by a guess about the content's size. A row that scrolls sideways **on its own** ÃÂ¢ÃÂÃÂ the source chooser's engine chip strip ÃÂ¢ÃÂÃÂ is sized to the panel's inner width instead of being left to answer with the width of all its pills, so it scrolls inside the panel and never stretches the ordinary rows out past the glass.
- **A retry asks the CDN for a fresh copy.** From the second attempt on, a page request carries `Cache-Control: no-cache`: a retry means the body that came back was unusable, and the likeliest reason a later attempt gets the identical bad body is an edge that has it cached (a header, not a URL change, so signed links stay valid).
- **Pages that give up now say why in the app's log.** Every failed page records its reason and URL, and a page whose decode is taller than one drawn slice records its real decoded size and slice count ÃÂ¢ÃÂÃÂ the two facts a report about a broken page needs.

### Notes

- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.

## 0.10.8

The follow-up to 0.10.7, again straight from a batch of reports: **broken pages are re-fetched instead of shown**, **the reader's settings sheet can no longer slice its own last row**, **webtoon is the default reading mode**, **every manga page has a WebView button and says when a verification is probably in the way**, **scrolling a chapter is a blit instead of a decode**, **the reader has its own Enhance**, **the player's boxes stop cutting their edges in other languages**, **the subtitle search opens with the title in English and the episode**, and **"Downloads" fits in its own button**.

### Fixed

- **A page that arrives broken is now re-fetched rather than drawn.** 0.10.7 added structural checks (promised length, magic bytes, end-of-image marker), and pages still came out as artwork cut into displaced rectangles with blank gaps through it. Those bytes pass every one of those tests: the file is a *complete, correctly terminated* JPEG whose scan data is damaged, and a decoder handed it does not fail ÃÂ¢ÃÂÃÂ it returns a bitmap full of displaced blocks, so nothing ever retried. The load now ends with the only test no header can stand in for: the bytes are **decoded**, at the size the page will be drawn. A page that will not decode is a failed attempt, which is the existing retry ladder (ten attempts, short backoff), and a page that still will not decode shows the per-page **Retry** button. A page that reports itself ready but has no pixels (a file the system cleared, a decode that failed after the fact) asks for itself again exactly once, so the reader can never sit on a spinner for a page that will never appear.
- **The reader's settings sheet no longer cuts off its own last row.** The sheet's content did not scroll, so on a short screen the last group overflowed the sheet's edge ÃÂ¢ÃÂÃÂ and a half-drawn `Switch` sitting under another row's switch is what read as "an extra toggle near Keep screen on". Nothing was duplicated: the row below it was sliced. The content scrolls now, so every setting (including anything added later) is reachable on any screen.
- **The player's boxes stop cutting their edges when the app is in another language.** In Arabic (and any right-to-left language) the subtitle settings rows came up with their own buttons' leading edge sliced off, and the same shape of problem hit longer translated words at the other end. Both rows that pair a label with controls were rebuilt: the **label has a line of its own** and the controls share a full-width row below it, weighted so nothing can be wider than the panel. The caption-style sheet keeps a scrolling pill row ÃÂ¢ÃÂÃÂ but the row is pinned to LTR, because Android's horizontal scroller opens a mirrored layout scrolled to the far end, which is exactly how a row ends up showing its first pill cut in half.
- **"Load from internet" opens with the name the subtitle sites actually index.** The box sometimes opened empty (the title came from an item the intent did not carry) and, when it did fill, it filled with the *display* title ÃÂ¢ÃÂÃÂ which a TMDB language change had localised, so the sites matched nothing. The seed is now the item's **original/English** title (the same rule the cross-extension server search follows), with the **episode** appended for a series (`"Castle TV S01E01"`), falling back through the intent's title, the history title and the top bar's own text, so the box cannot open blank. The search still sends the structured season/episode beside the clean title, and the panel's window now resizes for the keyboard ÃÂ¢ÃÂÃÂ a field that exists behind the IME looks exactly like a field that is not there.
- **"Downloads" fits in its own button.** The My Stuff strip's labels were ellipsized ("DownloaÃÂ¢ÃÂÃÂ¦") and, on a narrow screen, sliced. Each label is now **measured and sized to fit** the room its icon leaves (the same trick the taskbar uses), and when even a readable size will not fit, the icon yields instead of the word.

### Changed

- **Webtoon is the default reading mode.** Manhwa and webtoon releases are what almost every installed manga extension carries, and a chapter of one is a single vertical strip: opening it one page at a time cut every page at the knee. Paged left-to-right and right-to-left are still one tap away in the reader's settings, and a stored choice still wins.
- **Multi-select in the provider pickers needs a 0.5s hold instead of 1.5s.** Still far longer than a tap, still cancelled by a drag, and ticking four extensions is now a gesture rather than a wait.

### Added

- **A WebView button on the manga detail page and in the reader.** The Manga tab's globe was per engine, which is the right place to fix a blocked catalog ÃÂ¢ÃÂÃÂ but a site can put its Cloudflare challenge in front of the **chapter list** or the **page list**, and then the page you are looking at is the one that comes back empty. Both screens now carry the button, and both re-ask the source the moment the verification view closes (the clearance is flushed to disk before it does).
- **A nudge when a list has not arrived in ten seconds.** A spinner on its own cannot say why nothing is coming, and the usual answer is a verification. Ten seconds in, a **small chip** appears for three seconds ÃÂ¢ÃÂÃÂ "Not loading? Tap to verify in the WebView" ÃÂ¢ÃÂÃÂ with its own ÃÂ¢ÃÂÃÂ, on the catalog, the chapter list and the reader. Tapping the chip opens the verification view directly; it re-arms only on the next real wait, so a slow-but-working site is never nagged.
- **The reader can Enhance the pages.** A switch in the reader's settings applies a mild colour matrix ÃÂ¢ÃÂÃÂ a little more saturation, a little more contrast, a lifted black ÃÂ¢ÃÂÃÂ **at draw time on the GPU**: no second decode, no extra memory, no frame cost, so it can stay on while scrolling. The scans most sites serve are washed out, and this is the honest version of fixing that.
- **Scrolling a chapter is a blit, not a decode.** The loader now decodes each page itself, **downsampled to the reader's own width** (and to 8K tall, because a 20,000px webtoon strip uploaded whole is where the dropped frames come from) and in RGB_565 ÃÂ¢ÃÂÃÂ half the bytes of ARGB, and a page needs no alpha. Decoded pages live in a **byte-budgeted cache** (a sixth of the heap, 48ÃÂ¢ÃÂÃÂ320MB) keyed by page, so a page that scrolls back into view draws from memory. The ten pages ahead and eight behind are decoded **eagerly** as their bytes land, the rest of the chapter is pulled to disk only, and the preload window is recomputed only when the reader has actually moved a page or two ÃÂ¢ÃÂÃÂ walking two hundred page entries on every frame of a fling was its own cost.

### Notes

- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.

## 0.10.7

A reading-and-fixing build, all of it from the same session of reports: **the reader's page bar finally goes where you tap it**, **a webtoon no longer stops at a chapter boundary**, **a page that arrives broken is re-fetched instead of drawn**, **a site you verified stays verified**, **"next chapter" steps to the next chapter instead of the next scanlation group's copy of the one you are on**, **the My Stuff switches can be switched back on**, and **the Search tab's provider list is a vertical, searchable picker instead of a scrolling row of chips**.

### Fixed

- **Tapping or dragging the reader's page bar lands on the page you aimed at.** Both gestures used to flash to the target page and then snap straight back to the page you started on. The cause was a feedback loop, not a gesture problem: the page bar moved the surface by setting the page, and the thing that carried the move out was an effect keyed on *the very page the surface reports* ÃÂ¢ÃÂÃÂ so as soon as the surface reported the move it had been asked to make, that effect restarted, cancelled the scroll it was in the middle of, and the surface fell back to where it had been. Dragging was worse, because every page the finger crossed started its own scroll and the scrolls cancelled each other, which is the bar "going back to the point where I started dragging". The reader now **speaks in requests**: the bar, the arrow buttons, a D-pad press, a chapter jump and a restored position all publish a request that a single collector (one per body, started once and never re-keyed) carries out through a conflated channel ÃÂ¢ÃÂÃÂ so nothing can cancel a move, and the surface's own position reports may only update the readout. A drag now crosses pages with the finger and stops where the finger stops.
- **A webtoon keeps scrolling from one chapter into the next.** In webtoon mode the reader held exactly one chapter, so the strip stopped dead at the last page of it. The strip is now a **run** of chapters: reaching the end fetches the next chapter and appends it, and scrolling above the top fetches the previous one and **prepends** it while holding the page under your eye exactly still, so reading up past chapter 3's first page shows chapter 2's last pages. A **chapter title card** is drawn where each chapter begins ÃÂ¢ÃÂÃÂ "when chapter 2 starts, it shows chapter 2" ÃÂ¢ÃÂÃÂ because a strip with no page breaks has no other way to tell you the chapter changed.
- **"Next chapter" loads the next chapter, not the next scanlation group's copy of the current one.** An aggregator lists one chapter once per group (the chapter list in the report had "Chapter 1" five times in a row), and the arrows walked that raw list ÃÂ¢ÃÂÃÂ so pressing next on Chapter 1 opened Chapter 1 again, from the group below it. The arrows now walk **one entry per chapter number**, and they prefer the release by the group you are already reading when there is one, so stepping forward keeps the translation you started. The chapter picker still lists every release, because choosing a different group for the chapter you are on is a real thing to want.
- **A page that arrives broken is re-fetched, not drawn.** Some pages appeared as artwork cut into rectangular slabs with black gaps through it. That is what a decoder does with a **truncated** body: nothing fails, so nothing retried, and Skia filled the missing blocks with black. Page images are no longer handed straight from the network to a decoder. Each one is fetched with the extension's own headers, checked against what the CDN promised (`Content-Length`), checked to be an image at all (magic bytes ÃÂ¢ÃÂÃÂ this is also what catches a hotlink refusal or a bot wall answering as a "200"), and checked to be **complete** (every image format says how it ends: a JPEG's `FF D9`, a PNG's `IEND`, a GIF's `0x3B`, WebP's own declared length). A page that fails any of those is fetched again, up to **ten attempts** with a short backoff ÃÂ¢ÃÂÃÂ and if all ten fail, that page alone shows a **Retry** button with the attempt count, so one bad page never costs you the chapter. Pages also no longer go through the poster loader's User-Agent/Referer rewriting, which was inventing browser headers for images that wanted the extension's own.
- **A site you verified stops asking you to verify it.** The clearance the verify WebView earns is a `cf_clearance`, and Cloudflare binds that cookie to the User-Agent it was minted for. The app was sending it under a *different* UA ÃÂ¢ÃÂÃÂ the extension client's own hard-coded Chrome string ÃÂ¢ÃÂÃÂ so the site threw the clearance away and challenged every request again, which is exactly "I verified it and it still says I need to verify". The extension client, the challenge solver's WebView and the verify WebView now all present the **same** User-Agent (Hikari's effective WebView UA), a request that carries a clearance is presented under that UA whatever the extension set, and the cookies are **flushed to disk** the moment a verification completes so they survive the process. Two fingerprints fighting over one cookie is also what used to make a verified site lapse back into challenging: every background solve overwrote the user's own clearance.
- **The My Stuff section switches can be switched back on.** Library/History/Downloads each have a switch, and the moment one was switched **off** its switch became dead ÃÂ¢ÃÂÃÂ the disabled rule was `on && count > 1`, which disables a section precisely when it is off, forever. It is now "disabled only while it is the last one ON", which is the case that must not be switchable.
- **Switching a section off hides it immediately.** The hidden section's pill used to stay in the strip until you tapped one of the others, so a section you had switched off was still there (and still drawing) until you navigated. Now the page moves to the first section still kept the moment the switch flips, so the pill and the page go together.

### Added

- **The Search tab's providers are a vertical picker, not a chip row.** With a few dozen extensions installed the horizontal chip row could not show them all ÃÂ¢ÃÂÃÂ a provider whose chip had scrolled off screen simply could not be picked. The tab now has one **scope button** ("All providers" / a name / "N sources") that opens the same picker Home's header uses: a full-height, scrollable list with its own **search box**, **category chips** (All, plus one per installed engine kind ÃÂ¢ÃÂÃÂ Hikari, CloudStream, IPTV, Aniyomi, Manga, ÃÂ¢ÃÂÃÂ¦ ÃÂ¢ÃÂÃÂ with personal catalogs listed under Collections), and **multi-select** (hold a row for a second, tick as many as you want, then Done). The separate "Filter providersÃÂ¢ÃÂÃÂ¦" field above the old chip row is gone, because the picker carries the search itself.
- **A whole chapter is preloaded around the reader.** The page loader keeps **ten pages ahead and eight behind** the page you are on, and then pulls the **rest of the chapter forward** in the background, so turning a page shows the next one instead of a spinner. It fetches four pages at a time so the CDN does not throttle the page you are actually looking at, and the preload is free to re-run on every page turn (a page already on disk or in flight is left alone).
- **A page's real shape is known before it is drawn.** The loader reads each page's pixel size out of the file header, so the webtoon strip and the paged fit are laid out at the right height from the first frame ÃÂ¢ÃÂÃÂ no more strip that shifts under your thumb as pages land.

### Notes

- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.

## 0.10.6

The player's panels stop cutting their own options off, and the manga half of the app gains the things a reader asks for first: **your tags are buttons**, **the reader has a chapter picker and a page bar you can aim at**, **a manga extension can open its own site to pass a Cloudflare check**, and **an engine's list can be searched** ÃÂ¢ÃÂÃÂ including a 1396-entry repo.

### Fixed

- **No player panel can cut off its own options any more ÃÂ¢ÃÂÃÂ in every Player UI (Default, Neon, Cinema, Minimal).** The download sheet showed one option and sliced the second at the panel's edge, and a long menu clipped its own text. The cause was sizing by **estimate**: every dialog opened at a guessed height (`~34dp` a row, plus a fixed guess for the message line), which is shorter than the rows really are ÃÂ¢ÃÂÃÂ so the sheet opened one row short, and the cap that was supposed to correct it only ever ran from a layout callback that a short dialog need not trigger. The panel's size is now measured, never guessed: it opens at the room the **window** has (which can be too tall, never too short), then `applyHeightCap` recomputes the cap from the height the dialog frame actually measured **and from what the content actually measures**, and ÃÂ¢ÃÂÃÂ the part that matters ÃÂ¢ÃÂÃÂ **when the rows fit, the cap is removed entirely**, so the panel is sized purely by its content and there is nothing left that could slice the last row off. A scrollbar is now drawn only when the list really does scroll (one beside a list that cannot scroll reads as a list with something hidden in it), the measurement runs once more in the window's own pre-draw pass so the first frame the user sees is already the right size, and the secondary line of a menu row may use **two** lines, so a long explanation ("Nothing applied ÃÂ¢ÃÂÃÂ the picture exactly as the server sent it") is read rather than ellipsised.
- **The manga reading history can be pruned.** There was no way to remove a single title from "Manga ÃÂ¢ÃÂÃÂ continue reading" and no way to clear the lot ÃÂ¢ÃÂÃÂ My Stuff ÃÂ¢ÃÂÃÂ History and the Manga tab both list it, and neither row had a control. Each card now carries a small **ÃÂ¢ÃÂÃÂ** over its cover (that title's reading position) and the section heading carries **Clear all** (every title's), on both screens. "Clear all" asks first ÃÂ¢ÃÂÃÂ it cannot be undone ÃÂ¢ÃÂÃÂ and it clears only the reading POSITIONS: the titles you follow and their chapter lists are kept.
- **A search that found a manga opened the wrong page.** A result from a manga engine opened the *video* detail page, which asks that engine for servers it cannot serve. Manga results now open the manga detail page ÃÂ¢ÃÂÃÂ which is also what makes the new tag search work end to end.

### Added

- **A manga's tags are buttons.** Tapping one offers **Search** (inside the engine that title came from) and **Global search** (every installed engine), because both are wanted and only the user knows which: the tag belongs to that site's vocabulary, while the same story is usually carried by several engines.
- **The reader has a chapter picker and a per-page bar.** A list button in the top bar opens the chapter list ÃÂ¢ÃÂÃÂ in reading order, scrolled to the chapter you are on, with a **search box** (a 300-chapter series is not navigated by pressing "next") ÃÂ¢ÃÂÃÂ and each row that is not the current one can be tapped to jump straight to it. The bottom bar is no longer a slider: it is **one dot per page** with the current one highlighted, and a **tap or a drag anywhere on it** lands on the exact page rather than on an interpolation of it ÃÂ¢ÃÂÃÂ with the chapter's own structure visible at a glance (short chapters read as a sparse row, long ones as a dense one).
- **A manga extension's page has a search box and a Verify-site button.** Opening an engine's Popular/Latest list gives you a search field that asks *that* engine (the one you are actually reading from) and a globe that opens the extension's own site in a browser so you can pass its Cloudflare check ÃÂ¢ÃÂÃÂ the WebView closes itself as soon as the clearance is in the jar, and the list reloads with it. Sites like ManhwaRead answer every request with a challenge until a browser has passed one, and there was previously no way to do that from a manga engine's own page; the empty state says which of the two problems you have and offers the same button. The Manga tab's engine cards carry the globe too.
- **An engine row opens the engine.** Tapping an extension's name on the Manga tab did nothing ÃÂ¢ÃÂÃÂ only the **Popular** / **Latest** pills were live. The whole row now opens that engine's Popular list.
- **Search inside an extension's list, and inside a repo's index.** A repo's extension list (Keiyoushi alone is **1396 entries**) now has a filter box above the list, pinned so it stays reachable however far you have scrolled, and the Manga tab's engine list gets one once enough engines are installed to make scrolling a chore. "Install all" is hidden while a filter is active: it installs the whole repo, and offering it under a narrowed list would install a thousand extensions to someone who typed a name.
- **A repo's listing says which extensions are manga and which are anime.** One index can hold both kinds ÃÂ¢ÃÂÃÂ the two ecosystems publish the same file format out of the same folders ÃÂ¢ÃÂÃÂ so a mixed repo is grouped under **Anime extensions** / **Manga extensions** headings with **All / Manga / Anime** filter chips. The kind comes from what the app has already installed where it can (the authoritative answer) and otherwise from the entry's own index format, which separates the two branches exactly: Mihon/keiyoushi publishes the modern shape (`resources.apkUrl`, a string `versionCode`, `extensionLib`) and Aniyomi the legacy one (`apk` file name, integer `code`). A heading sorts the list; it never hides an entry.
- **My Stuff's three sections have their own switches** (Settings ÃÂ¢ÃÂÃÂ Taskbar buttons ÃÂ¢ÃÂÃÂ My Stuff). Library, History and Downloads share one taskbar button and one strip; each can now be switched off, and the strip re-lays itself out so the ones that are left share the row ÃÂ¢ÃÂÃÂ no gap where the hidden one was, and no second row. One section always stays: the page would otherwise be empty, and a section that is switched off is still reachable from the rest of the app (History from the player's "Continue watching", Downloads from a download button, Library from the heart), the same rule a hidden tab obeys.

### Notes

- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.

## 0.10.5

Three reported installs that could not work, and they had three different causes. **The Keiyoushi repo showed "Outdated App" instead of its extensions** (its `index.min.json` is now a two-entry "install Mihon" placeholder ÃÂ¢ÃÂÃÂ the real list moved to `index.json`), **every manga extension install ended in "Download timed out"** (a repo published as `index.json` had its `apk` file names appended to the wrong folder, so the download was a 404 ÃÂ¢ÃÂÃÂ a failure that used to be reported as a timeout), and **an Aniyomi extension behind Cloudflare reported "HTTP error 403" on Home** while its neighbours worked (extensions get their HTTP client from the app, and that client never cleared a challenge ÃÂ¢ÃÂÃÂ AnimeOnline.Ninja's own source says "let CloudflareInterceptor solve it").

### Fixed

- **A repo listing is no longer "whatever `index.min.json` happens to say".** Keiyoushi turned that file into a two-entry stub ÃÂ¢ÃÂÃÂ literally named **"Outdated App"** and **"Update to Mihon 0.20.1+"** ÃÂ¢ÃÂÃÂ that older apps are expected to *display* rather than work around, so the Keiyoushi folder read like an app-version warning with nothing installable in it. The real catalogue (1396 extensions) is in the same folder's `index.json`. A Mihon/Aniyomi repo is now read from whichever of `index.json` / `index.min.json` / `repo.json` / `plugins.json` actually lists extensions (a `.pb` link is rewritten to its JSON sibling), a placeholder index and a file that is not an index at all are skipped instead of shown, and the entry format is read in **both** shapes the ecosystem publishes ÃÂ¢ÃÂÃÂ keiyoushi's modern one (`extensionList.extensions[]` with absolute `resources.apkUrl`/`iconUrl` links and a string `versionCode`) and Aniyomi's classic one (`pkg`/`apk`/`code`). Adding the same repo through its other spelling no longer makes a second folder, and **keiyoushi** / **manga** now work as short names in the Add-repo box.
- **"Download timed out ÃÂ¢ÃÂÃÂ check your connection" now means what it says.** An index entry's `apk` is a bare file name, so it has to be appended to the repo root as `<root>/apk/<name>` ÃÂ¢ÃÂÃÂ and the root was derived by stripping only `index.min.json` from the repo URL. A repo served as `index.json` therefore built `<root>/index.json/apk/<name>`, a URL that 404s in milliseconds while the listing itself kept working: every extension in the repo looked installable and every install "timed out". The repo root is now derived from any index file name, the download streams with a 60s per-read / 5-minute overall budget instead of a 30s read timeout, the raw-GitHub ÃÂ¢ÃÂÃÂ jsDelivr mirror pair is tried, and the bytes are checked for the `PK` zip signature before installing ÃÂ¢ÃÂÃÂ so a failure reports **what** failed (an HTTP 404 and where, a 403, a rate limit, a DNS failure, a file that is not an APK) instead of blaming the connection.
- **An extension behind Cloudflare now clears the challenge itself.** An extension's HTTP client is the app's (`NetworkHelper`), and Hikari's deliberately left out Aniyomi's Cloudflare interceptor ÃÂ¢ÃÂÃÂ so an extension whose site serves a managed challenge got its 403 back as-is ("Home failed: HTTP error 403") while unprotected extensions in the same repo loaded fine. The extension can do nothing about it on its own: AnimeOnline.Ninja's source asks for exactly this ("ÃÂ¢ÃÂÃÂ¦serve an identical managed challenge on every path, so keep each request single-hopped on ww3. and let CloudflareInterceptor solve it"). The extension client now attaches the shared WebView cookie jar's clearance to every request, and on a challenge (Cloudflare's own signature, a `cf-mitigated` header, or the "One moment, please" / `wsidchk` interstitial those DooPlay sites serve) loads the page in an **offscreen WebView with the request's own User-Agent** ÃÂ¢ÃÂÃÂ a `cf_clearance` is minted for the UA that earned it ÃÂ¢ÃÂÃÂ and retries once with the cookie. Nothing appears on screen, one solve per host serves every parallel request, and images are never solved (a challenge on a cover is a dead end; they get through on the document's clearance). If even that fails, the host is recorded so Home can say the extension needs a verification and offer a **Verify site** button right there next to **Retry**.
- **Extensions that link against Aniyomi's JavaScript engine work.** Aniyomi bundles `app.cash.quickjs`, and extensions call it directly ÃÂ¢ÃÂÃÂ AnimeOnline.Ninja's `VrfInterceptor` runs `QuickJs.create().use { it.evaluate("$west + $east") }` to compute that site's `wsidchk` token, and it is the standard tool for the "compute the token the page's own script would have computed" kind of wall. Hikari ships the same engine under its own package but not that name, so such an extension died with `NoClassDefFoundError: app.cash.quickjs.QuickJs` ÃÂ¢ÃÂÃÂ on a page whose challenge needs that computation, showing up as a 403. `app.cash.quickjs.QuickJs` is now bridged to the engine the Nuvio and SkyStream runtimes already use: no second native library, and the extension's own solves run.
- **The extension client's User-Agent is a current browser.** Cloudflare's managed challenge treats a stale browser version as a bot signal, and a `cf_clearance` is bound to the UA it was minted for ÃÂ¢ÃÂÃÂ so the extension client's default UA is now a recent Chrome-on-Android, the same one the challenge solve presents.

### Notes

- A repo whose index is only served as protobuf (`index.pb`) is read from its JSON sibling; the binary format itself is not parsed.
- Nothing was published to the main release: this build is on the **continuous** release, like every push to `main`.

## 0.10.4

The taskbar loses two buttons and gains a reader. **Library, History and Downloads are now one button ÃÂ¢ÃÂÃÂ "My Stuff"** ÃÂ¢ÃÂÃÂ with a three-way strip at the top of the page, and the room that frees up is spent on a **Manga tab**: Tachiyomi/Mihon extensions (Keiyoushi and its mirrors) install through the same Extensions screen as every other engine, each title opens a detail page with its chapter list and a follow button, and the chapters open in a reader with **paged left-to-right, paged right-to-left and webtoon** modes.

### Added

- **Manga, end to end.** A manga engine is installed exactly like an Aniyomi extension ÃÂ¢ÃÂÃÂ the two are the same file format listed by the same `index.min.json`, so the Keiyoushi repo is added through the existing **Add Aniyomi repo** box and its extensions install through the same buttons. What is new is everything after that: a **Manga** tab (Continue reading ÃÂÃÂ· your library ÃÂÃÂ· one card per engine with its **Popular** and **Latest** lists ÃÂÃÂ· a search box that asks every installed engine at once), a detail page per title (cover, description, genres, **Follow**, and the full chapter list with the chapter you are on marked), and a reader.
- **The reader.** Paged **left-to-right** (comics, manhwa), paged **right-to-left** (Japanese manga ÃÂ¢ÃÂÃÂ including the arrow keys and tap zones being mirrored with it), or **webtoon**, one continuous vertical strip for releases drawn with no page gaps. Three fits (**fit width** and scroll a tall page, **fit height** for a spread, **fit the screen**), three backdrops (black / dark grey / white), keep-the-screen-awake (on by default) and an optional floating page number. Tap the middle of the page for the controls ÃÂ¢ÃÂÃÂ slider, `12 / 40`, previous/next chapter ÃÂ¢ÃÂÃÂ tap a side to turn the page, and on a television the D-pad does the same (ÃÂ¢ÃÂÃÂ ÃÂ¢ÃÂÃÂ¶ turn, OK hides the bars). Reading position is saved as you go, so the detail page, the Manga tab and My Stuff all resume on the exact page.
- **A manga engine's own request headers are replayed for its page images.** Manga CDNs routinely answer a hotlink with a 403; the extension's User-Agent/Referer/cookies now travel with every page request, so the reader shows the same images the site does.
- **"My Stuff" ÃÂ¢ÃÂÃÂ one taskbar button for Library, History and Downloads.** They are all *your* things rather than "find something to watch", and three buttons for them left the bar with no room for a reader. The three are a small equal-width pill strip at the top of the page (the Nekoread History|Updates idiom), and **each keeps its own route** ÃÂ¢ÃÂÃÂ every existing link to History or Downloads, from an empty state's "Browse" to a Continue-watching "See all", still lands on the right section. Hiding one of them in Settings ÃÂ¢ÃÂÃÂ Taskbar buttons hides the button, as before.
- **Manga in the places you already look.** Followed titles appear as a shelf in **My Stuff ÃÂ¢ÃÂÃÂ Library**, and what you were reading appears at the top of **My Stuff ÃÂ¢ÃÂÃÂ History**, both drawing nothing at all when there is no manga.

### Changed

- **The Manga tab is off by default.** Like IPTV, it has its own switch in **Settings ÃÂ¢ÃÂÃÂ Taskbar buttons ÃÂ¢ÃÂÃÂ Manga** ("Off by default ÃÂ¢ÃÂÃÂ switch on to read comics"): an install with no manga engine has no use for it, and a button costs every install room. The switch never counts towards the "you cannot hide the last tab" rule, exactly like IPTV's.
- **Home never shows a manga engine's rows.** A manga engine has its own tab and its own detail page; a manga row on Home would open the video detail screen, which has nothing to play. Manga engines are also left out of the video cross-extension server search for the same reason.
- **A manga repo is browsed in Extensions like any other.** Manga extensions list under the same repo group as Aniyomi's (one index format, one parser), install through the same format-aware path ÃÂ¢ÃÂÃÂ the APK's own manifest decides which engine loads it ÃÂ¢ÃÂÃÂ and uninstall through it too, removing the extension file only once nothing references it.

### Notes

- Chapter **downloads** and a manga source's own **settings screen** are not part of this release: the reader streams pages and caches them in memory/Coil's disk cache only. A source that publishes a preferences screen (`ConfigurableSource`) is loaded but its settings page is not surfaced yet.

## 0.10.3

Returning to Home can no longer draw a *different* provider's catalogs than the one you picked: your pick is read back from the store before anything is allowed to load, and a feed load that started under an older pick can never paint its rows over a newer one.

### Fixed

- **Home showed every provider's catalogs again after coming back from the player.** Reproduced from the report "I pick 1Shows, play a movie, load a subtitle from the internet, close the player and come back, and it is showing all providers again instead of 1Shows" ÃÂ¢ÃÂÃÂ with the floating pill still reading **1Shows** while the shelves on screen were MovieBox's, which is what made this look like a lost pick when the pick was never lost at all. Closing the player can leave Android to recreate the activity (it does whenever the process was trimmed in the background), and the new Home screen built a fresh view model: its coroutine that watches the installed extensions ran before the coroutine that reads the saved pick back out of the store, saw a still-empty selection, and started an **all-providers** load. That load's rows then landed on screen ÃÂ¢ÃÂÃÂ over the picked provider's own feed ÃÂ¢ÃÂÃÂ while the pill (which reads the pick, not the rows) kept saying 1Shows. The pick is now read *first* and every other load waits for it; a load that is superseded by a newer one discards its rows instead of painting them (both cases are logged: "load superseded before it started" / "pick=ÃÂ¢ÃÂÃÂ¦ superseded by a newer load"); and an installed-extension list that has not been built yet (the first seconds of a process) is no longer mistaken for "this extension was uninstalled", which could have forgotten a pick outright.
- **Coming back from the player paints your pick instantly again.** The last feed of every pick is now remembered for the whole app session rather than inside the Home view model, so the activity recreation above cannot empty it ÃÂ¢ÃÂÃÂ Home returns to the picked provider's rows from the cache instead of a spinner and a full re-fetch of catalogs you were already looking at.

## 0.10.2

Search gets the year filter it should always have had ÃÂ¢ÃÂÃÂ a scrollable, multi-select strip you pick **before** searching ÃÂ¢ÃÂÃÂ an IPTV channel is now searched only inside its own playlist, the provider pill and the Home feed can no longer disagree about what is on screen, and the subtitle search box is always pre-filled with the title.

### Added

- **Pick the years to search, before the search.** The Search screen's year control is now a slim, horizontally scrolling strip of every year (this year back to 1950) with **multi-select**: tap 2001, 2002 and 2004 and the grid keeps only titles released in those three years, alongside the existing **Both / Movies / Series** chips. The old control was a dropdown that listed only the years the results so far happened to carry, so a year could not be chosen until a title from it had already been found ÃÂ¢ÃÂÃÂ the filter was picked after the fact instead of before the search. It is a short, thin box on purpose: a year is four digits and needs no more height than a chip row.
- **The year filter says what it dropped.** A result whose source never said when it came out cannot be shown as a 2023 title, so it is hidden while any year is selected ÃÂ¢ÃÂÃÂ and the count line says how many ("ÃÂ¢ÃÂÃÂ¦have no year, so they are hidden") instead of the grid quietly disagreeing with its own total.

### Fixed

- **A provider pick can no longer show every provider's catalogs.** Home enforces the promise the floating pill makes: a pick of exactly ONE extension draws that extension's catalog rows and nothing else ÃÂ¢ÃÂÃÂ rows that are not its own are dropped, an empty feed for a pick falls back to that pick's own cached feed (never to whatever was on screen before), and each load is logged with the pick it ran for, the rows it produced and which providers they came from (Settings ÃÂ¢ÃÂÃÂ Logs). This is the reported "no matter what provider I am selecting, it loads all providers' catalogs".
- **An IPTV channel is searched only in its own playlist.** A live channel exists in exactly one place, so an IPTV item now behaves like a repo that keeps its catalogue to itself (the rule a marked exception repo already got): the origin playlist is the only source asked ÃÂ¢ÃÂÃÂ no sweep of the installed extensions, no borrowed episode list, no automatic subtitle search ÃÂ¢ÃÂÃÂ and the loading line says "Searching this playlist for serversÃÂ¢ÃÂÃÂ¦" instead of counting extensions. Reported as "any IPTV link only search its own links, not every other provider's".
- **The subtitle search box always shows the title.** The box was pre-filled from the player's own item, which only exists when the launch intent carries a media id ÃÂ¢ÃÂÃÂ so a live channel, or any stream opened without one, opened the panel with an EMPTY bar (the reported "it doesn't even show the name of the series or movie"). It now falls back to the title the player was opened with, and the automatic subtitle pass runs for those titles too (built from the same intent).
- **Subtitle search results that could never download are gone.** Every subtitle site behind "Load from internet" was checked live end to end ÃÂ¢ÃÂÃÂ search response, parsed rows AND a real download of the file URL a row carries. Subscene's downloads now use its own `/download/<id>` route (a URL built from the id alone on the file host answered HTTP 404), and YIFYSubtitles was dropped because its files sit behind a Cloudflare challenge while its pages do not, so its rows could only ever fail after a tap.
- **A subtitle search asks for the original title when the box is untouched.** A TMDB display title can be localised ("Vengadores: Endgame") while every subtitle site indexes the original release name, so an untouched box now searches `originalTitle` ÃÂ¢ÃÂÃÂ retyping the box overrides that, and a numeric id is only handed to TMDB when the item really came from TMDB (an extension's numeric id is the SITE's id, and asking TMDB for it resolves a different film).

## 0.10.1

"Load from internet" now searches **five subtitle sites of its own** ÃÂ¢ÃÂÃÂ no addon installed and no account needed ÃÂ¢ÃÂÃÂ the TV layout switches performance mode on by itself, and two reported regressions are fixed: an empty Home on "All providers", and a "Show all" page that opened on "Nothing here right now" for every row of a personal catalog.

### Added

- **Five subtitle sites, built in.** The player's **Load from internet** panel could only ask the Stremio subtitle addons you had installed, so an install with none was told "No subtitle addon is installed" and had no way to get a subtitle at all ÃÂ¢ÃÂÃÂ and an install WITH one got "No subtitles found" for every title whose IMDb id could not be resolved (those addons answer an empty list, with HTTP 200, to anything but a `ttÃÂ¢ÃÂÃÂ¦` id). Five sites are now asked directly, in parallel, each with its own timeout:

  - **OpenSubtitles** ÃÂ¢ÃÂÃÂ the catalogue behind its public mirror: a track per language with its own download URL, one request.
  - **OpenSubtitles search** ÃÂ¢ÃÂÃÂ opensubtitles.org's own search API, which is the one that answers by **name** as well as by id, and reports each track's download count and rating.
  - **SubDL** ÃÂ¢ÃÂÃÂ 35 languages, every release as a .zip.
  - **SubtitleCat** ÃÂ¢ÃÂÃÂ the aggregator, as a plain .srt per language.
  - **Subscene** ÃÂ¢ÃÂÃÂ the community library, one .zip per subtitle.

  The results list reads like the players people are used to: **language ÃÂÃÂ· site ÃÂÃÂ· release ÃÂÃÂ· format**, sorted with your own language first and then English, so picking a subtitle is picking a language rather than guessing at a rip name. Nothing is downloaded until a row is tapped, and a site that is down (or blocked) costs nothing but its own line going missing.
- **Find subtitles automatically** (Subtitles panel, off by default). With it on, a video that starts with no subtitle of its own ÃÂ¢ÃÂÃÂ and with no subtitle addon installed at all ÃÂ¢ÃÂÃÂ gets a track in your language, looked up on those sites as soon as playback begins, instead of the user having to open the panel every time.
- The "no subtitles found" line now says **which sources answered and with how many**, which sources stayed silent, and which ids were asked with ÃÂ¢ÃÂÃÂ the difference between "this title has none" and "the lookup could not place this title".

### Fixed

- **Home on "All providers" showed nothing.** The all-providers feed asked for the rows of *no* provider, so the whole page fell through to its empty state ("No content yet") for anyone browsing All. Home on All is back to stacking every installed extension's home page, exactly as before; a pick made only of personal catalogs still shows just those catalogs' folder tiles.
- **"Show all" on a row inside a personal catalog opened an empty page.** The button handed the extension the personal catalog's internal source key ("prov|cs3|movie|trending") instead of the catalog's own id, so the extension answered nothing and the page said "Nothing here right now ÃÂ¢ÃÂÃÂ the site may be blocking or down." It now opens the real catalog, with the extension's own type, and pages through it.
- **Performance mode follows the TV layout.** A television gets the lighter visuals the moment the app starts, and switching **Settings ÃÂ¢ÃÂÃÂ TV & Remote ÃÂ¢ÃÂÃÂ Layout** to the TV layout turns them on immediately (a phone whose user switches the layout on gets them too). Working the switch yourself makes it your choice from then on ÃÂ¢ÃÂÃÂ it is never overridden again.
- **A subtitle site is only listed if its files can actually be downloaded.** Every endpoint behind the panel was checked live ÃÂ¢ÃÂÃÂ the search response *and* a real download of the file URL a row carries ÃÂ¢ÃÂÃÂ and one candidate (YIFYSubtitles) was dropped because its files sit behind a Cloudflare challenge while its pages do not: its rows would have shown up and then failed on every tap. The search, the parsed rows and the downloads of the five that remain were all verified against the live sites.

## 0.10.0

The personal catalog creator now has the whole set of collection settings the reference client has (minus the account/Trakt half, which needs engines Hikari does not have), a personal catalog can be pinned onto Home so its folders are there without picking anything, and a batch of reported player, subtitle and layout defects are fixed.

### Added

- **Pin a personal catalog to Home.** A collection's editor has a **Pin to top of Home** switch. Pinned, its folder tiles are drawn on Home even while Home is on "All providers" ÃÂ¢ÃÂÃÂ no need to pick it from the source list ÃÂ¢ÃÂÃÂ which is what makes a personal catalog behave like a shelf you own instead of something you have to remember to select. The collections list shows a pin beside the name.
- **Collections and folders are reorderable.** Every collection row in the creator has the same up/down pair the folders inside it have, and the order is what Home draws (and what a shared JSON carries).
- **Folders as tabs.** A collection can be browsed as **Rows** (one shelf per folder, as before) or as a **Tabs** strip: one tab per folder and, if you leave it on, an extra **All** tab holding every folder's catalogs. Each tab's body is exactly the folder's own page, so "Show all", imported title lists and a failing source behave the same either way. The setting lives in the collection editor.
- **Folder hero art and a hidden name.** A folder can carry its own **wide backdrop** and a **title logo** (a transparent wordmark drawn on its page header in place of the name), and it can **hide its tile's name** ÃÂ¢ÃÂÃÂ the artwork says what it is.
- **"Always animate" for animated covers, with a per-device override.** An animated (GIF) folder cover plays while its tile is focused by default; the folder's own switch keeps it animating always, and **Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Animate covers** is the device-level override ÃÂ¢ÃÂÃÂ off draws the first frame, which is what a TV stick wants from a file a phone is happy with.
- **Copy your collections out as JSON.** The clipboard button in the creator's header writes every collection ÃÂ¢ÃÂÃÂ covers, tile shapes, hidden names, pin-to-top, the view mode and every discover filter ÃÂ¢ÃÂÃÂ as the same JSON the importer reads, so a personal catalog can move to another install, go to a friend, or be kept before a reinstall.
- **The full custom-source filter set.** A **Custom** TMDB source has an **Advanced filters** section: genres (TMDB's `,`/`|` id syntax), excluded genres, a release-date window, a rating window, a minimum vote count, original language, origin country, keywords and excluded keywords, companies, networks, a streaming-provider pair and a watch region. Blank fields send no parameter at all, so an untouched section changes nothing.
- **Imported files carry all of that too.** The importer now reads pin-to-top, the view mode, the "All" tab, a collection's backdrop and a folder's hide-title / GIF / hero settings, maps **LIST** and **DIRECTOR** sources (both engines already existed ÃÂ¢ÃÂÃÂ the importer used to drop them), and passes the whole `filters` block through to TMDB, so a file produces the same rows here as in the app it came from. The import preview warns when a collection's sources are all catalogs you do not have installed (or Trakt lists), before you import it.
- **IPTV's + button adds a playlist where you are.** The IPTV tab's plus opens the add-playlist dialog itself ÃÂ¢ÃÂÃÂ paste an M3U/M3U8/Xtream link, or pick a file ÃÂ¢ÃÂÃÂ instead of sending you to Extensions, and the empty state offers the same button.

### Fixed

- **"Load from internet" finds subtitles for every title, not none.** OpenSubtitles v3 declares `idPrefixes: ["tt"]` and answers an EMPTY list with HTTP 200 to a `tmdb:` id or to a bare name (verified against the live service), so when the title could not be resolved to an IMDb id EVERY film came back with "no subtitles found". The lookup now falls back to IMDb's own suggestion endpoint (no key needed) for the `tt` id before giving up, the resolution walk is allowed to finish (it used to be cut off at 8 seconds, mid-walk, leaving only a `tmdb:` id in hand), and the "nothing found" line now says which ids were tried and what each addon answered ÃÂ¢ÃÂÃÂ so a failure is readable from the screen instead of being a dead end.
- **The subtitle box ÃÂ¢ÃÂÃÂ and every other player panel ÃÂ¢ÃÂÃÂ is no longer cut off.** The panel's WIDTH was being capped by the window's HEIGHT, and in the landscape player the height is a third of the width, so every panel was clamped to roughly the screen's height and the right-hand column of each row (the **Change** pill, the **AÃÂ¢ÃÂÃÂ/A+** steppers, **+0.5s**) sat past the edge with no way to reach it. The width cap is gone (the height is capped where it belongs ÃÂ¢ÃÂÃÂ the list itself, against the room the dialog really has), and the subtitle settings rows now put their controls in a horizontal scroller with a weighted label, so nothing can be sliced off in any of the four player skins.
- **A production company's logo no longer blanks out when you scroll past it.** The logos row is a lazy row, so scrolling a logo off-screen disposed its cell and dropped its bitmap ÃÂ¢ÃÂÃÂ coming back showed the initials for a moment while the same image was fetched again. Decoded logos are now kept for the session, so a studio's logo is instant the second time (and on the next title that lists it).
- **The TV & Remote "Layout" explanation is no longer clipped.** That paragraph was the card's last child with only a top inset, so it sat against the glass's edge and its last line ran under the rounded bottom corner. It now gets the same 16dp inset the card's rows use, plus a bottom one.
- **The player's panel rows keep their own width as well.** The subtitle settings label can wrap to two lines and the controls scroll, so a long caption-style summary can never push a button off the panel.

Hikari now runs on televisions as well as phones ÃÂ¢ÃÂÃÂ the same APK, whichever device you install it on.

### Added

- **Filter the search results without searching again.** The search screen now has a second chip row under the provider chips: **Both / Movies / Series**, and a **year** chip that opens a scrollable list of the years the results in front of you actually carry. Picking one narrows the grid on the spot ÃÂ¢ÃÂÃÂ the sweep is never re-run, so "search moana, choose the year, keep only the film" is a tap rather than another search. A result whose provider never said *what* it is or *when* is kept, and counted in the "Showing 12 of 240" line, because whole extensions label nothing: hiding all of them would turn a filter into an empty screen that reads as a broken search.
- **Android TV, Google TV and Fire TV support.** The APK is universal: install it on a phone and it is the phone app you already know; install the *same file* on a television and it comes up as a television app ÃÂ¢ÃÂÃÂ a navigation rail down the left instead of the taskbar, bigger posters, everything padded in from the screen edges, and a focus ring so you can always see what the remote's OK button is about to press. Nothing about the phone interface changes.
- **The remote does everything it should in the player.** Up/Down/OK bring the controls up, Left/Right seek 10 seconds (hold to scrub), the remote's Rewind/Fast-forward buttons seek 30 seconds, Play/Pause works at any time, and Back closes the controls before it leaves the player. With the controls up, the arrows move between the buttons as they should.
- **A TV & Remote settings folder**: the layout (Automatic, or forced TV/phone for a box that reports itself wrongly), **screen edges** ÃÂ¢ÃÂÃÂ the safe area, because televisions crop a few percent off the picture, which is how a back button ends up half off the side of a Fire TV ÃÂ¢ÃÂÃÂ **performance mode** (plain posters instead of the animated treatments, for the weaker sticks), and a written guide to what each remote button does.
- **A television launcher entry** with a proper TV banner, so Hikari appears on an Android TV / Fire TV home screen like a native app. Choosing a different phone icon never affects it.
- **Import a whole personal catalog from a file.** The clipboard button on the Personal Catalog creator (and the **Import collections (JSON)** card beside "New collection") takes the JSON file another client exports ÃÂ¢ÃÂÃÂ six collections of folders and catalogs is one paste ÃÂ¢ÃÂÃÂ and creates it as it stands: every collection, every folder with its own cover picture, and every catalog already pointing at the right thing. A folder that names a TMDB network, studio, collection or discovery query becomes a TMDB catalog; a folder that names an extension's catalog is matched against the extensions you have installed. The file's own cover images are used as the folder art, so a collection of Netflix / Prime Video / Disney+ folders looks exactly like the file it came from.
- **The Personal Catalog creator shows the folders themselves.** Under each collection's card is now a row of its folder tiles ÃÂ¢ÃÂÃÂ wide, square or poster, wearing the logo or picture the folder was given ÃÂ¢ÃÂÃÂ so you can see and open a folder without stepping into the collection first.
- **The interface is now fully translated in all 20 languages.** Every remaining label, button, hint, dialog and message was missing from the dictionaries (~9,500 entries added), covering the player and its panels, the settings screens, the collections and personal catalog screens, the extensions screen and the browser ÃÂ¢ÃÂÃÂ plus the genre and credit tags that come from extensions.
- **A title's production companies, and everything they made.** The detail page now shows the studios and networks behind a film or series as their logos, and tapping one opens that company's whole catalogue ÃÂ¢ÃÂÃÂ its films *and* its series, in one grid (TMDB answers the two from different endpoints, so they are merged). It is the "tap a production and see all of its work" flow, with the real TMDB ids behind it, so it works for a company no extension has ever heard of.
- **A franchise row.** A film that belongs to a collection (TMDB's `belongs_to_collection`) gets that collection as its own row on the detail page ÃÂ¢ÃÂÃÂ "Shrek Collection", "The Dark Knight Collection" ÃÂ¢ÃÂÃÂ with the other parts in release order, directly above Related/Similar.
- **The full release date** in the details block, printed in the language the app is using, instead of only the year.
- **Subtitle addons are asked for subtitles, not for catalogs.** Adding a Stremio addon whose manifest is `resources: ["subtitles"]` with no catalogs ÃÂ¢ÃÂÃÂ OpenSubtitles v3 (`opensubtitles-v3.strem.io`) and the official SubDL addon (`api3.subdl.com`) are the two everyone meets ÃÂ¢ÃÂÃÂ used to look broken. It was given TMDB's rows to browse (the fallback that exists for stream-only addons) and then answered no servers for anything, so it read as a useless repo. Those addons are now recognised for what they are: nothing is added to Home, and the player asks them for the title's subtitle tracks and lists them in the subtitle menu beside the server's own. Each is asked with the id it actually accepts (OpenSubtitles v3 only answers IMDb ids; SubDL is happiest with `tmdb:`), for the right type segment, with the `:season:episode` suffix for an episode, so a film and an episode both come back with real tracks. The tracks are capped, and ordered the app's own language first and then English. Each row now also carries the name of the addon that found it, and the cap is high enough for the addons to answer in every language they have instead of only the first few.
- **An IPTV tab on the taskbar ÃÂ¢ÃÂÃÂ off until you switch it on.** Your playlists have their own tab now, next to Downloads, and it stays hidden until you ask for it: **Settings ÃÂ¢ÃÂÃÂ Taskbar** has the IPTV switch beside the other buttons, and it is off by default, so nothing about the taskbar changes for anyone who does not use IPTV. Switch it on and every playlist you added appears there as its own tile.
- **IPTV browses like a catalog.** Each playlist's tile opens its own screen, where its groups are laid out as folder tiles ÃÂ¢ÃÂÃÂ **wide**, **square** or **poster**, cycled from the button in the header and remembered ÃÂ¢ÃÂÃÂ with the channel count on each and the group's own logo where the playlist provides one. Tapping a group opens its channels as a grid. Live channels are marked **LIVE**, a channel with no logo of its own gets a tile drawn from its name and group, and playlists are read in the background a few at a time so a panel with a hundred groups does not freeze the screen.
- **Several providers at once on Home.** Press and hold a provider in the "Choose an extension" picker for a second and a half and the picker becomes a multi-select: hold or tap as many providers as you like, then press **Done** in the picker's own header to save them all. Home then shows one catalog after another from every provider you selected, and a single tap switches back to the ordinary one-provider behaviour. The picker's header keeps the count of what is selected, so a long list never leaves you guessing.
- **A personal catalog on Home shows its folders, not its contents.** Selecting a personal catalog used to pour every catalog inside every one of its folders onto Home at once ÃÂ¢ÃÂÃÂ the folders (animation, anime, Netflix, AmazonÃÂ¢ÃÂÃÂ¦) disappeared and hundreds of rows arrived in their place. Selecting one now shows the folders themselves, exactly as the Personal Catalog creator does, and tapping a folder opens just that folder's catalogs. **Show all** opens the whole flat grid when that is what you want.
- **The subtitle appearance and timing controls have their own panel.** Caption style, text size, sync and position used to be the last four rows of the subtitle sheet ÃÂ¢ÃÂÃÂ which put them below the track list, and a film whose subtitle addons answer in twenty languages puts thirty-odd tracks there, so changing the caption style meant scrolling the whole panel to the bottom. They are a sheet of their own now (**Subtitle settings**), one tap away from a **gear** in the subtitle sheet's header or from its own row near the top, and the sheet itself is just the track list.
- **Load subtitles from the internet without leaving the player.** **Load from internet**, under the subtitle sheet's track list, opens a panel pre-filled with the title you are watching: press Search and every installed subtitle addon is asked again ÃÂ¢ÃÂÃÂ by the name you typed, which is what fixes the case where the release's own name is not something the database knows. The results list every language found, says which addon each came from, and one tap downloads it, checks it, and starts showing it, with the same sync offset, size and style already in force. On an episode it searches that episode.

### Fixed

- **Aniyomi extensions can load again.** The container every extension resolves its dependencies out of (`Injekt`) was being filled with the library's own *reified* type references ÃÂ¢ÃÂÃÂ `fullType<T>()`, an anonymous subclass that carries the type argument ÃÂ¢ÃÂÃÂ and the release build's shrinker rewrites those subclasses away, so the constructor threw `IllegalArgumentException: Internal error: TypeReference constructed without actual type information` on the very FIRST registration. That throw aborted the whole registration block, so the container stayed empty and every extension then failed with `No registered instance or factory for type class android.app.Application` ÃÂ¢ÃÂÃÂ the reported "Aniyomi still has an error and does not install". Each type is now registered through a reference that states its `Class` outright (nothing an optimizer can break), and each registration is allowed to fail on its own with the reason written to the log, instead of the first failure taking the other five down with it.
- **Importing a collections JSON finishes ÃÂ¢ÃÂÃÂ and imports.** An import whose file names an addon you do not have (the common case: a shared file names its author's addons) used to walk every installed extension ÃÂ¢ÃÂÃÂ 200 to 400 of them ÃÂ¢ÃÂÃÂ asking each to enumerate its catalogs with a 12-second cap on each, so the Import button span for minutes and the whole app went unresponsive behind the sheet. An import now asks ONLY the extensions that actually look like the addon the file names (whose name or address contains the addon's own last segment), makes at most a few cheap guesses when nothing does, and gives the whole matching phase one hard deadline; anything it cannot match inside that is dropped and *counted* in the summary, which says so instead of hanging. The file in the report ÃÂ¢ÃÂÃÂ six collections, 50 folders, ~200 sources of which ten name an addon ÃÂ¢ÃÂÃÂ now imports in seconds with every TMDB and trakt folder intact.
- **A title opened in another language finds all of its servers, trailers and episodes.** With the interface in Arabic (or any language), a film opened from an Arabic-named extension came back with one trailer and only the Nuvio servers, while the same film opened in English had a dozen trailers and servers from everywhere. Two causes, both fixed. *Trailers*: TMDB's video list is answered in the language you ask in and only contains videos TAGGED with it, so `language=ar` returns the one Arabic trailer and stops ÃÂ¢ÃÂÃÂ the query now asks for the app's language first, then English, then untagged videos, exactly the shape TMDB's own site uses, so the localized trailer still leads the row and the English ones fill it. *Servers*: the page keeps showing the name you opened it with, but the name every provider is SEARCHED with is the title's original, English one ÃÂ¢ÃÂÃÂ for a TMDB row that name comes from TMDB, and for an extension row (which has no such thing) the item's own name is translated once, cached, and used for the search. "ÃÂÃÂÃÂÃÂÃÂÃÂ ÃÂÃÂÃÂÃÂÃÂÃÂ§ÃÂÃÂÃÂÃÂ§" was being handed to 400 extensions that none of them index, which is exactly why only the engines that resolve by TMDB id answered. The lookup is bounded (2.5 s, and skipped entirely for a name that is already Latin) and never changes what is on screen.
- **The accent, theme, scale and font you chose are on screen from the first frame.** All of those preferences were read asynchronously (DataStore) while the interface was seeded with a stock default, so coming back from the player painted the default gold accent and dark theme for a frame or two before the real values arrived ÃÂ¢ÃÂÃÂ the reported "the accent I picked resets to the default and then changes back ÃÂ¢ÃÂÃÂ it lags". Each one is now mirrored into plain preferences that the activity can read synchronously while it is being created (which the player already did for its own accent), so the first frame after a return is already the chosen colour, theme, scale and font.
- **No crash when a panel opens in portrait.** Opening a subtitles, source or audio panel while the phone was upright could take the whole player down with `Cannot coerce value to an empty range: maximum 256 is less than minimum 272` ÃÂ¢ÃÂÃÂ the panel's height floor was allowed to outgrow its ceiling on a phone-sized window. The floor now always yields to the ceiling.
- **The glass panel can no longer be wider than the screen.** In portrait the panel's width was measured against the window's *height*, so it came out twice as wide as the phone, with the right-hand column of every row (the **Change** button, the sync ÃÂÃÂ±0.5s, the **A+**) sliced off the edge and no way to reach it ÃÂ¢ÃÂÃÂ a vertical list does not scroll sideways. The width is now measured against the window's own width, and re-measured if the window changes (rotation, split screen) while the panel is open, so the panel always floats with both rounded sides on screen.
- **No crash on a device without a WebView.** Plenty of cheap television boxes ship without one, and opening any web page (a title's site, a Cloudflare check, a link) used to crash the app; it now says so and closes the page instead.
- **The last servers in the list can be reached.** The services panel sized itself from the window rather than from the room the dialog actually had, so on some screens and aspect ratios it came out taller than the space it was given: the window is centred, so the extra height went off both ends and the bottom rows ÃÂ¢ÃÂÃÂ the last one or two servers ÃÂ¢ÃÂÃÂ sat outside the screen where no amount of scrolling could bring them into view. The panel now caps its scroll area against the height the dialog frame really measured, so the panel's rounded bottom is always on screen and every row above it can be scrolled to.
- **Subtitles and audio tracks: every track is listed, and only the one you pick is ticked.** Two separate faults in the same place. A stream that carries three Hindi subtitles (or three audio languages) marked all of them as selected in the picker, because a selection was matched by language rather than by track; and a sheet opened while the manifest was still being parsed offered Off/Auto only, so a release with subtitles in the file looked like it had none. Tracks are now matched by track (language *and* position, falling back to language only when the list has been rebuilt), both sheets wait for the track list to exist before answering, and a pick is confirmed on screen and re-asserted, so tapping a subtitle visibly selects and applies it.
- **The background extension search waits for the video.** The "keep asking every installed extension" sweep used to start the moment the first pass ended ÃÂ¢ÃÂÃÂ while the player was still on its loading cover ÃÂ¢ÃÂÃÂ so every play began with a background extension search racing the buffering video. It is now held from the moment the player opens and released on the first frame that really renders (with a time limit so a video that never starts cannot strand the work). Everything it finds still lands in the Sources list while the film plays, which is where it was always meant to appear.
- **Aniyomi extensions say why they did not load, instead of blaming Cloudflare.** An Aniyomi extension whose sources failed to load showed the generic "nothing came back from this extension ÃÂ¢ÃÂÃÂ check its site in the WebView" note, which sent people looking for a Cloudflare check that was never the problem. The app now reports the extension's own reason, per extension ("none of its sources could be loaded", a class-load failure, an unsupported extension library). Two real defects behind those failures were fixed as well: an extension was only accepted if its extensions-lib version matched exactly (so one built against 16.1 was refused while 16.0 was accepted ÃÂ¢ÃÂÃÂ the major version is what matters), and the extension's version was read from the wrong part of its name.
- **Adding an Aniyomi repository no longer fails on a valid index.** An Aniyomi `index.min.json` is usually a bare array, but many repos ÃÂ¢ÃÂÃÂ and mirrors of the official one ÃÂ¢ÃÂÃÂ wrap the same entries in an object. Those were rejected with "Value {ÃÂ¢ÃÂÃÂ¦} of type JSONObject cannot be converted to JSONArray"; both shapes are accepted now, including entries keyed by package name.
- **An imported list is no longer told it needs an extension.** Opening a title that came from an imported JSON file (or any TMDB-sourced list) where no installed extension happens to carry it used to end on "The extension this title came from is no longer installed" ÃÂ¢ÃÂÃÂ which was never true: the title never came from an extension. The page now stays, with everything that comes from TMDB (poster, description, ratings, details, cast, trailers, the franchise, Related/Similar), and the source search still asks every installed extension, so a playable server is found whenever one of them has the title.
- **An imported file that carries its titles is imported as titles.** A Nuvio-style file can put actual titles in a folder instead of naming a catalog to fetch; that shape was parsed into folders that then loaded nothing. It now becomes a list you can open, and a folder with no cover picture of its own uses the first title's poster instead of arriving as a grey tile.
- **The detail page's own labels follow the app language.** The TMDB status word ("Released", "Returning Series") and the vote count are translated now, alongside the genres and credit roles that already were.
- **A production company's logo is readable whatever colour it was drawn in.** TMDB ships these as transparent PNGs in two kinds ÃÂ¢ÃÂÃÂ a white wordmark drawn for a dark backdrop, and a dark or coloured one drawn for a light backdrop ÃÂ¢ÃÂÃÂ so drawing them straight onto the page made one of the two wrong: the dark navy Disney script on a near-black card is the "the logo is a solid black box" report, and a white wordmark would have been invisible on a light one. Each tile now measures its own logo (the average brightness of the pixels that are actually opaque ÃÂ¢ÃÂÃÂ the transparent ones have their colour zeroed, so averaging them in reports every logo as black) and puts a near-black plate behind a light logo and an off-white one behind a dark logo. A logo that cannot be fetched or decoded falls back to the company's initials, so the row never shows an empty rectangle.
- **The interface language changes the instant you pick it.** Choosing a language left the screen written in two languages at once ÃÂ¢ÃÂÃÂ the composables that had re-read the configuration in the new language, and everything else still holding the old one ÃÂ¢ÃÂÃÂ and only a cold start made it uniform. The activity handles `locale|layoutDirection` itself instead of being recreated, so the change is now applied to the whole tree in one frame: the language map, the configuration and the layout direction are all provided by the app, every `tr(...)` re-reads them on the same frame, and an RTL language flips the layout in the same pass. Nothing is recreated, so scroll position, the open settings card and the navigation stack all survive the switch.
- **A picker opens in the middle of the screen in every language.** Choosing a poster treatment, a featured-banner style or a details-header style opened a scrollable dialog *where the card that opened it happened to be* rather than over the screen ÃÂ¢ÃÂÃÂ which looked centred in English and landed at the very bottom of the page in Arabic, where a taller right-to-left card pushed it out of the fold (reported exactly that way). The panel is drawn in its own window now, so it is centred on the screen in every language, on every screen, over the taskbar and the navigation rail instead of behind them.
- **Importing a collections JSON finishes, and the button works however the text got there.** Two separate faults. The import itself walked every catalog the file named and asked the installed extensions about it ÃÂ¢ÃÂÃÂ and an extension whose host has stopped answering answers nothing, so the button span forever and the sheet sat on its spinner; each extension's catalog lookup is now bounded, the whole import is bounded, and the spinner always clears with the real reason in the log. And the only thing wired to the parser was the Paste button, so pasting with the keyboard (long-press ÃÂ¢ÃÂÃÂ Paste, or a paste from a password manager) filled the field but left no plan and no working Import button; the field is now parsed as it is typed or pasted, off the main thread and debounced, so every route in enables the button.
- **The hero banner on a television stands still.** The featured carousel advanced itself on a timer on a TV as well as a phone, which on a television ÃÂ¢ÃÂÃÂ where nothing is being swiped, so nothing resets it ÃÂ¢ÃÂÃÂ is a banner that never stops moving under the title you are reading. It no longer auto-advances on a television, and its card is capped to about half the screen's height, so the rows below it are actually on screen.
- **A television gets the whole interface, not the top of it.** Four faults in the same place. The posters were sized from a constant, and a 2:3 poster 168dp wide is 252dp tall ÃÂ¢ÃÂÃÂ three or four of them filled a 540dp-tall landscape screen and the rows underneath were never reached, so the cell is now sized from the screen's own height (about three rows to a screen, still clamped so it reads from a sofa). The navigation rail honoured the phone's "hide this tab" preference, which on a TV leaves a screen that the remote can never open ÃÂ¢ÃÂÃÂ Extensions and Settings were reachable only if you had never hidden them on a phone ÃÂ¢ÃÂÃÂ so the rail now always draws every tab and scrolls itself to whatever the remote lands on. The app asked for no particular orientation, so a television that reports portrait-shaped windows showed a landscape interface in a portrait box; a TV is now pinned to landscape and always immersive. And the 5%-of-the-picture crop that televisions have applied since the CRT era was not accounted for, which is what put the left edge of the rail off the screen; the safe area's default is now 48dp ÃÂ¢ÃÂÃÂ exactly 5% of a 1080p television's 960dp width ÃÂ¢ÃÂÃÂ so nothing is drawn where the set cannot show it.
- **A personal catalog's folder tiles take the room they need and no more.** The folder tiles on the Personal Catalog screens were sized for a poster, so on a phone only two fitted across and each one wrapped its own glass box around a cover and two lines of text ÃÂ¢ÃÂÃÂ the reported "it's showing 2 posters only on screen, it's taking too much space because it wraps into a glass box". A folder is a bookmark, not a poster: the covers are smaller, the panel's padding is tighter and a phone fits three across, while a television keeps the larger size it wants.
- **Subtitles from an installed subtitle addon reach the player.** An addon was only asked with the id the title carried ÃÂ¢ÃÂÃÂ and a title from a site scraper carries the site's own id, which no subtitle addon has ever heard of, so an installed OpenSubtitles answered nothing and the films it certainly has subtitles for came up with none. The title is now resolved to the id the addons actually index (IMDb first, then `tmdb:`) before they are asked, the per-language answers in every language are kept rather than the first handful, and the subtitle menu is laid out again if it is open when they arrive, so the tracks appear in the player instead of only in a log.
- **IPTV channels never pick up TMDB metadata.** A channel now shows the live tile and card art it should; its artwork and ratings are no longer fetched from TMDB.
- **IPTV channel logos load however the playlist wrote them.** Many playlists write a channel's `tvg-logo` as a bare host (`example.com/logo.png`), a root-relative path (`/logos/1.png`) or a protocol-relative one (`//cdn/2.png`) rather than an absolute URL. Those were handed to the image loader unchanged and silently failed, so channels that plainly have a logo arrived as blank placeholders. Each address is now resolved against the playlist's own address (spaces percent-encoded), and a file's own `data:` logo is used as-is.
 An extension resolves its own dependencies out of Mihon's global `Injekt` container the moment it is constructed (`Injekt.get<Application>()` for its preferences ÃÂ¢ÃÂÃÂ which is why a failure came out as `InvocationTargetException: null` with nothing behind it). The container is now checked and re-primed on every extension load, not only at startup, so a scope that was replaced after startup repairs itself; the singletons include the `ProtoBuf` instance that the keiyoushi-utils library reads in a top-level property initialiser; a failure to install them is written to the log rather than swallowed (it used to be a silent `runCatching`, and it is the difference between "the container was never primed" being a mystery and being a log line); the two kotlinx.serialization modules extensions link against by name but Hikari never used ÃÂ¢ÃÂÃÂ `kotlinx-serialization-json-okio`, which is where `Json.decodeFromBufferedSource` lives, and `kotlinx-serialization-protobuf` ÃÂ¢ÃÂÃÂ are now on the classpath; and a load failure now carries the unwrapped cause and its frames instead of only "none of its sources could be loaded". A latent crash was fixed underneath as well: `AnimeCatalogueSource` overrode `getHosterList`/`getVideoList` with bodies that called the same signature, i.e. infinite recursion, which is a `StackOverflowError` for any extension that implements that interface directly.

### Changed

- **The interface follows the language you actually chose** ÃÂ¢ÃÂÃÂ including one chosen on Android's own per-app-language screen rather than inside Hikari, which used to leave the whole interface in English. A label that is still missing from the dictionary is translated and remembered instead of staying English.
- **Every tab of the navigation rail is reachable from a TV remote.** On a short screen the rail's tabs used to run off the bottom, so the last ones (Extensions, Settings) could not be focused at all; the rail now fits itself to the height and scrolls.
- **On a television the app is always fullscreen and always landscape**, and the settings that only make sense on a phone ÃÂ¢ÃÂÃÂ the taskbar layout and its buttons, "turn off full screen app mode", the home-screen icon and the app icon variants ÃÂ¢ÃÂÃÂ are not offered there at all, instead of being shown and doing nothing. The orientation matters on the boxes that report a portrait-shaped window: without asking for landscape the television drew a landscape television interface inside a portrait box, which is both letterboxed and cut off.
- **First run on a television is quieter out of the box**: no animated poster treatments, no poster blur, and a slightly larger interface, so a TV stick can keep the interface smooth while it decodes video.
- **The navigation rail scrolls to whatever the remote lands on.** Each tab is brought into view as it takes focus, so Down always reaches the last one on a screen too short to show them all ÃÂ¢ÃÂÃÂ the rail can no longer hide Extensions or Settings below the bottom edge.
- **A held background search is invisible where it should be, and instant where it should not.** Opening the Services list, asking for another server, or hitting a playback error releases the held extension search immediately, so the one screen that is genuinely about finding servers never waits on the hold; leaving the player releases it too.

## 0.9.8

Everything added and fixed since the last version released here (0.6.6). Pick the APK for your phone: **hikari-arm64-v8a.apk** (64-bit, every phone sold today), **hikari-armeabi-v7a.apk** (older 32-bit phones) or **hikari.apk** (universal ÃÂ¢ÃÂÃÂ works on any device).

### Added

- **IPTV playlists.** Add an M3U/M3U8 link (an Xtream panel's get.php?...&type=m3u_plus link works) or pick a playlist file from storage. Channels appear on Home (an "All channels" row plus the playlist's own groups, biggest first), in search, in the player's server list under an **IPTV** heading, and can be marked as exception extensions. The playlist is read before it is saved, so you are told how many channels it holds, and Refresh re-reads one on demand.
- **Stremio addons.** Add any addon manifest URL. Catalog addons get Home rows and a name search; stream-only addons browse TMDB, so their servers appear for titles opened from any extension.
- **Aniyomi, Nuvio and SkyStream engines**, alongside CloudStream plugins and Hikari extensions ÃÂ¢ÃÂÃÂ all installed and managed from the Extensions screen.
- **Poster styling** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Poster styling): dynamic blur halo, corner rounding, titles, score badges and glass trim, with effects ÃÂ¢ÃÂÃÂ Glow, 3D tilt, Sheen, Aura ring, Spotlight and Gallery frame. Several effects can be on at once, and the aura ring has its own colour.
- **Loading screen options**: four styles (poster card, cinematic, minimal, spotlight), the same effect set (sheen, aura ring, gallery frame, accent glow), and a dark backdrop when a title has no artwork.
- **Taskbar & navigation styles**: Floating animation, Floating, Always compact, Classic ÃÂ¢ÃÂÃÂ plus the option to turn off full-screen app mode.
- **In-app UI scale** in 1% steps, and a choice to ignore or follow the phone's font and display size settings.
- **Other layout choices**: featured banner styles, detail-page header styles, ratings visibility, Continue Watching, and the taskbar's own options.
- **Player options**: player skins, video-enhance presets, subtitle styling (font, size, colour, background), playback speed, 10-second seek steps, and a resume prompt.
- **Server search options** (Settings ÃÂ¢ÃÂÃÂ Playback & Servers): "Search all installed extensions", play as soon as the first server is found, and **exception extensions** ÃÂ¢ÃÂÃÂ whole engines (CloudStream, Hikari, Aniyomi, Nuvio, SkyStream, Stremio) or single extensions that are asked for every title.
- **Themes and language**: dark/light/system, eleven accent colours, a font of your own, app icons, and an interface translated into 20+ languages.
- **Downloads, Continue Watching, history, collections and folders** (with custom covers, including animated GIFs), a personal catalog, and **backup & restore** of your extensions, repos and settings.
- **In-app updater** that downloads the build for your phone's processor, and a **Stop** button for Install all / Update all.

### Fixed

- **Episodes appear immediately** instead of after several seconds, and a series is no longer shown as "No episode list available" while its list is still on the way.
- **Ratings and the Related/Similar rows load together with the episode list** instead of after it, and titles whose names carry episode or release tags ("Episode 172", "S01E12", "English Subtitles", "1080p") find their score again.
- **The resume prompt now arrives with the first frame**, not several seconds into the video.
- **A second press of Play is no longer needed**: a source that timed out (Nuvio, Hikari or CloudStream) is asked again while the film plays, and anything it finds joins the server list.
- **No more "searchingÃÂ¢ÃÂÃÂ¦" that never ends**: a stalled extension, a dead repo and an unreachable addon are each reported with a retry, a repo behind a Cloudflare check is skipped on purpose and no longer counted, and a search whose progress has stopped is reported as finished.
- **Only the right title and the right episode**: a repo that matches one word of a title, or names a different episode number, is rejected, so another video can no longer play instead of the one you opened.
- **The extension a title was opened from plays it** (first in the server list), and a title you open inside one of your exception extensions plays from that extension alone.
- **Uninstall removes exactly the extension you tapped**, same-named plugins from other repos no longer overwrite or uninstall each other, and installed extensions no longer disappear from the list.
- **Repo funding and donation cards are blocked**, so a page or a loading episode is never covered by a "Help keep this alive" overlay or a donation popup.
- **No extension can open a Cloudflare/Turnstile verification page by itself** ÃÂ¢ÃÂÃÂ such a popup is closed the moment it appears. The app's own verify button remains the only way a challenge page opens.
- **Playback is silent the moment you leave the player** (no sound for a second or two after Back) ÃÂ¢ÃÂÃÂ while PiP and background audio still work.
- **Other apps' audio pauses** when playback starts, instead of a trailer, a browser tab or music playing underneath the video.
- **Closing the app really closes it**: no notification saying it is still searching, and no splash screen that will not go away.
- **The title, description and episode names stay in the language you chose.**
- **The coloured glow around posters shows on every Android version**, and the 3D tilt looks 3D.
- **Settings always save**, and the settings screen can no longer hang the app until it is restarted.
- **No crash on launch**, no more "0 episodes" after backing out of the player, and no crash opening a personal catalog that lists the same entry twice.
- **A server name is no longer cut in half in the player.**

### Changed

- **Every setting now lives in the right folder**: Playback & Servers (controls, video enhancement, loading screen, server search), App Layout (UI scale, posters, ratings, taskbar, full screen), Appearance & Theme, Sources & Extensions (installed extensions, userscripts, extensions' verification pages), Privacy & Browsing, and Player.
- **A new look out of the box**: coloured halo and gallery frame on posters, the Showcase featured banner, the poster-beside-the-art detail header, the Neon player skin and the poster-card loading screen.
- **Smaller downloads**: emulator-only builds, the bundled yt-dlp engine removed, unused code and resources stripped from the release build, native libraries stored compressed ÃÂ¢ÃÂÃÂ and one APK per processor type plus a universal one, with the updater fetching the right one for your phone.
- **Smoother scrolling, tapping and settings**: per-poster blur layers removed, poster styling read once per row, Home and Search lists built once per change, and settings reads no longer repeated per poster.
- **Faster, more predictable searches**: extensions are asked in waves instead of all at once, servers start resolving while the search is still running, a frozen extension is retried after two minutes instead of being dropped for the session, and the Sources line counts every engine, Nuvio included.
- **Repos and extensions**: duplicate repos are merged instead of stacked, extensions published as GitHub release files get their own identity, and a mistyped short name is answered with the name you meant.

## 0.9.7

Episodes show up right away, the score strip and the Related row load beside them instead of after them, and the funding cards some repos bolt onto their pages are gone.

### Fixed

- **"0 episodes" for the first seconds, then the whole list.** A detail page paints its episodes in stages: the extension (or a borrowed list) answers first, then the app adds translations and the episodes' own names ÃÂ¢ÃÂÃÂ and every one of those stages used to be awaited before ANY of them reached the screen, while the page meanwhile read **Episodes (0) ÃÂ¢ÃÂÃÂ No episode list available.** The reported "it says no episode / 0 episode and after 6-7 seconds it shows all episodes" was exactly that. Now every usable list is handed to the page the moment it exists: a list is painted as soon as it arrives, the count keeps a small spinner beside it until the finishing touches land, and the page only ever shows a "couldn't load" line when the lookup has genuinely finished and come back empty (with its Try again). The wait for a *borrowed* list (another extension's, when the origin has none) also dropped from a 4-second settle to about one second, and a superseded lookup can no longer paint its empty answer over a newer one's page.
- **No IMDb/TMDB score and no Related/Similar row on some titles.** Two things: the ratings, the details block and the Related/Similar shelves only STARTED once the episode list had finished ÃÂ¢ÃÂÃÂ so on a series that took several seconds to list its episodes the whole score strip arrived late, and on a page opened from an episode's own search row ("ÃÂ¢ÃÂÃÂ¦ Episode 172 English Subtitles") they often did not arrive at all. The shelves now run in parallel with the episode lookup, and the title match itself is much harder to miss: episode/release decorations ("Episode 172", "S01E12", "English Subtitles", "Hindi Dubbed", "1080p", "WEB-DL", "x265"ÃÂ¢ÃÂÃÂ¦) are stripped when building search queries, and a title that every TMDB search misses is looked up through IMDb's suggestion endpoint before the app gives up on it.
- **The resume prompt arrived several seconds into the video.** "Continue from where you left off?" fires when the first frame is on screen ÃÂ¢ÃÂÃÂ but it waited for a watch-history read from disk first, so a replay from a cached server (the one that starts playing instantly) got its prompt five or six seconds in. It now uses the saved position the detail page already handed it, with the history pre-read in the background while the player is being built: the prompt is on screen with the first frame.
- **"I allowed net77.cc and the verification WebView still says Blocked redirect to net77.cc."** The Cloudflare verification view only accepted the site it started on plus Cloudflare's own infra, so a site that answers on an allowed mirror host was refused even though the user had put that host on the allow list. The allowed-redirect list is now part of that decision ÃÂ¢ÃÂÃÂ and it is honoured IMMEDIATELY: the list is mirrored in memory, so a link added in Settings applies to the very next redirect instead of waiting for the settings file to be read (which a page's first redirect could easily beat).
- **Repo funding cards ("Help keep ÃÂ¢ÃÂÃÂ¦ alive", "Goal missed = delayed fixes").** The promo cleaner knew the ko-fi/Patreon shapes but not the repo-side funding card ÃÂ¢ÃÂÃÂ the big overlay with a goal meter, "No ads, no subscription", "N supporters this month" and a "Maybe Later" button. Those phrases are recognised now, a funding overlay that covers the page is hidden outright (a merely hidden overlay still eats every tap), and its own dismiss control is clicked so the page underneath is usable. Extensions' own "watch an ad to support" links were already blocked and still are.

### Changed

- **In-app UI scale moved to App Layout** (it decides how much room the interface takes, which is layout, not decoration) and it now moves in **1% steps** instead of 10%: 101%, 102%, 103%ÃÂ¢ÃÂÃÂ¦ are all reachable, and the app can be sized to fit rather than in ten-percent jumps.
- **Taskbar & navigation gained "Always compact"**: the animated bar's small icon-only pill, kept small permanently, for anyone who wants the taskbar out of the way and the whole screen taller. The four looks are now Floating animation / Floating / Always compact / Classic.
- **The settings folders were tidied.** "In-app UI scale" moved to App Layout; "Continue Watching" moved out of Sources & Extensions into App Layout (it is a Home row, not a source); the extensions' own-verification-page switch moved from Privacy & Browsing to Sources & Extensions; the playback-start card is only in Playback & Servers (it used to be duplicated in the Player folder); and Sources & Extensions no longer advertises the yt-dlp fallback that was removed in 0.9.1.

## 0.9.6

Extensions that are published as GitHub release files are told apart from each other ÃÂ¢ÃÂÃÂ and a long Install all can be stopped.

### Fixed

- **Installing one extension made the whole repo read as installed ÃÂ¢ÃÂÃÂ and uninstalling one made the whole repo read as uninstalled.** A repo that is built by CI publishes its files as GitHub **release assets** (`github.com/o/r/releases/download/<tag>/<file>`). The URL-identity code knew raw file links and `blob`/`raw`/`resolve` links, but a release link fell through to the "this is just the repo's page" rule and collapsed onto the bare repository ÃÂ¢ÃÂÃÂ so all 144 extensions of such a repo shared ONE identity. One install lit up every row ("Uninstall" on 143 extensions you do not have, and no Install button anywhere), "Install all" thought there was nothing to do, uninstalling a row could take a different extension with it, and the updates list was wrong for the same reason. A release file is now identified as `owner/repo/filename`, exactly like a raw file (`continuous`, a version tag and GitHub's `latest` spelling are all the same file), so each extension stands on its own: one install shows one Uninstall, the rest keep their Install button, Install all installs what is missing, and Uninstall removes exactly the row you tapped.

### Added

- **Stop for Install all / Update all.** A repo with a hundred-plus extensions is a long job to start by accident, and there was no way out of it. The progress line now carries a **Stop** button while a bulk install or update runs: it finishes the extension it is on right now (so nothing is left half-downloaded or half-registered) and then ends the run, reporting where it got to ("Stopped ÃÂ¢ÃÂÃÂ installed 57 of 144 extensions").
- **A mistyped short name now answers with the name you meant.** Typing `hiakri` used to be answered with the generic "must start with http(s):// ÃÂ¢ÃÂÃÂ or a short name (megarepo, hikari, nuvio, ÃÂ¢ÃÂÃÂ¦)" hint, which reads like a rejection of a word you nearly got right. One swapped pair (or two letters out of place) is recognised as a typo and answered directly: `Unknown short name "hiakri" ÃÂ¢ÃÂÃÂ did you mean "hikari"?` ÃÂ¢ÃÂÃÂ with the check narrowed to the kind of repo the dialog can actually add.

## 0.9.5

Your repo list stops growing duplicates, Uninstall tells the truth, a whole engine can be marked and then trimmed, and an IPTV playlist is a first-class extension.

### Added

- **IPTV playlists.** Extensions ÃÂ¢ÃÂÃÂ IPTV playlists ÃÂ¢ÃÂÃÂ Add IPTV playlist. Paste an M3U/M3U8 link ÃÂ¢ÃÂÃÂ an Xtream panel's `get.php?username=ÃÂ¢ÃÂÃÂ¦&password=ÃÂ¢ÃÂÃÂ¦&type=m3u_plus` link works, and so does a single m3u8 stream ÃÂ¢ÃÂÃÂ or pick a playlist file from storage, which is copied into the app's own storage so it keeps working after a restart. The playlist is READ before it is saved, so you are told how many channels it holds (or that the link is dead) instead of being left with an empty extension. A channel's stream is simply its own URL, so there is nothing to extract and no server to scrape: channels appear on **Home** (one "All channels" row plus the playlist's own groups, biggest first), in **search** by channel name or group, in the **player's server list** under an **IPTV** heading, and can be marked as exception extensions in Settings like any other engine. The folder shows how many channels each playlist holds, and Refresh re-reads one on demand.

### Fixed

- **Adding the same repo twice made a second folder.** A repo's identity was its exact URL, and the same repository is published on more than one branch (`ÃÂ¢ÃÂÃÂ¦/builds/repo.json` and `ÃÂ¢ÃÂÃÂ¦/main/repo.json`) ÃÂ¢ÃÂÃÂ so pasting a link to a repo you already had grew a second folder with the same name and the same extensions in it. Repo identity now ignores which branch a manifest was read from, so one repository is ONE entry however it is spelled: re-adding it merges into the entry already there and says "Repo already added" instead of "Added", and the app collapses duplicates an older build had already stored the next time it starts.
- **Uninstall said "Uninstalled" while the row still showed Uninstall.** The providers to remove were matched against the URL the repo lists TODAY, so a copy installed from the other branch (or the jsDelivr mirror) spelling did not match and stayed installed ÃÂ¢ÃÂÃÂ gear and all ÃÂ¢ÃÂÃÂ while the message claimed it was gone. An uninstall now removes every copy of that file whatever either side's spelling is, and it reports honestly: "Uninstalled X (3 providers)", or "Nothing to uninstall" when there genuinely was nothing left to remove.
- **Hikari `.hiki` extensions had the same file-name collision CloudStream plugins had.** Almost every `.hiki` file is called `extension.hiki`, so two repos' extensions shared one file on disk ÃÂ¢ÃÂÃÂ the second install overwrote the first, and uninstalling either deleted the file the other was still loaded from. The file now carries a short stamp of its source URL (so two repos' same-named extensions are two extensions), and a re-install cleans up the older name-only copy instead of leaving it as a second row.
- **A whole engine could be marked as an exception, but not trimmed.** There was no way to say "all of CloudStream except these two". Tapping an engine chip now narrows the list to that engine's extensions *and* marks it, and any single row can then be switched off ÃÂ¢ÃÂÃÂ the row reads "left out of its engine" ÃÂ¢ÃÂÃÂ without unmarking the engine itself and without losing the extensions installed later.

## 0.9.4

Extensions stop lying about each other, Stremio addons can be browsed and found, and no search can sit on "searchingÃÂ¢ÃÂÃÂ¦" for ever.

### Fixed

- **Uninstalling one extension took the whole repo's worth with it.** Two things were wrong at once, and they compounded.
  The first: a repo that serves its files as `github.com/o/r/blob/ÃÂ¢ÃÂÃÂ¦` links (the web spelling of a raw file) had EVERY plugin in it collapsed to the same identity ÃÂ¢ÃÂÃÂ the repo root ÃÂ¢ÃÂÃÂ so "uninstall this one" matched the whole list. A `blob`/`raw`/`resolve` link is now recognised as the file it points at, which is the identity it always should have had.
  The second: the identity of an installed file on disk was its NAME. 27 of the extensions in the repos users actually add share a name with a different plugin in another repo (`AniKoto`, `DailymotionProvider`, `InternetArchiveProvider`, `Aniworld`, `Luna712`'s copies of other repos' pluginsÃÂ¢ÃÂÃÂ¦), so installing the second one overwrote the first one's file, and uninstalling either deleted the file the other was still running from. The file a plugin is saved as now carries a short stamp of its source URL, so two repos' same-named plugins are two plugins ÃÂ¢ÃÂÃÂ and installing one no longer silently replaces the other. An install also cleans up the older name-only copy of the same source, so nobody ends up with two rows for one extension.
  On top of both, an uninstall now resolves the exact providers it is about to remove BEFORE writing, and only falls back to the looser "the file moved" match when the exact spelling matches nothing at all ÃÂ¢ÃÂÃÂ so a single Uninstall can never take out a sibling again.
- **Add repo / back / Cancel did nothing while something was installing.** Every "Add ÃÂ¢ÃÂÃÂ¦" dialog in Extensions was disabled for as long as ANY background task ran, and a Mega-repo import installs hundreds of extensions one after another ÃÂ¢ÃÂÃÂ so the moment the user tried to add another repo (or back out of the dialog, or change their mind) the whole dialog was dead: "the add button, back button all clicking doing nothing". The dialogs no longer wait for anything on the background work: Add is enabled as soon as the field has something in it, Cancel and the back gesture always work, and the add itself runs in the background and reports on the screen like every other install.
- **Re-adding a repo you already have made its extensions look uninstalled.** Adding a repo that is already in the list merges the two (correctly), but the plugin list is keyed by the repo's URL, and a merge can upgrade the stored spelling (a jsDelivr URL to the origin one) ÃÂ¢ÃÂÃÂ which left the list the user was looking at attached to a key nothing pointed at, so the repo re-fetched and every extension it holds looked new again. The list and its load state now follow the merge, and "is this installed?" is answered by comparing SOURCE URLs (however each side spells them) rather than by a literal string test ÃÂ¢ÃÂÃÂ so an extension that is installed shows Uninstall, not Install.
- **A Stremio addon with no catalog of its own was invisible.** An addon like HdHub is a stream addon: it answers `/stream` and declares no catalogs. Home skipped those on purpose, and that one line had three effects the user reported as three separate bugs: no **Stremio** chip in the provider picker, "hdHub" finding nothing when searched, and nowhere for its servers to come from.
  Such an addon now browses **TMDB**, exactly the way a Nuvio provider already does here ÃÂ¢ÃÂÃÂ real Home rows (niche-matched to the addon's name: HdHub gets Hindi rows, an anime addon gets anime), a working name search, and its own IMDb id resolved from the TMDB id whenever a title is opened, because a stream addon only answers about the ids it declares (`ttÃÂ¢ÃÂÃÂ¦`). Its servers therefore show up for titles opened from ANY extension, and no Cinemeta-style "catalog addon" has to be installed just to have something to look at.
- **The gear on a Stremio addon said "Provider file missing".** That screen is the NUVIO provider-settings screen, which reads the provider's FILE ÃÂ¢ÃÂÃÂ an addon is a remote manifest URL, so it read nothing and reported a healthy addon as broken. The gear on an addon now shows what the addon is: its manifest URL and what it provides (catalogs/streams/metadata), with the note that addons have no settings of their own.
- **"SearchingÃÂ¢ÃÂÃÂ¦" that never ended.** Two causes, both in the Extensions screen. Repos were fetched one after another, so with a Mega-imported list the search knew about only the repos already read and sat on "SearchingÃÂ¢ÃÂÃÂ¦" for minutes while a hundred hosts were tried in turn; they now load a few at a time. And a repo whose fetch FAILED was still counted as "still loading" (it had no plugin list, which is also what a repo in flight looks like), so one dead repo kept the search saying "SearchingÃÂ¢ÃÂÃÂ¦" for as long as the screen was open. A failed repo is now reported as failed ÃÂ¢ÃÂÃÂ its own row with Retry ÃÂ¢ÃÂÃÂ and no longer pretends to be on its way. Each repo's manifest also has a hard ceiling now, so a host that never answers becomes an error with a Retry instead of a permanent spinner.
  The same was true of a dead Stremio addon, and worse: its manifest was re-fetched on EVERY search, meta, episode and stream lookup, and each attempt is two URL spellings tried twice against a 20-second connect / 30-second read timeout ÃÂ¢ÃÂÃÂ minutes of waiting, again and again, for one host that is simply down. A failed manifest is now remembered for a short while and the fetch itself is bounded, so an unreachable addon is reported and then stepped over instead of stalling the search it is part of.
- **A long server name was cut in half in the player.** The server rows force every label onto one line to keep the capsules the same height, which ellipsised exactly the names worth reading ("ÃÂ¢ÃÂÃÂ¦ (Repo) ÃÂÃÂ· PlugiÃÂ¢ÃÂÃÂ¦"). The server list is now the one place that fits TWO lines, and the row's box grows with the name instead of chopping it.
- **Extension exceptions could only be picked one by one.** The exception list is 150+ rows, and ticking them one at a time went stale the moment a new repo was installed ÃÂ¢ÃÂÃÂ a repo installed NEXT WEEK was not in the ticked list, so the choice quietly stopped meaning "all of CloudStream". The picker now has an engine chip row: **All engines**, or one chip per installed engine (CloudStream, Hikari, Aniyomi, Nuvio, SkyStream, Stremio). Marking an engine covers every extension of that engine, including ones installed later ÃÂ¢ÃÂÃÂ and any number of engines can be marked at once, so CloudStream *and* Hikari can both be exceptions. Rows covered by a chip stay ticked and are marked as such, so what is on screen is exactly what a search will ask.

## 0.9.3

Fixes the launch crash in 0.9.2 ÃÂ¢ÃÂÃÂ and, in the rules themselves, the reason it happened.

### Fixed

- **0.9.2 closed itself as soon as it opened.** It was not a slow start: the app restored your store and pre-warmed the CloudStream classes fine, then the background worker that reads your saved provider list died with `NoSuchMethodError: No direct method <init>(Ljava/lang/String;Lorg/json/JSONParserConfiguration;)V in class Lorg/json/JSONTokener` and took the process with it. A method the code asks for that the class it is asking does not have.
  The reason is worth knowing, because it is the one trap that shrinking a *host* app walks into. Android ships its own **org.json**, inside the runtime itself, and the boot class loader is asked first ÃÂ¢ÃÂÃÂ so a copy of org.json inside an APK is *always* shadowed: the phone runs the platform's version, no matter which version we bundle. **NiceHttp** ÃÂ¢ÃÂÃÂ the HTTP client CloudStream plugins are built against ÃÂ¢ÃÂÃÂ declares a much newer `org.json:json`, so 0.9.1 and 0.9.2 were shipping a second, modern org.json that could never actually run. On its own that is harmless: our code calls `JSONObject(text)`, which is platform-compatible, and the call lands on the platform's implementation. But with shrinking on, R8 took the copy it could see as the definition of `JSONObject` and **inlined that copy's constructor body into our own classes** ÃÂ¢ÃÂÃÂ producing a literal `new JSONTokener(String, JSONParserConfiguration)` call, a constructor that only the bundled copy has. At runtime the name still resolved to the platform's `JSONTokener`, so the app crashed the first time it parsed anything. Without shrinking the call stayed a call and reached the platform's implementation ÃÂ¢ÃÂÃÂ which is why 0.9.0 never showed this.
- **The extra `org.json` is now excluded from the runtime classpath**, so compile time, R8's view and the phone all mean the same org.json ÃÂ¢ÃÂÃÂ the platform's. Nothing else in the app changes: our org.json calls were already written against the platform API, and NiceHttp only ever uses `JSONObject`/`JSONArray` (checked against its jar ÃÂ¢ÃÂÃÂ it references no modern-only API), so nothing loses a class it actually used. `app/proguard-rules.pro` carries the matching `-dontwarn`, and a copy can only come back with a dependency that declares `org.json:json` ÃÂ¢ÃÂÃÂ which is the thing to check when adding one, because a bundled org.json can never be the copy the device runs.

Sizes are unchanged from 0.9.2 (the 31 MB / 23 MB APKs), and every keep rule from 0.9.1 and 0.9.2 is still in place.

## 0.9.2

A maintenance release with nothing visible in it. Two keep rules added in 0.9.1 named packages that do not exist in this app, so one of them was protecting nothing.

### Fixed

- **The keep rule for the extension API's local HTTP server was pointed at the wrong package.** An Aniyomi extension that serves its pages over a socket instead of returning a direct link starts that server itself ÃÂ¢ÃÂÃÂ `createHttpServer()`, from `eu.kanade.tachiyomi.animesource.model.HttpServer` ÃÂ¢ÃÂÃÂ and the server it starts is NanoHTTPD. The 0.9.1 rule named it `org.nanohttpd.**`, but the artifact that actually ships here (`org.nanohttpd:nanohttpd:2.3.1`) puts its classes in `fi.iki.elonen`, and the extension API vendored into Hikari is `fi.iki.elonen.NanoHTTPD`. It survived the 0.9.1 shrink only because it happened to be reachable from the extension API we keep whole ÃÂ¢ÃÂÃÂ correct by luck, not by rule. A later change to that API could have dropped it silently, and every extension that reads its pages over a socket would then have failed with `NoClassDefFoundError` the first time it served one. Both package names are now kept, and both are in the `-dontwarn` list.
- **A keep rule for a package that is not in the app.** The same list carried `com.github.blatzar.**`, which does not exist here at all; the CloudStream HTTP client extensions use is `com.lagradost.nicehttp.**`, already kept whole by the CloudStream rule. Removed.

Nothing about the app's behaviour on your phone changes in 0.9.2, and the APK sizes are the same as 0.9.1.

## 0.9.1

A smaller download. The APK no longer carries a bundled yt-dlp/Python engine, and the release build now drops the code and resources nothing in the app can reach.

### Changed

- **A smaller APK.** Three things came off the download:
  - the bundled **yt-dlp engine** is gone (see below) ÃÂ¢ÃÂÃÂ a full CPython 3.13 interpreter, roughly 15 MB of the arm64 build, plus the few seconds it spent starting up at every app launch;
  - the release build now **shrinks**: code nothing can reach and resources nothing refers to are dropped. **Nothing is renamed** ÃÂ¢ÃÂÃÂ every class a plugin or an extension links against by name is kept exactly as it was, which is the whole point of `app/proguard-rules.pro` (read the comment at the top of that file before changing it);
  - the **native libraries are stored compressed** in the APK (TorrServer's Go engine, Conscrypt), which takes a few more MB off every download in exchange for a little unpacking at install time.

### Removed

- **Universal extraction (yt-dlp)**, and the setting that switched it on. It only ever ran *after* the plugin's own `loadLinks`, the CloudStream jar extractor registry, MovieBlast, FallbackResolver and the Nuvio/SkyStream JS runtimes had **all** returned nothing ÃÂ¢ÃÂÃÂ exactly the case where a plain-Python yt-dlp was least likely to find anything either, and the free build of that library has no TLS impersonation, so the sites that needed it failed regardless. It was also arm64-only (on a 32-bit phone `YtDlp.init()` threw, so those users never had it at all) and it cost up to 45 seconds of waiting on every title it was tried for. Every other engine is untouched.
  If a title now reports no playable source, that is a plugin or extractor that came up empty ÃÂ¢ÃÂÃÂ the same answer the fallback usually produced anyway ÃÂ¢ÃÂÃÂ and the player's panel still names the reason.

## 0.9.0

The coloured glow is back around every poster, the loading screen's ring and frame wrap the whole screen with a colour of their own, and closing the app now really stops it ÃÂ¢ÃÂÃÂ no more notification saying it is still running, and no more splash screen that will not go away.

### Added

- **A colour for the aura ring (Settings ÃÂ¢ÃÂÃÂ App Layout).** The ring around a poster card, and the ring around the loading screen, each have their own colour now: **Accent** (the default ÃÂ¢ÃÂÃÂ it follows your app colour, exactly as before) or any of the app's eleven palette colours. The row appears under the effect picker as soon as **Aura ring** is ticked, on both the Poster styling card and the Loading screen card, so a red ring on a gold app is one tap.

### Fixed

- **The coloured glow around posters not showing.** The soft halo behind each poster was left as just a slightly enlarged copy of the artwork with no blur on top, so all that showed was a ~4dp rim that read as nothing at all ÃÂ¢ÃÂÃÂ the effect looked broken no matter what the Dynamic blur slider said. The blur is back (unclipped, so it spills out around the card instead of being cut back to it), and the halo is now drawn as two layers ÃÂ¢ÃÂÃÂ a tight band of the artwork's colours at the card's edge and a wide faint one beyond it ÃÂ¢ÃÂÃÂ so the light falls off gradually. The tiny soft decode stays underneath, so the halo still shows on phones older than Android 12, where the blur filter does not exist.
- **"It is still running in the background after I close the app."** Hikari keeps long searches alive while you are in another app (that is deliberate ÃÂ¢ÃÂÃÂ Android freezes a backgrounded app and every search used to stop dead), but it never let go when the app was actually *closed*: the notification stayed on screen saying it was still searching, hundreds of requests kept running for minutes, and the next launch had to fight all of that for the phone ÃÂ¢ÃÂÃÂ which is the "I closed it, opened it again, and it just sits on the Hikari logo" report. Closing the app (Back out of it, or swiping it off the recents list) now cancels every registered background task outright and stops the service, so the notification goes and nothing of ours is left running. Stepping away to another app still keeps work going, as before.
- **The trailer still playing under the video.** The player built playback without asking for audio focus, so whatever else the phone was playing carried on underneath: the trailer you opened from a title page (which hands off to the YouTube app), a browser tab, a music player. Playback now requests audio focus, which is what pauses them ÃÂ¢ÃÂÃÂ and the in-app WebView also stops its own media when you leave it (and resumes it when you come back), so a video page opened in Hikari cannot keep playing in the background either.
- **Two different loading screens in a row.** The detail page puts the loading card up on the tap and the player then shows its own copy of it; the two were meant to be the same picture, but the aura ring was drawn in the app's accent on one and the player's own accent on the other, so the hand-off looked like a second, different loading screen appearing. The detail page now resolves the ring's colour and hands the exact colour over to the player.

### Changed

- **The loading screen's aura ring and gallery frame are out at the phone's edge.** Both used to sit in the middle of the screen around the title card ÃÂ¢ÃÂÃÂ a small ring around some text, nowhere near the border. The aura ring is now a glowing frame around the whole loading screen (a wide soft band of light under a crisp hairline, in your chosen colour, breathing), and the gallery frame is a hairline mount just inside it, so with both ticked you get one nested pair of rings hugging the screen. The player's own cover draws the identical picture.

## 0.8.0

The aura ring is a ring around the card instead of a circle over it, every visual effect can be combined with any other, the server search has exception extensions, the 3D tilt actually looks 3D, and the app scrolls and taps more smoothly.

### Added

- **More than one effect at a time.** Poster effects and loading-screen effects are now multi-select: tick **Sheen** and **Aura ring** together, or **Gallery frame** and **3D tilt**, and every one of them is drawn on the same card. The list you pick from works like before ÃÂ¢ÃÂÃÂ tap a row to add or remove it ÃÂ¢ÃÂÃÂ and **None** clears the whole selection. Existing choices were kept: whatever you had picked is still what is on.
- **Exception extensions (Settings ÃÂ¢ÃÂÃÂ Playback & Servers ÃÂ¢ÃÂÃÂ Server search).** A middle ground between "search everything" and "only the extension I opened". Pick one or more extensions and they are asked for servers for *every* title you play anywhere else ÃÂ¢ÃÂÃÂ even with "Search all installed extensions" switched off ÃÂ¢ÃÂÃÂ and their servers appear in the same list as the rest. The one rule that goes with it: a title you open **inside** one of those extensions plays from that extension alone, and is never mixed with anything else. The picker lists every installed extension with a search box (match by repo name or by engine) and scrolls, so it stays usable with a couple of hundred installed. The card spells both rules out in two lines.

### Fixed

- **The loading screen's aura ring being a circle.** It was a fixed 300dp *oval* drawn over a rectangular card, so it crossed the card at four points and read as a stray outline. It is now a rounded rectangle that wraps whatever card the chosen style put up ÃÂ¢ÃÂÃÂ the same ring a poster card wears ÃÂ¢ÃÂÃÂ so with the poster card it rings the poster, and with Minimal it rings the title. The gallery frame also sits further out (22dp instead of 14dp), so the line reads as a frame *around* the cover instead of an edge *on* it.
- **The 3D tilt effect not looking 3D.** The tilt set the camera distance to `14 ÃÂÃÂ screen density`, which on a normal phone put the camera roughly five times *further* from the card than Android's default ÃÂ¢ÃÂÃÂ almost no perspective at all, which is exactly why it looked like a flat, slightly slanted picture. The camera is now close to the card and the angles are larger, and the leaning edge catches a highlight while the far edge falls into shade, so the two sides visibly sit at different depths.

### Changed

- **A new default loading screen.** A fresh install now shows the title's **poster card** with a **sheen** sweeping across it while a server is found (it used to be the plain Cinematic backdrop with no treatment). Both are ordinary settings, so anything you pick yourself still wins.
- **Smoother scrolling, tapping and settings.** Several pieces of the drawing path were doing repeated work per poster per frame:
  - the soft halo behind each poster was also running Android's blur filter, which builds a separate offscreen render layer for **every** poster on screen ÃÂ¢ÃÂÃÂ the single most expensive thing a scrolling grid did. It is gone; the halo is the same tiny, already-soft decode, so it looks the same and costs a fraction.
  - every poster cell read its own copy of the poster styling out of settings ÃÂ¢ÃÂÃÂ a Home feed with three rows of twelve visible posters held about thirty-six live settings subscriptions and re-mapped all of them on every settings write. Styling is now read once per row (or per grid) and handed down.
  - the Home feed rebuilt its row list ÃÂ¢ÃÂÃÂ and a fresh key string for every row ÃÂ¢ÃÂÃÂ on every recomposition, i.e. on every scroll step. It is built once per change now, and the shelves share a content type so Compose can reuse them as they scroll off and on.
  - the same for the Search results and a "Show all" catalog grid, which both rebuilt their deduplicated item list per cell.

## 0.7.0

Playback starts the moment there is something to play, a title can now be searched through the extension you opened it from and no other, the loading screen has real effect options, and the poster halo shows on every phone.

### Added

- **A "Playback & Servers" settings folder.** It holds the new Server search option and the playback-start choice, so "what plays, and when" is in one place.
- **Server search: "Search all installed extensions".** On by default (how Hikari has always worked): a title is searched across every extension you have installed, and the server list gathers what all of them found. Turn it off and a title is only ever searched through the extension you opened it from ÃÂ¢ÃÂÃÂ the way CloudStream works ÃÂ¢ÃÂÃÂ with no other extension contacted, no background search, and no episode list borrowed from another site.
- **Loading screen effects.** The Loading screen setting now has an Effect of its own, with the same kind of signature treatments the poster styling has: **Sheen** (a band of light sweeping across the card), **Aura ring** (a breathing accent ring behind the name), **Gallery frame** (a hairline mount around the card) and **Accent glow** (a pool of light swelling behind the title). They work with any of the four styles, so "Minimal + gallery frame" or "Spotlight + sheen" is one setting each.
- **A retry when an episode list will not load.** If an extension cannot answer with the episode list, the page now says so and offers **Try again**, instead of claiming the series has no episodes.

### Fixed

- **The app becoming "buggy" until it was closed and reopened.** Adding or removing a website in the extensions screen could hang the app's settings storage permanently: the write waited for a read of its own data that could never be answered, and because that write never finished, every later setting ÃÂ¢ÃÂÃÂ and the episode lookup on a series page ÃÂ¢ÃÂÃÂ queued behind it forever. That is the reported "I click a series and it shows no episode, and every setting I pick stays on the old one, and it is only fixed by closing the app". The read now happens before the write.
- **Settings that would not stay put.** A settings save that failed was invisible: the choice silently reverted and nothing anywhere said why. Saves are now retried, and one that keeps failing is written to the log with the reason and shown as a message, so a device with no free space says so instead of looking like the app ignores its settings.
- **A slow app open.** Two places read the settings synchronously while the app was starting, so a settings file that was slow to answer held the launch screen with no way forward. Both now have a limit, the app comes up either way, and the log records how long the start took and which step was slow.
- **The poster blur/halo not showing for some people.** The soft coloured halo behind a poster was drawn with Android's blur, which only exists from Android 12 ÃÂ¢ÃÂÃÂ so identical settings gave one phone a glowing halo and the next one flat artwork. The halo is now drawn from the artwork itself, which works on every Android version, and the Dynamic blur slider is a real gradient of softness on all of them.
- **A series that showed no episodes.** An empty episode list was treated as final for the page: one cold extension (the first call to an Aniyomi extension loads its whole APK; a plugin has to start its runtime) or one dropped request left "Episodes (0) ÃÂ¢ÃÂÃÂ No episode list available" over a show that has plenty, and only reopening the app cleared it. The lookup is now retried, and if it still fails the page says it could not load the list and offers a retry ÃÂ¢ÃÂÃÂ it no longer presents a failure as "this show has no episodes". A cancelled lookup can also no longer be mistaken for an empty one.
- **Waiting on the loading screen while servers were already in hand.** With "play as soon as the first server is found" selected, playback still waited for the extension the title was opened from ÃÂ¢ÃÂÃÂ up to 45 seconds ÃÂ¢ÃÂÃÂ even with dozens of servers ready from other extensions, which is the reported "it found 70 servers and was still searching instead of playing". The extension you opened the title from now gets a three-second head start: if it answers, its server plays as before, and if it does not, playback starts on the best server available while the rest of the search keeps running and its finds keep appearing in the server list.

### Changed

- **A new look out of the box.** A fresh install now starts on the styling people ask for: the coloured halo and gallery frame on posters (blur 15, corners 28, titles and score badges on, glass trim on), the side-by-side **Showcase** featured banner, the **Art + poster** detail header, and the **Neon** player skin. Every one of them is still a normal setting ÃÂ¢ÃÂÃÂ a choice you make yourself always wins.

## 0.6.9

Nothing a search starts is dropped any more ÃÂ¢ÃÂÃÂ for nuvio, and for every other extension ÃÂ¢ÃÂÃÂ and the Sources line now tells the truth about nuvio while its engines are still starting.

### Fixed

- **The first play showing every server except nuvio.** Nuvio sources are asked differently from the rest (they resolve from a TMDB id, with no title search), and they were the one kind with no second chance: on a cold start each nuvio source has to boot its own JavaScript engine, which makes them the slowest thing in the whole lookup ÃÂ¢ÃÂÃÂ so when the search's time ran out, whatever had not answered was cancelled and forgotten. Their servers then showed up on the *next* press of Play, against engines that were warm by that point. That is the "first time no nuvio server showed, second and third time it showed" half of the report, and it is what this fixes: a nuvio source that timed out, failed, or was cut off mid-request is now asked again in the background while the film plays, and whatever it finds is added to the list you are watching. Every other extension already worked this way, so this now holds for all of them ÃÂ¢ÃÂÃÂ hikari, cloudstream, skystream, aniyomi, stremio and nuvio alike.
- **"Search done" while nuvio was still starting.** The Sources line counted only the other extensions ÃÂ¢ÃÂÃÂ nuvio sources appeared in none of its numbers ÃÂ¢ÃÂÃÂ so it could say the search had finished while the nuvio engines were still booting and the nuvio tab was still missing. The line now counts every extension that was asked, nuvio included ("Nuvio 13 of 13"), and keeps reading "still searching" until they have answered.
- **Repos skipped without a reason being given.** Two searches of the same title, minutes apart, asked 238 extensions and then 140: the ~100 that went missing were Hikari repos sitting behind a Cloudflare check, which the app drops on purpose for ten minutes (re-asking a wall only wastes the phone's time). The drop was meant to be invisible in the server list ÃÂ¢ÃÂÃÂ but it was invisible in the log too, so the only way to find out was to guess. The count and the reasons are now printed together on every search, from that search's own records, so the numbers always add up and `cf-skip=104` says exactly what happened.
- **Unfinished work that was waiting for a free slot being lost.** When three background searches were already running, a fourth hand-off was refused ÃÂ¢ÃÂÃÂ and the repos it was carrying were simply dropped: never asked, never shown, recoverable only by leaving the player and pressing Play again. Unfinished work is now recorded per title and picked up the moment a background slot frees; and pressing Play yourself always retries it.
- **Installed extensions disappearing.** Installing, updating or removing an extension rewrites the whole installed list, and doing that from a copy made a moment earlier meant two of them at once could overwrite one another ÃÂ¢ÃÂÃÂ so an extension could vanish from the app (which is also why one search could ask 140 extensions and the next 238). Every write to that list is now a locked read-modify-write, and every change to it is written to the log with its size, enabled count and per-engine split.

### Changed

- **One retry mechanism instead of two.** The title's own extension used to have a private "ask me again" path of its own; it is now re-asked by the same mechanism as everything else, which means it cannot be asked twice at once and no provider is left out because of the family it belongs to.
- A nuvio source that answers "I have nothing for this episode" is not re-asked (asking again only spends its time); only a source that never really answered is.

## 0.6.8

The search no longer stops working when an extension freezes, servers start resolving while the search is still going, and everything you read ÃÂ¢ÃÂÃÂ title, description, episode names ÃÂ¢ÃÂÃÂ stays in the language you chose.

### Fixed

- **A search that stopped and never recovered.** An extension's request is a plain blocking call, so when one froze while starting up (a cold plugin, an Aniyomi APK, a locked-up runtime) nothing could interrupt it: its slot was given back but the call stayed parked, no server ever arrived, and the search sat on the same count ÃÂ¢ÃÂÃÂ "30 still searching" ÃÂ¢ÃÂÃÂ for as long as you looked at it. Backing out of the player and pressing Play again was the only way out, because that asks the same extensions again with fresh calls. The app now watches for that: if nothing at all answers for 25 seconds it ends the stuck attempt, asks every extension it got no answer from again in the background, and the search carries on by itself. Frozen extensions are also no longer blacklisted for the whole session ÃÂ¢ÃÂÃÂ they are left out for two minutes and then asked again, which is what makes the automatic retry work.
- **"Still searching" that never went to "done".** The background search that keeps asking the extensions a pass did not reach was allowed to run 10 minutes per round for up to 6 rounds, so the Sources panel could honestly read "still searching" for the better part of an hour while the film played. It is now two rounds of two minutes, an extension that takes more than 45 seconds no longer holds a round open, and a search whose progress has not moved for a minute is reported as finished instead of frozen.
- **Description and episode names turning English with a language chosen.** With a TMDB language selected, the page's title was translated but its description came from the extension (English), and the player's episode line showed the extension's English episode name ÃÂ¢ÃÂÃÂ so the page read French and the player read "Episode 2 ÃÂÃÂ· First Dance". TMDB localizes the title, the description and the episode names in the same response, all three are now shown in your chosen language, and an extension's own text only fills a gap instead of replacing it.
- **A page renaming itself after it opened.** An extension's own metadata was allowed to overwrite the page's title, so a page opened in your chosen language could flip back to the site's English name once the extension answered. The page now keeps the name you opened it with; every extension search still goes out with the original name in the background, which is what finds it on sites that only index it in English.

### Changed

- **Servers start resolving while the search is still running.** A repo that matched the show used to wait for every other extension to finish searching before its links were resolved ÃÂ¢ÃÂÃÂ up to 45 seconds of doing nothing on a cold start, which is why the first play of a title sat on the finding-server card for a minute and the second play (with the extensions already warm) was instant. Extraction now starts the moment a repo matches, in the order you would want it: the extension you opened the title in first, then extensions that have already given you servers, then the rest.
- **Extensions are asked in waves instead of all at once.** Every installed extension still gets asked, but no longer at the same instant: a phone cannot cold-start a hundred plugin runtimes at once without them locking up, which is what caused the freeze above. The first wave is a few repos, and the waves widen only while answers are still coming back.
- **A server from a repository is only accepted for the right show and the right episode.** A repo entry that names only a word from the title you asked for ("Renegade" for *Renegade Immortal*) is rejected now ÃÂ¢ÃÂÃÂ that was how an unrelated video's server could appear ÃÂ¢ÃÂÃÂ while a repo that names the show more fully, or numbers its rows its own way ("Ep 148", "148", "ÃÂ§ÃÂ¬ÃÂ¬148ÃÂ©ÃÂÃÂ"), still matches. An entry whose own name states a different episode number than the one you are playing is rejected too, so a repo cannot hand you another episode's video.


Smaller downloads: Hikari is now built for each phone processor type, and the emulator-only builds are gone.

### Changed

- **Emulator-only processor builds removed.** Every release used to carry native libraries for x86 and x86_64 as well. Those processors only exist in Android emulators, so no phone could ever load them ÃÂ¢ÃÂÃÂ they were simply a large part of every download. Only arm builds are produced now, which makes every APK smaller.
- **Three APKs per release instead of one.** Each release publishes `hikari-arm64-v8a.apk` (64-bit phones, which is every phone sold today), `hikari-armeabi-v7a.apk` (older 32-bit phones) and `hikari.apk` (universal ÃÂ¢ÃÂÃÂ contains both, and works on any device). Download the file for your phone to use less data; if you are not sure which you have, the universal one is always correct.
- **The in-app update downloads the right build by itself.** The update dialog now fetches the APK for your phone's processor instead of the universal one, so updating uses less data as well.

## 0.6.6

The extension a title was opened from now gets to play it, an extension that stops responding can no longer freeze the server count, and the loading screen is never a plain black frame.

### Added

- **Your own extension plays first.** When you open a title inside an extension, that extension's server is placed at the top of the server list, and playback waits for it to answer before falling back to a server from anywhere else. If it turns out to have no link for that episode, playback starts on the first other server right away instead of waiting.
- **A loading screen with no artwork now has a background.** Titles whose source provides no poster or backdrop used to spend the entire server search on a black screen. The detail page and the player now show a dark gradient wash in its place, so a search in progress is clearly visible.

### Fixed

- **The wrong server playing.** The server list was ordered only by which extension answered fastest, so a title opened from one extension could start playing a same-named video from a different one, and the correct server did not even appear in the list. Servers are now ordered with your extension's first.
- **Playback only working on a second attempt.** An extension's first request for a title has to start its runtime and open the site's session, which is far slower than the requests that follow. If that first request timed out it was discarded and never repeated, so a title looked like it had no working server until you tried again. The extension is now asked with a short probe followed by a full retry, and if the search still ends without an answer from it, it is asked once more in the background and anything it finds is added to the playback already running.
- **The server count freezing on "still searching".** An extension that stopped responding kept its place in the running count forever, so the search appeared stuck and only recovered after leaving the page and starting again. A stalled extension is now marked as stopped responding and removed from the count.
- **Search pages being accepted as results.** Some sites return the search request itself as the page title, which means the text you searched for appears inside it and it can score as a valid match. Page titles that are really web addresses or query strings are no longer accepted.
- **Playback failing with no explanation of why.** The log now records which extension was asked, what it answered, and whether playback stopped waiting for it, so a server that never replied can be identified instead of guessed at.

## 0.6.5

Test build ÃÂ¢ÃÂÃÂ the search stops claiming it has finished while it is still working, the repos a pass never got to (or was cut off from) are handed to the background sweep on **every** exit, a tap that lands during that sweep joins it instead of re-running 250 extensions, and two reported crashes are fixed: the page no longer re-plays itself after backing out of the player, and a personal catalog with a catalog listed twice no longer takes the screen down.

**"Search finished" is only said once the search really is finished.** Reported twice now: "see it again saying search finished on 5 servers, but on second click it shows all lots of server ÃÂ¢ÃÂÃÂ why are you not fixing it". The count was never wrong; the **verdict** was. A lookup can come back with servers and no verdict at all ÃÂ¢ÃÂÃÂ either it was cut short, or (the common case) it had joined the detail page's own still-running pass and came back before that pass did ÃÂ¢ÃÂÃÂ and the flow announced "search finished" over it anyway, while that pass went on pushing servers into the very same list (5 ÃÂ¢ÃÂÃÂ 16 ÃÂ¢ÃÂÃÂ 30 ÃÂ¢ÃÂÃÂ 43 in the log). The words now follow the state: with servers on the list and no verdict the cover reads **"Found N servers ÃÂ¢ÃÂÃÂ still searchingÃÂ¢ÃÂÃÂ¦"**, and it keeps reading that, re-stating the count every time it grows, until the list has been quiet for 12 seconds or a running sweep has ended ÃÂ¢ÃÂÃÂ and only then does it say "Found N servers ÃÂ¢ÃÂÃÂ search finished." A search that is still running can no longer be described as a finished one.

**Every pass now hands its unfinished repos over ÃÂ¢ÃÂÃÂ including a pass that was cut off.** This is the mechanism behind the same report, and the reason the earlier fixes looked like they did nothing. The hand-off to the background sweep (the repos a pass never reached, timed out on, could not load, or matched but whose links were cut off when the pass ended) lived **inside the pass body** ÃÂ¢ÃÂÃÂ so it only ever ran for a pass that reached its own end. In the log that was supplied, that is *no pass at all*: not one of the four passes ever reached its "done" line, because each was **cancelled** ÃÂ¢ÃÂÃÂ the detail screen is re-created when you back out of the player, rotate, or re-open the title, and its viewModelScope dies with the pass it started. The hand-off now sits in the pass's `finally`, which runs on every exit ÃÂ¢ÃÂÃÂ normal return, throw, or cancellation ÃÂ¢ÃÂÃÂ and the sweep it starts lives on the application scope, so it outlives the screen that started it. The memory-answered repos ("no such title" from a single blank page earlier in the session) are merged into the **same** sweep, so there is one continuation per video and no target is ever silently dropped. Each pass now logs what it did with the leftovers: `pass over: 245 target(s), 20 with servers, 5 server(s) on the list, 168 repo(s) unfinished (pass was CUT OFF early) ÃÂ¢ÃÂÃÂ sweeping them in the background`.

**A tap during that sweep joins it.** The second Play tap used to run all 250 extensions from scratch ÃÂ¢ÃÂÃÂ the "on second click it shows all lots of server" half of the report ÃÂ¢ÃÂÃÂ and it now registers itself on the sweep that is already running: it is handed the servers known so far and receives every new one as it lands, so the list grows in place instead of being rebuilt. That is also what makes backing out and coming straight back feel like the same search continuing rather than a new one starting.

**At most three sweeps run at once.** Handing over the tail on every pass is real work ÃÂ¢ÃÂÃÂ hundreds of extensions to search and extract from ÃÂ¢ÃÂÃÂ so browsing ten titles quickly cannot be allowed to leave ten of these running on a phone. Three may work at a time (enough for the title being watched and the one just left, in both directions); past that a new one is not started and the pass's own list stands, with the reason written in the log: `sweep "ÃÂ¢ÃÂÃÂ¦" not started ÃÂ¢ÃÂÃÂ 3 sweep(s) already running (168 repo(s) left unfinished)`.

**The page no longer re-plays itself when you back out of the player.** "Clicking back button starts loading the loading screen again with server search." Opening a title from History auto-resumes it (that is what makes Continue Watching work), and the once-only guard for that auto-resume lived in the composition ÃÂ¢ÃÂÃÂ so every re-creation of the page (back out of the player, rotation, process rebuild, the same History row opened again seconds later) saw it as "not handled yet" and opened the player **and a fresh server search** again, from scratch. That is how two and three player instances ended up stacked on one episode. The guard now survives recreation *and* is held process-wide for a few minutes, so a re-created page shows its own Play/Resume button instead of starting a search by itself. A deliberate tap still plays, of course.

**Crash fixed: `Key "prov|cs3|ÃÂ¢ÃÂÃÂ¦" was already used`.** From a crash log shared by a user on 0.5.22, thrown the moment he scrolled a personal catalog: `IllegalArgumentException: Key "prov|cs3|753064690|2|SERIES|row:8:0" was already used. If you are using LazyColumn/Row please make sure you provide a unique key for each item.` A catalog source is keyed by the catalog it points at, so a folder holding **the same catalog twice** (written by an older build, or restored from a backup) put two identical keys into the lazy list and took the whole screen down. This is now impossible three times over: duplicate sources are dropped when a collection is loaded, dropped again when its rows are built, and the list keys themselves carry the row's index as well as the catalog's key ÃÂ¢ÃÂÃÂ so even a catalog that somehow arrives twice cannot crash the editor or the collection view.

**The log now says WHY a search asked fewer repos than are installed.** "Installed=Hikari=181" next to "families=Hikari=73" is a question the log could not answer on its own: the second pass of the same title asked 108 fewer Hikari repos than the first, and the only honest answer is *which filter* dropped them. Every pass now prints it ÃÂ¢ÃÂÃÂ `skipped=cf-skip=104,hung=3,origin=1,ÃÂ¢ÃÂÃÂ¦` ÃÂ¢ÃÂÃÂ so "my repo was never asked" is answered in one line, and a repo sitting behind a Cloudflare wall is visibly different from one that was starved of a slot by the pass's own budget.

## 0.6.4

Test build ÃÂ¢ÃÂÃÂ a stalled server no longer stops the search, a Play tap opens the player once, a thin early result keeps searching, personal-catalog covers can be cropped and wear the poster effect, the loading card has four looks to choose from, and the detail page's title has air under the artwork.

**A server that isn't responding no longer ends the search.** Reported as "it said the server is not responding, so why did it get stuck and stop all the other server searches". When the only server found so far never starts, the player used to put up the failure panel and call it done ÃÂ¢ÃÂÃÂ even though the cross-extension pass and its background sweep were still finding servers, and would have streamed them in a minute later. Now a stalled server is marked (its URL tried, its host failed for the session, so no failover hands it back), and **the player waits for the search instead of failing**: whichever other server lands first starts automatically, and the cover says "X isn't responding ÃÂ¢ÃÂÃÂ looking for another serverÃÂ¢ÃÂÃÂ¦" while it waits (that line also survives the search's own progress text, which used to overwrite it). The honest failure panel appears only once the search really is finished and nothing new arrived. The same is true of a dead link after a failover: `refreshSources` used to report failure after its own fixed wait, regardless of whether the whole search was still running.

**A Play tap opens the player exactly once.** "When I press Play it loads 3 instances of the same page ÃÂ¢ÃÂÃÂ I press back and the same server-loading page comes up again, every time, on every title." That was the player activity being launched more than once per tap and stacked: the immediate launch (before any server existed) did not arm the once-only guard, so when the user backed out of the player the guard was false again, and the first server that arrived afterwards launched a second copy ÃÂ¢ÃÂÃÂ and a third, one per provider batch. The guard is now armed by the immediate launch itself, so every later server is appended to the live session the player is already listening on, never a new activity.

**A small early result keeps searching instead of saying "finished".** "It says 4 servers and search finished, then on the third tap it searched many servers; another title said 2, and the fourth tap found 36." The difference was which repos a pass answered **out of memory**: a session-wide "no such title" record is created by a single blank page, and repos answered from it are never really asked ÃÂ¢ÃÂÃÂ so a pass can come back in seconds with two or three servers and look complete. Now a pass that returns **fewer than six** servers while repos were answered from that record is treated as unfinished: those repos are re-asked for real in the background and **every server they find streams into the same list** the player is already showing. "Search finished" is only said once that pass is over, and the cover reads "Found N servers ÃÂ¢ÃÂÃÂ still searching the remaining extensionsÃÂ¢ÃÂÃÂ¦" until then, so the count on screen is a running total rather than a result that later jumps to 36.

**Personal-catalog covers: crop, and the poster effect.** There was no crop button, so a long portrait photo in a 16:9 tile (or a wide shot in a poster tile) could not be adjusted ÃÂ¢ÃÂÃÂ the image was simply cut wherever the tile's shape landed. A cover now has a **Crop & zoom** button beside "Choose from storage": the picture opens at exactly the shape of the tile it is going into, and dragging/pinching (or the zoom slider) frames it while a live preview shows precisely what the tile will draw. The crop is computed from the same scale and offset as the preview ÃÂ¢ÃÂÃÂ it is the viewport ÃÂ¢ÃÂÃÂ so what is on screen is what is kept, and the source's EXIF orientation is applied first, so a phone photo is not saved on its side. The cover also **wears the user's own poster styling** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Poster styling): the rounding, the halo, and the chosen effect ÃÂ¢ÃÂÃÂ aura ring, 3D tilt, sheen, glow, spotlight or gallery frame ÃÂ¢ÃÂÃÂ now apply to a personal catalog's pictures just as they do to a TMDB poster, instead of the plain rectangle they used to be.

**Four looks for the "finding your server" card.** Settings ÃÂ¢ÃÂÃÂ Loading screen now offers **Cinematic** (the backdrop drifting behind the breathing title, the way it has always looked), **Poster card** (the title's own poster on a glass pane with a progress bar), **Spotlight** (no artwork ÃÂ¢ÃÂÃÂ the title in a pool of accent light) and **Minimal** (flat and quiet: a spinner and the status line). One choice covers both screens that show the card ÃÂ¢ÃÂÃÂ the detail page's full-screen cover and the player's own ÃÂ¢ÃÂÃÂ so the hand-off between them never changes the design under the user. Every style keeps the live status line, so nothing is lost by picking the quiet one.

**The detail page's title has air under the artwork.** Marked on a screenshot: the title, its year line and the genre chips began on the artwork's very last row of pixels, so the two read as one block and the title looked pushed up into the header. The first line of the page now starts 16dp below the art, and the genre chips scroll sideways instead of running off the right edge when a title has four long ones.

## 0.6.3

Test build ÃÂ¢ÃÂÃÂ Default is the curved glass again, the server box has room around its rows, the search report says what it means, and a personal catalog can be searched from its own header and picked in the Search tab.

**"Default" is Hikari's look again ÃÂ¢ÃÂÃÂ the curved one.** 0.6.2 added a Default that was a plain, flat box, which is not what was asked for: the look asked to be the default was the **curved glass pane** ÃÂ¢ÃÂÃÂ the bent sheet the server list loads inside, with the neon running down its two bowed sides. Default now *is* that (the frosted bars, the round glass pills and the accent-ringed play button it always had, on the curved pane), and **Glass is gone from the picker** because it was the same look under a second name ÃÂ¢ÃÂÃÂ listing one look twice is what made the picker read as broken. The list is Default / Minimal / Cinema / Neon; an install that has "glass" stored resolves to Default and looks byte-for-byte the same as before.

**The server box has room around its rows.** Reported from a screenshot: the row pills were flush against the box's left and right edges ("the server roundy UI is fully attached to the box") and the **All** chip's own rounded box was cut by the box's rounded corner. A flat panel has no curve for its rows to follow, so its padding is the only inset there is ÃÂ¢ÃÂÃÂ and it had none: a row's cap was laid out at the panel's edge and sliced by the silhouette. The panel now keeps 8dp of air on both sides, and the top of the content clears the corner each skin actually has (the needed inset is solved from the corner radius, so an 18dp corner and NEON's 26dp one both come out right). The box is also **longer** ÃÂ¢ÃÂÃÂ 0.97 of the window (0.95 for the curved pane) against the old 0.95/0.93, cap raised to 560dp ÃÂ¢ÃÂÃÂ so a long engine name, its quality and its host fit on one row. The height fit measures the content at the width it will really get, so the last row is not clipped off the bottom any more.

**The cross-extension report says what it means.** "82 no answer in time" read as a verdict about the *title*; it is a statement about the *repos* (they were still working when the pass's budget ran out, or their turn never came), and they are re-asked by the background sweep while the video plays. The line now reads in plain words ÃÂ¢ÃÂÃÂ "didn't answer in time", "don't carry it", "couldn't load", "not searchable", "have it, no links", "stopped responding" ÃÂ¢ÃÂÃÂ and the tallies are shown **whether or not servers came back**, because (in the user's words) that line is how you can tell the app really is asking every installed extension. It also no longer says "done" while a sweep is still running: the state is "N still searching" or "pass over, still searching" until the search really is over.

**A search inside a catalog.** The header of a catalog page ÃÂ¢ÃÂÃÂ the folder/collection page titled with the catalog's name, the screen the marked screenshot shows ÃÂ¢ÃÂÃÂ now carries a magnifier beside the title. It opens the Search tab scoped to that catalog, so a title can be looked for across exactly the sources that catalog holds (Amazon, HBO, whatever the folders were built from).

**And your catalogs are in the Search tab's provider row.** The row listed only installed extensions, so the catalog the user had just built in Settings ÃÂ¢ÃÂÃÂ Personal Catalog creator could not be picked there to search inside it. There is now a chip per saved catalog (named from the collection, tinted with the tertiary accent so it cannot be mistaken for an extension of the same name), selectable alone or beside extension chips. Picking a catalog searches **that catalog** ÃÂ¢ÃÂÃÂ the extension sweep is skipped rather than quietly searching everywhere ÃÂ¢ÃÂÃÂ and the search box and the status line name the scope ("Search in abcÃÂ¢ÃÂÃÂ¦"). Searching a catalog with nothing else selected shows what is inside it; tap a title and the detail page finds its streams as usual.

**Home's header no longer sits on the hero banner.** The header (Hikari, its tagline, the search / translate / web-view buttons) was drawn *inside* the banner's box, over the artwork; with the short "Compact strip" banner the two text blocks ended up jammed together and the buttons sat on the picture. It is now its own strip above the banner, so the banner starts below it and no hero style can collide with it. While a **collection** is picked, the magnifier also offers "In \<collection\>" beside "Global search".

**Checked while here: the search key is the original title.** Every provider query in the app ÃÂ¢ÃÂÃÂ the cross-extension pass, the per-extension chips, the episode-list fallback, the yt-dlp last resort, the collection rows and the collection search ÃÂ¢ÃÂÃÂ asks for `MediaItem.searchTitle`, which is the title's ORIGINAL (English) name whenever TMDB knows one, and the displayed name otherwise. Changing the TMDB language therefore changes what is *shown* and never what is *searched for*, which is why a Spanish-language install finds the servers that index the original name.

## 0.6.2

Test build ÃÂ¢ÃÂÃÂ the search asks the right name, the panels take the shape of the skin you chose, and a personal catalog gets a search of its own.

**The localised title was breaking the search, everywhere.** Change the TMDB language and the app translates the names it shows ÃÂ¢ÃÂÃÂ correctly. But that translated name was then used as the *search key*: the whole cross-extension pass (CloudStream, Hikari, Nuvio, SkyStream, Aniyomi ÃÂ¢ÃÂÃÂ two hundred and fifty repos) asked every one of them for a title no site, no catalogue and no extension has ever heard of. What that looked like from the outside was "I switched the language to Spanish, the film is renamed, and now it says there is no extension for this movie", plus a large share of the "no playable sources" reports where the same title had played fine before.

- A TMDB item now carries both names: the **display** title (what you read, in your language) and the **original** one (what the extensions index). Every provider lookup ÃÂ¢ÃÂÃÂ the cross pass, the match-confidence check, the episode-list fallback, the yt-dlp last resort, the provider remap on a detail page, the shelf cell that searches the extension it was opened from ÃÂ¢ÃÂÃÂ searches the original, and falls back to the display name when there is no original.
- The name pair is resolved once, from TMDB, whatever route the title came in by: a preset row, a collection row, a hand-built one-title source, an imported list, the Search tab, the Library, or a detail page opened straight from a click. A detail page whose origin extension is gone now tries **both** names before it gives up, so it stops dead-ending on a title every other language finds.
- The page keeps showing your language: the origin extension's own `/meta` answers with its own (English) title, which used to flip the page back out of the language you chose the moment it loaded ÃÂ¢ÃÂÃÂ the row's name is kept, and the original name rides along on the item for the lookups.
- One-title sources added through the collection editor carry it too, and a collection search matches either name, so "Avengers: Endgame" finds "Vengadores: Endgame".

**A "Default" player UI.** The picker offered Glass, Minimal, Cinema and Neon ÃÂ¢ÃÂÃÂ all of them a look of Hikari's. There is now a **Default**: plain scrim bars, ordinary rounded buttons, a solid play button, no glass and no glow. It sits first in the list, and the stored fallback for an install that has never chosen stays Glass, so nobody's player is restyled behind their back.

**Each skin now shapes the dialogs its own way.** The Source / Quality / Audio / Subtitles / Speed sheets were already skin-aware, but three of the four skins were the same rounded slab with a different corner radius. They are now distinct shapes: **Default** an ordinary opaque card with a plain hairline; **Minimal** a flat slab with no edge line at all; **Cinema** a squarer deck with a harder edge; **Neon** a fully-rounded card edged in the accent; **Glass** unchanged.

**The panels fit their contents.** The hint line above the panel is three lines instead of two ÃÂ¢ÃÂÃÂ the cross-extension status ("Asked 254 other repos (Aniyomi 13, CloudStream 57, Hikari 181, SkyStream 3) ÃÂ¢ÃÂÃÂ done, 5 with servers") is exactly three lines on a phone and was being cut mid-fact. The panel itself is wider (0.95 of the window for a flat skin, 0.93 for the glass pane, and no longer capped against the window's height on the short axis, which is what kept the five engine chips wider than the panel in landscape) and taller, so the engine chips and the longer server names fit on one line.

**A personal catalog can be searched.** The folder editor's header now carries a search button ÃÂ¢ÃÂÃÂ the same idea Home's header has ÃÂ¢ÃÂÃÂ opening a search over TMDB's movies and series: type a name, see the posters, tap to add that one title to the folder (tap again to take it out), several in a row. Nothing else about the folder changes; each pick is an ordinary one-title source.

**And your own catalogs show up in Search.** The Search tab's "From your collections" row matched imported lists and hand-built TMDB sources, but skipped the third kind of source a folder can hold ÃÂ¢ÃÂÃÂ an **extension catalog** you filed into your own catalog ÃÂ¢ÃÂÃÂ which is the usual way a personal catalog is built, and therefore the reason the row never appeared. Those are now probed through the very code path the folder's own rows use, under the same eight-source network budget and the same gate, and the row fills in as each source answers (an imported list is instant; a catalog behind a server is not) instead of waiting for the slowest one.

**The search stops writing off repos it never really asked.** When a lookup comes back with nothing at all, the extensions it answered out of the session's own "no such title" record ÃÂ¢ÃÂÃÂ the least trustworthy answer in the search, since one blank page creates one ÃÂ¢ÃÂÃÂ are asked for real in the background instead of the app declaring there is nothing to play. The record's lifetime is also cut from five minutes to three, so a wrong one heals while you are still watching.

## 0.6.1

Test build ÃÂ¢ÃÂÃÂ the search stops getting stuck, the player's panels learn the player's skin, and a catalog can hold one title. Plus: no extension gets to sell you anything.

**A search can no longer wedge itself.** The report was specific and infuriating: the same episode sometimes came back with a dozen servers, sometimes with two, sometimes only Nuvio's; sometimes the sweep froze at "87 of 159" and never loaded another source. The cause was one bad extension. A third-party plugin that blocks inside its own `synchronized` code can never be cancelled ÃÂ¢ÃÂÃÂ nothing inside the call ever runs again ÃÂ¢ÃÂÃÂ and until now such a call held its search slot for the rest of the session: a handful of them shrank the gates until the sweep had no room left to ask anyone, which is exactly "it found everything the first time and almost nothing the second". Now:


- Every gated cross-extension call is registered as in-flight with the provider it belongs to, and a watchdog (every 15s) refunds the slot of any call older than 200 seconds and marks that provider as hung ÃÂ¢ÃÂÃÂ for the rest of the session it is skipped before its slot is ever taken. A wedged extension can no longer spend the budget of the ones that work.
- The sweep no longer silently drops repos it ran out of budget for: the leftovers are collected and asked in a **second round**, up to six rounds, skipping anything hung. The episodes that used to reach "146 other repos asked" and stop now finish the list.
- A hung provider is named on the player's report line ("stopped responding earlier") instead of just quietly missing from the results, and the stream ledger that remembers what a server once returned now lasts the whole session (an hour) rather than 15 minutes, so a server found once stops flickering in and out of the list.

**The player's panels follow the player's skin.** Source, Quality, Audio, Subtitles, the subtitle-style editor and the loading card were always the curved neon glass pane, whatever skin was chosen ÃÂ¢ÃÂÃÂ a minimal player that opened a neon bubble the moment you tapped anything. Each skin now has its own panel: **Minimal** gets a flat, quiet, hairline-bordered sheet; **Cinema** a flat, near-black deck; **Neon** the accent-tinted glass; only **Glass** keeps the curved pane with its glow. The halo, the width and the row bending follow the same decision.

**The subtitle-style editor fits and scrolls.** Its rows (presets, text colour, weight, outline, shadow) were laid out in a fixed row, so "Custom" pushed the swatches off past the rounded edge ÃÂ¢ÃÂÃÂ invisible and unreachable, since the panel could not scroll sideways. Each row's controls now live in a horizontally scrollable strip with the label kept to one ellipsized line, so every option is reachable at any text size.

**Personal catalogs can hold a single title.** The TMDB source picker could build a studio, a network, a list, a person, a director or a custom query ÃÂ¢ÃÂÃÂ but not simply "this one film" or "this one show", which is the most obvious thing a personal catalog is for. There is now a **Movie or series** source: type a name (or paste a TMDB id or link), pick the title from the results, and the row is that title. One query matches both shapes, so each result says which it is, and the source remembers it.

**Search finds your own catalogs, and says which one.** A title you imported or built into a personal catalog was invisible to Search ÃÂ¢ÃÂÃÂ Search only ever asked extensions. Results now open with a **"From your collections"** row: the titles your own collections carry, matched by name, each labelled with the collection (and folder) it came from, in front of the provider grid. Imported lists are matched with no network at all; a hand-built TMDB source answers from its first page under a short timeout, so the local half of a search can never hold the network half up.

**Extensions no longer get to sell you anything.** A repo or an extension that hangs a "goal achieved ÃÂ¢ÃÂÃÂ send extra love ÃÂ¢ÃÂÃÂ watch an ad to support" card, a ko-fi or Patreon button, or a donation link off its content had it rendered inside Hikari. Not any more:

- A navigation to a donation host (ko-fi, Buy Me a Coffee, Patreon, PayPal, GitHub Sponsors, Open Collective, Liberapay, Traketeer, Saweria, Sociabuzz, GoFundMe, Kickstarter and the rest) or to a donate/sponsor path on any host is **refused before it loads**, in the in-app browser and in every link that opens one ÃÂ¢ÃÂÃÂ with "Blocked a donation page" instead of the pitch.
- A page that DOES load has its promo blocks hidden by an injected cleaner: the usual money classes and ids, and ÃÂ¢ÃÂÃÂ so a card with no telltale class still goes ÃÂ¢ÃÂÃÂ any plausible box whose text is only a funding ask and which contains a link or button. Real prose stays (a sentence that merely mentions support is not a donation card), and a video is never touched.
- Extension-supplied text is cleaned before it is drawn: repo and plugin descriptions in the Extensions screen have markup and donation links stripped and go blank when that is all they were, and a promo-only header or info row an extension pushes into its own settings screen is dropped.

**Kept smooth while doing it.** The promo cleaner runs at most once every 400ms (an ad-heavy page mutates constantly, and walking its links on every mutation is work the page cannot afford), a search probes at most eight network-backed catalog sources ÃÂ¢ÃÂÃÂ imported lists cost nothing and are always all read ÃÂ¢ÃÂÃÂ and a hung extension no longer spends the search slots of the ones that work, which is what made a sweep start fast and end up crawling.

## 0.6.0

Test build ÃÂ¢ÃÂÃÂ the app gets a wardrobe. The big surfaces are now yours to shape: the Featured banner on Home, the header a title page opens with, the decoration on every poster, and the player's own control shell. Plus one new way to fill a folder: **import a list of titles** from JSON.

**The Featured banner, in four shapes** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Featured banner)

- **Carousel** ÃÂ¢ÃÂÃÂ the 16:9 cards that peek in from the sides, unchanged as the default.
- **Spotlight** ÃÂ¢ÃÂÃÂ a full-width cinematic banner: the title set large over the artwork, the plot line under it, a score chip, and a scrim that lifts the type off the picture.
- **Compact strip** ÃÂ¢ÃÂÃÂ a short 148dp band with the title and a round play button, so the rest of the feed starts sooner.
- **Showcase** ÃÂ¢ÃÂÃÂ the poster beside the details in a glass card instead of behind them, so the artwork is never cropped. This is the one for the people who care what the poster looks like.
- Three independent switches for what the banner says: the **plot line**, the **score badge** and the **metadata** (year, runtime, seasons, genres). A style with no room for something simply ignores its switch, and each style's description in the picker says which.

**The details header, in five shapes** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Details header)

The picture a title page opens with: **Wide** (the original 16:9 band), **Side by side** (a shorter band with the poster on the left and the back button moved to the top-right), **Tall** (portrait 3:4 art for series), **Poster** (the poster standing in front of a dimmed copy of itself), and **Plain** (no header art at all, just the back button ÃÂ¢ÃÂÃÂ the fastest and the lightest on data). Every shape keeps the same back button, the same title block and the same play button beneath it; only the art above them changes.

**Seven poster effects** (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Poster styling ÃÂ¢ÃÂÃÂ Poster effect)

- **Glow** ÃÂ¢ÃÂÃÂ a coloured halo bleeding around the artwork (the blur slider, raised past it).
- **3D tilt** ÃÂ¢ÃÂÃÂ the cards lean back towards the viewer, as if held at an angle.
- **Sheen** ÃÂ¢ÃÂÃÂ a band of light sweeping across the art.
- **Aura ring** ÃÂ¢ÃÂÃÂ a breathing accent ring around the card.
- **Spotlight** ÃÂ¢ÃÂÃÂ an accent light behind the card with a scrim over the bottom of the art.
- **Gallery frame** ÃÂ¢ÃÂÃÂ the art inset behind a hairline mount, the way a print is framed.
- **None** ÃÂ¢ÃÂÃÂ the plain artwork, and still the default.

The two animated effects run off a single animation clock per card, and every animated value is read inside the drawing layer rather than in composition, so a moving sheen repaints a card's layer and nothing else ÃÂ¢ÃÂÃÂ no recomposition per frame, no cost to scroll. Effect, blur, corners, titles, score badges and glass trim compose together rather than replacing each other.

**Four Player UI skins** (Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player UI)

- **Glass** ÃÂ¢ÃÂÃÂ Hikari's existing player, untouched: frosted bars, round glass pills, the accent-ringed play button.
- **Minimal** ÃÂ¢ÃÂÃÂ no panels at all; the title and the controls float on the picture over nothing but a whisper of a scrim (VLC-like).
- **Cinema** ÃÂ¢ÃÂÃÂ a solid rounded deck under the picture with square control plates and a solid accent play button, in the spirit of a desktop player.
- **Neon** ÃÂ¢ÃÂÃÂ the decks become floating rounded cards, clear of the screen edges, with accent hairlines and a glowing play button.

A skin changes presentation only ÃÂ¢ÃÂÃÂ backgrounds, metrics, the play button's decoration ÃÂ¢ÃÂÃÂ so no button can be lost whatever you pick, and media3's own layout rules (its overflow handling, its minimal-mode thresholds) are untouched. It applies to the next video you open, since the controller is built once when the player starts rather than rebuilt mid-playback.

**Import a list of titles from JSON** (Collections ÃÂ¢ÃÂÃÂ a folder ÃÂ¢ÃÂÃÂ Import a list)

A list that lives outside an extension ÃÂ¢ÃÂÃÂ a Nuvio/Stremio export, a `catalog` response copied out of a browser, a JSON file someone shared ÃÂ¢ÃÂÃÂ now becomes a normal Home shelf. Paste it or open a `.json` file; the parser accepts a bare array of titles, an object with `items`/`metas`/`titles` inside, a Stremio addon catalog, or a manifest/export with several named `catalogs`, and it reads the common spelling of every field (id, imdb_id, tmdb_id, name, title, poster/image/cover/poster_path, background/backdrop, year/releaseInfo/first_air_date, description/overview/plot, genres, imdbRating/vote_average). Bare `/poster.jpg` paths are expanded against TMDB's image host, and `ttÃÂ¢ÃÂÃÂ¦` ids are kept as they are.

- You choose what comes in: the sheet lists every list it found, with its name and how many titles it actually yielded, and adds nothing until you tap.
- Imported titles are stored **inside the collection** (there is no server behind them), each list with its own stable id so renaming or extending one never remounts its row.
- They resolve through TMDB like any other title, so they get real posters, real details and the same server search ÃÂ¢ÃÂÃÂ and a list that carries no poster still opens and plays.

**An anime's detail page shows its characters, not its voice actors**

TMDB's credit list for an anime is the voice cast ÃÂ¢ÃÂÃÂ a wall of faces and names that mean nothing unless you follow the Japanese dubbing industry. The cast row already knows the character each actor plays, but it leads with the actor. So for an animated title whose original language is Japanese (or which TMDB marks as from Japan), the characters are fetched from AniList instead: every character with its portrait on top and the Japanese actor who voices it underneath, sorted by relevance. The row's heading switches from "Cast" to **Characters** so it is obvious which list is on screen, and tapping a character searches their **actor** (or their name when no actor is listed), which is the thing that actually searches well.

- **Only a confident match is used.** The title and the year both have to agree with the search hit (the year within two, since a season can start either side of its show). A hit that cannot be confirmed ÃÂ¢ÃÂÃÂ including a title AniList simply spells differently ÃÂ¢ÃÂÃÂ returns nothing, and the row quietly keeps TMDB's voice cast. A wrong show's characters would be worse than the right cast.
- **Decoration only, like the rest of the background metadata:** it runs off the main thread, goes out on the quiet HTTP client so AniList can never raise the "verification needed" banner, and a failure contributes nothing.
- **Cached** in memory and on disk ÃÂ¢ÃÂÃÂ a hit for a month, a miss retried after six hours, the file bounded at 200 entries ÃÂ¢ÃÂÃÂ so a show's characters are fetched once and then instant from any extension that opens it.
- Western animation is left alone: TMDB already lists its voice cast with the character each actor plays, so those rows are correct as they are.

## 0.5.26

Test build ÃÂ¢ÃÂÃÂ full subtitle styling. The captions are no longer just a size and a nudge: text colour, outline or drop shadow with its own colour, a background you can remove entirely, bold/italic, and any font ÃÂ¢ÃÂÃÂ including a .ttf/.otf from your own device. All of it is picked in a new **Subtitles ÃÂ¢ÃÂÃÂ Caption style** panel, and every change lands on the video immediately.

- **Text colour** ÃÂ¢ÃÂÃÂ a real HSV picker (saturation/value square, hue strip, one-tap presets) rather than a colour-wheel stub, with a live caption preview drawn exactly the way the renderer will draw it. The preview shows the outline too, so a colour is judged against video, not against a swatch.
- **Outline / shadow / plain** ÃÂ¢ÃÂÃÂ the edge type plus its colour. (media3 strokes an outline at a fixed width, so there is deliberately no width slider that would do nothing.)
- **Background** ÃÂ¢ÃÂÃÂ a colour picker *with* transparency and a one-tap **Remove**, so the black caption box can be dropped entirely.
- **Bold / Italic** and **Font**: the system families (sans, serif, monospace, casual, cursive) or a font file from your phone. A picked file is copied into the app's own storage and validated, so it survives a restart and a file that gets moved afterwards degrades to the default font instead of breaking playback.
- **Presets** ÃÂ¢ÃÂÃÂ Classic (white on a black outline), Cinema (yellow with a shadow), Boxed (white on a translucent block), Mono (monospaced and bold) ÃÂ¢ÃÂÃÂ one tap each.
- **Stream default** keeps the old behaviour exactly: the subtitle file's own styling is honoured until you switch to Custom. Custom styling off also means every caption that ships its own fonts/colours still looks the way its author intended.

The **Background** row's picker is the app's own drawn panel, matching the player's dark glass dialogs. Every setting is stored per device, next to the existing size, sync and position rows, and they all still apply to any subtitle from any server.



Test build ÃÂ¢ÃÂÃÂ the search now finishes the job: it keeps asking every installed extension in the background while you watch, it only plays what you actually asked for, an Aniyomi extension's episodes and servers finally show up, and the player stops repeating itself.

**The search no longer stops at "13 of 181"**

A pass has a time budget, and a big install does not fit inside it ÃÂ¢ÃÂÃÂ with 181 Hikari, 57 CloudStream and a dozen Aniyomi extensions against 96 search slots, one pass could only reach a handful of each before the clock ran out, and everything it never got to was cancelled and written off as "still searching when the pass ended". So the search looked like it had given up at 13 of 181 while 168 repos were never asked at all.

Now, when a pass runs out of time, the extensions it never reached are handed to a sweep that keeps working **in the background**: after the pass returns, after the player opens, while the video plays. Every server it finds is pushed straight to the player's "Select server" list, exactly as if it had arrived in time ÃÂ¢ÃÂÃÂ so the list keeps growing during playback instead of freezing at whatever answered first.

- Repos that could not be *asked* in the pass ÃÂ¢ÃÂÃÂ a search that timed out, a plugin whose load had to wait behind the loader's slots ÃÂ¢ÃÂÃÂ are retried in the sweep. Their plugin is loaded and cached by now, so the retry is both cheap and likely to succeed. A repo that genuinely answered "no such title" is not re-asked.
- The sweep is per title+episode: tapping Play again joins the sweep already running instead of starting a second one against the same 250 repos.
- Its own ceiling is ten minutes, and it takes slots from the same concurrency caps as the pass, so it can never starve the pass still running for another title or hammer the phone.
- **The player is never told the search is over while the sweep is still working.** The one verdict that must not be given early ÃÂ¢ÃÂÃÂ "No playable server found after searching N extensions" ÃÂ¢ÃÂÃÂ is now withheld for as long as a sweep is alive; the player's cover says the search is still running instead, and switches to the honest verdict the moment the sweep really finishes (with every server it found already in the list). This is the other half of "it stopped at 13 of 181": before, the app announced a verdict the search had not reached and the player quit on it.

**Only the title you asked for plays**

Asking for *Renegade Immortal* episode 148 sometimes started a completely different film from another repo. The old match accepted a repo entry when a similarity score cleared a threshold, and two unrelated shows that share one word ÃÂ¢ÃÂÃÂ "Renegade **Immortal**" and "**Immortal** Samsara" ÃÂ¢ÃÂÃÂ could clear it. The score is still used to *order* a repo's search page, but a repo's entry now has to pass a strict, structural test before it is trusted:

- a **movie** entry can never be the answer for an **episode** of a series (a film has no episode 148), nor a series entry for a movie;
- one title's significant words must **contain** the other's ÃÂ¢ÃÂÃÂ so "renegade immortal" matches "Renegade Immortal (Xian Ni)" and "Renegade Immortal Season 1", but never "Immortal Samsara";
- the **first** significant word must survive, so "One Piece" cannot match "Piece of Cake";
- when both years are known and differ by more than one, only an exact match is accepted.

Deliberately strict: wrongly rejecting a repo only costs one missing server, while wrongly accepting one plays the wrong video. This applies to the cross-extension pass only ÃÂ¢ÃÂÃÂ the extension you opened the title from is never filtered.

**An extension that names its episodes its own way is still found**

Some extensions carry the exact episode but label the row by their own counter, or call it "Ep 148" while their episode number is something else. The episode matcher now reads the number out of the row's own name as a last resort ÃÂ¢ÃÂÃÂ "Ep 148", "Episode 148", "E148", "ÃÂ§ÃÂ¬ÃÂ¬148ÃÂ©ÃÂÃÂ", or a row that ends in a bare number ÃÂ¢ÃÂÃÂ so an extension that plainly has episode 148 is no longer reported as "has the title, but not S1E148".

**Aniyomi: no episode list, no servers ÃÂ¢ÃÂÃÂ both fixed**

Two separate bugs. An Aniyomi source that needs its details fetched before it can list episodes returned an empty list, and an empty list means no server lookup is even attempted ÃÂ¢ÃÂÃÂ so the extension contributed nothing. The episode list is now fetched through every call shape the source API offers (the combined call, the plain `getEpisodeList`, and the combined call with details), and a source whose list only works after its details are loaded gets that second chance too.

The second bug was in the app's own fallback: when an item's own extension could not list episodes, the app borrowed the list from an installed extension ÃÂ¢ÃÂÃÂ but only for TMDB/Nuvio items, never for an item opened from a site-scraper. That is why some Aniyomi titles showed "Episodes (0) ÃÂ¢ÃÂÃÂ No episode list available" while a dozen installed extensions carried the show. **Every** series whose own list comes back empty now gets that fallback, and it is much better at it: candidates run in parallel, ordered by the origin's engine family and by extensions that have already produced servers this session; each gets the real per-provider budgets (an Aniyomi APK is allowed the same 75s the cross pass gives it) instead of a flat 12s a cold class load could never meet; and the match is the same strict title test, so an extension carrying a different show can never donate its episode list to this one.

**One extension is one row ÃÂ¢ÃÂÃÂ again**

Installing an extension and seeing the same provider name six times is the same problem as before, one layer further in: several sources inside one extension report the same *language* as well as the same name, so the previous disambiguation had nothing left to tell them apart. A repeated name now falls back to the source's site host, and only then to a ` (n)` counter ÃÂ¢ÃÂÃÂ and a suffix the name already contains is never added twice.

Installing the same extension *again* was a second, separate cause: the new rows were added one at a time and the old ones were left behind, so a version that publishes fewer sources (or a plain second Install tap) grew the provider list instead of replacing it. An install now replaces every row that package owned in a single write, and it keeps your own on/off choice for each row it replaces.

**The player stops repeating itself**

- The episode line read "Episode 158 ÃÂÃÂ· Episode 158" whenever an extension names its rows after their number ("Episode 158", "Ep 158", "ÃÂ§ÃÂ¬ÃÂ¬158ÃÂ©ÃÂÃÂ"). A name that is only an episode tag is dropped from the label; a real title ("Freedom Day") still shows. The same fix covers the loading card and the episode picker.
- Two different links from the same engine often arrive with the same label ("DahmerMovies 1080p"), so the server list looked like one server listed twice. A repeated name now gets its host appended ÃÂ¢ÃÂÃÂ or, when even the hosts match, its position among them ÃÂ¢ÃÂÃÂ so every row is distinguishable.

## 0.5.24

Test build ÃÂ¢ÃÂÃÂ Aniyomi fixes, a server list that no longer changes its mind, and drag-to-reorder in the Personal Catalog creator.

**Aniyomi: one extension is one row again (unless it really is several)**

Installing a single Aniyomi extension put several identical rows in the extension picker ÃÂ¢ÃÂÃÂ one extension whose sources all report the same name read exactly like the same extension installed half a dozen times. Two things were wrong. A source list that repeats the same source (an extension that appends to a shared list, or a class named twice in its metadata) was kept in full instead of collapsing to the one source it is. And an extension that legitimately bundles several sources under one name had no way to tell them apart, so every row read the same. Repeated sources are now dropped, and sources that share a name get Aniyomi's own ` (n)` suffix ÃÂ¢ÃÂÃÂ the same shape the official repo already uses for "Jellyfin (1)ÃÂ¢ÃÂÃÂ¦(3)". Existing installs are rebuilt to match on the next app start.

**Aniyomi: its episodes and servers actually show up**

Selecting a donghua from an Aniyomi extension and pressing play listed no Aniyomi server, even though the extension plainly had it. The extension was being cut off before it answered: an Aniyomi extension is an APK, so the first call into one pays a cold class load on top of the site's own latency, and the shared 12ÃÂ¢ÃÂÃÂ45s budgets ÃÂ¢ÃÂÃÂ sized for a plugin manifest ÃÂ¢ÃÂÃÂ expired mid-answer. A second, worse bug hid the episode list entirely: every item out of an Aniyomi catalogue was typed "unknown", and the app returns NO episodes for an unknown item, so the episode grid stayed empty and the title played as though it were a film. Aniyomi sources are now correctly typed as series (a film is an anime with one episode), and their search / meta / episode / stream budgets are their own, wider ones ÃÂ¢ÃÂÃÂ the extension the user is playing FROM is searched first, as it should be.

**The server list no longer changes every attempt**

Playing the same episode repeatedly gave a different server list each time ÃÂ¢ÃÂÃÂ nuvio only, then two hikari plus nuvio, then fewer nuvio and no hikari, then cloudstream plus everything. The cross-extension pass is a fresh, time-bounded sweep of 250+ repos, so whichever extensions happened to answer inside the budget decided the list, and the report could even say the search was "done" when a fifth of the repos were never reached. Four things fixed:

- Servers a title produced in a recent lookup are now MERGED into the next one instead of only being used when the new pass comes back empty, so a repeat lookup can never show fewer servers than the one before it.
- A repo that answered with an empty page is only remembered as "no such title" when it had nothing else to say. A page that parsed to zero items because the site answered with a challenge or an error page was being cached as "this repo does not carry the show" for five minutes ÃÂ¢ÃÂÃÂ which is exactly how a repo that does carry it dropped out of the next attempt.
- Repos answered from that session's own record now count as asked, so the progress line stops reading "asked 1 of 11 ÃÂ¢ÃÂÃÂ¦ done" while the remaining ten WERE consulted.
- Searching and extraction run wider (96 searches and 20 extractors at once instead of 64 and 12, 32 episode fetches instead of 16) and the whole pass has a longer ceiling, so the repos at the back of the queue actually get their turn instead of being cut off by the clock.

**Personal Catalog creator: hold a catalog and drag it where you want**

Moving one catalog from the bottom of a thirty- or fifty-catalog folder to the top was thirty taps of the up chevron. Now you can hold any catalog for a moment instead: it wobbles, the phone ticks and the row lifts, so it is obvious it is in your hand ÃÂ¢ÃÂÃÂ then drag it up or down and the rows move out of the way as you pass them. Let go and it drops there. Holding it near the top or bottom edge of the page scrolls the list to follow you, so a long folder can be reordered in one go. The up/down chevrons stay for a precise one-step nudge.

**Fixed**

- A CloudStream plugin that asks for CloudStream's own `MainActivity` (the CineStream plugin does it from its settings dialog) crashed the app on the spot: the class does not exist in Hikari, and the failure escaped through the plugin's own callback on the main thread. It is now shadowed like the other CloudStream classes Hikari stands in for ÃÂ¢ÃÂÃÂ the request opens Hikari's own main screen instead of killing the process.

## 0.5.23

Test build ÃÂ¢ÃÂÃÂ Aniyomi `.apk` extensions, and adding several catalogs at once in the Personal Catalog creator.

**New ÃÂ¢ÃÂÃÂ Aniyomi `.apk` extensions**

Hikari can now install and run Aniyomi extensions: the `.apk` extension format of the Aniyomi / Mihon anime ecosystem, which is to anime roughly what `.cs3` is to CloudStream. One extension is a small APK holding one or more anime sources, and Hikari loads it in-process through the Aniyomi source API it was built against.

- **Install** three ways, from the Extensions tab: **Add Aniyomi repo** (paste a repo's `index.min.json`), **Install Aniyomi extension (.apk)** from a URL, or from a `.apk` you already downloaded on the phone. The official Aniyomi extensions repo is offered out of the box, so a working anime source is one tap away.
- **Browse:** every anime source becomes a provider with its own Home catalogs (Popular and Latest), its own icon, and its own entry in the extension picker ÃÂ¢ÃÂÃÂ exactly like a `.cs3` or `.sky` provider. Installed extensions can be enabled, disabled, updated and removed like any other.
- **Search, detail and episodes:** a source answers search, and a title's detail page lists its episodes. An episode's video servers are resolved through the extension's own hoster list and then played by the same player as everything else ÃÂ¢ÃÂÃÂ headers, subtitles, source switching and downloads included.
- **Cross-extension lookup** works for Aniyomi sources as it does for every other kind, so a title found on an `.hiki` or `.cs3` catalog can still be played through an Aniyomi source and vice versa.
- Hikari ships the small piece of the Aniyomi API an extension needs (`eu.kanade.tachiyomi.*`) instead of loading Aniyomi itself, so an extension stays a self-contained file. An extension built for a much newer Aniyomi API version may refuse to load ÃÂ¢ÃÂÃÂ when that happens its row says so rather than failing silently.

**Fixed ÃÂ¢ÃÂÃÂ Personal Catalog creator: add several catalogs in one go**

Adding a catalog to a folder used to close the picker after the first tap, so building a folder out of Netflix, HBO and Prime Video meant re-opening the TMDB sheet for each one. The picker now stays open: tap Netflix, then HBO, then Prime Video ÃÂ¢ÃÂÃÂ each lands in the folder and shows a tick, and tapping a ticked row takes it back out. The same goes for a folder's extension catalogs: choose an extension once and tick every catalog you want from it in a single visit. A **Done** row closes the sheet when you are finished.

## 0.5.22

Hikari 0.5.22 ÃÂ¢ÃÂÃÂ the first main release since 0.5.17. This build gathers everything the test builds 0.5.18 to 0.5.22 changed: it is mostly one big UI tweak pass over the whole app, plus the catalog mover, plus a few known bugs fixed. Nothing from those builds is left out.

**UI tweaks**
- The app has one corner radius now. Every box inside a card ÃÂ¢ÃÂÃÂ buttons, chips, picker rows, form fields, cover previews, catalog rows, sub-folder rows, the new up/down chevrons ÃÂ¢ÃÂÃÂ is rounded at the card's own 26.dp, so nothing sits half-rounded beside something fully rounded any more. Before this the inner boxes were a mix of 4, 10, 12, 13, 14, 16, 18, 20 and 24.dp, which is exactly what made a card look half-rounded: the same card read "fully rounded" or "barely rounded" depending on what happened to be in it, and a sub-folder row never matched the card it sat in. A short box therefore comes out a capsule and a tall one keeps the card's curve.
- Every "pick one of several" setting works the same way: one row showing what is in use, and tapping it opens a scrollable panel of choices with the current one ticked ÃÂ¢ÃÂÃÂ the app language, App font, Title language (TMDB), DNS mode, Video enhance preset, navigation-bar layout and Theme. It used to be a wall of radio buttons inside the card for the long ones (DNS mode was eleven rows, the TMDB language list over thirty), which pushed everything else off the page.
- Settings folders open folded: a card holding more than one control shows its name and what it is set to ("Accent colour ÃÂÃÂ· Violet", "Taskbar buttons ÃÂÃÂ· 6 / 7 buttons ÃÂÃÂ· labels on") and unfolds when tapped, so a folder page is a short list of headings instead of a wall of switches. Leaving a folder folds it again, so a page never reopens half-open.
- Page headings are one line: the back button, the page's icon, then its name with the one-line summary under it. No settings page looks louder than another's, and a name is never wrapped ÃÂ¢ÃÂÃÂ it is drawn at one size for every page and ellipsised.
- The sentence that used to sit under every heading is gone. Each folder ÃÂ¢ÃÂÃÂ Appearance & Theme, Player, Network, Sources, Downloads, Personal Catalog creator, Privacy, Logs, Backup, About, and the sub-folders like Accent colour and App font ÃÂ¢ÃÂÃÂ carried a second line repeating what its name already said. The heading is now just the name with its one-line summary.
- The explanations were cut right down ÃÂ¢ÃÂÃÂ one line at most, and none at all for options whose own name says it. DNS mode lost its paragraph, and the toggles lost the captions that only repeated their own label.
- Appearance is now Appearance & Theme, and the folders were re-sorted: App font, Title language (TMDB) and the ratings strip moved to the folders they belong to, and the accent page is now just "Accent colour".
- Player controls: the preview opens showing the real button icons (it used to open as words), and the schematic sits on a stand-in video frame instead of a flat black panel, so the layout reads at a glance.

**New ÃÂ¢ÃÂÃÂ the catalog mover**
- Catalogs and folders can be put in any order you want. In the Personal Catalog creator, every catalog row inside a folder ("Netflix", "HBO", "Pixar") and every folder row inside a collection now carries a small up/down pair: move HBO above Netflix, or move an Amazon Prime you just added up to where you want it instead of leaving it at the bottom. The order you leave the rows in is the order Home shows ÃÂ¢ÃÂÃÂ the catalogs inside a folder, and the folders inside a collection. A new catalog still lands at the end of the list, and the chevron at either end fades out when there is nowhere further to go.

**Fixed**
- Fixed some known bugs found by actually using the test builds. Nothing sits trapped behind the floating bottom bar any more: "Add repo" / "Add Stremio addon" on the extensions screen were under the bar and could not be tapped, and so were the last rows of the Logs & diagnostics and Player controls pages. Every page that shows the bar now keeps its last row clear of it, and the choice panels inside them scroll clear too.
- The same catalog added to a folder twice now counts once, both in the editor's list and in the row it builds ÃÂ¢ÃÂÃÂ it used to be able to list the same catalog twice and fetch it twice over.
- The player-control editor's last rows and the Logs page's last rows are reachable again, and no page's header wraps onto a second line with its icon beside it ("Personal Catalog creator" was the one that did).

## 0.5.21

Test build ÃÂ¢ÃÂÃÂ one fix on the settings pages.

- The sentence under every settings heading is gone. Each folder ÃÂ¢ÃÂÃÂ Appearance & Theme, Player, Network, Sources, Downloads, Personal Catalog creator, Privacy, Logs, Backup, About, and the sub-folders like Accent colour and App font ÃÂ¢ÃÂÃÂ carried a second line under its title ("How Hikari looks and speaks on this phone."), which only repeated what the name and its summary already said. A page's heading is now just the name with its one-line summary under it. The Logs & diagnostics page and the player-control editor lost the same line, since they share the header.

## 0.5.20

Test build ÃÂ¢ÃÂÃÂ two fixes on the settings pages.

- Folder headers are one line again. The badge sat above the name; now the back button, the folder's icon, the name and its summary share a single row, so a page starts with the same "icon, then name" shape as the row that opened it. Every settings page's name is drawn at the same size ÃÂ¢ÃÂÃÂ folder pages, Logs & diagnostics and the player-control editor ÃÂ¢ÃÂÃÂ so no page reads louder than another, and a name is never allowed to wrap: it gets the whole line after the icon and uses the size that fits them all.
- The boxes inside a folder all have the same rounding. Outlined buttons ("Edit control layout", "Import a font from storage", the ad-block presets, the accent copy buttons) were drawn as full capsules next to the softly-rounded cards; they now use the same corner radius family as everything else, and a sub-folder's row matches too. The outer setting box is unchanged.

## 0.5.19

Test build ÃÂ¢ÃÂÃÂ another polish pass, this time over the Settings pages and the player-control editor.

- Settings folders now open folded. A card that holds more than one control shows its name and what it is set to ÃÂ¢ÃÂÃÂ "Accent colour ÃÂÃÂ· Violet", "Taskbar buttons ÃÂÃÂ· 6 / 7 buttons ÃÂÃÂ· labels on" ÃÂ¢ÃÂÃÂ and unfolds when you tap it, so a folder page is a short list of headings instead of a wall of switches. Leaving a folder folds everything again, so a page never reopens half-open.
- Every folder page's header now puts the folder name on its own line, across the full width. "Personal Catalog creator" used to wrap onto a second line with its icon beside it; no folder name wraps now.
- Appearance is now "Appearance & Theme", and the folders were re-sorted: App font, Title language (TMDB) and the ratings strip moved to the folders they belong to, and the accent page is now just "Accent colour".
- The explanations were cut right down ÃÂ¢ÃÂÃÂ one line at most, and none at all for options whose name already says it. DNS mode lost its paragraph, and the toggles lost the captions that were only repeating their own label.
- Player controls: the preview opens showing the real button icons (it used to open as words), and the schematic sits on a stand-in video frame instead of a flat black panel, so the layout reads at a glance.

## 0.5.18

Test build ÃÂ¢ÃÂÃÂ everything here is a polish pass on what 0.5.17 shipped.

- Every "pick one of several" setting in the app now works the same way: one row showing what is in use, and tapping it opens a scrollable panel of choices with the current one ticked. That is the app language, App font, Title language (TMDB), DNS mode, Video enhance preset, Navigation bar layout and Theme. It used to be a wall of radio buttons inside the card for the long ones (DNS mode was eleven rows, the TMDB language list over thirty), which pushed everything else off the page.
- Nothing is trapped behind the floating bottom bar any more. "Add repo" / "Add Stremio addon" on the extensions screen sat under the bar and could not be tapped; the same for the last rows on the Logs & diagnostics and Player controls pages. Every page that shows the bar now keeps its last row clear of it, and the choice panels inside them scroll clear too.

## 0.5.17

The last release you got was 0.5.6 ÃÂ¢ÃÂÃÂ everything below has landed since then. The builds in between were test builds, so every fix here comes out of actually using them.

New:
- TMDB titles in your language. Movie and series titles and overviews are fetched from TMDB in the app's language, or in any single language you pick (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Title language), with a switch to keep TMDB's original titles. Changing it applies straight away, no restart.
- The personal catalog creator builds a row from anywhere on TMDB: presets, public lists, studios, networks, collections, people, directors, or a custom genre/year/sort query ÃÂ¢ÃÂÃÂ by name, by TMDB id, or by pasting a themoviedb.org link ÃÂ¢ÃÂÃÂ each with your own display name.
- Covers for collections and folders: an emoji, an image link, an animated GIF (it plays on the tile), or an image from your own storage, in a poster, square or wide tile.
- Library categories. Movies, Series, Action and Romance are built in, and you can add, rename and delete your own. "Add to library" asks which category a title goes in, saved titles can be moved between them, and the categories show as filter pills above the grid.
- App font: system default, sans, light/medium/black, condensed, serif, monospace, casual, cursive or small caps ÃÂ¢ÃÂÃÂ or import a .ttf/.otf from your storage. It applies to the whole app, the player and the browser.
- Poster & icon styling: an iOS-style blur that lifts posters off the page, corner rounding from square to very round, and switches for titles and score badges on artwork.
- Settings ÃÂ¢ÃÂÃÂ Network and Internet, with DNS mode: Automatic, Cloudflare, Google, AdGuard, Quad9, DNS.SB, Mullvad, Canadian Shield, CleanBrowsing, DNS.WATCH or your own DNS-over-HTTPS address, with a Test button. It covers searches, repo and extension downloads, stream probes and playback.
- The bottom bar is yours to shape (Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Taskbar & navigation): Floating animation (the default ÃÂ¢ÃÂÃÂ it draws itself in as you scroll up), Floating, or Classic; button names on or off; and which buttons it shows.
- "Show ratings" switch, for the review strip on a detail page and the score badge on posters.
- "Turn off full screen app mode", keeping the phone's status bar and its buttons visible everywhere.
- Settings is two levels deep ÃÂ¢ÃÂÃÂ Appearance and App Layout ÃÂ¢ÃÂÃÂ each page with a breadcrumb.

Fixed:
- The crash that could take the app down while browsing when an extension repeated itself: the same title twice, two catalogs sharing an id, the same repo added twice. Repeats are handled everywhere now, and a repo installed twice is only loaded once.
- Play no longer gives up while the search is still running. "No playable server found" is only said once a search has really finished, Retry rejoins the search that is already running instead of starting over, and tapping Play twice no longer sets two searches going against each other. The card now also names the extensions that never answered in time.
- A title you just played starts instantly on the server that worked, while fresh servers are looked for behind it ÃÂ¢ÃÂÃÂ and Play searches every time instead of reusing a remembered "no source".
- Scores on posters: the badge shows on every poster now (it falls back to TMDB's average when no review score resolves), on search results and catalog "Show all" grids, and on the Related and Similar rows of a detail page ÃÂ¢ÃÂÃÂ and far fewer posters come up blank.
- The taskbar is a proper capsule: it rests at the height its length asks for, with real room above and below the icons, and its names are never clipped at any app font or text size.
- The black band under the bottom bar is gone in all three layouts. The bar floats over the page, is glass rather than a slab, and stays readable over a bright poster.
- The Home provider pill can be tapped again (it sat underneath the taskbar), and it is readable on the Dark Glass UI theme ÃÂ¢ÃÂÃÂ the same fix covers the extension catalog button and Library's chips.
- Poster titles are whole again: the rounded corners no longer shave the first and last letter off.
- A folder with no cover of its own shows its collection's cover.
- "Add to library" no longer cuts its own buttons off below the fold, and the extension picker is a clean minimal list.

## 0.5.16

Fixed:
- The crash some people hit while browsing ("Key "ÃÂ¢ÃÂÃÂ¦" was already used"). Compose refuses to draw two items in the same list that share a key ÃÂ¢ÃÂÃÂ it throws, and the screen goes down with it. Every key in Hikari is built out of data an extension handed us, and extensions repeat themselves: the same title twice in a scraped page, two catalogs sharing an id, the same repo installed twice, the same source added to a folder twice. Those repeats are now handled in Home, a catalog's "Show all" grid, search results, a detail page's shelf, the Library grid, a folder's catalogs and the extension and picker lists ÃÂ¢ÃÂÃÂ a repeat in the data costs the item its own slot at worst, and can no longer take a screen (or the app) down with it.
- The same repo installed twice is only loaded once. The provider list could hold duplicates, so every catalog of that repo was fetched twice and produced two rows with the same key ÃÂ¢ÃÂÃÂ which was one of the ways the crash above was reached.

## 0.5.15

Fixed:
- The Home provider pill can be tapped again. It sits in the bottom-right corner ÃÂ¢ÃÂÃÂ exactly where the taskbar floats ÃÂ¢ÃÂÃÂ so once the bar started drawing over the page instead of in a strip of its own, the pill ended up underneath the bar's own buttons and a tap on it landed on Home or Settings instead. It lifts itself clear of the bar now, and stays put when the gesture bar is showing.
- The taskbar can be read over artwork. The floating bar was a white whisper of a panel, so a bright poster decided whether the icons and their names were legible ÃÂ¢ÃÂÃÂ over a pale poster they all but vanished. It is the theme's own surface at nearly full strength now (a dark frosted panel on the dark themes, a light one on the light theme) with the hairline edge and soft top-light every other glass panel in the app carries, so it is still glass with the artwork faintly showing through it, and the buttons are readable whatever they are floating over.

Changed:
- The floating bars are small pills, not near-full-width bands: shorter, round-ended, with real room around them on every side, so they float over the artwork instead of sitting in a band across the page.
- The drawn-in size of "Floating animation" is a real step down again ÃÂ¢ÃÂÃÂ and this time it is not a near-copy of the bar it grew out of. It pulls its ends in hard, drops a size and lays the button names aside, leaving a compact icon capsule with air either side of it: still the same round-ended pill with the same icons, so it is plainly the same bar, but the scroll animation is something you can see.

## 0.5.14

Fixed:
- The score badge now shows on the Related and Similar rows of a detail page. Those two rows were the only posters in Hikari that hand-drew their own artwork and therefore ignored "Show ratings" entirely ÃÂ¢ÃÂÃÂ they draw through the same poster component as every other grid now (the search icon still sits in their top-right corner, with the score in the top-left).
- Fewer posters come up without a score. Four causes: the TMDB average a poster's badge falls back to was only published after all five review sites had answered, so the slowest site decided when a whole row's scores appeared (it is published the moment it lands now, and the IMDb/tomato numbers join it as they arrive); a title whose first lookup answered nothing was remembered as scoreless for the rest of the session and never asked again (it is re-asked on the same 15-minute / 3-hour schedule the detail page's refresh uses); a race in the repaint-on-arrival path could hand a poster a state object nobody ever updated, leaving the corner blank; and a crowded screen dropped the titles it could not look up at once ÃÂ¢ÃÂÃÂ only the first hundred-odd a screen asked about were ever looked up and the rest were forgotten for the rest of the session, which is what left some posters in a row badged and their neighbours bare (a title's place in the queue is released as soon as its badge is up now, before the review sites are asked, and a poster that is turned away asks again instead of staying blank). Posters that genuinely have no score yet ÃÂ¢ÃÂÃÂ an unreleased title, or one with fewer than 10 votes on TMDB ÃÂ¢ÃÂÃÂ still show no badge, as TMDB itself does.
- "Show ratings" now draws on the Search results grid and a catalog's "Show all" grid as well. They were missing the badge too, though Settings ÃÂ¢ÃÂÃÂ Appearance describes the switch as covering posters.

## 0.5.13

Fixed:
- The black band at the bottom of the screen is gone, in all three taskbar layouts. The bar used to be given a strip of the screen to live in, so the page stopped short of it and that strip was painted in the page's own background colour ÃÂ¢ÃÂÃÂ on the dark and AMOLED themes a black band with the bar sitting inside it. The bar floats over the page now: content scrolls behind it, and the glass finally has something to be glass over.
- The floating bar's shrunk pill is a little wider, so it reads as the same bar drawn in rather than a narrow stub.

New:
- Settings ÃÂ¢ÃÂÃÂ Network and Internet, a folder of its own for everything about how the app reaches the internet. "Mobile data / slow internet" moved there from Player.
- DNS mode, in that folder. Pick the resolver Hikari uses ÃÂ¢ÃÂÃÂ Automatic (this phone), Cloudflare, Google, AdGuard, Quad9, DNS.SB, Mullvad, Canadian Shield, CleanBrowsing (family, adult-content filter) or DNS.WATCH ÃÂ¢ÃÂÃÂ or type any DNS-over-HTTPS address of your own. The choice applies to the whole app: source searches, extension and repo downloads, stream probes and playback all look names up through it. The public resolvers that offer an encrypted service are asked over DNS-over-HTTPS and carry their own server addresses, so picking one still works on a connection whose own DNS is refusing to answer; DNS.WATCH, which never added an encrypted service, is asked over plain port-53 DNS and says so on its row. A "Test" button asks the chosen resolver for example.com and tells you what came back, and "Automatic" leaves the old behaviour untouched ÃÂ¢ÃÂÃÂ the phone's resolver first, with Hikari's encrypted fallback behind it.

## 0.5.12

Fixed:
- Poster titles are whole again. The poster's rounded corners were wrapping the title as well as the artwork, so with a big corner rounding the first and last letter of every title were shaved off ("Coyote vs. Acme" printed as "oyote vs. Acme"). The rounded shape clips the artwork only now ÃÂ¢ÃÂÃÂ titles are drawn whole, and the same mistake on the Library grid, the catalog grid and a collection's poster grid is gone with it.
- Every taskbar name fits, at any app font and any text size. The labels are measured with the app's own font and its letter spacing before their size is chosen ("Downloads" and "Extensions" were still running into each other on wider fonts). A taskbar button's icon and name also always get the bar's full inner height, so nothing is squeezed inside the bar.
- The floating bar is glass, not a slab. It was painted from a nearly-opaque panel colour, which on the dark themes made the bar and the black page around it the same colour ÃÂ¢ÃÂÃÂ the bar's area read as a black box with the buttons floating in it. It is a translucent panel with a hairline edge now, and it hugs its buttons instead of carrying empty space around them.

Changed:
- The floating bar's two sizes are much closer together: a medium labelled pill that grows a little as you scroll down and settles back as you scroll up, instead of swelling to the full bar and collapsing to an icon-only sliver. It keeps its labels in both states.

## 0.5.11

New:
- "Show text on taskbar buttons" in Settings ÃÂ¢ÃÂÃÂ App Layout ÃÂ¢ÃÂÃÂ Taskbar & navigation. Turn it off and the bottom bar is icons only ÃÂ¢ÃÂÃÂ no Home, Library, Downloads written under them.
- Floating animation is the bar layout Hikari starts with now. Its resting size is the full labelled bar, and it shrinks into a smaller icon-only pill as you scroll back up towards the top of a page; scrolling down brings the full bar back. Switching tabs always brings it back.

Fixed:
- Changing the language TMDB titles are fetched in takes effect straight away. It used to need a restart: the Home feed, a saved TMDB source's row title and the search grid were all remembered from the old language and nothing re-fetched them. Picking a new language now throws those away and rebuilds them on the spot.
- The last word of the taskbar labels is no longer cut off. "Downloads" and "Extensions" were wider than the slot they sit in and were clipped on both sides ÃÂ¢ÃÂÃÂ the size of each label is now measured against the width it actually has, so every label fits with a gap either side.
- The score badge shows on every poster, not just some. The badge only had the IMDb number to print and gave up when nothing could resolve one for a title; it now falls back to TMDB's own average, and posters wait their turn instead of being skipped when a lot of them come on screen at once.
- The "All providers" button on Home is readable on the Dark Glass UI theme again. Its background was built from a nearly-transparent white overlay, which made it a bright slab under white text; it is a proper glass panel now, and the same mistake was behind the washed-out Extension catalog button and Library's chips on that theme, so those are fixed too.
- A folder shows the collection's cover when it has no cover of its own. Picking an image for a collection used to leave every folder inside it drawn as the default folder icon.

## 0.5.10

New:
- Settings is two levels deep now. Appearance keeps what the app *is* ÃÂ¢ÃÂÃÂ app language, theme, interface size ÃÂ¢ÃÂÃÂ and App icon and App color theme became their own pages under it; everything about how a page is laid out (TMDB title language, poster styling, app font, taskbar & navigation) moved into a new App Layout folder, each on its own page. Both open pages show a breadcrumb, so you always know where you are and Back always goes up one level.
- "Show ratings" in Settings ÃÂ¢ÃÂÃÂ Appearance: one switch for the IMDb / Rotten Tomatoes strip on the detail page and the small score badge on posters. Turning it off also stops the lookups.
- "Turn off full screen app mode" in Settings ÃÂ¢ÃÂÃÂ App Layout: keeps the phone's status bar and its three buttons visible everywhere, instead of Hikari hiding them. The player's own fullscreen video is left alone.
- Collections and folders take a cover now: an emoji, an image link, an animated GIF link, or an image picked from your own storage ÃÂ¢ÃÂÃÂ plus the shape of the tile, Poster, Square or Wide. The New collection / New folder screens ask for it while you create them, both editors let you change it later, and there is a live preview. Covers picked from storage are copied into the app so they survive restarts, and a GIF cover actually plays while its tile is on screen.
- The bottom bar's "Borderless" layout is now "Floating animation": a full bar with labels at the top of a page that shrinks into a small icon-only pill as you scroll down and comes back when you scroll up.

Fixed:
- The poster rating badge shows up now. It needed a score that had not been looked up yet and nothing redrew the poster once the score arrived, so the switch looked like it did nothing. Scores are fetched quietly in the background as posters come on screen, and each poster repaints the moment its own score lands.
- "Add to library" no longer hides its buttons below the fold. The sheet opened at half height, which cut off "Create a new category" and the Add to library button; it opens at full height now, and the category list no longer pushes them down.
- The extension picker on Home is the minimal list: a plain search field, chips with the selected one filled in, COLLECTIONS and PROVIDERS headings, and plain rows with thin dividers instead of a card per extension. The selected extension is tinted and carries a filled tick. The extension picker inside a folder looks the same now.
- Nav style CLASSIC is no longer identical to Borderless: Classic is a solid plate with a hairline along its top edge.

## 0.5.9

New:
- Build your own catalog sources the way Nuvio does. Settings ÃÂ¢ÃÂÃÂ Personal Catalog creator ÃÂ¢ÃÂÃÂ a folder ÃÂ¢ÃÂÃÂ "+ TMDB" now opens the full source picker: Presets, Public list, Production, Network, Collection, Person, Director and Custom. Type a name, a TMDB id or paste a themoviedb.org link and Hikari finds it, so Marvel Studios, Netflix, a Star Wars collection, Tom Hanks or "everything directed by Christopher Nolan" is a row in your folder. Custom sources also take genre, year and sort order, and every source can be given your own display name.
- App language now changes the titles themselves. TMDB titles and overviews are fetched in the language the app is set to, so switching to Spanish gives you Spanish movie and series names everywhere ÃÂ¢ÃÂÃÂ search, Home, your catalogs, the detail page. Settings ÃÂ¢ÃÂÃÂ Appearance ÃÂ¢ÃÂÃÂ Title language (TMDB) has a switch to keep TMDB's original titles, or pick any single language regardless of the app's.
- App font. Settings ÃÂ¢ÃÂÃÂ Appearance ÃÂ¢ÃÂÃÂ App font picks from System default, Sans, Sans Light/Medium/Black, Condensed, Serif, Monospace, Casual, Cursive and Small Caps, and it applies to the whole app ÃÂ¢ÃÂÃÂ every screen, the player and the built-in browser. You can also import a font file from your own storage (.ttf/.otf); it is copied into the app, so it keeps working after the file picker has signed off.
- Library categories. Your Library now has Movies, Series, Action and Romance wired in, plus as many of your own as you like. "Add to library" asks which categories a title belongs in (the right one is already ticked), an already-saved title has a "Move to" that shows every category, and a new category can be invented straight from either sheet. Categories appear as filter pills above the grid, and you can rename or delete them from the header. A title can sit in as many categories as you want.
- Poster & icon styling. Settings ÃÂ¢ÃÂÃÂ Appearance ÃÂ¢ÃÂÃÂ Poster & icon styling: a dynamic iOS-style blur that lifts posters off the page, corner rounding from square to very round, and switches for showing titles and rating badges on artwork. It applies live everywhere ÃÂ¢ÃÂÃÂ Home, Search, Library, collections.
- Flexible bottom bar. Settings ÃÂ¢ÃÂÃÂ Appearance ÃÂ¢ÃÂÃÂ Navigation bar: Floating (the rounded glass pill), Classic (edge-to-edge and seamless) or Borderless (no plate at all, just the icons over the page). Which buttons it shows is still set above it.

## 0.5.8

Fixed:
- Play no longer gives up while the search is still running. Hikari used to call a search that had not finished "no playable server found" about ten seconds in ÃÂ¢ÃÂÃÂ the servers it was still finding a moment later were thrown away and you had to tap Play again, sometimes several times. Now only a search that really finished can report that, and one that got cut off is simply tried again.
- A Retry now rejoins the search that is already running for that title instead of starting all over again, so retrying is quick instead of another full sweep.
- Tapping Play twice no longer makes two searches fight each other. Each search keeps its own count, so the "asked N ÃÂÃÂ· M no such title" line under the sheet is that search's own numbers instead of two searches mixed together.
- The "no playable server found" card now includes the extensions that never answered in time, so it no longer reads as if every extension was asked and said no.

## 0.5.7

Fixed:
- Tapping Play again no longer answers "no playable source" without searching. A search that found nothing used to be remembered for a few minutes, so the next taps skipped the search and failed instantly. Every tap searches now.
- A video you just played starts immediately the next time you open it ÃÂ¢ÃÂÃÂ on the server that worked ÃÂ¢ÃÂÃÂ while the search for fresh servers runs behind it.

## 0.5.6

First release since 0.3.71, so a lot of this is new to you ÃÂ¢ÃÂÃÂ the builds in between were test builds and never went out.

New:
- SkyStream `.sky` extensions. Install them from a repo, a link or a file, and use them like any other source: Home rows, search, episodes, servers, downloads. If one hands back an embed link, Hikari resolves it itself.
- A new look: rounded frosted glass cards, a floating bottom bar, round icon badges, a soft glow behind the top of the screen.
- AMOLED Black theme, true black with the same soft cards.
- Accent colours ÃÂ¢ÃÂÃÂ eleven of them, and the player can keep its own accent separate from the app's.
- App icon change: Settings ÃÂ¢ÃÂÃÂ Appearance ÃÂ¢ÃÂÃÂ App icon, eleven icons, changed while the app runs, and your choice survives updates.
- Taskbar button hide option: Settings ÃÂ¢ÃÂÃÂ Appearance ÃÂ¢ÃÂÃÂ Taskbar buttons, turn off Home, Discover, Search, Library, Downloads or Settings one by one. The top bar keeps a gear, a magnifier and the verify globe.
- 20 languages, translated properly through the whole app ÃÂ¢ÃÂÃÂ menus, Home, search, downloads, toasts, the player. Picked in Settings ÃÂ¢ÃÂÃÂ Language.
- Personal Catalog creator. Build your own Home shelves out of TMDB lists (Marvel, Pixar, A24, Netflix, HBO, Disney+ÃÂ¢ÃÂÃÂ¦) and any catalog from your extensions, grouped into your own folders.
- Ratings on every title: IMDb, Rotten Tomatoes with its popcornmeter, Metacritic, Letterboxd and TMDB, each badge in its own colour. Tap a badge and it explains the number.
- Age rating on every movie and series ÃÂ¢ÃÂÃÂ PG-13, R, TV-MA ÃÂ¢ÃÂÃÂ colour-coded: green for all ages, amber for guidance, red for adult.
- Download without playing: a download button on every episode row and one next to Library, and the player's download button now asks which server to use instead of starting the video.
- Add external subtitle: pick your own `.srt`, `.vtt`, `.ass` or `.ttml` from the CC sheet in the player, and it is used straight away.
- Server list grouped by engine, with engine filter chips in Home's provider picker.
- "Ask me when a chosen server fails" ÃÂ¢ÃÂÃÂ Hikari offers you the next server instead of switching on its own while you watch.
- One Play tap searches every installed extension and keeps adding servers to the player's own list while the video runs.
- Backup & Restore, and restore from CloudStream: back up Hikari into one file (extensions, sources, repos, settings, history, favourites) and load it back on any device. Settings ÃÂ¢ÃÂÃÂ Backup & Restore ÃÂ¢ÃÂÃÂ "Coming from CloudStream?" reads a CloudStream backup file and adds every repository in it in one tap.
- A crash from the previous run is shown on Home, with a pointer to the logs.
- Extension verification pages switch (off by default), so an extension cannot open its own verification page over your video. Hikari's globe button still opens one when you tap it.

Fixed:
- The app no longer crashes when an extension shows a message or a login box, or when a WebView page dies.
- Picking a language changes the app right away ÃÂ¢ÃÂÃÂ before, it stayed English.
- A dead server asks you what to do instead of switching behind your back, and playback starts on the first server that really works.

## 0.5.4

Fixed:
- SkyStream extension catalogs load. The provider treated page numbers as 0-based, so every row asked for page 1 and got an empty list, and every search answered "no matching title" in ~5ms.
- Cloudflare reason only compares against the extension's own site instead of the last challenged host in the whole app.
- Cloudflare detection no longer fires on healthy pages (dropped `turnstile`, `hcaptcha`, `cf-chl`, `access denied`, `request blocked`).
- The globe button opens the selected extension's site; SkyStream sites are read from its plugin.json.
- A missing plugin file or an unanswered search reports that reason instead of "no matching title".
- Cross-extension sweep: search 25s ÃÂ¢ÃÂÃÂ 45s, sweep 70s ÃÂ¢ÃÂÃÂ 110s, budget 100s ÃÂ¢ÃÂÃÂ 140s, concurrency 48 ÃÂ¢ÃÂÃÂ 64.

## 0.5.3

Fixed:
- Search could get stuck on "finding server": the plugin loader took its slots with `acquireUninterruptibly()` and one stuck load parked all of them. A slot now waits at most 45s and is reported as that extension's failure.
- Slow-connection mode multiplied the search budgets, so "provider budget" became 150s and the sweep 450s. Budgets are clamped now (25s page, 90s provider, 100s sweep, 55s scan).
- The server list no longer stops at "still searchingÃÂ¢ÃÂÃÂ¦": the final join is bounded at 90s, the closing call at 80s, and a finished search says "Found N server(s) ÃÂ¢ÃÂÃÂ search finished."
- SkyStream fetches now go through the Cloudflare interceptor (reuse the clearance, retry with the WebView user-agent). Catalog budget 75s, fetch pool 24.
- Extensions are asked in engine-family order, so SkyStream extensions are not stuck at position ~240 behind 200+ Hikari repos.
- Smaller provider chips, extension picker rows and list rows.

## 0.5.2

Fixed:
- SkyStream catalogs load. The engine's HTTP bridge was synchronous, so a plugin's `Promise.all` of 8 rows took the sum of every round-trip and ran past the 45s call budget. There is an async fetch bridge now; catalog budget 40s ÃÂ¢ÃÂÃÂ 55s, Home cap 70s ÃÂ¢ÃÂÃÂ 85s.
- Extensions load side by side instead of one process-wide lock: serialised per plugin file, six at a time.
- A host that needs verification is skipped the moment the challenge title appears instead of waiting out a 60s timeout; the resolver timeout is 30s now.
- Cross-extension search asks 28 ÃÂ¢ÃÂÃÂ 48 at once and remembers "no such title" for a few minutes.
- Extension icons: listing fields, then the addon manifest logo, then the site favicon; relative and `%exact_size%` URLs handled; SVG icons decode.
- Log writes happen on a background thread instead of the calling (main) thread.
- The extension picker matches the rest of the app.

## 0.5.1

Added:
- One Play tap searches every engine and keeps filling the player's own source sheet while the video runs.

Fixed:
- An empty re-read of the providers no longer wipes the servers the player already has.
- `.sky` extensions install again ÃÂ¢ÃÂÃÂ the engine's bootstrap returned the global object and QuickJS rejected it. The result is discarded now.
- Extensions can no longer open their own Cloudflare WebView (Cinemacity did it mid-search): the setting reads `false`, is forced to `false`, and the `Context` wrappers answer `false`.
- The ten alternative app icons are re-cut, so none is clipped by the launcher mask.
- Collections moved out of Settings ÃÂ¢ÃÂÃÂ Appearance into its own folder.

## 0.5.0

Added:
- SkyStream `.sky` extensions: install from a repo, a URL or a file. They run in an embedded QuickJS engine with a bridged `fetch`, so `getHome`, `search`, `load`, `loadStreams` and the plugin's own settings work unmodified.
- SkyStream in Home catalogs, collections, Search, detail page, episodes, the server sheet, cross-extension lookup and Downloads.
- `loadExtractor` resolves embed URLs through Hikari's extractor stack.
- Instant play covers SkyStream.
- App icon picker: 11 icons, switched live, survives updates.
- Taskbar buttons can be turned off one by one.

Fixed:
- A host your DNS refuses loads through a DNS-over-HTTPS fallback, wired into every HTTP client.
- "No playable source found" is no longer triggered by a Cloudflare/withholding page.
- Origin-play grace window 8s ÃÂ¢ÃÂÃÂ 1.2s.
- A plugin's own settings screen opens: it retries and names the exception when it still fails.
- A one-folder collection shows one shelf per catalog instead of a merged row.

## 0.4.1

Added:
- About 490 strings translated into 20 languages plus the pseudo-locale: Home rows and genres, the search-scope and translate dialogs, install/update/remove statuses, toasts.
- A crash on the previous run is reported on Home as a dialog with a pointer to Settings ÃÂ¢ÃÂÃÂ Logs.
- The language picker is an in-app dialog, each language in its own script.

Fixed:
- An installed extension stays installed: repos are matched by file identity, not by the URL string they published the day you installed.
- Adding a repo you already have refreshes the entry instead of filing a duplicate under a different URL spelling.
- A plugin settings failure names the exception, plugin class and line, and writes the stack trace to the log.

## 0.4.0

Added:
- Backup & Restore ÃÂ¢ÃÂÃÂ "Coming from CloudStream?": reads a CloudStream backup file and adds every repository in it.
- Collections: build your own Home shelves from TMDB lists and extension catalogs, one folder per shelf.
- Engine filter chips in Home's provider picker (All / CloudStream / Hikari / Nuvio / Stremio).
- Translations for the new strings.

Fixed:
- The score row refills missing badges in the background on its own schedule instead of caching a title without them for a day. Each source has a 9s ceiling.
- The age rating is a colour-coded pill: green for all-ages, amber for guidance, red for adult.
- Downloading from outside the app no longer closes the player: the chooser tells "a server was picked" apart from "the user backed out".

## 0.3.89

Fixed:
- Black text on dark, AMOLED and glass themes ÃÂ¢ÃÂÃÂ the navigation shell drew a transparent content surface, so unstyled text fell through to Material's black fallback. The theme sets `onBackground` now.
- Age rating shown for every movie and series, from TMDB's per-region certifications (US first, then GB/AU/CA/IE/NZ).
- Every rating badge is tappable and explains where the number comes from. IMDb always shows one decimal.
- The Rotten Tomatoes tomato is red again; the freshness is carried by the number's colour.
- The Download button asks which server to use first instead of starting playback, and reads quality from the source's HLS master playlist.
- Less stutter: images track only themselves instead of one global revision, and glass tokens are computed once per palette.
- The Settings header is just "Settings".

## 0.3.88

Added:
- Every review score in one coloured row: IMDb, Rotten Tomatoes (+ popcornmeter), Metacritic, Letterboxd and TMDB. No API keys needed.
- "Add external subtitle" in the Subtitles sheet: pick an `.srt`/`.vtt`/`.ass`/`.ttml`, it is checked, listed and selected automatically.
- Download from the detail page: an icon on every episode row and a button next to Library.
- Settings ÃÂ¢ÃÂÃÂ Backup & Restore: one JSON file of extensions, sources, repos, settings, history and favourites.
- "Ask me when a chosen server fails" (on by default): when a server you tapped dies, Hikari offers Try next / Choose another / Always switch.
- Your own extension's server is searched first, with a bounded 8s head start.

Fixed:
- "Choose another server" re-opens the same list with what is still arriving, instead of running the whole search again.
- New copy translated in all 21 languages.

## 0.3.87

Added:
- "Extension verification pages" switch (Settings ÃÂ¢ÃÂÃÂ Privacy & Browsing, off by default).
- AMOLED Black theme.
- The rounded glass look everywhere: frosted cards, floating bottom bar, circular icon badges.

Fixed:
- The verification WebView that kept opening by itself: CinemaCity's own code opens it and was gated on a switch Hikari could not write. Plugin settings round-trip through the store the extensions actually read now.
- While the player is locked, brightness and volume swipes are ignored too.

## 0.3.86

Fixed:
- Crash `NoSuchMethodError: getWebViewUserAgent1()` on Cloudflare-fronted extensions ÃÂ¢ÃÂÃÂ Hikari ships its own `CloudflareKiller` with the same method table, and `WebViewResolver.getWebViewUserAgent1()` exists.
- Nothing opens a WebView by itself; the jar's CloudflareKiller and the "Solve Cloudflare checks automatically" setting are gone. Verification only happens when you tap the globe button.
- Your `cf_clearance` cookie is no longer wiped by `removeAllCookies()`, so verifying now sticks.
- The extension's own Cloudflare text is gone from the server list, diagnostics and the player's hint. A Cloudflare answer no longer hides a whole provider.
- Home explains a verification wall in Hikari's own words, with an Open WebView button.
- The locked player shows a small lock icon in the top-right instead of a padlock over the film; brightness and volume keep working while locked.

## 0.3.85

Fixed:
- Crash `ArrayIndexOutOfBoundsException` thrown out of an extension: callbacks are `CopyOnWriteArrayList`s and calls into one extension are serialised.
- One dead mirror no longer eats the failover: a host answering 500/404/410 is remembered for the session, 5xx no longer spends the three header-variant retries, and playback starts on the first healthy server.
- The source search survives the player opening (it runs on the application scope, not the screen's).
- Cloudflare-gated servers are withheld until the host is verified.
- The language you pick applies on the first tap.
- Settings is fully translated, including five strings whose keys had escaped quotes.
- "System default (English)" instead of an empty bracket.

## 0.3.84

Fixed:
- "Play as soon as the first server is found" really plays on the first server; the remembered last-used server only holds playback for the "wait for more servers" choice, and the head start is a hard deadline.
- A "nothing found" status can no longer fail a session that did get servers.
- A dead first server no longer parks the whole list; the player fails over to the next one and the cover says "Reconnecting ÃÂ¢ÃÂÃÂ <server>".
- Automatic Cloudflare solving is opt-in and off by default. Cloudflare's challenge hosts are no longer blocked as ads, the element blocker is not injected into a verification page, and a renderer crash recovers at most once.
- The language files actually ship, so picking a language changes the UI. 20 languages, one file each, loaded lazily.

## 0.3.83

Fixed:
- Build only: 0.3.82 never produced an APK. Nested `for` destructuring (rejected by Kotlin) is now an indexed loop, and the `tr()` calls were moved out of the `LazyColumn`.

## 0.3.82

Fixed:
- Crash when a plugin shows a toast or login message: the jar's `databinding/ToastBinding` could not link. Hikari ships its own class and adds the viewbinding runtime.
- WebView GMS crash: the `com.google.android.gms.version` meta-data tag is declared, so the Shape Detection check answers instead of killing the process.
- "Finding the best serverÃÂ¢ÃÂÃÂ¦" no longer spins forever: the completion signal is in a `finally`, and the cover shows live progress plus the reason when the search ends empty.

## 0.3.81

Added:
- Popups that are not from a real tap are dropped, and the common popup/interstitial/ad containers and ad iframes are hidden.
- App language in Settings ÃÂ¢ÃÂÃÂ Appearance: 21 languages plus "System default" (and `mmmm... monke`).

Fixed:
- Repo short names and branch URLs (`ÃÂ¢ÃÂÃÂ¦/refs/heads/builds/repo.json`) normalise to the raw form, so those repos import.
- StreamPlay's `NoClassDefFoundError` shows its cause: the recorder unwraps the cause chain and the sync-providers class is pre-warmed.
- The Cloudflare verification WebView no longer opens by itself.

## 0.3.80

Fixed:
- Every row in the server chooser is the same small capsule. A long "Provider (Repo) ÃÂÃÂ· Plugin" name wrapped to two lines and made a fatter, rounder pill. The label is one line, ellipsised.

## 0.3.79

Fixed:
- Crash `ForegroundServiceDidNotStartInTimeException`: the background service always steps into the foreground before deciding there is nothing to do.
- The tail of the server list was never asked: the pass ran search and extraction through the same 18 slots. There are two phases now, "Asked N of M" is truthful, and the pass reports what it did not reach.
- A Cloudflare-blocked site says so ("Cloudflare check needed on <host>") instead of "this repo has no such title".
- The verification dialog opens only when you are waiting on that one site, never during a bulk search.
- Cloudflare can no longer starve a search: short budgets, at most two solves at once.

## 0.3.78

Fixed:
- Every repo's answer is truthful: "search timed out after 20s", "search failed: <reason>", "N results, none of them <title>", or an empty page ÃÂ¢ÃÂÃÂ instead of one "no matching title" for all of them.
- The chooser hint counts the reasons across the pass.
- A failed or timed-out search is retried once; search/episode timeouts 15s ÃÂ¢ÃÂÃÂ 20s.
- A broken extension can no longer look like "this repo hasn't got the show": it reports "Extension failed to load", "extractor-only (no search)" or a missing plugin.

## 0.3.77

Fixed:
- With "Don't play directly" on, the server sheet opens the instant you tap Play and fills in as servers land, instead of waiting 20-25s for the first one.
- Backing out of an empty chooser no longer kills the play ÃÂ¢ÃÂÃÂ the sheet re-opens when the first server arrives.
- Your provider is searched first; the other engines wait a 1.2s head start and its own engine family 2s.
- Searches, catalog loads, source scans and installs run on a foreground service, so leaving the app does not abandon them.

## 0.3.76

Fixed:
- The chooser hint leads with numbers ("Asked 48 other repos (CloudStream 48 of 48, Hikari 64) ÃÂ¢ÃÂÃÂ 12 still searching, 4 with servers") instead of a joined list that got cut off after the first entry.

## 0.3.75

Fixed:
- The cross pass no longer stops at 64 repos. The cap filled the list entirely with native `.hiki` repos, so an installed CloudStream repo was never asked. The cap is 1024 now; concurrency and time bound the work.
- The origin's own engine is asked in full first, then the other engines round-robin one repo per engine per round.
- The log line carries the build version and the installed counts per engine.

## 0.3.74

Fixed:
- The glass curve no longer cuts the first letter of section headers, the chip strip or a dialog's message line (the overhang allowance is capped by the row's own padding; the air gap is 13dp).
- Loose content inside a panel is bent with the panel, so the download sheet's "Episode ÃÂ¢ÃÂÃÂ¦" line reads whole.
- The section you opened the title from is named after the engine (CLOUDSTREAM, HIKARI, NUVIOÃÂ¢ÃÂÃÂ¦), and same-engine sections merge into one.
- Cross-extension search concurrency 18, extraction 12, so the repo that carries the title answers while the chooser is still open.

## 0.3.73

Fixed:
- Build only: 0.3.72 failed to compile (the episode-map rework is reverted). This release ships the 0.3.72 fixes.

## 0.3.72

Fixed:
- The server list's pills, group headers and rows are no longer sliced flat by the glass curve ÃÂ¢ÃÂÃÂ the boundary is measured from the shape itself, halo included, with a uniform ~10dp gap.
- Every installed extension is actually asked: the 64-repo list was filled entirely by the 200+ native Hikari repos, so an installed CloudStream repo was never in it. One repo per engine family per round now.
- A cross-extension that could not be searched says so instead of "no matching title".
- Cold-start budgets: search/episodes 15s, extraction 45s.

## 0.3.71

Fixed:
- Tapping a server always plays it (no row is drawn as current before playback is committed).
- The list no longer eats a tap while it is still growing, and no longer re-opens by itself after you picked.
- The quality badge comes back and landscape video rotates: the size is read from the video track when the enhancer swallows it.
- The rotate button wins over auto-rotate.
- The pill row is not cut off in portrait; glass panels shrink to fit their rows.
- The origin's own engine comes first in the server order.

## 0.3.70

Added:
- Settings ÃÂ¢ÃÂÃÂ Logs & diagnostics: two rolling app logs and a crash log, each with Share and Save to Downloads, plus Share all / Save all and Clear all.
- The player preview schematic can show Words or Icons.

Fixed:
- "Provider not found" on a title opened from History/Library/Home: the title is looked up again (History, then installed providers, same engine first).
- The extracted server list is cached app-wide, and a Play tap joins a search that is already running.
- Video enhance applies: the GPU colour grade is installed before the video is prepared.
- The player's glass panels no longer jitter on Android 12+.

## 0.3.69

Added:
- Settings ÃÂ¢ÃÂÃÂ Player ÃÂ¢ÃÂÃÂ Player controls: every player button can go to the top bar, the left or right end of the bottom row, or be hidden, with a preview and a Reset.
- Video enhance: real GPU presets (Natural, Vibrant, Movie, Cinematic, Warm, Cool, Anime, Bright), applied to the video itself.
- Accent colours: eleven accents for the app, a separate accent for the player, and one-tap copy between them.

Fixed:
- The launch crash that showed the "app crashed on a previous launch" banner: native WebView failures and renderer deaths no longer take the process down.

## 0.3.68

Added:
- Trailers row on a title, opening the real YouTube app.
- Telegram group (`t.me/CodegeasseHikari`) via Settings ÃÂ¢ÃÂÃÂ About, with a one-time invitation.
- New Home: 16:9 hero carousel with Play/Library, Continue Watching shelf, progressive feed, bounded poster pipeline.
- New detail page: Show Details, Cast row, Trailers, Related and Similar, Add to Library, season picker with 30-episode pages, English episode names, tappable genre chips.
- New player UI: glass panels for every menu, compact top bar, gesture HUD, subtitle size/sync/position controls, PiP, resume prompt, deep buffering.
- Server sections by engine, "Don't auto-play the first source", slow connection / mobile data mode.
- Downloads: save offline or export to Downloads, quality choice, HLS video+audio muxed into one MP4, parallel segments, 1-10 concurrent downloads with pause/cancel/delete.
- New Settings folders, in-app UI scale, GitHub update checker that installs the APK.
- Extensions: `.cs3` CloudStream plugins, `.hiki`, Nuvio providers, Stremio addons and universal scrapers side by side, each repo's folder with install-all, and the official repos seeded on first run.

Fixed:
- Detail-page metadata (Show Details / Cast / Trailers / Related / Similar) never loaded ÃÂ¢ÃÂÃÂ a `NetworkOnMainThreadException` swallowed by `runCatching`.
- System back steps out of Extensions/Settings folders.
- Out-of-memory crashes on image-heavy screens.
- Search paging, catalog categories, plugin settings scrolling, mojibake in titles, hero banner swipe, continuous numbering on single-season shows, a Kotlin interpolation crash on CJK season markers (`ÃÂ§ÃÂ¬ÃÂ¬2ÃÂ¥ÃÂ­ÃÂ£`).
- A blank band under the status bar after returning from the background in fullscreen.
