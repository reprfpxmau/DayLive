"use strict";
const common_vendor = require("../../../common/vendor.js");
const common_assets = require("../../../common/assets.js");
const SectionHeader = () => "../../../components/common/SectionHeader.js";
const _sfc_main = {
  components: { SectionHeader },
  data() {
    return {
      formats: ["Markdown", "PDF", "JSON"],
      format: "Markdown",
      scopes: [
        { id: "all", name: "全量数据（日记+记忆）" },
        { id: "diary", name: "仅日记数据" },
        { id: "memory", name: "仅记忆数据" }
      ],
      scope: "all",
      generating: false,
      records: [
        { id: 1, name: "daylive-2025-09-21.md", time: "2025-09-21 21:30" },
        { id: 2, name: "daylive-2025-09-01.json", time: "2025-09-01 09:12" }
      ]
    };
  },
  methods: {
    submit() {
      if (this.generating)
        return;
      this.generating = true;
      setTimeout(() => {
        this.generating = false;
        const ext = { Markdown: "md", PDF: "pdf", JSON: "json" }[this.format] || "md";
        this.records.unshift({
          id: Date.now(),
          name: `daylive-2025-09-21.${ext}`,
          time: "刚刚生成"
        });
        common_vendor.index.showToast({ title: "导出文件已生成，请到最近导出中下载", icon: "none" });
      }, 1500);
    },
    download(r) {
      common_vendor.index.showToast({ title: `开始下载 ${r.name}`, icon: "none" });
    }
  }
};
if (!Array) {
  const _component_SectionHeader = common_vendor.resolveComponent("SectionHeader");
  _component_SectionHeader();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_assets._imports_0$6,
    b: common_vendor.p({
      title: "导出格式"
    }),
    c: common_vendor.f($data.formats, (f, k0, i0) => {
      return {
        a: common_vendor.t(f),
        b: f,
        c: f === $data.format ? 1 : "",
        d: common_vendor.o(($event) => $data.format = f, f)
      };
    }),
    d: common_vendor.p({
      title: "导出范围"
    }),
    e: common_vendor.f($data.scopes, (s, i, i0) => {
      return common_vendor.e({
        a: common_vendor.t(s.name),
        b: $data.scope === s.id
      }, $data.scope === s.id ? {} : {}, {
        c: $data.scope === s.id ? 1 : "",
        d: s.id,
        e: i < $data.scopes.length - 1 ? 1 : "",
        f: common_vendor.o(($event) => $data.scope = s.id, s.id)
      });
    }),
    f: common_vendor.p({
      title: "最近导出"
    }),
    g: common_vendor.f($data.records, (r, i, i0) => {
      return {
        a: common_vendor.t(r.name),
        b: common_vendor.t(r.time),
        c: common_vendor.o(($event) => $options.download(r), r.id),
        d: r.id,
        e: i < $data.records.length - 1 ? 1 : ""
      };
    }),
    h: common_assets._imports_0$6,
    i: common_vendor.t($data.generating ? "生成中…" : "申请导出"),
    j: common_vendor.n($data.generating ? "dl-btn--disabled" : "dl-btn--primary"),
    k: common_vendor.o((...args) => $options.submit && $options.submit(...args))
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-7e1d2187"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/user-sub/data-export/index.js.map
