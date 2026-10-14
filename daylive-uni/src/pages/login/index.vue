<template>
	<view class="lg">
		<view class="lg__glow"></view>

		<view class="lg__hero">
			<CloudMascot :size="300" />
		</view>

		<text class="lg__title rise">你好，我是 AI 小暖</text>
		<text class="lg__desc rise rise-1">登录后就可以开始记录今天，写下的内容只属于你自己</text>

		<view class="lg__actions rise rise-2">
			<view class="dl-btn dl-btn--primary dl-btn--block" @tap="login">
				<text>微信一键登录</text>
			</view>
			<view class="dl-btn dl-btn--ghost dl-btn--block lg__skip" @tap="skip">
				<text>先随便看看</text>
			</view>

			<view class="lg__agree" @tap="agreed = !agreed">
				<view class="lg__box" :class="{ 'lg__box--on': agreed }">
					<text v-if="agreed" class="lg__tick">✓</text>
				</view>
				<view class="lg__agree-txt">
					<text class="lg__agree-t">我已阅读并同意</text>
					<text class="lg__link" @tap.stop="go('/pages-sub/user-sub/agreement/user-terms')">《用户协议》</text>
					<text class="lg__agree-t">和</text>
					<text class="lg__link" @tap.stop="go('/pages-sub/user-sub/agreement/privacy')">《隐私政策》</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import CloudMascot from '@/components/common/CloudMascot.vue'

	export default {
		components: { CloudMascot },
		data() {
			return { agreed: false }
		},
		methods: {
			login() {
				if (!this.agreed) {
					uni.showToast({ title: '请先阅读并同意协议', icon: 'none' })
					return
				}
				uni.showLoading({ title: '登录中', mask: true })
				setTimeout(() => {
					uni.hideLoading()
					uni.showToast({ title: '登录成功', icon: 'success' })
					setTimeout(() => uni.switchTab({ url: '/pages/index/index' }), 700)
				}, 900)
			},
			skip() {
				uni.switchTab({ url: '/pages/index/index' })
			},
			go(url) {
				uni.navigateTo({ url })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
