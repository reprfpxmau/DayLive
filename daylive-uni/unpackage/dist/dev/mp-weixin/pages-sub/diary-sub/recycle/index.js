"use strict";
const common_vendor = require("../../../common/vendor.js");
const common_assets = require("../../../common/assets.js");
const DiaryCard = () => "../../../components/diary/DiaryCard.js";
const EmptyState = () => "../../../components/common/EmptyState.js";
const _sfc_main = {
  components: { DiaryCard, EmptyState },
  data() {
    return {
      items: [
        {
          id: 102,
          date: "9月14日 周日",
          title: "下雨天的散步",
          summary: "撑着伞沿着河边慢慢走，雨点落在伞面上像细碎的鼓点，心也跟着安静下来。",
          moodId: "calm",
          tags: ["情绪", "运动"],
          image: "/static/images/diary-trip.png"
        },
        {
          id: 101,
          date: "9月11日 周四",
          title: "加班的夜晚",
          summary: "晚上十点才收工，地铁里空空的。回家泡了面，觉得今天的自己也很努力。",
          moodId: "tired",
          tags: ["工作"],
          image: "/static/images/diary-work.png"
        }
      ]
    };
  },
  methods: {
    onCard() {
      common_vendor.index.showToast({ title: "恢复后即可查看详情", icon: "none" });
    },
    restore(it) {
      this.items = this.items.filter((x) => x.id !== it.id);
      common_vendor.index.showToast({ title: "已恢复到日记列表", icon: "none" });
    },
    remove(it) {
      common_vendor.index.showModal({
        title: "永久删除",
        content: "永久删除后不可恢复，确认删除这篇日记吗？",
        confirmText: "删除",
        confirmColor: "#C86B5A",
        success: (res) => {
          if (res.confirm) {
            this.items = this.items.filter((x) => x.id !== it.id);
            common_vendor.index.showToast({ title: "已永久删除", icon: "none" });
          }
        }
      });
    },
    clearAll() {
      common_vendor.index.showModal({
        title: "清空回收站",
        content: "将永久删除回收站中的全部日记，且不可恢复。",
        confirmText: "清空",
        confirmColor: "#C86B5A",
        success: (res) => {
          if (res.confirm) {
            this.items = [];
            common_vendor.index.showToast({ title: "回收站已清空", icon: "none" });
          }
        }
      });
    },
    goDiary() {
      common_vendor.index.switchTab({ url: "/pages/diary/index" });
    }
  }
};
if (!Array) {
  const _component_DiaryCard = common_vendor.resolveComponent("DiaryCard");
  const _component_EmptyState = common_vendor.resolveComponent("EmptyState");
  (_component_DiaryCard + _component_EmptyState)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_assets._imports_3$1,
    b: $data.items.length
  }, $data.items.length ? {
    c: common_vendor.f($data.items, (it, i, i0) => {
      return {
        a: common_vendor.o($options.onCard, it.id),
        b: "f4c1e8fe-0-" + i0,
        c: common_vendor.p({
          date: it.date,
          title: it.title,
          summary: it.summary,
          ["mood-id"]: it.moodId,
          tags: it.tags,
          image: it.image
        }),
        d: common_vendor.o(($event) => $options.restore(it), it.id),
        e: common_vendor.o(($event) => $options.remove(it), it.id),
        f: it.id,
        g: common_vendor.n(`rise-${i + 1}`)
      };
    }),
    d: common_vendor.o((...args) => $options.clearAll && $options.clearAll(...args))
  } : {
    e: common_vendor.o($options.goDiary),
    f: common_vendor.p({
      title: "回收站是空的",
      desc: "删除的日记会先放到这里",
      ["action-text"]: "看看日记"
    })
  });
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-f4c1e8fe"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/diary-sub/recycle/index.js.map
