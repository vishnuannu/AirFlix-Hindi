# CNCVerse AirFlix Provider

Add this source in AirFlix:
https://github.com/vishnuannu/AirFlix-Hindi/tree/cncverse-provider

CNCVerse is currently targeted at http://127.0.0.1:8080, so its server must run on the same Android device as AirFlix. The LAN URL http://10.220.79.241:8080 works only when both devices are on the same Wi-Fi.

The adapter uses Cinemeta for catalog/search/metadata and expects standard Stremio stream routes:
- /stream/movie/{imdbId}.json
- /stream/series/{episodeId}.json

The provided screenshot only shows the manifest address, not the manifest JSON or stream route contract. This is therefore an initial compatibility adapter and requires live installation/playback testing. If CNCVerse exposes a different route/schema, share its Stremio-tab manifest or Logs output for an exact adapter.
