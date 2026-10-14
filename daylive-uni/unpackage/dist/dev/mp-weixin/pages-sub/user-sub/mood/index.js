"use strict";
const common_vendor = require("../../../common/vendor.js");
const common_assets = require("../../../common/assets.js");
const SectionHeader = () => "../../../components/common/SectionHeader.js";
const PLOT_W = 620;
const PLOT_H = 240;
const PAD_Y = 16;
const _sfc_main = {
  components: { SectionHeader },
  data() {
    return {
      mode: "week",
      segs: [
        { id: "week", label: "周" },
        { id: "month", label: "月" },
        { id: "year", label: "年" }
      ],
      sets: {
        week: {
          range: "9月15日 - 9月21日",
          sectionTitle: "本周心情小结",
          labels: ["一", "二", "三", "四", "五", "六", "日"],
          chart: [2, 4, 3, 6, 5, 7, 4],
          centerBig: "7 天",
          centerSmall: "记录",
          donut: [
            { name: "开心", pct: 40, color: "#E9B62C" },
            { name: "平静", pct: 25, color: "#7FBF9E" },
            { name: "焦虑", pct: 15, color: "#E9975B" },
            { name: "疲惫", pct: 12, color: "#8FAFD1" },
            { name: "难过", pct: 8, color: "#B0A2C4" }
          ],
          summary: "本周整体情绪偏暖，开心的时刻多了起来。有点压力，但你已经把节奏调回来了，继续保持～"
        },
        month: {
          range: "9月1日 - 9月21日",
          sectionTitle: "本月心情小结",
          labels: ["1", "4", "8", "12", "16", "19", "21"],
          chart: [3, 5, 4, 6, 4, 7, 6],
          centerBig: "21 天",
          centerSmall: "记录",
          donut: [
            { name: "开心", pct: 34, color: "#E9B62C" },
            { name: "平静", pct: 28, color: "#7FBF9E" },
            { name: "焦虑", pct: 14, color: "#E9975B" },
            { name: "疲惫", pct: 14, color: "#8FAFD1" },
            { name: "难过", pct: 10, color: "#B0A2C4" }
          ],
          summary: "这个月记录了 21 天，开心的时刻占了三成多，整体节奏平稳，偶尔的小疲惫也都被好好接住了。"
        },
        year: {
          range: "2025年1月 - 9月",
          sectionTitle: "今年心情小结",
          labels: ["3月", "4月", "5月", "6月", "7月", "8月", "9月"],
          chart: [12, 18, 15, 22, 19, 26, 24],
          centerBig: "9 个月",
          centerSmall: "记录",
          donut: [
            { name: "开心", pct: 38, color: "#E9B62C" },
            { name: "平静", pct: 26, color: "#7FBF9E" },
            { name: "焦虑", pct: 13, color: "#E9975B" },
            { name: "疲惫", pct: 13, color: "#8FAFD1" },
            { name: "难过", pct: 10, color: "#B0A2C4" }
          ],
          summary: "今年整体情绪偏暖，记录越来越稳定，忙碌低谷也能很快走出来。看见自己的坚持，也记得给自己留一点休息。"
        }
      }
    };
  },
  computed: {
    cur() {
      return this.sets[this.mode];
    },
    dots() {
      return this.points().map((p) => `top:${p.y - 8}rpx;`);
    },
    segments() {
      const pts = this.points();
      const out = [];
      for (let i = 0; i < pts.length - 1; i++) {
        const a = pts[i];
        const b = pts[i + 1];
        const dx = b.x - a.x;
        const dy = b.y - a.y;
        const len = Math.sqrt(dx * dx + dy * dy);
        const deg = Math.atan2(dy, dx) * 180 / Math.PI;
        out.push(`left:${a.x}rpx;top:${a.y - 3}rpx;width:${len}rpx;transform:rotate(${deg}deg);`);
      }
      return out;
    },
    donutBg() {
      const list = this.cur.donut;
      let acc = 0;
      const stops = list.map((d) => {
        const start = acc;
        acc += d.pct;
        return `${d.color} ${start}% ${acc}%`;
      });
      return `conic-gradient(${stops.join(", ")})`;
    }
  },
  methods: {
    // 依据 620 × 240 的画布算出 7 个点的坐标
    points() {
      const vals = this.cur.chart;
      const maxV = Math.max.apply(null, vals);
      const colW = PLOT_W / vals.length;
      return vals.map((v, i) => ({
        x: colW * (i + 0.5),
        y: PAD_Y + (PLOT_H - PAD_Y * 2) * (1 - v / maxV)
      }));
    }
  }
};
if (!Array) {
  const _component_SectionHeader = common_vendor.resolveComponent("SectionHeader");
  _component_SectionHeader();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.f($data.segs, (s, k0, i0) => {
      return {
        a: common_vendor.t(s.label),
        b: s.id,
        c: $data.mode === s.id ? 1 : "",
        d: common_vendor.o(($event) => $data.mode = s.id, s.id)
      };
    }),
    b: common_vendor.t($options.cur.range),
    c: common_vendor.p({
      title: "每日记录篇数"
    }),
    d: common_vendor.f($options.segments, (s, i, i0) => {
      return {
        a: "s" + i,
        b: common_vendor.s(s)
      };
    }),
    e: common_vendor.f($options.dots, (d, i, i0) => {
      return {
        a: common_vendor.s(d),
        b: "d" + i
      };
    }),
    f: common_vendor.f($options.cur.labels, (l, i, i0) => {
      return {
        a: common_vendor.t(l),
        b: i
      };
    }),
    g: common_vendor.p({
      title: "心情分布"
    }),
    h: common_vendor.t($options.cur.centerBig),
    i: common_vendor.t($options.cur.centerSmall),
    j: $options.donutBg,
    k: common_vendor.f($options.cur.donut, (d, k0, i0) => {
      return {
        a: d.color,
        b: common_vendor.t(d.name),
        c: common_vendor.t(d.pct),
        d: d.name
      };
    }),
    l: common_vendor.p({
      title: $options.cur.sectionTitle
    }),
    m: common_assets._imports_0$1,
    n: common_vendor.t($options.cur.summary)
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-910ca824"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/user-sub/mood/index.js.map
