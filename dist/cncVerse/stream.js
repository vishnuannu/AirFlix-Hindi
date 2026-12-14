"use strict";
const CNCVERSE = "http://127.0.0.1:8080";
async function getStream({ link, type = "movie", providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const id = String(link || "").trim().replace(/[^A-Za-z0-9:._-]/g, "");
  if (!id) return [];
  const mediaType = type === "series" || type === "tv" || /:\d+:\d+$/.test(id) ? "series" : "movie";
  const endpoint = `${CNCVERSE}/stream/${mediaType}/${encodeURIComponent(id)}.json`;
  const response = await axios.get(endpoint, { headers: commonHeaders, timeout: 30000 });
  const streams = response.data && Array.isArray(response.data.streams) ? response.data.streams : [];
  return streams.filter(item => item && (item.url || item.externalUrl)).map(item => {
    const streamUrl = String(item.url || item.externalUrl);
    const title = String(item.title || item.name || "CNCVerse");
    const quality = (title.match(/(2160p|1440p|1080p|720p|576p|540p|480p|360p)/i) || [])[1] || "auto";
    const requestHeaders = item.behaviorHints?.proxyHeaders?.request || item.headers || {};
    return {
      server: `CNCVerse · ${title}`,
      link: streamUrl,
      type: /\.m3u8(?:$|\?)/i.test(streamUrl) ? "m3u8" : /\.mpd(?:$|\?)/i.test(streamUrl) ? "mpd" : "mp4",
      quality,
      headers: requestHeaders
    };
  });
}
exports.getStream = getStream;
