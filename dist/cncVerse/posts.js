"use strict";
const CINEMETA = "https://v3-cinemeta.strem.io";
function mapItem(item, type) {
  if (!item || !item.id) return null;
  return { title: item.name || item.title || item.id, link: `${type}:${item.id}`, image: item.poster || item.background || "", tag: type === "series" ? "Series" : "Movie" };
}
async function getPosts({ filter = "movie/top", page = 1, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const [rawType, catalogId] = String(filter).split("/");
  const type = rawType === "series" ? "series" : "movie";
  const response = await axios.get(`${CINEMETA}/catalog/${type}/${catalogId || "top"}.json`, { headers: commonHeaders, timeout: 15000, params: page > 1 ? { skip: (page - 1) * 20 } : {} });
  return (response.data?.metas || []).map(item => mapItem(item, type)).filter(Boolean);
}
async function getSearchPosts({ searchQuery, page = 1, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const q = encodeURIComponent(String(searchQuery || "").trim());
  if (!q) return [];
  const result = await Promise.all(["movie", "series"].map(async type => {
    const response = await axios.get(`${CINEMETA}/catalog/${type}/top/search=${q}.json`, { headers: commonHeaders, timeout: 15000, params: page > 1 ? { skip: (page - 1) * 20 } : {} });
    return (response.data?.metas || []).map(item => mapItem(item, type)).filter(Boolean);
  }));
  const seen = new Set();
  return result.flat().filter(item => !seen.has(item.link) && seen.add(item.link));
}
exports.getPosts = getPosts;
exports.getSearchPosts = getSearchPosts;
