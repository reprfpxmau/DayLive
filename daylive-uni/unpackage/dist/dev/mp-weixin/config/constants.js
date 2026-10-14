"use strict";
const MOODS = [
  { id: "happy", name: "开心", emoji: "😊", color: "var(--m-happy)", bg: "var(--m-happy-bg)" },
  { id: "calm", name: "平静", emoji: "😌", color: "var(--m-calm)", bg: "var(--m-calm-bg)" },
  { id: "tired", name: "疲惫", emoji: "😪", color: "var(--m-tired)", bg: "var(--m-tired-bg)" },
  { id: "anxious", name: "焦虑", emoji: "🥺", color: "var(--m-anxious)", bg: "var(--m-anxious-bg)" },
  { id: "sad", name: "难过", emoji: "😔", color: "var(--m-sad)", bg: "var(--m-sad-bg)" }
];
const MOOD_MAP = MOODS.reduce((acc, m) => {
  acc[m.id] = m;
  return acc;
}, {});
const EVENT_TAGS = ["朋友", "美食", "开心", "工作", "电影", "旅行", "运动", "家人", "学习", "情绪"];
const WEATHERS = ["晴", "多云", "阴", "小雨", "大雨", "雪"];
const GUIDE_QUESTIONS = ["今天发生了什么？", "我现在的情绪", "分享一件开心的事", "我有点烦恼…"];
const REMIND_TYPES = [
  { id: "mood", name: "心情记录提醒", desc: "每天睡前提醒你记录今天的心情" },
  { id: "chat", name: "AI对话提醒", desc: "提醒你和 AI 小暖聊上几句" },
  { id: "event", name: "重要事件提醒", desc: "纪念日、待办事件不再错过" }
];
exports.EVENT_TAGS = EVENT_TAGS;
exports.GUIDE_QUESTIONS = GUIDE_QUESTIONS;
exports.MOODS = MOODS;
exports.MOOD_MAP = MOOD_MAP;
exports.REMIND_TYPES = REMIND_TYPES;
exports.WEATHERS = WEATHERS;
//# sourceMappingURL=../../.sourcemap/mp-weixin/config/constants.js.map
