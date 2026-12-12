# Hyper Hindi AirFlix Provider (experimental)

This branch adds an AirFlix-compatible provider adapter for the existing Hyper Hindi Wako/Stremio bridge.

## Add to AirFlix

Use this GitHub source URL:

`https://github.com/vishnuannu/AirFlix-Hindi/tree/hyper-hindi-provider`

Provider name: **Hyper Hindi**

## Adapter design

- Uses Cinemeta catalog/search and metadata to provide movie and series title lookup.
- Requests streams from the existing Hyper Hindi bridge at `https://hyper-wako-bridge.onrender.com`.
- Maps Stremio stream results into AirFlix stream objects.
- Maps Cinemeta episode IDs to Hyper series stream requests.

## Status and limitations

This is an experimental compatibility adapter. The GitHub manifest and required AirFlix modules are present, but end-to-end stream resolution and playback have not yet been verified against the live Hyper endpoint. Some titles may return no streams if Hyper does not support their IMDb ID, media type, season, or episode.

Use only streams and media that you are authorized to access. This adapter does not bypass DRM or access controls.
