<template>
	<view class="empty">
		<CloudMascot :size="mascotSize" />
		<text class="empty__title">{{ title }}</text>
		<text v-if="desc" class="empty__desc">{{ desc }}</text>
		<view v-if="actionText" class="dl-btn dl-btn--primary empty__action" @tap="$emit('action')">
			<text>{{ actionText }}</text>
		</view>
	</view>
</template>

<script>
	import CloudMascot from '@/components/common/CloudMascot.vue'

	/**
	 * 统一空状态：无数据 / 无网络 / 搜索无结果，都用吉祥物 + 文案 + 可选动作
	 */
	export default {
		name: 'EmptyState',
		components: { CloudMascot },
		props: {
			title: { type: String, default: '这里还空着' },
			desc: { type: String, default: '' },
			actionText: { type: String, default: '' },
			mascotSize: { type: [Number, String], default: 240 }
		},
		emits: ['action']
	}
</script>
<style src="./EmptyState.scss" lang="scss" scoped></style>
