<template>
	<view class="dl-sec">
		<view class="dl-sec__left">
			<view class="dl-sec__tick"></view>
			<text class="dl-sec__title">{{ title }}</text>
		</view>
		<view v-if="more" class="dl-row" @tap="$emit('more')">
			<text class="dl-sec__more">{{ more }}</text>
			<image class="sec__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
		</view>
	</view>
</template>

<script>
	/**
	 * 区块标题：暖黄小方点 + 标题（+ 右侧「查看全部」）
	 */
	export default {
		name: 'SectionHeader',
		props: {
			title: { type: String, default: '' },
			more: { type: String, default: '' }
		},
		emits: ['more']
	}
</script>
<style src="./SectionHeader.scss" lang="scss" scoped></style>
