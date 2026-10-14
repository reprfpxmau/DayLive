"use strict";
const common_vendor = require("../../common/vendor.js");
const config_constants = require("../../config/constants.js");
const common_assets = require("../../common/assets.js");
const NavBar = () => "../../components/common/NavBar.js";
const CloudMascot = () => "../../components/common/CloudMascot.js";
const ChatMessage = () => "../../components/chat/ChatMessage.js";
const ChatInput = () => "../../components/chat/ChatInput.js";
const _sfc_main = {
  components: { NavBar, CloudMascot, ChatMessage, ChatInput },
  data() {
    return {
      draft: "",
      typing: false,
      anchor: "bottom",
      seq: 0,
      guides: config_constants.GUIDE_QUESTIONS,
      quickReplies: ["聊聊工作上的事", "说说今天的情绪", "分享今天的开心事"],
      timer: null,
      messages: [
        {
          id: 1,
          role: "ai",
          time: "09:18",
          content: "你好呀！我是你的 AI 小暖～\n今天过得怎么样？遇到了什么有趣的事，或者有什么烦恼想找个人说说？我会认真听，再慢慢帮你梳理成日记。"
        },
        {
          id: 2,
          role: "user",
          time: "09:20",
          content: "我想和你说说今天发生的事情"
        },
        {
          id: 3,
          role: "ai",
          time: "09:20",
          content: "我在听。今天感觉你有点累，是工作上的排期压得紧吗？先跟我说说最让你费心的那件事吧。"
        }
      ]
    };
  },
  computed: {
    showQuick() {
      const last = this.messages[this.messages.length - 1];
      return !!last && last.role === "ai" && !last.streaming;
    }
  },
  onUnload() {
    clearInterval(this.timer);
  },
  methods: {
    now() {
      const d = /* @__PURE__ */ new Date();
      const p = (n) => n < 10 ? "0" + n : "" + n;
      return `${p(d.getHours())}:${p(d.getMinutes())}`;
    },
    onSend(text) {
      if (this.typing)
        return;
      this.seq += 1;
      this.messages.push({ id: `u${this.seq}`, role: "user", content: text, time: this.now() });
      this.draft = "";
      this.stream(this.replyFor(text));
    },
    /** 本地模拟流式返回（真实项目由 utils/stream.js 解析 SSE 分片） */
    stream(full) {
      this.seq += 1;
      const msg = { id: `a${this.seq}`, role: "ai", content: "", time: this.now(), streaming: true };
      this.messages.push(msg);
      this.typing = true;
      let i = 0;
      clearInterval(this.timer);
      this.timer = setInterval(() => {
        i += 2;
        msg.content = full.slice(0, i);
        this.touch();
        if (i >= full.length) {
          msg.content = full;
          msg.streaming = false;
          this.typing = false;
          clearInterval(this.timer);
          this.touch();
        }
      }, 60);
    },
    /** 关键字匹配 → 演示 AI 回复与日记提取口吻 */
    replyFor(text) {
      if (/累|压力|烦|焦虑|难过/.test(text)) {
        return "听起来今天确实不容易。能跟我说说，是哪件事最占心力吗？我会把它记下来，过段时间再回头看，也许就没那么沉了。";
      }
      if (/开心|高兴|好吃|朋友|聚会/.test(text)) {
        return "真好呀！这种暖乎乎的瞬间最值得存下来。还有别的细节吗？比如当时谁在场、说了什么让你笑出来的话。";
      }
      if (/工作|项目|加班|会议/.test(text)) {
        return "工作的部分我先记下了。你希望把它作为「待跟进」的事，还是当成今天的一个小进展来记录？";
      }
      return "我记住啦。你说的这段会归进今天的日记，等晚上我再帮你整理成一篇完整的记录。";
    },
    touch() {
      this.anchor = "";
      this.$nextTick(() => {
        this.anchor = "bottom";
      });
    },
    resetContext() {
      common_vendor.index.showModal({
        title: "清空上下文",
        content: "只清空 AI 的记忆上下文，已生成的日记会保留。要重新开始今天的对话吗？",
        confirmText: "重新开始",
        confirmColor: "#E0B22E",
        success: (res) => {
          if (!res.confirm)
            return;
          clearInterval(this.timer);
          this.typing = false;
          this.messages = [];
          this.touch();
        }
      });
    },
    browseHistory(date) {
      common_vendor.index.showToast({ title: `${date} 的时间线（只读）`, icon: "none" });
    },
    onVoice() {
      common_vendor.index.showToast({ title: "长按开始语音输入", icon: "none" });
    },
    onImage() {
      common_vendor.index.showToast({ title: "选择图片并写下想法", icon: "none" });
    }
  }
};
if (!Array) {
  const _component_NavBar = common_vendor.resolveComponent("NavBar");
  const _component_CloudMascot = common_vendor.resolveComponent("CloudMascot");
  const _component_ChatMessage = common_vendor.resolveComponent("ChatMessage");
  const _component_ChatInput = common_vendor.resolveComponent("ChatInput");
  (_component_NavBar + _component_CloudMascot + _component_ChatMessage + _component_ChatInput)();
}
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return common_vendor.e({
    a: common_assets._imports_0$2,
    b: common_vendor.p({
      align: "left"
    }),
    c: common_vendor.o(($event) => $options.browseHistory("9月20日 周六")),
    d: common_assets._imports_3,
    e: common_vendor.o((...args) => $options.resetContext && $options.resetContext(...args)),
    f: !$data.messages.length
  }, !$data.messages.length ? {
    g: common_vendor.p({
      size: 280
    }),
    h: common_vendor.f($data.guides, (g, k0, i0) => {
      return {
        a: common_vendor.t(g),
        b: g,
        c: common_vendor.o(($event) => $options.onSend(g), g)
      };
    })
  } : common_vendor.e({
    i: common_vendor.f($data.messages, (m, k0, i0) => {
      return {
        a: m.id,
        b: "5a559478-2-" + i0,
        c: common_vendor.p({
          role: m.role,
          content: m.content,
          time: m.time,
          streaming: m.streaming
        })
      };
    }),
    j: $options.showQuick
  }, $options.showQuick ? {
    k: common_vendor.f($data.quickReplies, (q, k0, i0) => {
      return {
        a: common_vendor.t(q),
        b: q,
        c: common_vendor.o(($event) => $options.onSend(q), q)
      };
    })
  } : {}, {
    l: $options.showQuick
  }, $options.showQuick ? {} : {}, {
    m: $data.anchor
  }), {
    n: common_vendor.o(($event) => $data.draft = $event),
    o: common_vendor.o($options.onSend),
    p: common_vendor.o($options.onVoice),
    q: common_vendor.o($options.onImage),
    r: common_vendor.p({
      value: $data.draft,
      disabled: $data.typing,
      placeholder: "和我聊聊吧…"
    })
  });
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-5a559478"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../.sourcemap/mp-weixin/pages/chat/index.js.map
