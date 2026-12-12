"use strict";
const CINEMETA = "https://v3-cinemeta.strem.io";

async function getMeta({ link, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const id = String(link || "").match(/tt\\d+/)?.[0] || String(link || "");
  const type = String(link || "").includes("series:") ? "series" : "movie";
  const url = `${CINEMETA}/meta/${type}/${id}.json`;
  const response = await axios.get(url, { headers: commonHeaders, timeout: 12000 });
  const item = response.data && response.data.meta;
  if (!item) throw new Error("Cinemeta metadata not found.");
  const isSeries = item.type === "series" || type === "series";
  return {
    title: item.name || item.title || id,
    synopsis: item.description || "",
    image: item.background || item.poster || "",
    imdbId: item.imdb_id || id,
    type: isSeries ? "series" : "movie",
    tags: item.genres || [],
    linkList: [{
      title: isSeries ? "Series" : "Movie",
      directLinks: [{ title: item.name || item.title || id, link: id, type: isSeries ? "series" : "movie" }]
    }]
  };
}
exports.getMeta = getMeta;
