<template>
	<view class="dcard dl-card" @tap="$emit('tap')">
		<view class="dcard__top">
			<text class="dcard__date">{{ date }}</text>
			<view class="dcard__chev">
				<image class="dcard__chev-img" src="/static/icons/icon-chevron.png" mode="aspectFit" />
			</view>
		</view>
		<view class="dcard__row">
			<view class="dcard__body">
				<text class="dcard__title ellipsis">{{ title }}</text>
				<text v-if="summary" class="dcard__sum clamp2">{{ summary }}</text>
				<view class="dcard__meta">
					<MoodTag :mood-id="moodId" />
					<EventTag v-for="t in tags" :key="t" :text="t" />
				</view>
			</view>
			<image v-if="image" class="dcard__thumb" :src="image" mode="aspectFill" />
		</view>
	</view>
</template>

<script>
	import MoodTag from '@/components/diary/MoodTag.vue'
	import EventTag from '@/components/diary/EventTag.vue'

	/**
	 * 日记卡片：日期 → 标题 → 摘要 → 心情/事件标签（右侧可选配图）
	 * 首页「最近的日记」、日记时间轴、回收站共用
	 */
	export default {
		name: 'DiaryCard',
		components: { MoodTag, EventTag },
		props: {
			date: { type: String, default: '' },
			title: { type: String, default: '' },
			summary: { type: String, default: '' },
			moodId: { type: String, default: 'happy' },
			tags: { type: Array, default: () => [] },
			image: { type: String, default: '' }
		},
		emits: ['tap']
	}
</script>
<style src="./DiaryCard.scss" lang="scss" scoped></style>
