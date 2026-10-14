"use strict";
const common_vendor = require("../../../common/vendor.js");
const config_constants = require("../../../config/constants.js");
const common_assets = require("../../../common/assets.js");
const SectionHeader = () => "../../../components/common/SectionHeader.js";
const _sfc_main = {
  components: { SectionHeader },
  data() {
    return {
      remindOn: true,
      remindTime: "21:00",
      wxOn: false,
      remindTypes: config_constants.REMIND_TYPES.map((t) => ({ ...t, on: t.id === "mood" }))
    };
  },
  methods: {
    onRemind(e) {
      this.remindOn = e.detail.value;
    },
    onTime(e) {
      this.remindTime = e.detail.value;
    },
    onType(t, e) {
      t.on = e.detail.value;
    },
    onWx(e) {
      this.wxOn = e.detail.value;
      if (this.wxOn) {
        common_vendor.index.showToast({ title: "已开启微信消息通知", icon: "none" });
      }
    }
  }
};
if (!Array) {
  const _component_SectionHeader = common_vendor.resolveComponent("SectionHeader");
  _component_SectionHeader();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: $data.remindOn,
    b: common_vendor.o((...args) => $options.onRemind && $options.onRemind(...args)),
    c: common_vendor.t($data.remindTime),
    d: common_assets._imports_0,
    e: $data.remindTime,
    f: common_vendor.o((...args) => $options.onTime && $options.onTime(...args)),
    g: common_vendor.p({
      title: "提醒类型"
    }),
    h: common_vendor.f($data.remindTypes, (t, i, i0) => {
      return {
        a: common_vendor.t(t.name),
        b: common_vendor.t(t.desc),
        c: t.on,
        d: common_vendor.o(($event) => $options.onType(t, $event), t.id),
        e: t.id,
        f: i < $data.remindTypes.length - 1 ? 1 : ""
      };
    }),
    i: common_vendor.p({
      title: "消息通知"
    }),
    j: $data.wxOn,
    k: common_vendor.o((...args) => $options.onWx && $options.onWx(...args)),
    l: common_assets._imports_1$2
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-21f671ea"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/user-sub/settings/index.js.map
