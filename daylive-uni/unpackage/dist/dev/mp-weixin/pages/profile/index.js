"use strict";
const common_vendor = require("../../common/vendor.js");
const common_assets = require("../../common/assets.js");
const NavBar = () => "../../components/common/NavBar.js";
const _sfc_main = {
  components: { NavBar },
  data() {
    return {
      stats: [
        { value: 32, label: "日记数量" },
        { value: 18, label: "记录天数" },
        { value: 7, label: "连续天数" }
      ],
      menuA: [
        { id: "mood", label: "心情统计", icon: "/static/icons/icon-chart.png", url: "/pages-sub/user-sub/mood/index" },
        { id: "memory", label: "记忆管理", icon: "/static/icons/icon-memory.png", value: "12 条", url: "/pages-sub/user-sub/memory/index" },
        { id: "recycle", label: "回收站", icon: "/static/icons/icon-trash.png", value: "2 篇", url: "/pages-sub/diary-sub/recycle/index" },
        { id: "export", label: "数据导出", icon: "/static/icons/icon-export.png", url: "/pages-sub/user-sub/data-export/index" }
      ],
      menuB: [
        { id: "notify", label: "订阅提醒", icon: "/static/icons/icon-bell.png", value: "21:00", url: "/pages-sub/user-sub/settings/index" },
        { id: "privacy", label: "隐私设置", icon: "/static/icons/icon-lock.png", url: "/pages-sub/user-sub/agreement/privacy" },
        { id: "terms", label: "用户协议", icon: "/static/icons/icon-doc.png", url: "/pages-sub/user-sub/agreement/user-terms" },
        { id: "feedback", label: "意见反馈", icon: "/static/icons/icon-feedback.png", url: "/pages-sub/feedback/index" }
      ]
    };
  },
  methods: {
    go(it) {
      common_vendor.index.navigateTo({ url: it.url });
    },
    goMood() {
      common_vendor.index.navigateTo({ url: "/pages-sub/user-sub/mood/index" });
    },
    logout() {
      common_vendor.index.showModal({
        title: "退出登录",
        content: "退出后本地缓存会保留，下次登录可直接继续记录。",
        confirmText: "退出",
        confirmColor: "#E0B22E",
        success: (res) => {
          if (res.confirm)
            common_vendor.index.reLaunch({ url: "/pages/login/index" });
        }
      });
    },
    deactivate() {
      common_vendor.index.showModal({
        title: "注销账号",
        content: "注销将永久删除全部日记与记忆，且不可恢复。确认要继续吗？",
        confirmText: "联系客服",
        confirmColor: "#D9534F",
        success: () => {
          common_vendor.index.showToast({ title: "请在意见反馈中提交注销申请", icon: "none" });
        }
      });
    }
  }
};
if (!Array) {
  const _component_NavBar = common_vendor.resolveComponent("NavBar");
  _component_NavBar();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_assets._imports_0$2,
    b: common_vendor.p({
      align: "left"
    }),
    c: common_vendor.f($data.stats, (s, i, i0) => {
      return common_vendor.e({
        a: common_vendor.t(s.value),
        b: common_vendor.t(s.label),
        c: i < $data.stats.length - 1
      }, i < $data.stats.length - 1 ? {} : {}, {
        d: s.label
      });
    }),
    d: common_assets._imports_1,
    e: common_assets._imports_0,
    f: common_vendor.o((...args) => $options.goMood && $options.goMood(...args)),
    g: common_vendor.f($data.menuA, (it, i, i0) => {
      return common_vendor.e({
        a: it.icon,
        b: common_vendor.t(it.label),
        c: it.value
      }, it.value ? {
        d: common_vendor.t(it.value)
      } : {}, {
        e: i < $data.menuA.length - 1
      }, i < $data.menuA.length - 1 ? {} : {}, {
        f: it.label,
        g: common_vendor.o(($event) => $options.go(it), it.label)
      });
    }),
    h: common_assets._imports_0,
    i: common_vendor.f($data.menuB, (it, i, i0) => {
      return common_vendor.e({
        a: it.icon,
        b: common_vendor.t(it.label),
        c: it.value
      }, it.value ? {
        d: common_vendor.t(it.value)
      } : {}, {
        e: i < $data.menuB.length - 1
      }, i < $data.menuB.length - 1 ? {} : {}, {
        f: it.label,
        g: common_vendor.o(($event) => $options.go(it), it.label)
      });
    }),
    j: common_assets._imports_0,
    k: common_vendor.o((...args) => $options.logout && $options.logout(...args)),
    l: common_vendor.o((...args) => $options.deactivate && $options.deactivate(...args))
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-201c0da5"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages/profile/index.js.map
