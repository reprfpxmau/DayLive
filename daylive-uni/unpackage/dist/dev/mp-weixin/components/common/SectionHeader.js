"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const _sfc_main = {
  name: "SectionHeader",
  props: {
    title: { type: String, default: "" },
    more: { type: String, default: "" }
  },
  emits: ["more"]
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_vendor.t($props.title),
    b: $props.more
  }, $props.more ? {
    c: common_vendor.t($props.more),
    d: common_assets._imports_0,
    e: common_vendor.o(($event) => _ctx.$emit("more"))
  } : {});
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-d2ab4e68"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/common/SectionHeader.js.map
