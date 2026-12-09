const getStorageSync = (key) => {
  try {
    const raw = window.localStorage.getItem(key);
    if (raw === null || raw === undefined) return "";
    return JSON.parse(raw);
  } catch (e) {
    return "";
  }
};

const setStorageSync = (key, value) => {
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch (e) {
    return;
  }
};

const removeStorageSync = (key) => {
  try {
    window.localStorage.removeItem(key);
  } catch (e) {
    return;
  }
};

module.exports = { getStorageSync, setStorageSync, removeStorageSync };