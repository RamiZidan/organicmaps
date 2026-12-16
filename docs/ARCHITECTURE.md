# Android search providers

## Behavior

Settings saves one search provider: Organic Maps offline (default), Photon, or Google Places. Photon reveals a server URL editor; Google reveals the Maps Demo Key editor and link. Search reads the choice on return from Settings. A selected online provider without its URL or key falls back to offline. Normal place and route start, finish, and stop searches use the same search field.

Offline uses native `SearchEngine` and local map data. Photon queries a user configured HTTPS Photon server. Valid results replace the native list; native results remain when Photon fails or returns no matches. A Photon result centers the Organic Maps map and opens a transient place page, or commits a route point through `RoutingController.onPoiSelected`. Google uses the attributed Places UI Kit inside a WebView. The WebView is created only after a query of at least three characters. Its selection exposes coordinates; the search query labels the transient point because UI Kit does not expose the displayed name. Routing, map rendering, spoken directions, maps, and bookmarks remain Organic Maps components.

## Data, API, and infrastructure

`SearchProviderSettings` stores the provider and Photon URL in private preferences. `GoogleMapsDemoKey` stores the Demo Key separately. There is no app account, identity provider, database, or new server API. Existing bookmark and map export and restore paths remain. Photon is self-hostable and has no built-in public endpoint; Settings requires HTTPS. Google is an optional personal prototype, subject to Google's Demo Key eligibility and quota. No key is committed or displayed in a Settings summary.

Photon requests use `/api?q=<encoded query>&limit=10`, optional language and location parameters, four second connection and read timeouts, and a 256 KiB response limit. The GeoJSON parser rejects missing names and invalid WGS84 coordinates. New queries invalidate older callbacks. Google mode waits one second after typing stops; Photon and offline use 200 ms. Google's WebView keeps Google attribution, and its bridge validates coordinates. An in-flight online request may finish after a search is cleared, but its result is ignored.

## Source and verification

- `android/app/src/main/java/app/organicmaps/settings/SettingsPrefsFragment.java`: selector and configuration editors.
- `android/app/src/main/java/app/organicmaps/search/SearchProviderSettings.java`: provider persistence and fallback.
- `SearchFragment.java` in the same directory: search selection and map or route handoff.
- `PhotonSearchClient.java` and `OnlineSearchResult.java`: Photon HTTP and result parsing.
- `GooglePlacesSearchView.java` and `GoogleMapsDemoKey.java`: Google search and key storage.
- `android/app/src/test/java/app/organicmaps/search/PhotonSearchClientTest.java`: coordinate parsing.

Run `cd android && ./gradlew app:testGoogleDebugUnitTest app:assembleGoogleDebug app:assembleWebDebug` with an Android SDK. A device and configured Photon server or eligible Google key are needed for live result, route, WebView referrer, and spoken guidance checks. To roll back, select offline in Settings; local data needs no conversion.
