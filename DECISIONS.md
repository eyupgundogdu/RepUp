# RepUp — Decision log

Every significant technical choice, with its reasoning. This file is the main source for the report's "selection of techniques and approaches" section.

## Server-side rendering with Spring Boot + Thymeleaf (instead of a SPA)
- Decision: Render all pages on the server with Thymeleaf; add small vanilla-JS modules only where interactivity is needed (workout logging, rest timer, charts, theme toggle).
- Alternatives considered: Spring Boot REST API + Next.js (React SSR); Spring Boot API + React SPA (Vite).
- Why: SEO is a requirement, and server-rendered HTML is fully visible to crawlers without extra work. One application keeps session management simple (same-origin cookie, Spring Security form login, built-in CSRF) and halves the deployment surface. The back-end must be Java, and a single Java codebase is easier to demo. A plain React SPA was rejected because client-side rendering weakens SEO.
- Trade-offs: Rich client interactions need hand-written JS; less "modern" than a React front-end.

## Rule-based programme generator (instead of AI-generated programmes)
- Decision: Generate programmes with deterministic rules (split by days, filter by equipment and level, rep ranges by goal), plus double-progression rules for weight suggestions.
- Alternatives considered: Generating programmes with an LLM API.
- Why: Predictable, explainable output (every recommendation can be justified), unit-testable, free, and no dependency on a third-party AI service during the demo. An AI coach remains a possible extension.
- Trade-offs: Less flexible than an AI; the rules and the curated exercise tagging must be maintained by hand.

## Dark-brown brand accent with a lighter dark-mode variant
- Decision: Brand accent is a dark "espresso" brown in light mode and a lighter caramel of the same hue in dark mode.
- Alternatives considered: Blue accent (like Hevy and most fitness apps); a single accent colour for both themes.
- Why: Brown sets RepUp apart from the many blue fitness apps and feels warm and "iron/leather gym". One dark brown cannot reach readable contrast on a near-black background, so dark mode uses a lighter tone of the same hue to keep WCAG AA contrast.
- Trade-offs: Two accent values to maintain; brown has less "energy" than bright colours, so the UI relies on clear layout rather than colour for emphasis.

## Kilograms only
- Decision: All weights in kg; no unit switching.
- Alternatives considered: kg/lb toggle.
- Why: The target users (Europe) use kg; it keeps the data model, progression rounding (2.5 kg steps) and UI simpler.
- Trade-offs: Not suitable for users who train in pounds.

## Cache wger data in PostgreSQL (instead of calling the API on every request)
- Decision: A back-end sync job copies wger exercises into our own tables; pages read from the DB.
- Alternatives considered: Live API calls per request; live calls with an in-memory cache.
- Why: Faster pages, the site keeps working if wger is down, fewer requests to a free community API, our data (programmes, logs) can be joined with exercises, and stable slugs give SEO-friendly URLs.
- Trade-offs: Data can be up to one sync interval out of date; needs sync and upsert logic.

## Stay on Spring Boot 3.5.x (instead of Spring Boot 4)
- Decision: Use Spring Boot 3.5.x (starter parent 3.5.16) for the whole project.
- Alternatives considered: Spring Boot 4.
- Why: Decided by the owner on 26 Oct. SPEC.md names Spring Boot 3, and most tutorials and examples still target 3.x, which makes the code easier to follow and to demo.
- Trade-offs: The 3.5 line gets fewer updates over time; dependency versions should be checked for security fixes before submission.

## Add Spring Security in Week 2, not in the skeleton
- Decision: Leave spring-boot-starter-security out of the initial skeleton and add it in Week 2 together with its configuration.
- Alternatives considered: Adding it on day one.
- Why: As soon as Spring Security is on the classpath it locks every page behind a generated login form until it is configured, which would get in the way of the hello-world deploy and the base layout work.
- Trade-offs: The week-1 hello-world deploy has no security headers or login yet.

