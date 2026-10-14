<template>
	<view class="dl-tag etag">{{ text }}</view>
</template>

<script>
	/**
	 * 事件标签：日记自动提取的话题（朋友 / 美食 / 工作 …）
	 */
	export default {
		name: 'EventTag',
		props: {
			text: { type: String, default: '' }
		}
	}
</script>
<style src="./EventTag.scss" lang="scss" scoped></style>
