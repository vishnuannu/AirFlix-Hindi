"use strict";
const CINEMETA = "https://v3-cinemeta.strem.io";

async function getMeta({ link, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const value = String(link || "");
  const match = value.match(/^(movie|series):(.*)$/);
  const type = match ? match[1] : "movie";
  const id = (match ? match[2] : value).match(/tt\d+/)?.[0] || (match ? match[2] : value);
  const response = await axios.get(`${CINEMETA}/meta/${type}/${id}.json`, {
    headers: commonHeaders,
    timeout: 12000
  });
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
    linkList: isSeries
      ? [{ title: "Episodes", episodesLink: id }]
      : [{
          title: "Movie",
          directLinks: [{
            title: item.name || item.title || id,
            link: id,
            type: "movie"
          }]
        }]
  };
}
exports.getMeta = getMeta;