## Load local DB settings from .env via Spring's config import
- Decision: The `dev` profile reads `.env` with `spring.config.import: optional:file:.env[.properties]`, so the app and Docker Compose share one git-ignored file for the database name, user and password.
- Alternatives considered: Exporting the variables in the shell before each run; a dotenv library; hard-coding dev credentials in `application-dev.yml`.
- Why: Built into Spring Boot (no new dependency), nothing secret is committed, and `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev` works without extra setup. Production (Render) uses real environment variables instead.
- Trade-offs: Only works when the app is started from the project folder; `.env` must stay in simple `KEY=value` form.

## Tailwind CSS v4 built with the standalone npm CLI
- Decision: Compile Tailwind v4 (`tailwindcss` + `@tailwindcss/cli`, pinned to 4.3.3) with `npm run build:css` from `src/main/frontend/app.css` into `src/main/resources/static/css/app.css`. The output file is git-ignored and is rebuilt in the Docker image.
- Alternatives considered: Tailwind Play CDN script; Tailwind v3 with `tailwind.config.js`; running npm from Maven via `frontend-maven-plugin`; Bootstrap.
- Why: The CDN is meant for prototyping only (large runtime script, no purging, hurts Lighthouse). v4 keeps all configuration in one CSS file and only ships the classes the templates use (≈9 KB today). Running the CLI directly keeps the Maven build plain Java and easy to explain.
- Trade-offs: Node.js is needed for front-end work and in the Docker build stage; developers must run `npm run watch:css` while editing templates.

## Design tokens as CSS variables with a .dark class
- Decision: Colours are CSS variables on `:root` (light) and overridden on `.dark` (dark); Tailwind's `@theme inline` maps them to utilities like `bg-accent`, `text-muted`, `bg-surface`. Dark mode is class-based (`@custom-variant dark`), so a user toggle can override the OS setting.
- Alternatives considered: Tailwind's default media-query dark mode; writing `dark:` variants on every element.
- Why: Each colour is defined once, components stay free of duplicated `dark:` colour classes, and a class lets the Settings page store the user's choice.
- Trade-offs: Needs a small inline script in `<head>` to set the class before first paint (no flash of the wrong theme), which must be allowed by the Content-Security-Policy.

## Colour palette and WCAG contrast check
- Decision: Final values (unchanged from SPEC §13 after checking). Light: bg `#FAF8F6`, surface `#FFFFFF`, text `#1C1917`, muted `#57534E`, accent `#5C3A21`, hover `#4A2E1A`, soft `#F3EBE3`, on-accent `#FFFFFF`. Dark: bg `#0E0C0B`, surface `#1A1715`, text `#F5F5F4`, muted `#A8A29E`, accent `#C8996B`, hover `#D9AE82`, soft `#2A1F17`, on-accent `#1A120B`.
- Alternatives considered: Tailwind's stock stone/amber palette.
- Why: Measured with the WCAG 2.1 relative-luminance formula; every text pairing passes AA (≥ 4.5:1). Lowest ratios: dark accent text on soft tint 6.29:1, dark accent on surface 6.99:1, light muted on bg 7.20:1. Button text: light 10.09:1 (white on `#5C3A21`), dark 7.24:1 (`#1A120B` on `#C8996B`). Body text is 16–18:1 in both themes.
- Trade-offs: Borders (`#E7E2DD` / `#2E2925`) are decorative and below 3:1, so they must never be the only way to show state or a form field's edge.

## Self-hosted Inter variable font
- Decision: Serve the Latin subset of Inter (variable weight, 48 KB woff2, from `@fontsource-variable/inter` 5.3.0) from `/fonts/`, preloaded in `<head>`, with `font-display: swap`. Licence (SIL OFL 1.1) is kept next to the file.
- Alternatives considered: Google Fonts link; system font stack only.
- Why: No request to a third party (better privacy, no extra DNS/TLS handshake, simpler CSP); one small file covers all weights.
- Trade-offs: Only Latin characters use Inter; others (e.g. Turkish ş, ğ) fall back to the system font. The font must be updated by hand.

