"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const CloudMascot = () => "../../components/common/CloudMascot.js";
const _sfc_main = {
  components: { CloudMascot },
  methods: {
    start() {
      common_vendor.index.switchTab({ url: "/pages/index/index" });
    },
    go(url) {
      common_vendor.index.navigateTo({ url });
    }
  }
};
if (!Array) {
  const _component_CloudMascot = common_vendor.resolveComponent("CloudMascot");
  _component_CloudMascot();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.p({
      size: 380
    }),
    b: common_assets._imports_0$4,
    c: common_vendor.o((...args) => $options.start && $options.start(...args)),
    d: common_vendor.o(($event) => $options.go("/pages-sub/user-sub/agreement/privacy")),
    e: common_vendor.o(($event) => $options.go("/pages-sub/user-sub/agreement/user-terms"))
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-eeb982f4"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages/guide/index.js.map
