"use strict";
const common_vendor = require("../../common/vendor.js");
const config_constants = require("../../config/constants.js");
const common_assets = require("../../common/assets.js");
const NavBar = () => "../../components/common/NavBar.js";
const DiaryCard = () => "../../components/diary/DiaryCard.js";
const EmptyState = () => "../../components/common/EmptyState.js";
const _sfc_main = {
  components: { NavBar, DiaryCard, EmptyState },
  data() {
    return {
      mode: "calendar",
      weeks: ["日", "一", "二", "三", "四", "五", "六"],
      year: 2025,
      month: 9,
      days: 30,
      firstWeekday: 1,
      today: 21,
      selected: 19,
      moods: config_constants.MOODS,
      marks: { 2: "happy", 5: "calm", 9: "tired", 12: "calm", 16: "calm", 17: "anxious", 19: "happy", 21: "happy" },
      diaries: [
        {
          id: 4,
          day: 19,
          time: "09:40",
          date: "9月19日 周五",
          title: "和朋友一起吃饭",
          moodId: "happy",
          tags: ["朋友", "美食"],
          summary: "今天和大熊一起吃饭，聊了很多上学时候的事，回忆像糖一样甜，回家路上风都是暖的。",
          image: "/static/images/diary-dinner.png"
        },
        {
          id: 3,
          day: 17,
          time: "21:05",
          date: "9月17日 周三",
          title: "工作有些小压力",
          moodId: "anxious",
          tags: ["工作"],
          summary: "项目排期被压缩了，有点喘不过气。把待办拆成小步之后，心里稍微踏实了一些。",
          image: "/static/images/diary-work.png"
        },
        {
          id: 2,
          day: 16,
          time: "20:12",
          date: "9月16日 周二",
          title: "看了一部电影（《身边的奥斯陆》）",
          moodId: "calm",
          tags: ["电影"],
          summary: "画面像散文诗，看完很安静，也想出去走一走。记下了两句喜欢的台词。",
          image: "/static/images/diary-movie.png"
        },
        {
          id: 1,
          day: 12,
          time: "19:26",
          date: "9月12日 周五",
          title: "旅行计划",
          moodId: "calm",
          tags: ["旅行"],
          summary: "把国庆的行程排了个大概，想去海边住两晚，只看日出和晚霞。",
          image: "/static/images/diary-trip.png"
        }
      ]
    };
  },
  computed: {
    cells() {
      const total = Math.ceil((this.days + this.firstWeekday) / 7) * 7;
      const out = [];
      for (let i = 0; i < total; i++) {
        const day = i - this.firstWeekday + 1;
        const valid = day >= 1 && day <= this.days;
        out.push({ day: valid ? day : 0, mood: valid ? this.marks[day] : null });
      }
      return out;
    },
    selectedLabel() {
      const d = this.diaries.find((x) => x.day === this.selected);
      return d ? `${d.date} · ${config_constants.MOOD_MAP[d.moodId].name}` : `9月${this.selected}日`;
    },
    selectedList() {
      return this.diaries.filter((d) => d.day === this.selected);
    },
    groups() {
      return this.diaries.map((d) => ({
        date: d.date,
        summaryMood: config_constants.MOOD_MAP[d.moodId].emoji + " " + config_constants.MOOD_MAP[d.moodId].name,
        items: [d]
      }));
    }
  },
  methods: {
    moodColor(id) {
      return config_constants.MOOD_MAP[id] ? config_constants.MOOD_MAP[id].color : "transparent";
    },
    shiftMonth(step) {
      common_vendor.index.showToast({ title: step < 0 ? "已经是第一个月了" : "暂未开放未来月份", icon: "none" });
    },
    pick(day) {
      this.selected = day;
    },
    goDetail(d) {
      common_vendor.index.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${d.id}` });
    },
    goChat() {
      common_vendor.index.switchTab({ url: "/pages/chat/index" });
    },
    onSearch(e) {
      common_vendor.index.showToast({ title: e.detail.value ? `搜索：${e.detail.value}` : "输入关键词试试", icon: "none" });
    }
  }
};
if (!Array) {
  const _component_NavBar = common_vendor.resolveComponent("NavBar");
  const _component_DiaryCard = common_vendor.resolveComponent("DiaryCard");
  const _component_EmptyState = common_vendor.resolveComponent("EmptyState");
  (_component_NavBar + _component_DiaryCard + _component_EmptyState)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_vendor.p({
      title: "日记"
    }),
    b: $data.mode === "calendar" ? 1 : "",
    c: common_vendor.o(($event) => $data.mode = "calendar"),
    d: $data.mode === "timeline" ? 1 : "",
    e: common_vendor.o(($event) => $data.mode = "timeline"),
    f: $data.mode === "calendar"
  }, $data.mode === "calendar" ? common_vendor.e({
    g: common_vendor.o(($event) => $options.shiftMonth(-1)),
    h: common_vendor.o(($event) => $options.shiftMonth(1)),
    i: common_vendor.f($data.weeks, (w, k0, i0) => {
      return {
        a: common_vendor.t(w),
        b: w
      };
    }),
    j: common_vendor.f($options.cells, (cell, i, i0) => {
      return common_vendor.e({
        a: cell.day
      }, cell.day ? {
        b: common_vendor.t(cell.day)
      } : {}, {
        c: cell.mood
      }, cell.mood ? {
        d: $options.moodColor(cell.mood)
      } : {}, {
        e: i,
        f: !cell.day ? 1 : "",
        g: cell.day === $data.selected ? 1 : "",
        h: common_vendor.o(($event) => cell.day && $options.pick(cell.day), i)
      });
    }),
    k: common_vendor.f($data.moods, (m, k0, i0) => {
      return {
        a: m.color,
        b: common_vendor.t(m.name),
        c: m.id
      };
    }),
    l: common_vendor.t($options.selectedLabel),
    m: common_vendor.t($options.selectedList.length),
    n: common_vendor.f($options.selectedList, (d, k0, i0) => {
      return {
        a: d.id,
        b: common_vendor.o(($event) => $options.goDetail(d), d.id),
        c: "a0ade4e2-1-" + i0,
        d: common_vendor.p({
          date: d.time,
          title: d.title,
          summary: d.summary,
          ["mood-id"]: d.moodId,
          tags: d.tags,
          image: d.image
        })
      };
    }),
    o: !$options.selectedList.length
  }, !$options.selectedList.length ? {
    p: common_vendor.o($options.goChat),
    q: common_vendor.p({
      title: "这一天还没有日记",
      desc: "和 AI 小暖聊上几句，就能自动生成一篇",
      ["action-text"]: "去聊聊"
    })
  } : {}) : {
    r: common_assets._imports_0$3,
    s: common_vendor.o((...args) => $options.onSearch && $options.onSearch(...args)),
    t: common_vendor.f($options.groups, (g, gi, i0) => {
      return {
        a: common_vendor.t(g.date),
        b: common_vendor.t(g.summaryMood),
        c: common_vendor.n(`rise-${gi % 5}`),
        d: common_vendor.f(g.items, (d, k1, i1) => {
          return {
            a: d.id,
            b: common_vendor.o(($event) => $options.goDetail(d), d.id),
            c: "a0ade4e2-3-" + i0 + "-" + i1,
            d: common_vendor.p({
              date: d.time,
              title: d.title,
              summary: d.summary,
              ["mood-id"]: d.moodId,
              tags: d.tags,
              image: d.image
            })
          };
        }),
        e: g.date
      };
    })
  });
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-a0ade4e2"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages/diary/index.js.map