## Shared layout with plain Thymeleaf fragments (no Layout Dialect)
- Decision: One `layout.html` defines `page(title, description, content)`; each page replaces its `<html>` with that fragment and passes its own `<main>`. The layout owns the `<head>` (title, meta description, canonical link, Organization JSON-LD, fonts, CSS, theme script), the skip link, header and footer.
- Alternatives considered: `thymeleaf-layout-dialect` (decorator pattern); copying the head into every page.
- Why: Built into Thymeleaf, so no extra dependency; SEO tags live in one place and every page is forced to supply a title and description.
- Trade-offs: Pages that need extra `<head>` content (e.g. page-specific JSON-LD or Open Graph) will need another fragment parameter, added in the Week 3 SEO work.

## Canonical URL built from APP_BASE_URL
- Decision: `SeoModelAdvice` adds `canonicalUrl` = `app.base-url` + request path to every page model; query strings are dropped.
- Alternatives considered: Building the URL from the incoming request host; hard-coding the domain.
- Why: The request host can be spoofed or differ behind Render's proxy; a configured base URL is stable and gives one canonical address per page (filter/tracking parameters do not create duplicates).
- Trade-offs: `APP_BASE_URL` must be set correctly in production, or canonical links point to localhost.

## No-flash dark mode: inline head script + deferred toggle script
- Decision: A one-line inline script in `<head>`, placed before the stylesheet, reads `localStorage.theme` (or the OS `prefers-color-scheme`) and sets `class="dark"` before first paint. `/js/theme.js` (deferred) handles the header toggle, saves the choice, and follows live OS changes only while no choice is saved.
- Alternatives considered: Applying the theme from an external script (flashes the light theme first); CSS-only `prefers-color-scheme` (no manual override); storing the theme in a cookie and rendering the class on the server.
- Why: Meets FR-16 with no flash, works for logged-out visitors, and stays tiny. The cookie approach is not needed until the theme is saved per user (`user_profile.theme`, Week 5).
- Trade-offs: The inline script must be allowed by the Content-Security-Policy. Its hash is `sha256-itl8bNhUz+0cvkem/Ed2RBsdLTZ1wlO1XpKFstUATYY=`; it must be recalculated if the script changes by even one character.

## Multi-stage Docker image for Render
- Decision: One `Dockerfile` with three stages: Node 24 compiles Tailwind CSS, Eclipse Temurin 21 JDK builds the jar (tests skipped, no DB needed), and a Temurin 21 JRE image runs it as a non-root user with `SPRING_PROFILES_ACTIVE=prod` and `-XX:MaxRAMPercentage=75`.
- Alternatives considered: Render's native Java runtime (not offered; Render runs Java through Docker); a single-stage image with JDK, Maven and Node; Spring Boot buildpacks (`spring-boot:build-image`).
- Why: The final image contains only the JRE and the jar (smaller, fewer tools for an attacker), the CSS is always rebuilt from source so the git-ignored `app.css` never goes stale, and dependency downloads are cached in their own layer. A plain Dockerfile is easy to read and explain.
- Trade-offs: Tests do not run during the Docker build, so `./mvnw test` must pass locally before pushing; the first build on Render takes a few minutes.

