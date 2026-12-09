const wx = require('./store.js');

const ORDER_KEY = "med_orders";

const pad = (n) => (n < 10 ? `0${n}` : String(n));

const getLocalOrders = () => {
  const list = wx.getStorageSync(ORDER_KEY);
  return Array.isArray(list) ? list : [];
};

const saveLocalOrder = (order) => {
  const list = getLocalOrders();
  const exists = list.some((item) => item.order_id === order.order_id);
  if (!exists) {
    list.unshift(order);
    wx.setStorageSync(ORDER_KEY, list);
  }
};

const normalizeOrders = (list, patient) => {
  return (list || []).map((item) => {
    return Object.assign({}, item, {
      patient: item.patient || patient
    });
  });
};

const mergeOrders = (remoteOrders, localOrders) => {
  const map = {};
  (remoteOrders || []).forEach((item) => {
    map[item.order_id || `${item.patient}|${item.dept}|${item.doctor}`] = item;
  });
  (localOrders || []).forEach((item) => {
    map[item.order_id || `${item.patient}|${item.dept}|${item.doctor}`] = item;
  });
  return Object.keys(map).map((key) => map[key]);
};

const isCanceled = (order) => {
  const status = order && order.status ? String(order.status) : "";
  return status.indexOf("取消") >= 0;
};

const visitTypeOf = (order) => {
  if (!order) return "offline";
  if (String(order.visit_type || "") === "online") return "online";
  const text = `${order.title || ""}${order.label || ""}${order.time_range || ""}`;
  if (text.indexOf("在线问诊") >= 0 || text.indexOf("图文问诊") >= 0) return "online";
  return "offline";
};

const isUnpaid = (order) => String((order && order.pay_status) || "") === "unpaid";

const ONLINE_FEE = 20;
const ONLINE_EXPIRE_HOURS = 48;

const feeOf = (order) => {
  if (visitTypeOf(order) === "online") return ONLINE_FEE;
  const raw = order && order.fee;
  const num = Number(raw);
  if (raw !== undefined && raw !== null && raw !== "" && !isNaN(num) && num > 0) return num;
  return 15;
};

const ACCEPT_FINISH_WORDS = ["finished", "closed", "ended", "completed", "done", "timeout", "结束", "关闭", "完成"];
const ACCEPT_ON_WORDS = ["accepted", "accept", "ongoing", "active", "in_progress", "processing", "问诊中", "接诊中", "已接诊", "进行中"];
const ACCEPT_PENDING_WORDS = ["pending", "wait", "waiting", "待接诊", "等待接诊", "排队"];

const matchWords = (text, words) => words.some((word) => text.indexOf(word) >= 0);

const acceptStateOf = (order) => {
  if (!order) return "none";
  if (visitTypeOf(order) !== "online") return "none";
  if (isCanceled(order)) return "canceled";
  if (isUnpaid(order)) return "unpaid";
  const raw = String(order.consult_status || order.accept_status || "").toLowerCase();
  const statusText = String(order.status || "");
  if (matchWords(raw, ACCEPT_FINISH_WORDS)
    || statusText.indexOf("结束") >= 0
    || statusText.indexOf("完成") >= 0) return "finished";
  if (order.doctor_accepted === true
    || order.accepted === true
    || order.accept_time
    || order.accepted_at) return "accepted";
  if (matchWords(raw, ACCEPT_ON_WORDS)
    || statusText.indexOf("接诊中") >= 0
    || statusText.indexOf("已接诊") >= 0) return "accepted";
  if (matchWords(raw, ACCEPT_PENDING_WORDS)
    || statusText.indexOf("待接诊") >= 0
    || statusText.indexOf("等待接诊") >= 0) return "pending";
  if (statusText.indexOf("已预约") >= 0) return "pending";
  return "pending";
};

const orderTimestamp = (order) => {
  if (!order) return null;
  if (typeof order.created_at === "number" && order.created_at > 0) return order.created_at;
  const raw = String(order.pay_time || order.time || "").trim();
  const iso = raw.match(/(\d{4})-(\d{1,2})-(\d{1,2})[ T](\d{1,2}):(\d{2})/);
  if (iso) {
    return new Date(Number(iso[1]), Number(iso[2]) - 1, Number(iso[3]), Number(iso[4]), Number(iso[5])).getTime();
  }
  const cn = raw.match(/(\d{1,2})月(\d{1,2})日\s*(\d{1,2}):(\d{2})/);
  if (cn) {
    const now = new Date();
    return new Date(now.getFullYear(), Number(cn[1]) - 1, Number(cn[2]), Number(cn[3]), Number(cn[4])).getTime();
  }
  return null;
};

