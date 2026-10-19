<template>
	<!-- 隐私政策：说明信息收集范围、使用方式、第三方服务与用户权利 -->
	<view class="dl-page">
		<view class="dl-pad doc">
			<text class="doc__title rise">DayLive 隐私政策</text>
			<text class="doc__date rise rise-1">更新日期：2025年9月1日 · 生效日期：2025年9月1日</text>

			<view v-for="(s, i) in sections" :key="s.no" class="sec rise" :class="`rise-${(i % 6) + 1}`">
				<view class="sec__head">
					<view class="dl-sec__tick"></view>
					<text class="sec__title">{{ s.no }}. {{ s.title }}</text>
				</view>
				<text v-for="(p, j) in s.body" :key="j" class="sec__p">{{ p }}</text>
			</view>

			<view class="hl rise">
				<text class="hl__t">使用本服务前请确认你已阅读并同意本政策</text>
			</view>
		</view>
	</view>
</template>

<script>
	export default {
		data() {
			return {
				sections: [
					{
						no: 1,
						title: '我们收集哪些信息',
						body: [
							'微信登录标识（openid）：用于识别你的账号，并在你更换设备后同步日记与记忆。',
							'你主动输入的日记与对话内容，以及在你授权后上传的语音与图片。',
							'设备信息与崩溃日志，用于排查故障、提升服务的稳定性。',
							'我们不会收集你的通讯录；位置信息仅在你主动授权时用于展示当地天气。'
						]
					},
					{
						no: 2,
						title: '信息如何使用',
						body: [
							'用于生成日记、提取事件与长期记忆，让 AI 小暖更懂你。',
							'用于内容安全审核，保障对话环境的安全与友善。',
							'AI 生成的内容会带有明确标识，便于你区分人工与机器产生的内容。'
						]
					},
					{
						no: 3,
						title: '第三方与 AI 服务',
						body: [
							'为完成内容生成，我们会把必要的文本传递给大模型服务，并遵循最小必要原则。',
							'传输过程中我们尽量避免附带与生成无关的个人信息。',
							'这些内容不会被用于训练模型。'
						]
					},
					{
						no: 4,
						title: '你的权利',
						body: [
							'你可以随时查看、修改、删除自己的日记与记忆。',
							'你可以导出全部数据，也可以通过「意见反馈」向我们申请删除你的账号与全部数据。',
							'数据删除申请会在 15 个工作日内处理完成。'
						]
					},
					{
						no: 5,
						title: '数据存储与安全',
						body: [
							'日记与记忆均加密存储，传输过程使用 HTTPS。',
							'我们通过访问控制限制内部人员对数据的接触范围。',
							'如发生安全事件，我们会依法及时告知你。'
						]
					},
					{
						no: 6,
						title: '联系我们',
						body: [
							'你可以通过「意见反馈」向我们提交问题与建议。',
							'也可以发送邮件至 support@daylive.app。'
						]
					}
				]
			}
		}
	}
</script>
<style src="./privacy.scss" lang="scss" scoped></style>
