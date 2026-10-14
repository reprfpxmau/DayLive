"use strict";
Object.defineProperty(exports, Symbol.toStringTag, { value: "Module" });
const common_vendor = require("./common/vendor.js");
if (!Math) {
  "./pages/index/index.js";
  "./pages/chat/index.js";
  "./pages/diary/index.js";
  "./pages/profile/index.js";
  "./pages/guide/index.js";
  "./pages/login/index.js";
  "./pages-sub/diary-sub/diary-detail/index.js";
  "./pages-sub/diary-sub/diary-edit/index.js";
  "./pages-sub/diary-sub/recycle/index.js";
  "./pages-sub/user-sub/mood/index.js";
  "./pages-sub/user-sub/memory/index.js";
  "./pages-sub/user-sub/settings/index.js";
  "./pages-sub/user-sub/data-export/index.js";
  "./pages-sub/user-sub/agreement/privacy.js";
  "./pages-sub/user-sub/agreement/user-terms.js";
  "./pages-sub/feedback/index.js";
}
const _sfc_main = {
  onLaunch: function() {
    common_vendor.index.__f__("log", "at App.vue:4", "DayLive Launch");
  },
  onShow: function() {
    common_vendor.index.__f__("log", "at App.vue:7", "DayLive Show");
  },
  onHide: function() {
    common_vendor.index.__f__("log", "at App.vue:10", "DayLive Hide");
  }
};
function createApp() {
  const app = common_vendor.createSSRApp(_sfc_main);
  return {
    app
  };
}
createApp().app.mount("#app");
exports.createApp = createApp;
//# sourceMappingURL=../.sourcemap/mp-weixin/app.js.map