const expireOnlineOrders = () => {
  const limit = ONLINE_EXPIRE_HOURS * 3600 * 1000;
  const now = Date.now();
  const list = getLocalOrders();
  let changed = 0;
  const next = list.map((item) => {
    if (visitTypeOf(item) !== "online") return item;
    if (isCanceled(item) || isUnpaid(item)) return item;
    if (acceptStateOf(item) === "finished") return item;
    const ts = orderTimestamp(item);
    if (!ts || now - ts < limit) return item;
    changed += 1;
    return Object.assign({}, item, {
      status: "问诊已结束",
      consult_status: "finished",
      closed_at: now
    });
  });
  if (changed) wx.setStorageSync(ORDER_KEY, next);
  return changed;
};

const findDuplicate = (orders, target) => {
  const visitType = target.visitType || "offline";
  return (orders || []).find((item) => {
    if (isCanceled(item)) return false;
    if (item.patient !== target.patient) return false;
    if (item.dept !== target.dept) return false;
    if (visitTypeOf(item) !== visitType) return false;
    return true;
  }) || null;
};

const updateLocalOrder = (orderId, patch) => {
  const list = getLocalOrders();
  const index = list.findIndex((item) => item.order_id === String(orderId || ""));
  if (index < 0) return null;
  list[index] = Object.assign({}, list[index], patch);
  wx.setStorageSync(ORDER_KEY, list);
  return list[index];
};

const findLocalOrder = (orderId) => {
  return getLocalOrders().find((item) => item.order_id === String(orderId || "")) || null;
};

const removeLocalOrder = (orderId) => {
  const list = getLocalOrders();
  const next = list.filter((item) => item.order_id !== String(orderId || ""));
  wx.setStorageSync(ORDER_KEY, next);
  return next;
};

const cancelLocalOrder = (orderId, options) => {
  const order = findLocalOrder(orderId);
  if (!order) return null;
  const opt = options || {};
  const now = new Date();
  const timeText = `${now.getMonth() + 1}月${now.getDate()}日 ${pad(now.getHours())}:${pad(now.getMinutes())}`;
  const patch = {
    status: "已取消",
    cancel_time: timeText,
    cancel_reason: opt.reason || "用户主动取消"
  };
  if (String(order.pay_status || "") === "paid") {
    patch.pay_status = "refunded";
    patch.refund_amount = feeOf(order);
    patch.refund_time = timeText;
  } else {
    patch.pay_status = "closed";
  }
  return updateLocalOrder(orderId, patch);
};

const pickCreated = (data, options) => {
  const opt = options || {};
  const knownOrders = {};
  (opt.knownOrderIds || []).forEach((id) => { knownOrders[String(id)] = true; });
  const knownBills = {};
  (opt.knownBillIds || []).forEach((id) => { knownBills[String(id)] = true; });

  const orders = ((data && data.orders) || []).filter((item) => {
    return item && item.order_id && !knownOrders[String(item.order_id)];
  });
  const sameDept = orders.filter((item) => !opt.dept || item.dept === opt.dept);
  const order = sameDept.filter((item) => !opt.doctor || item.doctor === opt.doctor)[0]
    || sameDept[0]
    || orders[0]
    || null;

  const bills = ((data && data.bills) || []).filter((item) => {
    if (!item || !item.bill_id || knownBills[String(item.bill_id)]) return false;
    return String(item.status || "").indexOf("已缴费") < 0;
  });
  const sameBillDept = bills.filter((item) => !order || item.dept === order.dept);
  const amountMatched = sameBillDept.filter((item) => {
    const amount = Number(item.amount);
    const fee = Number(order && order.fee);
    return !isNaN(amount) && !isNaN(fee) && Math.abs(amount - fee) < 0.01;
  });
  const bill = amountMatched[0] || sameBillDept[0] || bills[0] || null;

  return {
    order_id: order ? String(order.order_id) : "",
    bill_id: bill ? String(bill.bill_id) : "",
    amount: bill && bill.amount !== undefined && bill.amount !== null ? Number(bill.amount) : null
  };
};

const generateOrderId = () => {
  const now = new Date();
  const stamp = `${now.getFullYear()}${now.getMonth() + 1}${now.getDate()}${now.getHours()}${now.getMinutes()}${now.getSeconds()}`;
  const random = Math.floor(Math.random() * 900 + 100);
  return `GH${stamp}${random}`;
};

module.exports = {
  ORDER_KEY,
  getLocalOrders,
  saveLocalOrder,
  normalizeOrders,
  mergeOrders,
  visitTypeOf,
  isUnpaid,
  ONLINE_FEE,
  ONLINE_EXPIRE_HOURS,
  expireOnlineOrders,
  orderTimestamp,
  feeOf,
  isCanceled,
  acceptStateOf,
  findDuplicate,
  updateLocalOrder,
  findLocalOrder,
  removeLocalOrder,
  cancelLocalOrder,
  generateOrderId,
  pickCreated
};