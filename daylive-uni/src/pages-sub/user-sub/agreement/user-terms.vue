<template>
	<!-- 用户协议：说明服务内容、使用规范、知识产权、AI 内容说明与免责条款 -->
	<view class="dl-page">
		<view class="dl-pad doc">
			<text class="doc__title rise">DayLive 用户服务协议</text>
			<text class="doc__date rise rise-1">更新日期：2025年9月1日 · 生效日期：2025年9月1日</text>

			<view v-for="(s, i) in sections" :key="s.no" class="sec rise" :class="`rise-${(i % 6) + 1}`">
				<view class="sec__head">
					<view class="dl-sec__tick"></view>
					<text class="sec__title">{{ s.no }}. {{ s.title }}</text>
				</view>
				<text v-for="(p, j) in s.body" :key="j" class="sec__p">{{ p }}</text>
			</view>

			<view class="hl rise">
				<text class="hl__t">如你不同意本协议，请停止使用本服务</text>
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
						title: '服务内容',
						body: [
							'本服务为你提供 AI 对话记录与日记生成功能。',
							'AI 生成的内容仅供参考，不构成任何专业建议。'
						]
					},
					{
						no: 2,
						title: '账号与使用规范',
						body: [
							'一人一号，请勿转让、出借或售卖你的账号。',
							'请勿发布违法违规、侵权或不良信息。',
							'平台会对内容进行安全审核，违规内容可能被处理。'
						]
					},
					{
						no: 3,
						title: '内容与知识产权',
						body: [
							'你记录的日记内容归你所有。',
							'平台仅在提供服务所必需的范围内处理这些内容。',
							'未经你同意，我们不会将其用于其他用途。'
						]
					},
					{
						no: 4,
						title: 'AI 生成内容说明',
						body: [
							'依据《生成式人工智能服务管理暂行办法》，本服务的内容由 AI 生成。',
							'AI 生成内容可能存在偏差或不准确，请你自行判断。',
							'请勿将 AI 生成内容用于医疗、法律等专业决策。'
						]
					},
					{
						no: 5,
						title: '服务变更与终止',
						body: [
							'我们会持续迭代和优化服务功能。',
							'如发生重大变更，我们会提前告知你。',
							'你可以随时停止使用本服务。'
						]
					},
					{
						no: 6,
						title: '免责与争议解决',
						body: [
							'因不可抗力导致的服务中断，我们不承担相应责任。',
							'本协议适用中华人民共和国法律。',
							'协商不成的，任一方可向被告所在地有管辖权的人民法院提起诉讼。'
						]
					}
				]
			}
		}
	}
</script>
<style src="./user-terms.scss" lang="scss" scoped></style>