## Session-based form login with Spring Security (instead of JWT tokens)
- Decision: Users log in through a server-rendered form; Spring Security keeps the login in a server-side `HttpSession` identified by an `HttpOnly`, `SameSite=Lax` cookie (also `Secure` in production). Sessions time out after 30 minutes idle; an optional 14-day "remember me" cookie is signed with `REMEMBER_ME_KEY`.
- Alternatives considered: Stateless JWT tokens stored in the browser; OAuth login with Google/GitHub.
- Why: All pages are rendered on the same server, so a session cookie is the simplest and safest fit: JavaScript cannot read it (protects against token theft through XSS), logout really ends the session on the server, and Spring Security gives CSRF protection, session-fixation protection (new session id on login) and BCrypt hashing out of the box. JWTs suit separate front-end/API apps and are hard to revoke; OAuth adds a third-party dependency that the assignment does not need.
- Trade-offs: Sessions live in server memory, so scaling to several servers would need a shared session store (e.g. Spring Session with the database). A redeploy logs everyone out unless "remember me" is used.

## BCrypt password hashing via DelegatingPasswordEncoder
- Decision: Passwords are hashed with BCrypt and stored as `{bcrypt}$2a$...`. The plain password is never stored or logged.
- Alternatives considered: Argon2; SHA-256 with a salt.
- Why: BCrypt is deliberately slow and salted, which makes stolen hashes expensive to crack, and it is Spring Security's default. The `{bcrypt}` prefix lets us move to a stronger algorithm later without breaking existing accounts. Plain SHA-256 is far too fast for passwords.
- Trade-offs: Each login costs ~100 ms of CPU, which also slows brute-force attempts; Argon2 resists GPU cracking better but needs an extra library.

## Content-Security-Policy with a script hash
- Decision: Every response sends a CSP that only allows scripts, styles and fonts from our own origin, images also from wger.de, and the single inline theme script by its SHA-256 hash. `frame-ancestors 'none'` blocks clickjacking.
- Alternatives considered: No CSP; allowing `'unsafe-inline'`; a per-request nonce.
- Why: CSP is a second line of defence against XSS: even if an attacker managed to inject a `<script>`, the browser would refuse to run it. A hash is simpler than a nonce because the inline script never changes.
- Trade-offs: The hash in `SecurityConfig` must be updated whenever the inline script changes; any future third-party script or CDN has to be added to the policy explicitly.

## Copy the wger exercise library into our own database
- Decision: A back-end `WgerSyncService` pages through wger's `/api/v2/exerciseinfo/` and upserts exercises, muscles, equipment and categories (matched by `wger_id`). It runs once when the table is empty and then weekly. Pages read only our tables.
- Alternatives considered: calling wger live on every page view; calling wger from the browser with JavaScript.
- Why: the assignment requires the external API to be used from the back-end only. A local copy makes pages fast, lets us filter with SQL, survives wger being slow or down, and gives the sitemap stable URLs.
- Trade-offs: data can be up to a week old; the first start needs a minute or two to fill the table. Images are still loaded from wger.de (static files, not API calls), allowed in the CSP `img-src`.

## jsoup to sanitise wger descriptions
- Decision: Descriptions are cleaned with `Jsoup.clean(html, Safelist.basic())` before they are saved, and only that field is rendered with `th:utext`.
- Alternatives considered: stripping all HTML (loses lists and paragraphs); OWASP Java HTML Sanitizer.
- Why: wger descriptions are user-contributed HTML, so they could contain scripts (stored XSS). jsoup is small, well known and keeps simple formatting.
- Trade-offs: one extra dependency (~450 KB).

## Filters in the query string for the exercise library
- Decision: `/exercises?q=&muscle=&equipment=&page=` with a plain GET form and server-side pagination (24 per page).
- Alternatives considered: client-side filtering with JavaScript; a JSON API.
- Why: every filtered view has a shareable, bookmarkable URL, works without JavaScript and is crawlable. The canonical URL drops the query, so search engines see one library page.
- Trade-offs: a full page reload on each filter change.

