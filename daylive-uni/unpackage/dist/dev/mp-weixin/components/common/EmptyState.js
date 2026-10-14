"use strict";
const common_vendor = require("../../common/vendor.js");
const CloudMascot = () => "./CloudMascot.js";
const _sfc_main = {
  name: "EmptyState",
  components: { CloudMascot },
  props: {
    title: { type: String, default: "这里还空着" },
    desc: { type: String, default: "" },
    actionText: { type: String, default: "" },
    mascotSize: { type: [Number, String], default: 240 }
  },
  emits: ["action"]
};
if (!Array) {
  const _component_CloudMascot = common_vendor.resolveComponent("CloudMascot");
  _component_CloudMascot();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_vendor.p({
      size: $props.mascotSize
    }),
    b: common_vendor.t($props.title),
    c: $props.desc
  }, $props.desc ? {
    d: common_vendor.t($props.desc)
  } : {}, {
    e: $props.actionText
  }, $props.actionText ? {
    f: common_vendor.t($props.actionText),
    g: common_vendor.o(($event) => _ctx.$emit("action"))
  } : {});
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-465eafad"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/common/EmptyState.js.map
