"use strict";
const common_vendor = require("../../common/vendor.js");
const _sfc_main = {
  name: "NavBar",
  props: {
    title: { type: String, default: "" },
    align: { type: String, default: "center" },
    // center | left
    bg: { type: String, default: "transparent" },
    color: { type: String, default: "var(--ink)" }
  },
  data() {
    return { statusBarHeight: 20, barHeight: 44, capsuleWidth: 0 };
  },
  created() {
    const info = common_vendor.index.getSystemInfoSync();
    this.statusBarHeight = info.statusBarHeight || 20;
    try {
      const rect = common_vendor.index.getMenuButtonBoundingClientRect();
      if (rect && rect.top) {
        this.barHeight = (rect.top - this.statusBarHeight) * 2 + rect.height;
        this.capsuleWidth = info.windowWidth - rect.left + 8;
      } else {
        this.barHeight = 44;
      }
    } catch (e) {
      this.barHeight = 44;
    }
  }
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: $data.statusBarHeight + "px",
    b: common_vendor.t($props.title),
    c: $props.color,
    d: $props.align === "left" ? 1 : "",
    e: $data.capsuleWidth + "px",
    f: $data.barHeight + "px",
    g: $props.bg,
    h: $data.statusBarHeight + $data.barHeight + "px"
  };
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-6014eabf"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/common/NavBar.js.map
