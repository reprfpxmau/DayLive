"use strict";
const common_vendor = require("../../../common/vendor.js");
const common_assets = require("../../../common/assets.js");
const MoodTag = () => "../../../components/diary/MoodTag.js";
const EventTag = () => "../../../components/diary/EventTag.js";
const _sfc_main = {
  components: { MoodTag, EventTag },
  data() {
    return {
      diaryId: "",
      tags: ["朋友", "美食", "开心"],
      content: "今天和大熊一起吃饭，聊了很多上学时候的事，那些回忆像糖一样甜。我们也聊到各自的计划，互相打气、互相鼓励，真诚的陪伴让我们的关系更紧密。希望以后还能有更多这样温暖的时光。"
    };
  },
  onLoad(options) {
    this.diaryId = options && options.id ? options.id : "";
  },
  methods: {
    onEdit() {
      common_vendor.index.navigateTo({ url: `/pages-sub/diary-sub/diary-edit/index?id=${this.diaryId}` });
    },
    onShare() {
      common_vendor.index.showToast({ title: "分享功能开发中", icon: "none" });
    },
    onDelete() {
      common_vendor.index.showModal({
        title: "删除日记",
        content: "删除后日记会先移入回收站，30 天内可以恢复。",
        confirmText: "删除",
        confirmColor: "#C86B5A",
        success: (res) => {
          if (res.confirm) {
            common_vendor.index.showToast({ title: "已移入回收站", icon: "none" });
            setTimeout(() => common_vendor.index.navigateBack(), 600);
          }
        }
      });
    },
    onSource() {
      common_vendor.index.showToast({ title: "该日记由 9月19日 的对话生成", icon: "none" });
    }
  }
};
if (!Array) {
  const _component_MoodTag = common_vendor.resolveComponent("MoodTag");
  const _component_EventTag = common_vendor.resolveComponent("EventTag");
  (_component_MoodTag + _component_EventTag)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.p({
      size: "md",
      ["mood-id"]: "happy"
    }),
    b: common_assets._imports_0$5,
    c: common_vendor.t($data.content),
    d: common_vendor.f($data.tags, (t, k0, i0) => {
      return {
        a: t,
        b: "9c02a66c-1-" + i0,
        c: common_vendor.p({
          text: t
        })
      };
    }),
    e: common_assets._imports_0$1,
    f: common_assets._imports_0,
    g: common_vendor.o((...args) => $options.onSource && $options.onSource(...args)),
    h: common_assets._imports_2,
    i: common_vendor.o((...args) => $options.onEdit && $options.onEdit(...args)),
    j: common_assets._imports_4,
    k: common_vendor.o((...args) => $options.onShare && $options.onShare(...args)),
    l: common_assets._imports_3$1,
    m: common_vendor.o((...args) => $options.onDelete && $options.onDelete(...args))
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-9c02a66c"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/diary-sub/diary-detail/index.js.map
