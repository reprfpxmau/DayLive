<template>
	<view class="nav">
		<!-- 固定导航条 -->
		<view class="nav__fixed" :style="{ background: bg }">
			<view :style="{ height: statusBarHeight + 'px' }"></view>
			<view class="nav__bar" :style="{ height: barHeight + 'px' }">
				<view class="nav__main" :class="{ 'nav__main--left': align === 'left', 'nav__main--center': align === 'center' }">
					<slot>
						<text class="nav__title" :style="{ color: color }">{{ title }}</text>
					</slot>
				</view>
				<view class="nav__right"><slot name="right"></slot></view>
				<view :style="{ width: capsuleWidth + 'px' }"></view>
			</view>
		</view>
		<!-- 占位，避免内容被固定在顶部的导航遮挡 -->
		<view :style="{ height: (statusBarHeight + barHeight) + 'px' }"></view>
	</view>
</template>

<script>
	/**
	 * 统一导航栏：4 个 tabBar 页面用自定义导航（navigationStyle: custom），
	 * 自动避让状态栏与微信胶囊；标题居中，也可通过默认插槽放左侧自定义内容（如首页问候语）。
	 */
	export default {
		name: 'NavBar',
		props: {
			title: { type: String, default: '' },
			align: { type: String, default: 'center' }, // center | left
			bg: { type: String, default: 'transparent' },
			color: { type: String, default: 'var(--ink)' }
		},
		data() {
			return { statusBarHeight: 20, barHeight: 44, capsuleWidth: 0 }
		},
		created() {
			const info = uni.getSystemInfoSync()
			this.statusBarHeight = info.statusBarHeight || 20
			try {
				const rect = uni.getMenuButtonBoundingClientRect()
				if (rect && rect.top) {
					this.barHeight = (rect.top - this.statusBarHeight) * 2 + rect.height
					this.capsuleWidth = info.windowWidth - rect.left + 8
				} else {
					this.barHeight = 44
				}
			} catch (e) {
				this.barHeight = 44
			}
		}
	}
</script>
<style src="./NavBar.scss" lang="scss" scoped></style>