## Generated sitemap.xml and robots.txt; JSON-LD built from Java maps
- Decision: `SeoController` builds `robots.txt` and `sitemap.xml` at request time from `APP_BASE_URL` and the exercise table. Page JSON-LD (WebSite + SearchAction on home, BreadcrumbList on exercise pages) is built as a `Map` in the controller and printed by Thymeleaf's JavaScript inlining.
- Alternatives considered: static files in `static/`; writing JSON-LD by hand in each template.
- Why: a static sitemap would go stale after every wger sync and would hard-code the domain. Thymeleaf serialises the Map to JSON and escapes it, so an exercise name can never break out of the `<script>` tag.
- Trade-offs: the sitemap is regenerated on each request (cheap: one small query).

## Long browser caching with content-hashed CSS/JS URLs, plus gzip
- Decision: static files are sent with `Cache-Control: max-age=1 year`; Spring's resource chain renames CSS/JS to `app-<hash>.css` automatically in `@{...}` links; `server.compression` gzips text responses.
- Alternatives considered: no caching; short max-age.
- Why: repeat visits load instantly and Lighthouse rewards it; the hash changes whenever the file changes, so users never get an old stylesheet.
- Trade-offs: fonts and images are not hashed, so changing them would need a new file name.

## Own curated exercise catalogue for the generator (instead of exercise_pattern keyed by wger ids)
- Decision: `training_exercise` holds 55 hand-picked exercises with movement pattern, equipment fit, minimum level and load increment. Programmes point to these rows. After each wger sync, `LibraryLinkService` links each one to a wger library page by trying a list of candidate names.
- Alternatives considered: the original plan, a `exercise_pattern` table that refers to wger exercises by `wger_id`.
- Why: the generator then works even if wger is down or has renumbered exercises (NFR-6), the seed can be written and tested without network access, and the catalogue uses familiar names ("Barbell Back Squat") instead of whatever a wger contributor typed.
- Trade-offs: a catalogue exercise with no matching wger name has no "how to" link; the name list may need tuning after looking at the live library.

## Rule-based, deterministic programme generator
- Decision: `ProgramGenerator` is a plain Java class with fixed rules from SPEC §8 (split by days, pattern slots, avoid repeats within the week, trim by level, reps/rest by goal). No randomness, no AI.
- Alternatives considered: random selection; asking an AI model to write the programme.
- Why: the same answers always give the same programme, so it can be unit-tested (18 tests) and explained step by step at the defence; the rules follow common strength-training guidelines.
- Trade-offs: less variety than a random or AI approach; the user cannot yet swap single exercises (FR-18, should-have).

## Save each set immediately with fetch() + JSON
- Decision: tapping ✓ sends `POST /api/workouts/{id}/sets` with the CSRF token in the `X-CSRF-TOKEN` header; edits use `PUT /api/sets/{id}`, un-ticking uses `DELETE`. The page is server-rendered, so a reload restores every saved set.
- Alternatives considered: one big form submitted at the end of the workout; a single-page app framework.
- Why: in a gym the phone locks, loses signal or the tab is closed; saving per set means nothing is lost. Vanilla JS keeps the page small and needs no build step.
- Trade-offs: needs JavaScript for logging (the rest of the site works without it); each set is one network request.

## Rest timer stores the end time in localStorage
- Decision: when a set is completed the timer saves `now + rest seconds` in localStorage and redraws every 250 ms from that timestamp; at zero it beeps (Web Audio), vibrates and announces via `aria-live`.
- Alternatives considered: a counter decremented every second; storing the timer on the server.
- Why: browsers slow down timers in background tabs and on locked phones, so a counter drifts; an end timestamp is always correct and survives reloads and navigation.
- Trade-offs: the timer is per device (not synced between phone and laptop).

## Retry an interrupted first wger sync
- Decision: a finished sync writes a row to `wger_sync_run`; on start-up the app syncs again if no finished run exists.
- Why: on Render a deploy can restart the app in the middle of the first sync, which would otherwise leave a half-filled library until the weekly run.

