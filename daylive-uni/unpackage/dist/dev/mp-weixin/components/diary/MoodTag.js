"use strict";
const config_constants = require("../../config/constants.js");
const common_vendor = require("../../common/vendor.js");
const _sfc_main = {
  name: "MoodTag",
  props: {
    moodId: { type: String, default: "happy" },
    size: { type: String, default: "sm" },
    // sm | md
    iconOnly: { type: Boolean, default: false }
  },
  computed: {
    mood() {
      return config_constants.MOOD_MAP[this.moodId] || config_constants.MOOD_MAP.happy;
    }
  }
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_vendor.t($options.mood.emoji),
    b: !$props.iconOnly
  }, !$props.iconOnly ? {
    c: common_vendor.t($options.mood.name)
  } : {}, {
    d: common_vendor.n(`mtag--${$props.size}`),
    e: $options.mood.bg,
    f: $options.mood.color
  });
}
const Component = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-466f71bd"]]);
wx.createComponent(Component);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/components/diary/MoodTag.js.map
