const wx = require('./store.js');

const KEY_PREFIX = "med_patients";
const CURRENT_PREFIX = "med_patient";

const ID_TYPES = ["身份证", "护照", "港澳居民来往内地通行证", "台湾居民来往大陆通行证"];
const RELATIONS = ["本人", "配偶", "父母", "子女", "其他"];
const MARITALS = ["未婚", "已婚", "离异", "丧偶"];
const OCCUPATIONS = ["职员", "学生", "公务员", "个体经营", "自由职业", "退休", "其他"];
const NATIONS = ["汉族", "蒙古族", "回族", "藏族", "维吾尔族", "苗族", "彝族", "壮族", "满族", "朝鲜族", "其他"];

const DEMO_CARDS = [
  {
    phone: "13800000001",
    cardNo: "0000000001",
    name: "张三",
    idType: "身份证",
    idCard: "110101199001011234",
    nation: "汉族",
    relation: "本人",
    marital: "未婚",
    occupation: "职员",
    region: "北京市朝阳区建国路街道",
    address: "建国路 88 号 1 号楼 101 室",
    company: "示例科技有限公司"
  },
  {
    phone: "13800000002",
    cardNo: "0000000002",
    name: "李四",
    idType: "身份证",
    idCard: "110101199202025678",
    nation: "汉族",
    relation: "本人",
    marital: "已婚",
    occupation: "职员",
    region: "北京市海淀区中关村街道",
    address: "中关村大街 1 号 2 号楼 202 室",
    company: "示例网络有限公司"
  }
];

const accountKey = (user) => {
  if (!user) return "guest";
  return String(user.phone || user.id || user.masked_phone || user.nickname || "guest");
};

const profileKey = (user) => `${KEY_PREFIX}::${accountKey(user)}`;
const currentKey = (user) => `${CURRENT_PREFIX}::${accountKey(user)}`;

const hashNo = (seed) => {
  let h = 7;
  const text = String(seed || "");
  for (let i = 0; i < text.length; i++) {
    h = (h * 31 + text.charCodeAt(i)) % 10000000000;
  }
  return String(h).padStart(10, "0");
};

const makeCardNo = () => String(Math.floor(Math.random() * 10000000000)).padStart(10, "0");

const maskIdCard = (idCard) => {
  const value = String(idCard || "");
  if (!value || value.indexOf("*") >= 0) return value;
  if (value.length <= 8) return value;
  return `${value.slice(0, 4)}${"*".repeat(value.length - 8)}${value.slice(-4)}`;
};

const birthdayFromIdCard = (idCard) => {
  const value = String(idCard || "");
  if (value.length !== 18) return "";
  return `${value.slice(6, 10)}-${value.slice(10, 12)}-${value.slice(12, 14)}`;
};

const ageFromBirthday = (birthday) => {
  const value = String(birthday || "");
  const match = /^(\d{4})-(\d{1,2})-(\d{1,2})$/.exec(value);
  if (!match) return 0;
  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);
  const today = new Date();
  let age = today.getFullYear() - year;
  const beforeBirthday = (today.getMonth() + 1) < month
    || ((today.getMonth() + 1) === month && today.getDate() < day);
  if (beforeBirthday) age -= 1;
  return age > 0 ? age : 0;
};

const genderFromIdCard = (idCard) => {
  const value = String(idCard || "");
  if (value.length !== 18) return 0;
  const digit = Number(value.charAt(16));
  if (!digit && digit !== 0) return 0;
  return digit % 2 === 1 ? 1 : 2;
};

const normalizeCard = (card) => {
  const source = card || {};
  const idCard = String(source.idCard || "");
  const name = String(source.name || "");
  return {
    cardNo: String(source.cardNo || hashNo(`${name}|${idCard}`)),
    name,
    idType: source.idType || "身份证",
    idCard,
    birthday: source.birthday || birthdayFromIdCard(idCard),
    nation: source.nation || "汉族",
    relation: source.relation || "本人",
    marital: source.marital || "未婚",
    phone: String(source.phone || ""),
    occupation: source.occupation || "职员",
    region: source.region || "",
    address: source.address || "",
    company: source.company || "",
    verified: source.verified !== undefined ? !!source.verified : !!(name && idCard)
  };
};

