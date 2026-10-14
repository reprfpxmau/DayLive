<template>
	<view class="mascot" :style="{ width: size + 'rpx', height: size + 'rpx' }">
		<view class="mascot__halo"></view>
		<image class="mascot__img" src="/static/images/mascot.png" mode="aspectFit" />
	</view>
</template>

<script>
	/**
	 * 品牌吉祥物「AI 小暖」（云朵 + 太阳 + 手帐本）
	 * 空状态、启动页、头像位统一使用它，保证品牌一致性
	 */
	export default {
		name: 'CloudMascot',
		props: {
			size: { type: [Number, String], default: 200 }
		}
	}
</script>
<style src="./CloudMascot.scss" lang="scss" scoped></style>
