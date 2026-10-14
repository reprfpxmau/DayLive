"use strict";
const common_vendor = require("../../../common/vendor.js");
const _sfc_main = {
  data() {
    return {
      sections: [
        {
          no: 1,
          title: "我们收集哪些信息",
          body: [
            "微信登录标识（openid）：用于识别你的账号，并在你更换设备后同步日记与记忆。",
            "你主动输入的日记与对话内容，以及在你授权后上传的语音与图片。",
            "设备信息与崩溃日志，用于排查故障、提升服务的稳定性。",
            "我们不会收集你的通讯录；位置信息仅在你主动授权时用于展示当地天气。"
          ]
        },
        {
          no: 2,
          title: "信息如何使用",
          body: [
            "用于生成日记、提取事件与长期记忆，让 AI 小暖更懂你。",
            "用于内容安全审核，保障对话环境的安全与友善。",
            "AI 生成的内容会带有明确标识，便于你区分人工与机器产生的内容。"
          ]
        },
        {
          no: 3,
          title: "第三方与 AI 服务",
          body: [
            "为完成内容生成，我们会把必要的文本传递给大模型服务，并遵循最小必要原则。",
            "传输过程中我们尽量避免附带与生成无关的个人信息。",
            "这些内容不会被用于训练模型。"
          ]
        },
        {
          no: 4,
          title: "你的权利",
          body: [
            "你可以随时查看、修改、删除自己的日记与记忆。",
            "你可以导出全部数据，也可以申请注销账号。",
            "注销后，我们会在 15 天内清除你的相关数据。"
          ]
        },
        {
          no: 5,
          title: "数据存储与安全",
          body: [
            "日记与记忆均加密存储，传输过程使用 HTTPS。",
            "我们通过访问控制限制内部人员对数据的接触范围。",
            "如发生安全事件，我们会依法及时告知你。"
          ]
        },
        {
          no: 6,
          title: "联系我们",
          body: [
            "你可以通过「意见反馈」向我们提交问题与建议。",
            "也可以发送邮件至 support@daylive.app。"
          ]
        }
      ]
    };
  }
};
function _sfc_render(_ctx, _cache, $props, $setup, $data, $options) {
  return {
    a: common_vendor.f($data.sections, (s, i, i0) => {
      return {
        a: common_vendor.t(s.no),
        b: common_vendor.t(s.title),
        c: common_vendor.f(s.body, (p, j, i1) => {
          return {
            a: common_vendor.t(p),
            b: j
          };
        }),
        d: s.no,
        e: common_vendor.n(`rise-${i % 6 + 1}`)
      };
    })
  };
}
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["render", _sfc_render], ["__scopeId", "data-v-56dfc085"]]);
wx.createPage(MiniProgramPage);
//# sourceMappingURL=../../../../.sourcemap/mp-weixin/pages-sub/user-sub/agreement/privacy.js.map