const readStore = (user) => {
  const raw = wx.getStorageSync(profileKey(user));
  if (raw && Array.isArray(raw.list)) return raw;
  if (Array.isArray(raw)) {
    const phone = String((user && user.phone) || "");
    const demo = DEMO_CARDS
      .filter((item) => item.phone === phone)
      .map((item) => normalizeCard(item));
    const migrated = {
      initialized: true,
      list: demo.length ? demo : raw.map((item) => normalizeCard(item))
    };
    wx.setStorageSync(profileKey(user), migrated);
    return migrated;
  }
  return null;
};

const writeStore = (user, list) => {
  wx.setStorageSync(profileKey(user), {
    initialized: true,
    list: (list || []).map((item) => normalizeCard(item))
  });
};

const getProfiles = (user) => {
  const store = readStore(user);
  if (store) return store.list.map((item) => normalizeCard(item));
  const phone = String((user && user.phone) || "");
  const seeded = DEMO_CARDS
    .filter((item) => item.phone === phone)
    .map((item) => normalizeCard(item));
  writeStore(user, seeded);
  return seeded;
};

const saveProfiles = (user, list) => {
  writeStore(user, list);
};

const findProfile = (user, name) => {
  return getProfiles(user).find((item) => item.name === name) || null;
};

const findByCardNo = (user, cardNo) => {
  return getProfiles(user).find((item) => item.cardNo === String(cardNo || "")) || null;
};

const addProfile = (user, card) => {
  const list = getProfiles(user);
  const profile = normalizeCard(Object.assign({}, card, { cardNo: card.cardNo || makeCardNo() }));
  list.push(profile);
  writeStore(user, list);
  return profile;
};

const updateProfile = (user, cardNo, patch) => {
  const list = getProfiles(user);
  const index = list.findIndex((item) => item.cardNo === String(cardNo || ""));
  if (index < 0) return null;
  list[index] = normalizeCard(Object.assign({}, list[index], patch, { cardNo: list[index].cardNo }));
  writeStore(user, list);
  return list[index];
};

const removeProfile = (user, cardNo) => {
  const list = getProfiles(user).filter((item) => item.cardNo !== String(cardNo || ""));
  writeStore(user, list);
  return list;
};

const getCurrentCard = (user) => {
  const list = getProfiles(user);
  const saved = wx.getStorageSync(currentKey(user));
  const matched = list.find((item) => item.cardNo === saved);
  return matched || list[0] || null;
};

const getCurrentName = (user) => {
  const card = getCurrentCard(user);
  return card ? card.name : "";
};

const setCurrentCard = (user, cardNo) => {
  const card = findByCardNo(user, cardNo);
  if (!card) return;
  wx.setStorageSync(currentKey(user), card.cardNo);
  wx.setStorageSync(CURRENT_PREFIX, card.name);
};

const setCurrentName = (user, name) => {
  const card = getProfiles(user).find((item) => item.name === name);
  if (!card) return;
  setCurrentCard(user, card.cardNo);
};

module.exports = {
  DEMO_CARDS,
  ID_TYPES,
  RELATIONS,
  MARITALS,
  OCCUPATIONS,
  NATIONS,
  accountKey,
  makeCardNo,
  maskIdCard,
  birthdayFromIdCard,
  ageFromBirthday,
  genderFromIdCard,
  normalizeCard,
  getProfiles,
  saveProfiles,
  findProfile,
  findByCardNo,
  addProfile,
  updateProfile,
  removeProfile,
  getCurrentCard,
  getCurrentName,
  setCurrentCard,
  setCurrentName
};