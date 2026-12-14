# CNCVerse AirFlix Provider

Add this source in AirFlix:
https://github.com/vishnuannu/AirFlix-Hindi/tree/cncverse-provider

## Current connection
The adapter currently points to the active Cloudflare Quick Tunnel:
https://triple-confidentiality-vhs-investment.trycloudflare.com

Keep both the CNCVerse Bridge server and the cloudflared tunnel running while using AirFlix. A Quick Tunnel URL is temporary and changes after restarting cloudflared. If it changes, update `CNCVERSE` in `dist/cncVerse/stream.js` and publish a new commit.

## Adapter behavior
- Uses Cinemeta for movie/series catalog, search, and metadata.
- Requests CNCVerse streams through the Stremio-compatible `/stream/{movie|series}/{id}.json` route.
- Filters to HTTP/HTTPS playable URLs.
- Sorts Hindi-labelled sources first, then lower resolutions before higher resolutions.

## Test status
The manifest endpoint was reachable from the user's phone. The stream route and playback response schema have not yet been confirmed on-device. Test one movie and one episode; if AirFlix shows an error or no sources, share the exact AirFlix error and CNCVerse Logs output so the route/schema can be corrected.
