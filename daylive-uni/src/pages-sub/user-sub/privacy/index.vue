<template>
	<!-- 用户相关：仅提供隐私政策与用户协议入口，账号信息统一在账号与安全页 -->
	<view class="dl-page pv">
		<view class="dl-pad">
			<view class="menu dl-card rise">
				<view v-for="(it, i) in menus" :key="it.label" class="menu__row" @tap="go(it.url)">
					<view class="dl-tile menu__tile">
						<image class="dl-tile__img" :src="it.icon" mode="aspectFit" />
					</view>
					<view class="menu__txt">
						<text class="menu__label">{{ it.label }}</text>
						<text class="menu__sub">{{ it.desc }}</text>
					</view>
					<image class="menu__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					<view v-if="i < menus.length - 1" class="menu__line"></view>
				</view>
			</view>

			<view class="foot rise rise-1">
				<image class="foot__icon" src="/static/icons/icon-lock.png" mode="aspectFit" />
				<text class="foot__t">我们尊重并保护您的隐私安全</text>
			</view>
		</view>
	</view>
</template>

<script>
	export default {
		data() {
			return {
				menus: [
					{ label: '隐私政策', desc: '了解我们如何保护您的隐私', icon: '/static/icons/icon-lock.png', url: '/pages-sub/user-sub/agreement/privacy' },
					{ label: '用户协议', desc: '服务条款与使用规范', icon: '/static/icons/icon-doc.png', url: '/pages-sub/user-sub/agreement/user-terms' }
				]
			}
		},
		methods: {
			go(url) {
				uni.navigateTo({ url })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
