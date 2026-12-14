"use strict";
// CNCVerse Nuvio bridge runs locally on the same Android device as AirFlix.
// Keep CNCVerse Bridge running in Nuvio mode on port 8080.
const CNCVERSE = "http://127.0.0.1:8080";
function qualityValue(text) {
  const match = String(text || "").match(/(2160|1440|1080|720|576|540|480|360)p?/i);
  return match ? Number(match[1]) : 9999;
}
function isHindi(text) {
  return /hindi|hin|\\bhi\\b|🇮🇳/i.test(String(text || ""));
}
async function getStream({ link, type = "movie", providerContext }) {
  const { axios, commonHeaders = {} } = providerContext || {};
  const id = String(link || "").trim().replace(/[^A-Za-z0-9:._-]/g, "");
  if (!id) return [];
  const mediaType = type === "series" || type === "tv" || /:\\d+:\\d+$/.test(id) ? "series" : "movie";
  const endpoint = `${CNCVERSE}/stream/${mediaType}/${encodeURIComponent(id)}.json`;
  const response = await axios.get(endpoint, { headers: commonHeaders, timeout: 30000 });
  const streams = Array.isArray(response.data?.streams) ? response.data.streams : [];
  const playable = streams.filter(item => item?.url && /^https?:\\/\\//i.test(String(item.url))).map((item, index) => {
    const streamUrl = String(item.url);
    const title = String(item.title || item.name || "CNCVerse");
    const quality = qualityValue(title);
    return {
      server: `CNCVerse · ${title}`,
      link: streamUrl,
      type: /\\.m3u8(?:$|\\?)/i.test(streamUrl) ? "m3u8" : /\\.mpd(?:$|\\?)/i.test(streamUrl) ? "mpd" : "mp4",
      quality: quality === 9999 ? "auto" : `${quality}p`,
      headers: item.behaviorHints?.proxyHeaders?.request || {},
      _hindi: isHindi(title), _quality: quality, _index: index
    };
  });
  playable.sort((a, b) => Number(b._hindi) - Number(a._hindi) || a._quality - b._quality || a._index - b._index);
  return playable.map(({ _hindi, _quality, _index, ...item }) => item);
}
exports.getStream = getStream;
