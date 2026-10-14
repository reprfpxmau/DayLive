"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const MoodTag = () => "./MoodTag.js";
const EventTag = () => "./EventTag.js";
const _sfc_main = {
  name: "DiaryCard",
  components: { MoodTag, EventTag },
  props: {
    date: { type: String, default: "" },
    title: { type: String, default: "" },
    summary: { type: String, default: "" },
    moodId: { type: String, default: "happy" },
    tags: { type: Array, default: () => [] },
    image: { type: String, default: "" }
  },
  emits: ["tap"]
};
if (!Array) {
  const _component_MoodTag = common_vendor.resolveComponent("MoodTag");
  const _component_EventTag = common_vendor.resolveComponent("EventTag");
  (_component_MoodTag + _component_EventTag)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_vendor.t($props.date),
    b: common_assets._imports_0,
    c: common_vendor.t($props.title),
    d: $props.summary
  }, $props.summary ? {
    e: common_vendor.t($props.summary)
  } : {}, {
    f: common_vendor.p({
      ["mood-id"]: $props.moodId
    }),
    g: common_vendor.f($props.tags, (t, k0, i0) => {
      return {
        a: t,
        b: "3429ffc6-1-" + i0,
        c: common_vendor.p({
          text: t
        })
      };
    }),
    h: $props.image
  }, $props.image ? {
    i: $props.image
  } : {}, {
    j: common_vendor.o(($event) => _ctx.$emit("tap"))
  });
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-3429ffc6"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/diary/DiaryCard.js.map
