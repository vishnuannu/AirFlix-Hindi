"use strict";
const CINEMETA = "https://v3-cinemeta.strem.io";
async function getEpisodes({ url, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const response = await axios.get(`${CINEMETA}/meta/series/${encodeURIComponent(String(url || ""))}.json`, { headers: commonHeaders, timeout: 15000 });
  const videos = response.data?.meta?.videos || [];
  return videos.map(video => ({
    title: video.title || `Season ${video.season} · Episode ${video.episode}`,
    link: video.id, type: "series"
  }));
}
exports.getEpisodes = getEpisodes;