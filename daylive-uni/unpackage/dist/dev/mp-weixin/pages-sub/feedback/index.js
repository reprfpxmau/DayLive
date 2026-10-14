"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const SectionHeader = () => "../../components/common/SectionHeader.js";
const CloudMascot = () => "../../components/common/CloudMascot.js";
const _sfc_main = {
  components: { SectionHeader, CloudMascot },
  data() {
    return {
      cats: ["功能建议", "内容问题", "账号问题", "其他"],
      cat: "功能建议",
      desc: "",
      contact: ""
    };
  },
  methods: {
    addShot() {
      common_vendor.index.showToast({ title: "选择截图", icon: "none" });
    },
    submit() {
      if (!this.desc) {
        common_vendor.index.showToast({ title: "请先填写描述", icon: "none" });
        return;
      }
      common_vendor.index.showToast({ title: "反馈已提交，感谢你", icon: "success" });
      setTimeout(() => common_vendor.index.navigateBack(), 900);
    }
  }
};
if (!Array) {
  const _component_SectionHeader = common_vendor.resolveComponent("SectionHeader");
  const _component_CloudMascot = common_vendor.resolveComponent("CloudMascot");
  (_component_SectionHeader + _component_CloudMascot)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.p({
      title: "反馈类型"
    }),
    b: common_vendor.f($data.cats, (c, k0, i0) => {
      return {
        a: common_vendor.t(c),
        b: c,
        c: c === $data.cat ? 1 : "",
        d: common_vendor.o(($event) => $data.cat = c, c)
      };
    }),
    c: $data.desc,
    d: common_vendor.o(($event) => $data.desc = $event.detail.value),
    e: common_vendor.t($data.desc.length),
    f: $data.contact,
    g: common_vendor.o(($event) => $data.contact = $event.detail.value),
    h: common_vendor.p({
      title: "上传截图"
    }),
    i: common_assets._imports_0$7,
    j: common_assets._imports_1$3,
    k: common_assets._imports_2$1,
    l: common_vendor.o((...args) => $options.addShot && $options.addShot(...args)),
    m: common_vendor.n($data.desc ? "dl-btn--primary" : "dl-btn--disabled"),
    n: common_vendor.o((...args) => $options.submit && $options.submit(...args)),
    o: common_vendor.p({
      size: 160
    })
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-4092cc7d"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages-sub/feedback/index.js.map
