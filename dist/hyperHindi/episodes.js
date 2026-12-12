"use strict";
const CINEMETA = "https://v3-cinemeta.strem.io";

async function getEpisodes({ url, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const id = String(url || "").trim();
  if (!id) return [];
  const response = await axios.get(`${CINEMETA}/meta/series/${encodeURIComponent(id)}.json`, {
    headers: commonHeaders,
    timeout: 12000
  });
  const videos = response.data && response.data.meta && Array.isArray(response.data.meta.videos)
    ? response.data.meta.videos
    : [];
  return videos.map(video => ({
    title: video.title || `Season ${video.season || 1} Episode ${video.episode || ""}`,
    link: video.id || "",
    type: "series"
  })).filter(video => video.link);
}
exports.getEpisodes = getEpisodes;