## Self-hosted Chart.js 4.4.9 for progress charts
- Decision: the Chart.js UMD file is committed under `static/js/vendor/` and loaded only on `/app/progress/{slug}`. Chart data is passed in a `<script type="application/json">` block and drawn by `progress.js`; colours are read from the theme's CSS variables.
- Alternatives considered: loading Chart.js from a CDN; drawing SVG by hand; a server-side chart image.
- Why: the CSP only allows scripts from our own origin, so a CDN would weaken it; Chart.js is well known, responsive and accessible enough with an `aria-label` plus a data table next to it.
- Trade-offs: ~200 KB extra on that one page; the library has to be updated by hand.

## Theme stored per account and per device
- Decision: the header toggle saves the theme in localStorage (instant, works logged out) and, for logged-in users, also in `user_profile.theme` via `POST /api/settings/theme`. After login the dashboard copies the account theme into localStorage.
- Why: SPEC FR-16 asks for both; the inline head script can only read localStorage, which keeps first paint flash-free.
- Trade-offs: on a new device the first page after login may switch theme once.

## In-memory login rate limit per email
- Decision: `LoginAttemptService` counts failed logins per email; 5 failures within 15 minutes block that email for 15 minutes. A small filter in `SecurityConfig` stops blocked logins before the password is checked.
- Alternatives considered: limiting by IP address; a library such as Bucket4j; storing attempts in the database.
- Why: per-email limits stop password guessing on one account even when the attacker changes IP; on Render the real client IP sits behind a proxy header. In memory is enough for a single server.
- Trade-offs: someone could lock a known email out for 15 minutes; counts reset when the server restarts.

## Exercise swap changes the programme, limited to the same movement pattern
- Decision: "Swap" replaces the exercise in the active programme (not only for one workout), and only exercises with the same movement pattern are offered.
- Alternatives considered: a one-off swap that only affects today's workout; a free choice from the whole library.
- Why: keeping one rule is simpler to build, test and explain; the same pattern keeps the push/pull/legs balance that the generator created. If the machine is free next time, the user can swap back in two taps.
- Trade-offs: a user who wanted a one-day change has to swap back manually; equipment is not filtered separately.

## Landing page screenshots as WebP images
- Decision: three real phone screenshots, converted to WebP (~20–30 KB each), with width/height attributes and `loading="lazy"`.
- Alternatives considered: illustrations, PNG screenshots, a live demo account.
- Why: real screens show the product honestly (FR-1); WebP keeps the page light for Lighthouse; fixed dimensions avoid layout shift (CLS).
- Trade-offs: screenshots must be retaken if the UI changes.

## Weekly muscle heatmap on a body diagram
- Decision: show a front/back body diagram where 13 muscle groups are coloured by weekly sets: under 10 low (light blue), 10–20 good (green), over 20 very high (red). A set counts 1 for each primary muscle and 0.5 for each secondary muscle. The SVG is our own simple drawing; the counting is pure Java (`MuscleLoad`, unit-tested).
- Alternatives considered: a table of sets per muscle only; a 3D model (three.js); a third-party body-map library or image.
- Why: the owner wanted a feature that makes RepUp different from other loggers. Volume per muscle is the number lifters actually plan by; the 10–20 sets range follows Schoenfeld, Ogborn & Krieger (2017, meta-analysis on weekly volume and hypertrophy). An inline SVG is server-rendered, tiny, themable with CSS variables, needs no new dependency or CDN (our CSP stays strict) and works without JavaScript; 3D would add a large library for little extra information.
- Trade-offs: the drawing is stylised, not anatomical; muscle groups are coarse (no forearms, front/rear delts merged); the thresholds are a guideline, not individual advice. Colour is never the only signal (legend, tooltips, data table) for colour-blind users.

