# CNCVerse AirFlix Provider

Add this source in AirFlix:
https://github.com/vishnuannu/AirFlix-Hindi/tree/cncverse-provider

## Required setup
- Keep CNCVerse Bridge running on the same Android phone as AirFlix.
- Use CNCVerse Nuvio mode (no Cloudflare token or public hostname required).
- Local bridge endpoint: http://127.0.0.1:8080
- The provider requests the standard Stremio-compatible stream route: /stream/{movie|series}/{id}.json

The adapter requests streams from CNCVerse and ignores non-playable externalUrl entries. It places Hindi-labelled streams first, then orders resolutions from lower to higher quality. This ordering only works when CNCVerse's stream response includes language and resolution details in the stream title/description.

## Important
CNCVerse Bridge is a separate app and must remain running while AirFlix searches/plays. The integration has not yet been verified against the user's live device; after installing, test one movie and one series and share any AirFlix provider error or CNCVerse Logs output if a route fails.
