"use strict";
const common_vendor = require("../../common/vendor.js");
const _sfc_main = {
  name: "EventTag",
  props: {
    text: { type: String, default: "" }
  }
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.t($props.text)
  };
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-5825e62a"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/diary/EventTag.js.map
