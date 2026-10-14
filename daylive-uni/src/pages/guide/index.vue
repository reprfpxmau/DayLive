<template>
	<view class="gd">
		<view class="gd__glow"></view>

		<text class="gd__slogan rise">每一次对话</text>
		<text class="gd__slogan rise rise-1">都是一段珍贵的记忆</text>

		<view class="gd__hero">
			<CloudMascot :size="380" />
		</view>

		<view class="gd__brand rise rise-2">
			<image class="gd__mark" src="/static/images/logo-mark.png" mode="aspectFit" />
			<text class="gd__name">AI 日记</text>
			<text class="gd__sub">和 AI 聊一聊，让生活变成有温度的日记</text>
		</view>

		<view class="gd__actions rise rise-3">
			<view class="dl-btn dl-btn--primary dl-btn--block" @tap="start">
				<text>开始记录</text>
			</view>
			<view class="gd__links">
				<text class="gd__link" @tap="go('/pages-sub/user-sub/agreement/privacy')">《隐私政策》</text>
				<text class="gd__link" @tap="go('/pages-sub/user-sub/agreement/user-terms')">《用户协议》</text>
			</view>
			<text class="gd__tip">日志仅自己可见 · 内容由 AI 生成，仅供参考</text>
		</view>
	</view>
</template>

<script>
	import CloudMascot from '@/components/common/CloudMascot.vue'

	/**
	 * 启动 / 新手引导页：品牌第一印象 + 一句话说明产品是什么
	 */
	export default {
		components: { CloudMascot },
		methods: {
			start() {
				uni.switchTab({ url: '/pages/index/index' })
			},
			go(url) {
				uni.navigateTo({ url })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
