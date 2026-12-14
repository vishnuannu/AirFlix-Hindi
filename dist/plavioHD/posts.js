"use strict";
const CINEMETA = "https://v3-cinemeta.strem.io";
async function getPosts({ filter = "movie/top", page = 1, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const [type, id] = String(filter).split("/");
  const response = await axios.get(`${CINEMETA}/catalog/${type || "movie"}/${id || "top"}.json`, {
    headers: commonHeaders, timeout: 15000,
    params: page > 1 ? { skip: (page - 1) * 20 } : {}
  });
  return (response.data?.metas || []).map(item => ({
    title: item.name || item.title || item.id,
    link: `${type || "movie"}:${item.id}`,
    image: item.poster || item.background || ""
  }));
}
async function getSearchPosts({ searchQuery, page = 1, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const q = encodeURIComponent(String(searchQuery || "").trim());
  if (!q) return [];
  const results = await Promise.all(["movie","series"].map(async type => {
    const response = await axios.get(`${CINEMETA}/catalog/${type}/top/search=${q}.json`, {
      headers: commonHeaders, timeout: 15000,
      params: page > 1 ? { skip: (page - 1) * 20 } : {}
    });
    return (response.data?.metas || []).map(item => ({
      title: item.name || item.title || item.id, link: `${type}:${item.id}`,
      image: item.poster || item.background || ""
    }));
  }));
  return results.flat();
}
exports.getPosts = getPosts;
exports.getSearchPosts = getSearchPosts;