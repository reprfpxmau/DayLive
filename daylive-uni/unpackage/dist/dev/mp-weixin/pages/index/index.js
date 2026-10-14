"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const NavBar = () => "../../components/common/NavBar.js";
const CloudMascot = () => "../../components/common/CloudMascot.js";
const SectionHeader = () => "../../components/common/SectionHeader.js";
const DiaryCard = () => "../../components/diary/DiaryCard.js";
const _sfc_main = {
  components: { NavBar, CloudMascot, SectionHeader, DiaryCard },
  data() {
    return {
      shortcuts: [
        { id: "mood", label: "心情分布", icon: "/static/icons/icon-chart.png", url: "/pages-sub/user-sub/mood/index" },
        { id: "memory", label: "记忆管理", icon: "/static/icons/icon-memory.png", url: "/pages-sub/user-sub/memory/index" },
        { id: "calendar", label: "日记日历", icon: "/static/icons/icon-calendar.png", tab: "/pages/diary/index" },
        { id: "quote", label: "每日一句", icon: "/static/icons/icon-quote.png", action: "quote" }
      ],
      quote: "把日子过成自己喜欢的样子，慢慢来，也是在往前走。",
      recent: [
        {
          id: 3,
          date: "9月19日 周五",
          title: "和朋友一起吃饭",
          summary: "今天和大熊一起吃饭，聊了很多上学时候的事，回忆像糖一样甜。",
          moodId: "happy",
          tags: ["朋友", "美食"],
          image: "/static/images/diary-dinner.png"
        },
        {
          id: 2,
          date: "9月17日 周三",
          title: "工作有些小压力",
          summary: "项目排期被压缩了，有点喘不过气，但还是决定把事情一件一件做完。",
          moodId: "anxious",
          tags: ["工作"],
          image: "/static/images/diary-work.png"
        }
      ]
    };
  },
  methods: {
    goChat() {
      common_vendor.index.switchTab({ url: "/pages/chat/index" });
    },
    goDiary() {
      common_vendor.index.switchTab({ url: "/pages/diary/index" });
    },
    goDetail(d) {
      common_vendor.index.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${d.id}` });
    },
    onShortcut(q) {
      if (q.action === "quote")
        return this.showQuote();
      if (q.tab)
        return common_vendor.index.switchTab({ url: q.tab });
      common_vendor.index.navigateTo({ url: q.url });
    },
    showQuote() {
      common_vendor.index.showModal({
        title: "每日一句",
        content: this.quote,
        showCancel: false,
        confirmText: "收下",
        confirmColor: "#E0B22E"
      });
    }
  }
};
if (!Array) {
  const _component_NavBar = common_vendor.resolveComponent("NavBar");
  const _component_CloudMascot = common_vendor.resolveComponent("CloudMascot");
  const _component_SectionHeader = common_vendor.resolveComponent("SectionHeader");
  const _component_DiaryCard = common_vendor.resolveComponent("DiaryCard");
  (_component_NavBar + _component_CloudMascot + _component_SectionHeader + _component_DiaryCard)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.p({
      align: "left"
    }),
    b: common_assets._imports_0,
    c: common_vendor.o((...args) => $options.goChat && $options.goChat(...args)),
    d: common_vendor.p({
      size: 200
    }),
    e: common_vendor.f($data.shortcuts, (q, k0, i0) => {
      return {
        a: q.icon,
        b: common_vendor.t(q.label),
        c: q.id,
        d: common_vendor.o(($event) => $options.onShortcut(q), q.id)
      };
    }),
    f: common_assets._imports_0$1,
    g: common_vendor.t($data.quote),
    h: common_vendor.o((...args) => $options.showQuote && $options.showQuote(...args)),
    i: common_vendor.o($options.goDiary),
    j: common_vendor.p({
      title: "最近的日记",
      more: "查看全部"
    }),
    k: common_vendor.f($data.recent, (d, i, i0) => {
      return {
        a: d.id,
        b: common_vendor.n(`rise-${4 + i}`),
        c: common_vendor.o(($event) => $options.goDetail(d), d.id),
        d: "1cf27b2a-3-" + i0,
        e: common_vendor.p({
          date: d.date,
          title: d.title,
          summary: d.summary,
          ["mood-id"]: d.moodId,
          tags: d.tags,
          image: d.image
        })
      };
    })
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-1cf27b2a"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages/index/index.js.map
