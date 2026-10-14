"use strict";
const common_vendor = require("../../common/vendor.js");
const CloudMascot = () => "../../components/common/CloudMascot.js";
const _sfc_main = {
  components: { CloudMascot },
  data() {
    return { agreed: false };
  },
  methods: {
    login() {
      if (!this.agreed) {
        common_vendor.index.showToast({ title: "请先阅读并同意协议", icon: "none" });
        return;
      }
      common_vendor.index.showLoading({ title: "登录中", mask: true });
      setTimeout(() => {
        common_vendor.index.hideLoading();
        common_vendor.index.showToast({ title: "登录成功", icon: "success" });
        setTimeout(() => common_vendor.index.switchTab({ url: "/pages/index/index" }), 700);
      }, 900);
    },
    skip() {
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
  return common_vendor.e({
    a: common_vendor.p({
      size: 300
    }),
    b: common_vendor.o((...args) => $options.login && $options.login(...args)),
    c: common_vendor.o((...args) => $options.skip && $options.skip(...args)),
    d: $data.agreed
  }, $data.agreed ? {} : {}, {
    e: $data.agreed ? 1 : "",
    f: common_vendor.o(($event) => $options.go("/pages-sub/user-sub/agreement/user-terms")),
    g: common_vendor.o(($event) => $options.go("/pages-sub/user-sub/agreement/privacy")),
    h: common_vendor.o(($event) => $data.agreed = !$data.agreed)
  });
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-d08ef7d4"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages/login/index.js.map
