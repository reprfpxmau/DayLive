"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const _sfc_main = {
  name: "ChatMessage",
  props: {
    role: { type: String, default: "ai" },
    // ai | user
    content: { type: String, default: "" },
    time: { type: String, default: "" },
    streaming: { type: Boolean, default: false }
  },
  computed: {
    isUser() {
      return this.role === "user";
    }
  }
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: !$options.isUser
  }, !$options.isUser ? {
    b: common_assets._imports_0$2
  } : {}, {
    c: common_vendor.t($props.content),
    d: $props.streaming
  }, $props.streaming ? {} : {}, {
    e: common_vendor.n($options.isUser ? "msg__bubble--user" : "msg__bubble--ai"),
    f: !$options.isUser
  }, !$options.isUser ? {} : {}, {
    g: common_vendor.t($props.time),
    h: common_vendor.n($options.isUser ? "msg__foot--right" : ""),
    i: common_vendor.n($options.isUser ? "msg--user" : "msg--ai")
  });
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-352d0af0"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/chat/ChatMessage.js.map
