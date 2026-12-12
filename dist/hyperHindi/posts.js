"use strict";

const CINEMETA = "https://v3-cinemeta.strem.io";

function toPost(item, type) {
  if (!item || !item.id || !item.name) return null;
  return {
    title: item.name,
    link: `${type}:${String(item.id)}`,
    image: item.poster || item.background || "",
    tag: type === "series" ? "Series" : "Movie"
  };
}

async function getPosts({ filter = "movie/top", page = 1, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const [type, catalogId] = String(filter || "movie/top").split("/");
  const safeType = type === "series" ? "series" : "movie";
  const id = catalogId || "top";
  const url = `${CINEMETA}/catalog/${safeType}/${id}.json`;
  const response = await axios.get(url, { headers: commonHeaders, timeout: 12000 });
  const metas = response.data && Array.isArray(response.data.metas) ? response.data.metas : [];
  return metas.map(item => toPost(item, safeType)).filter(Boolean);
}

async function getSearchPosts({ searchQuery, page = 1, providerContext }) {
  const { axios, commonHeaders = {} } = providerContext;
  const query = encodeURIComponent(String(searchQuery || "").trim());
  if (!query) return [];
  const results = [];
  for (const type of ["series", "movie"]) {
    const url = `${CINEMETA}/catalog/${type}/top/search=${query}.json`;
    try {
      const response = await axios.get(url, { headers: commonHeaders, timeout: 12000 });
      const metas = response.data && Array.isArray(response.data.metas) ? response.data.metas : [];
      results.push(...metas.map(item => toPost(item, type)).filter(Boolean));
    } catch (_) {}
  }
  const seen = new Set();
  return results.filter(item => !seen.has(item.link) && seen.add(item.link));
}

exports.getPosts = getPosts;
exports.getSearchPosts = getSearchPosts;
