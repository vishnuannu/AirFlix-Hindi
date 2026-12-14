"use strict";
const DEFAULT_BASE = "https://hd.plavio.site";
async function getStream({ link, type = "movie", providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const id = String(link || "").trim();
  if (!id) return [];
  // The user-specific /u/<token> path is supplied by the Plavio addon URL.
  const base = String(providerContext?.plavioBaseUrl || DEFAULT_BASE).replace(/\/$/, "");
  const mediaType = type === "series" || type === "tv" ? "series" : "movie";
  const response = await axios.get(`${base}/stream/${mediaType}/${encodeURIComponent(id)}.json`, {
    headers: commonHeaders, timeout: 30000
  });
  const streams = Array.isArray(response.data?.streams) ? response.data.streams : [];
  return streams.filter(s => s?.url).map(s => {
    const url = String(s.url), title = String(s.title || s.name || "PlavioHD");
    const quality = (title.match(/(2160p|1440p|1080p|720p|576p|540p|480p|360p)/i) || [])[1] || "auto";
    const headers = s.behaviorHints?.proxyHeaders?.request || {};
    return { server: title, link: url, type: /\.m3u8(?:$|\?)/i.test(url) ? "m3u8" : /\.mpd(?:$|\?)/i.test(url) ? "mpd" : "mp4", quality, headers };
  });
}
exports.getStream = getStream;