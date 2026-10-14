"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const _sfc_main = {
  name: "ChatInput",
  props: {
    value: { type: String, default: "" },
    placeholder: { type: String, default: "和我聊聊吧…" },
    disabled: { type: Boolean, default: false }
  },
  emits: ["input", "send", "voice", "image"],
  methods: {
    onInput(e) {
      this.$emit("input", e.detail.value);
    },
    onSend() {
      if (this.disabled)
        return;
      const text = (this.value || "").trim();
      if (!text)
        return;
      this.$emit("send", text);
    }
  }
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_assets._imports_0$9,
    b: common_vendor.o(($event) => _ctx.$emit("voice")),
    c: $props.value,
    d: $props.placeholder,
    e: $props.disabled,
    f: common_vendor.o((...args) => $options.onInput && $options.onInput(...args)),
    g: common_vendor.o((...args) => $options.onSend && $options.onSend(...args)),
    h: $props.value
  }, $props.value ? {
    i: common_assets._imports_1$4,
    j: common_vendor.o((...args) => $options.onSend && $options.onSend(...args))
  } : {
    k: common_assets._imports_2$2,
    l: common_vendor.o(($event) => _ctx.$emit("image"))
  });
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-13887a87"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/chat/ChatInput.js.map
