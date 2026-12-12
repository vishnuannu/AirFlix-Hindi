"use strict";
const HYPER = "https://hyper-wako-bridge.onrender.com";

async function getStream({ link, type = "movie", providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const id = String(link || "").match(/tt\\d+/)?.[0] || String(link || "");
  if (!id) return [];
  const mediaType = type === "series" || type === "tv" ? "series" : "movie";
  const url = `${HYPER}/stream/${mediaType}/${encodeURIComponent(id)}.json`;
  const response = await axios.get(url, { headers: commonHeaders, timeout: 25000 });
  const streams = response.data && Array.isArray(response.data.streams) ? response.data.streams : [];
  return streams.filter(item => item && item.url).map(item => {
    const streamUrl = String(item.url);
    const title = String(item.title || item.name || "Hyper Hindi");
    const quality = (title.match(/(2160p|1440p|1080p|720p|480p|360p)/i) || [])[1] || "auto";
    const requestHeaders = item.behaviorHints && item.behaviorHints.proxyHeaders && item.behaviorHints.proxyHeaders.request
      ? item.behaviorHints.proxyHeaders.request
      : {};
    return {
      server: title,
      link: streamUrl,
      type: /\\.m3u8(?:$|\\?)/i.test(streamUrl) ? "m3u8" : /\\.mpd(?:$|\\?)/i.test(streamUrl) ? "mpd" : "mp4",
      quality,
      headers: requestHeaders
    };
  });
}
exports.getStream = getStream;
