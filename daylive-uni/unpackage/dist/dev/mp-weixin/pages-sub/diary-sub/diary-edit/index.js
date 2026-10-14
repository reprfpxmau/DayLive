"use strict";
const common_vendor = require("../../../common/vendor.js");
const config_constants = require("../../../config/constants.js");
const common_assets = require("../../../common/assets.js");
const SectionHeader = () => "../../../components/common/SectionHeader.js";
const _sfc_main = {
  components: { SectionHeader },
  data() {
    return {
      diaryId: "",
      title: "和朋友一起吃饭",
      date: "2025-09-21",
      weathers: config_constants.WEATHERS,
      weatherIndex: 0,
      moods: config_constants.MOODS,
      moodId: "happy",
      eventTags: config_constants.EVENT_TAGS,
      picked: ["朋友", "美食"],
      content: "今天和大熊一起吃饭，聊了很多上学时候的事，那些回忆像糖一样甜。我们也聊到各自的计划，互相打气、互相鼓励，真诚的陪伴让我们的关系更紧密。希望以后还能有更多这样温暖的时光。",
      images: [
        "/static/images/diary-dinner.png",
        "/static/images/diary-work.png"
      ]
    };
  },
  computed: {
    dateText() {
      const parts = this.date.split("-");
      if (parts.length !== 3)
        return this.date;
      return `${parts[0]}年${Number(parts[1])}月${Number(parts[2])}日`;
    }
  },
  onLoad(options) {
    this.diaryId = options && options.id ? options.id : "";
  },
  methods: {
    onDate(e) {
      this.date = e.detail.value;
    },
    onWeather(e) {
      this.weatherIndex = Number(e.detail.value);
    },
    toggleTag(t) {
      const i = this.picked.indexOf(t);
      if (i > -1)
        this.picked.splice(i, 1);
      else
        this.picked.push(t);
    },
    onAdd() {
      common_vendor.index.showToast({ title: "选择图片", icon: "none" });
    },
    onRegen() {
      common_vendor.index.showModal({
        title: "AI 重新生成",
        content: "将根据对话重新生成日记正文，当前修改会被替换。",
        confirmText: "重新生成",
        confirmColor: "#E0B22E",
        success: (res) => {
          if (res.confirm) {
            common_vendor.index.showToast({ title: "已重新生成，请确认后保存", icon: "none" });
          }
        }
      });
    },
    onSave() {
      common_vendor.index.showToast({ title: "已保存", icon: "success" });
      setTimeout(() => common_vendor.index.navigateBack(), 600);
    }
  }
};
if (!Array) {
  const _component_SectionHeader = common_vendor.resolveComponent("SectionHeader");
  _component_SectionHeader();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_assets._imports_0$1,
    b: $data.title,
    c: common_vendor.o(($event) => $data.title = $event.detail.value),
    d: common_vendor.t($options.dateText),
    e: common_assets._imports_0,
    f: $data.date,
    g: common_vendor.o((...args) => $options.onDate && $options.onDate(...args)),
    h: common_vendor.t($data.weathers[$data.weatherIndex]),
    i: common_assets._imports_0,
    j: $data.weathers,
    k: $data.weatherIndex,
    l: common_vendor.o((...args) => $options.onWeather && $options.onWeather(...args)),
    m: common_vendor.p({
      title: "今天的心情"
    }),
    n: common_vendor.f($data.moods, (m, k0, i0) => {
      return {
        a: common_vendor.t(m.emoji),
        b: common_vendor.t(m.name),
        c: m.id,
        d: m.id === $data.moodId ? 1 : "",
        e: common_vendor.s(m.id === $data.moodId ? {
          background: m.bg,
          borderColor: m.color,
          color: m.color
        } : {}),
        f: common_vendor.o(($event) => $data.moodId = m.id, m.id)
      };
    }),
    o: common_vendor.p({
      title: "事件标签"
    }),
    p: common_vendor.f($data.eventTags, (t, k0, i0) => {
      return {
        a: common_vendor.t(t),
        b: t,
        c: $data.picked.includes(t) ? 1 : "",
        d: common_vendor.o(($event) => $options.toggleTag(t), t)
      };
    }),
    q: common_vendor.p({
      title: "日记正文"
    }),
    r: $data.content,
    s: common_vendor.o(($event) => $data.content = $event.detail.value),
    t: common_vendor.p({
      title: "配图"
    }),
    v: common_vendor.f($data.images, (img, i, i0) => {
      return {
        a: img,
        b: i
      };
    }),
    w: common_assets._imports_2$1,
    x: common_vendor.o((...args) => $options.onAdd && $options.onAdd(...args)),
    y: common_assets._imports_3,
    z: common_vendor.o((...args) => $options.onRegen && $options.onRegen(...args)),
    A: common_vendor.o((...args) => $options.onSave && $options.onSave(...args))
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-56af01cd"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/diary-sub/diary-edit/index.js.map
