# Android online place search

## Architecture

The Android search sheet in `SearchFragment` still starts the native offline search. For non-category queries with at least three characters, it also asks a Photon-compatible endpoint for up to ten GeoJSON features. A successful online response replaces the displayed offline list for that query; an empty response or network failure leaves offline results visible. Search generations discard responses for old queries. The online adapter returns a name, region, latitude, and longitude, and labels each row with OpenStreetMap attribution.

Route start, finish, and stop picks use the existing `RoutingController.onPoiSelected` path, so route calculation and voice instructions remain with Organic Maps. Selecting an online result outside route picking centers the map and opens the existing place page for its coordinates. Native offline results keep their existing selection path. No account, database, or identity model is added. Queries and approximate location bias are sent only when the endpoint is configured.

All builds default to offline-only search. Set `-PphotonSearchUrl=https://your-photon-host` to use your own Photon server. There is no hosted free-plan dependency, account, or provider quota. Photon is open source and can be self-hosted; the endpoint must expose `GET /api?q=...` and return GeoJSON features with point coordinates in longitude, latitude order. A [country extract](https://github.com/komoot/photon/blob/master/README.md) can be used instead of the roughly 95 GB planet database. The app already has Android's Internet permission. Map and search data remain OpenStreetMap based.

## Migration and acceptance

1. Configure a Photon endpoint. Input: an HTTPS base URL. Output: `BuildConfig.PHOTON_SEARCH_URL` contains that URL. Verify with a local debug build and inspect the generated BuildConfig.
2. Search for `London`. Input: the query in the existing search sheet. Output: named London candidates with coordinates from Photon, or offline results if the endpoint is unavailable. Verify `PhotonSearchClientTest` and a device search.
3. Pick a candidate while choosing a route start or finish. Output: the coordinate is committed through `RoutingController.onPoiSelected`, and Organic Maps builds the route. Verify route start, finish, and an appended stop on a device.
4. Start navigation. Output: existing spoken instructions continue. Verify a route on a device with voice instructions enabled.
5. To roll back, remove `-PphotonSearchUrl` from production builds; search then uses the original offline engine. Existing maps, saved places, and routes require no data transfer.

The Android unit test command is `cd android && ./gradlew :app:testGoogleDebugUnitTest --tests app.organicmaps.search.PhotonSearchClientTest`. A full device check also needs downloaded Organic Maps map data and a reachable Photon endpoint.
