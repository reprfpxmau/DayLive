"use strict";
const common_vendor = require("../../../common/vendor.js");
const common_assets = require("../../../common/assets.js");
const EventTag = () => "../../../components/diary/EventTag.js";
const EmptyState = () => "../../../components/common/EmptyState.js";
const _sfc_main = {
  components: { EventTag, EmptyState },
  data() {
    return {
      // 分类：全部 + 生活 / 工作 / 情感 / 成长
      cats: [
        { id: "all", name: "全部" },
        { id: "life", name: "生活" },
        { id: "work", name: "工作" },
        { id: "emotion", name: "情感" },
        { id: "growth", name: "成长" }
      ],
      activeCat: "all",
      memories: [
        { id: 1, cat: "life", title: "和朋友一起吃饭", desc: "9月19日和朋友吃饭，聊了很多上学时的事", date: "2025-09-21", tags: ["朋友", "美食"] },
        { id: 2, cat: "work", title: "项目排期有点紧", desc: "最近项目排期被压缩，压力有点大，但还是想把事情一件件做完", date: "2025-09-19", tags: ["工作"] },
        { id: 3, cat: "emotion", title: "最近有点想家", desc: "周末给家里打了电话，听到妈妈的声音心里暖暖的", date: "2025-09-16", tags: ["家人", "情绪"] },
        { id: 4, cat: "growth", title: "坚持早睡第 7 天", desc: "开始调整作息，已经连续 7 天在 11 点前睡觉", date: "2025-09-14", tags: ["学习"] },
        { id: 5, cat: "life", title: "迷上做早餐", desc: "最近开始自己在家做早餐，煎蛋和吐司已经越来越熟练", date: "2025-09-11", tags: ["美食"] },
        { id: 6, cat: "growth", title: "读完一本关于情绪的书", desc: "读完了情绪管理的书，学会更温和地对待自己的坏心情", date: "2025-09-08", tags: ["学习", "情绪"] }
      ]
    };
  },
  computed: {
    filtered() {
      if (this.activeCat === "all")
        return this.memories;
      return this.memories.filter((m) => m.cat === this.activeCat);
    }
  },
  methods: {
    pickCat(c) {
      this.activeCat = c.id;
    },
    onAdd() {
      common_vendor.index.showModal({
        title: "添加记忆",
        content: "手动添加一条记忆",
        confirmText: "好的",
        confirmColor: "#E0B22E",
        showCancel: false
      });
    },
    onEdit(m) {
      common_vendor.index.showToast({ title: "编辑记忆", icon: "none" });
    },
    onDelete(m) {
      common_vendor.index.showModal({
        title: "删除记忆",
        content: `确定要删除「${m.title}」吗？删除后 AI 不会再使用它。`,
        confirmText: "删除",
        confirmColor: "#D9534F",
        success: (res) => {
          if (res.confirm) {
            this.memories = this.memories.filter((it) => it.id !== m.id);
            common_vendor.index.showToast({ title: "已删除", icon: "none" });
          }
        }
      });
    }
  }
};
if (!Array) {
  const _component_EventTag = common_vendor.resolveComponent("EventTag");
  const _component_EmptyState = common_vendor.resolveComponent("EmptyState");
  (_component_EventTag + _component_EmptyState)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_assets._imports_2$1,
    b: common_vendor.o((...args) => $options.onAdd && $options.onAdd(...args)),
    c: common_vendor.f($data.cats, (c, k0, i0) => {
      return {
        a: common_vendor.t(c.name),
        b: c.id,
        c: c.id === $data.activeCat ? 1 : "",
        d: common_vendor.o(($event) => $options.pickCat(c), c.id)
      };
    }),
    d: $options.filtered.length
  }, $options.filtered.length ? {
    e: common_vendor.f($options.filtered, (m, i, i0) => {
      return {
        a: common_vendor.t(m.title),
        b: common_vendor.t(m.desc),
        c: common_vendor.o(($event) => $options.onEdit(m), m.id),
        d: common_vendor.o(($event) => $options.onDelete(m), m.id),
        e: common_vendor.t(m.date),
        f: common_vendor.f(m.tags, (t, k1, i1) => {
          return {
            a: t,
            b: "3acd9764-0-" + i0 + "-" + i1,
            c: common_vendor.p({
              text: t
            })
          };
        }),
        g: m.id,
        h: common_vendor.n(`rise-${i % 6 + 1}`)
      };
    }),
    f: common_assets._imports_1$1,
    g: common_assets._imports_2,
    h: common_assets._imports_3$1
  } : {
    i: common_vendor.p({
      title: "这里还空着",
      desc: "和 AI 聊聊，它会慢慢记住你的生活",
      ["mascot-size"]: 180
    })
  });
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-3acd9764"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/user-sub/memory/index.js.map