## Own muscle data for the catalogue instead of wger's
- Decision: V7 adds `primary_muscles`/`secondary_muscles` to our 71-exercise `training_exercise` catalogue (16 popular exercises added). wger muscle ids are mapped onto the same 13 groups for library pages.
- Alternatives considered: read muscles only through the link to the wger exercise.
- Why: the link to wger is by name and can be missing, and wger's muscle data is community-entered and uneven; the heatmap must be right for every programme. No lower-back muscle exists in wger, but deadlifts need it.
- Trade-offs: two sources of muscle data (ours for training, wger's for the public library).

## Custom programmes as drafts in the same tables
- Decision: "Build my own" stores a normal `program` row with `split_type = CUSTOM` and `active = false` (a draft) and reuses `program_day`/`program_exercise`. "Use this programme" archives the old active programme exactly like onboarding does. The editor uses plain HTML forms with POST-redirect-GET; the server redraws the heatmap after each change.
- Alternatives considered: a separate table for user programmes; a JavaScript drag-and-drop editor with a JSON API.
- Why: one data model means workouts, progression, history and the heatmap work for custom programmes without extra code; forms work without JavaScript, keep CSRF protection automatic and are easy to explain.
- Trade-offs: every edit reloads the page; exercises can't be reordered yet; exercises come from our catalogue (71), not the whole wger library, because progression needs our load increments and muscle data.

## Library curation instead of showing all 979 wger exercises
- Decision: after every sync `LibraryCurationService` marks exercises as listed only if they have muscle data and an image or a description of 80+ characters, are not cardio, and are the best copy among names that normalise to the same text ("Alternating Biceps Curls" = "alternating bicep curl"). Hidden duplicates 301-redirect to the kept copy. Nothing is deleted.
- Alternatives considered: show everything; delete rows; rank by popularity.
- Why: wger has no popularity or usage data, so "least used" cannot be measured; quality rules are explainable and testable. Thin and duplicate pages hurt SEO (Google's helpful-content and duplicate-content guidance) and make the library feel cluttered.
- Trade-offs: some real exercises without a picture or text are hidden until wger improves them; the duplicate matching is deliberately conservative, so a few near-duplicates remain.

## New brand palette: Galactic Blue, True Blue, Magenta Pink
- Decision: replace the brown theme with the owner's palette (#04183B, #2C92E5, #ED1F9E). For text and buttons the blue is darkened to #1A6FC0 (5.15:1 with white) and the pink to #D0198B (5.0:1) in light mode; dark mode uses #4BA6EE and #F45DB8 with navy text (≥ 5.9:1). Pink is reserved for the one main call to action per page.
- Alternatives considered: use the exact palette everywhere; keep brown.
- Why: the owner's choice for a more energetic, sporty look. The raw True Blue (3.3:1) and Magenta (4.0:1) fail WCAG AA for normal text on white, so the hue is kept and only the lightness changed. Because colours are tokens in one CSS file, the switch touched one file plus the logo, favicon and share image.
- Trade-offs: heatmap "low" moved to a lighter sky blue so it does not look like a link or button colour.

## Admin page for the wger sync, and rest times in settings
- Decision: `/admin` (ADMIN role only) shows the last sync and starts one in the background; Settings gets default rest times for compound and isolation exercises that apply to the active programme immediately (V6).
- Alternatives considered: no manual sync (weekly schedule only); rest time only per exercise.
- Why: both were promised in SPEC (§5, FR-17). The admin role is set directly in the database, so no admin UI for roles is needed.
- Trade-offs: rest settings overwrite per-exercise rest times in the active programme.

## Success pop-up (toast) after login and registration
- Decision: after logging in or creating an account, the next page shows a small pop-up ("You're logged in. Welcome back!") that closes itself after 4 seconds; the message is kept in the session for exactly one page view.
- Alternatives considered: a "Login successful, redirecting…" page; a `?welcome` URL parameter.
- Why: a redirect page makes every login slower and adds nothing; the session works no matter where Spring Security sends the user (the page they asked for, or the dashboard). The pop-up uses `role="status"`, so screen readers announce it without moving focus.
- Trade-offs: needs a session (already used for login).
