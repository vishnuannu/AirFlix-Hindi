# PencariMovie AirFlix Provider

This is a separate AirFlix global provider for a personally operated PencariMovie Server.

## Add source in AirFlix

Use the GitHub repository/branch source:

`https://github.com/vishnuannu/AirFlix-Hindi/tree/pencarimovie-provider`

Provider name: **PencariMovie**.

## Server connection

The stream adapter currently points to the HTTPS tunnel URL supplied in the user's PencariMovie Server screenshot. The server and tunnel must remain running. Quick-tunnel addresses can change after a restart; if it changes, update `DEFAULT_BASE` in `dist/pencariMovie/stream.js` and commit a new version.

The adapter calls the Stremio-compatible endpoint:

`/<server-token>/stream/{movie|series}/{id}.json`

and maps returned stream URLs, titles, available resolution/audio/size metadata and proxy headers into AirFlix stream objects.

## Important limitations

- This adapter is based on the PencariMovie Server's documented Stremio stream route; live requests to the user's private tunnel could not be verified from the development environment.
- The provider only makes available media that the server account is authorized to access and stream.
- If the server returns no streams for an AirFlix title ID, the server's catalog/ID mapping may need an additional adapter.
- The server/tunnel must be reachable from the phone running AirFlix. `127.0.0.1` and LAN-only addresses will not work from a remote device.
