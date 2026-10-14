<template>
	<!-- 编辑日记：可修改标题/日期/天气/心情/事件标签/正文/配图，底部支持 AI 重新生成与保存 -->
	<view class="dl-page edit">
		<view class="dl-pad">
			<!-- 顶部浅黄提示条 -->
			<view class="tip rise">
				<image class="tip__icon" src="/static/icons/icon-quote.png" mode="aspectFit" />
				<text class="tip__t">编辑会影响 AI 已提取的记忆与事件，保存后同步更新</text>
			</view>

			<!-- 标题 -->
			<view class="field dl-card rise rise-1">
				<input class="field__input" v-model="title" placeholder="给今天起个标题" placeholder-class="ph" />
			</view>

			<!-- 日期 / 天气 -->
			<view class="dl-card rise rise-2">
				<picker mode="date" :value="date" @change="onDate">
					<view class="row">
						<text class="row__label">日期</text>
						<text class="row__value">{{ dateText }}</text>
						<image class="row__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					</view>
				</picker>
				<view class="dl-split"></view>
				<picker :range="weathers" :value="weatherIndex" @change="onWeather">
					<view class="row">
						<text class="row__label">天气</text>
						<text class="row__value">{{ weathers[weatherIndex] }}</text>
						<image class="row__chev" src="/static/icons/icon-chevron.png" mode="aspectFit" />
					</view>
				</picker>
			</view>

			<!-- 心情 -->
			<SectionHeader title="今天的心情" />
			<view class="moods rise">
				<view v-for="m in moods" :key="m.id" class="mchip" :class="{ 'mchip--on': m.id === moodId }"
					:style="m.id === moodId ? { background: m.bg, borderColor: m.color, color: m.color } : {}"
					@tap="moodId = m.id">
					<text class="mchip__emoji">{{ m.emoji }}</text>
					<text class="mchip__name">{{ m.name }}</text>
				</view>
			</view>

			<!-- 事件标签 -->
			<SectionHeader title="事件标签" />
			<view class="tags rise">
				<view v-for="t in eventTags" :key="t" class="dl-chip" :class="{ 'dl-chip--active': picked.includes(t) }"
					@tap="toggleTag(t)">
					<text>{{ t }}</text>
				</view>
			</view>

			<!-- 正文 -->
			<SectionHeader title="日记正文" />
			<view class="body dl-card rise">
				<textarea class="body__ta" v-model="content" placeholder="写下此刻的想法…" placeholder-class="ph"
					maxlength="1000" />
			</view>

			<!-- 配图 -->
			<SectionHeader title="配图" />
			<view class="imgs rise">
				<view v-for="(img, i) in images" :key="i" class="imgs__cell">
					<image class="imgs__img" :src="img" mode="aspectFill" />
				</view>
				<view class="imgs__cell imgs__add" @tap="onAdd">
					<image class="imgs__plus" src="/static/icons/icon-plus.png" mode="aspectFit" />
				</view>
			</view>
		</view>

		<!-- 底部固定栏 -->
		<view class="efoot">
			<view class="dl-btn dl-btn--ghost efoot__regen" @tap="onRegen">
				<image class="efoot__icon" src="/static/icons/icon-reset.png" mode="aspectFit" />
				<text>AI 重新生成</text>
			</view>
			<view class="dl-btn dl-btn--primary efoot__save" @tap="onSave">
				<text>保存</text>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import { MOODS, EVENT_TAGS, WEATHERS } from '@/config/constants.js'

	export default {
		components: { SectionHeader },
		data() {
			return {
				diaryId: '',
				title: '和朋友一起吃饭',
				date: '2025-09-21',
				weathers: WEATHERS,
				weatherIndex: 0,
				moods: MOODS,
				moodId: 'happy',
				eventTags: EVENT_TAGS,
				picked: ['朋友', '美食'],
				content: '今天和大熊一起吃饭，聊了很多上学时候的事，那些回忆像糖一样甜。我们也聊到各自的计划，互相打气、互相鼓励，真诚的陪伴让我们的关系更紧密。希望以后还能有更多这样温暖的时光。',
				images: [
					'/static/images/diary-dinner.png',
					'/static/images/diary-work.png'
				]
			}
		},
		computed: {
			dateText() {
				const parts = this.date.split('-')
				if (parts.length !== 3) return this.date
				return `${parts[0]}年${Number(parts[1])}月${Number(parts[2])}日`
			}
		},
		onLoad(options) {
			this.diaryId = options && options.id ? options.id : ''
		},
		methods: {
			onDate(e) {
				this.date = e.detail.value
			},
			onWeather(e) {
				this.weatherIndex = Number(e.detail.value)
			},
			toggleTag(t) {
				const i = this.picked.indexOf(t)
				if (i > -1) this.picked.splice(i, 1)
				else this.picked.push(t)
			},
			onAdd() {
				uni.showToast({ title: '选择图片', icon: 'none' })
			},
			onRegen() {
				uni.showModal({
					title: 'AI 重新生成',
					content: '将根据对话重新生成日记正文，当前修改会被替换。',
					confirmText: '重新生成',
					confirmColor: '#E0B22E',
					success: (res) => {
						if (res.confirm) {
							uni.showToast({ title: '已重新生成，请确认后保存', icon: 'none' })
						}
					}
				})
			},
			onSave() {
				uni.showToast({ title: '已保存', icon: 'success' })
				setTimeout(() => uni.navigateBack(), 600)
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
