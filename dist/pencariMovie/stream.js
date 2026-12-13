"use strict";

// Personal PencariMovie Server connection.
// Keep the server and its HTTPS tunnel running while using this provider.
const DEFAULT_BASE = "https://093debcf59f7-tunnel.pencarimovie.com/30a538e63fa61a1d4e40233726ac9631";

function text(value) {
  return value == null ? "" : String(value).trim();
}

function firstText(...values) {
  for (const value of values) {
    const result = text(value);
    if (result) return result;
  }
  return "";
}

function qualityOf(...values) {
  const source = values.map(text).join(" ");
  const match = source.match(/(2160p|1440p|1080p|720p|576p|540p|480p|360p|240p)/i);
  return match ? match[1].toLowerCase() : "auto";
}

function mediaTypeOf(type) {
  return type === "series" || type === "tv" ? "series" : "movie";
}

function streamTypeOf(url, row) {
  const declared = text(row.type || row.format).toLowerCase();
  if (declared === "m3u8" || declared === "hls") return "m3u8";
  if (declared === "mpd" || declared === "dash") return "mpd";
  if (/\.m3u8(?:$|\?)/i.test(url)) return "m3u8";
  if (/\.mpd(?:$|\?)/i.test(url)) return "mpd";
  return "mp4";
}

async function getStream({ link, type = "movie", providerContext }) {
  const { axios, commonHeaders = {} } = providerContext || {};
  const id = text(link);
  if (!id) return [];

  // The PencariMovie manifest uses /<token>/manifest.json. Its stream
  // endpoint is the same token-prefixed path: /<token>/stream/{type}/{id}.json
  const base = DEFAULT_BASE.replace(/\/$/, "");
  const endpoint = `${base}/stream/${mediaTypeOf(type)}/${encodeURIComponent(id)}.json`;

  const response = await axios.get(endpoint, {
    headers: commonHeaders,
    timeout: 45000
  });

  const rows = Array.isArray(response.data?.streams) ? response.data.streams : [];
  return rows
    .filter(row => row && text(row.url))
    .map(row => {
      const url = text(row.url);
      const title = firstText(row.title, row.name, row.description, "PencariMovie");
      const description = firstText(row.description, row.behaviorHints?.filename, row.filename);
      const quality = qualityOf(title, description, row.quality, row.resolution);
      const headers = row.behaviorHints?.proxyHeaders?.request || row.headers || {};
      const audio = firstText(row.audio, row.language, row.languages);
      const size = firstText(row.size, row.fileSize, row.filesize);
      const detail = [title, audio, size].filter(Boolean).join(" · ");

      return {
        server: detail || "PencariMovie",
        link: url,
        type: streamTypeOf(url, row),
        quality,
        headers,
        audio,
        size,
        description
      };
    });
}

exports.getStream = getStream;
