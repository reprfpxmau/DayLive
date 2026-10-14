<template>
	<view class="mtag" :class="[`mtag--${size}`]" :style="{ background: mood.bg, color: mood.color }">
		<text class="mtag__emoji">{{ mood.emoji }}</text>
		<text v-if="!iconOnly" class="mtag__name">{{ mood.name }}</text>
	</view>
</template>

<script>
	import { MOOD_MAP } from '@/config/constants.js'

	/**
	 * 心情标签：表情 + 名称，颜色取自心情色板（开心/平静/疲惫/焦虑/难过）
	 */
	export default {
		name: 'MoodTag',
		props: {
			moodId: { type: String, default: 'happy' },
			size: { type: String, default: 'sm' }, // sm | md
			iconOnly: { type: Boolean, default: false }
		},
		computed: {
			mood() {
				return MOOD_MAP[this.moodId] || MOOD_MAP.happy
			}
		}
	}
</script>
<style src="./MoodTag.scss" lang="scss" scoped></style>
