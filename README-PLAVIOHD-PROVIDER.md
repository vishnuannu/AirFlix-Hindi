# PlavioHD AirFlix Provider (experimental)

Add this GitHub source in AirFlix:
`https://github.com/vishnuannu/AirFlix-Hindi/tree/plaviohd-provider`

Provider name: PlavioHD.

The supplied manifest confirms movie/series stream resources and a Hindi language option enabled by default. This adapter uses Cinemeta for title lookup and attempts to map PlavioHD Stremio stream responses into AirFlix stream objects.

Important: the user-specific addon URL contains a private configuration path (/u/<token>). AirFlix's current provider runtime does not automatically pass that configured base URL into providerContext. The stream adapter therefore needs a small app-side integration to preserve the user's configured Plavio path and Hindi/source preferences. Until that integration and live playback are verified, this provider is experimental and may return no streams.