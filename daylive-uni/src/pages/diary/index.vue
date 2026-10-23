<template>
	<view class="dl-page dl-flex-page">
		<NavBar title="日记" />

		<scroll-view class="dl-scroll" scroll-y>
		<!-- 日历 / 时间线 切换 -->
		<view class="dl-pad dl-tab-page">
			<view class="seg">
				<view class="seg__item" :class="{ 'seg__item--on': mode === 'calendar' }" @tap="mode = 'calendar'">
					<text class="seg__t">日历</text>
				</view>
				<view class="seg__item" :class="{ 'seg__item--on': mode === 'timeline' }" @tap="mode = 'timeline'">
					<text class="seg__t">时间线</text>
				</view>
			</view>

			<!-- 日历视图 -->
			<template v-if="mode === 'calendar'">
				<view class="cal dl-card rise">
					<view class="cal__head">
						<view class="cal__nav" @tap="shiftMonth(-1)">
							<view class="cal__arrow cal__arrow--l"></view>
						</view>
						<text class="cal__title">2025 年 9 月</text>
						<view class="cal__nav" @tap="shiftMonth(1)">
							<view class="cal__arrow cal__arrow--r"></view>
						</view>
					</view>
					<view class="cal__week">
						<text v-for="w in weeks" :key="w" class="cal__week-t">{{ w }}</text>
					</view>
					<view class="cal__grid">
						<view v-for="(cell, i) in cells" :key="i" class="cal__cell"
							:class="{ 'cal__cell--dim': !cell.day, 'cal__cell--on': cell.day === selected }"
							@tap="cell.day && pick(cell.day)">
							<text v-if="cell.day" class="cal__day">{{ cell.day }}</text>
							<view v-if="cell.mood" class="cal__mark" :style="{ background: moodColor(cell.mood) }"></view>
						</view>
					</view>
					<view class="cal__legend">
						<view v-for="m in moods" :key="m.id" class="cal__legend-item">
							<view class="cal__legend-dot" :style="{ background: m.color }"></view>
							<text class="cal__legend-t">{{ m.name }}</text>
						</view>
					</view>
				</view>

				<view class="daylabel">
					<text class="daylabel__t">{{ selectedLabel }}</text>
					<text class="daylabel__n">{{ selectedList.length }} 篇记录</text>
				</view>
				<DiaryCard v-for="d in selectedList" :key="d.id" :date="d.time" :title="d.title"
					:summary="d.summary" :mood-id="d.moodId" :tags="d.tags" :image="d.image" @tap="goDetail(d)" />
				<EmptyState v-if="!selectedList.length" title="这一天还没有日记" desc="和 AI 小暖聊上几句，就能自动生成一篇"
					action-text="去聊聊" @action="goChat" />
			</template>

			<!-- 时间线视图 -->
			<template v-else>
				<view class="search rise">
					<image class="search__icon" src="/static/icons/icon-search.png" mode="aspectFit" />
					<input class="search__input" placeholder="搜索标题、内容或话题" placeholder-class="search__ph"
						confirm-type="search" @confirm="onSearch" />
				</view>
				<view v-for="(g, gi) in groups" :key="g.date" class="tl">
					<view class="tl__head rise" :class="`rise-${gi % 5}`">
						<text class="tl__date">{{ g.date }}</text>
						<text class="tl__mood">{{ g.summaryMood }}</text>
					</view>
					<DiaryCard v-for="d in g.items" :key="d.id" :date="d.time" :title="d.title" :summary="d.summary"
						:mood-id="d.moodId" :tags="d.tags" :image="d.image" @tap="goDetail(d)" />
				</view>
			</template>
		</view>
		</scroll-view>
	</view>
</template>

<script>
	import NavBar from '@/components/common/NavBar.vue'
	import DiaryCard from '@/components/diary/DiaryCard.vue'
	import EmptyState from '@/components/common/EmptyState.vue'
	import { MOODS, MOOD_MAP } from '@/config/constants.js'

	export default {
		components: { NavBar, DiaryCard, EmptyState },
		data() {
			return {
				mode: 'calendar',
				weeks: ['日', '一', '二', '三', '四', '五', '六'],
				year: 2025,
				month: 9,
				days: 30,
				firstWeekday: 1,
				today: 21,
				selected: 19,
				moods: MOODS,
				marks: { 2: 'happy', 5: 'calm', 9: 'tired', 12: 'calm', 16: 'calm', 17: 'anxious', 19: 'happy', 21: 'happy' },
				diaries: [
					{
						id: 4, day: 19, time: '09:40', date: '9月19日 周五',
						title: '和朋友一起吃饭', moodId: 'happy', tags: ['朋友', '美食'],
						summary: '今天和大熊一起吃饭，聊了很多上学时候的事，回忆像糖一样甜，回家路上风都是暖的。',
						image: '/static/images/diary-dinner.png'
					},
					{
						id: 3, day: 17, time: '21:05', date: '9月17日 周三',
						title: '工作有些小压力', moodId: 'anxious', tags: ['工作'],
						summary: '项目排期被压缩了，有点喘不过气。把待办拆成小步之后，心里稍微踏实了一些。',
						image: '/static/images/diary-work.png'
					},
					{
						id: 2, day: 16, time: '20:12', date: '9月16日 周二',
						title: '看了一部电影（《身边的奥斯陆》）', moodId: 'calm', tags: ['电影'],
						summary: '画面像散文诗，看完很安静，也想出去走一走。记下了两句喜欢的台词。',
						image: '/static/images/diary-movie.png'
					},
					{
						id: 1, day: 12, time: '19:26', date: '9月12日 周五',
						title: '旅行计划', moodId: 'calm', tags: ['旅行'],
						summary: '把国庆的行程排了个大概，想去海边住两晚，只看日出和晚霞。',
						image: '/static/images/diary-trip.png'
					}
				]
			}
		},
		computed: {
			cells() {
				const total = Math.ceil((this.days + this.firstWeekday) / 7) * 7
				const out = []
				for (let i = 0; i < total; i++) {
					const day = i - this.firstWeekday + 1
					const valid = day >= 1 && day <= this.days
					out.push({ day: valid ? day : 0, mood: valid ? this.marks[day] : null })
				}
				return out
			},
			selectedLabel() {
				const d = this.diaries.find((x) => x.day === this.selected)
				return d ? `${d.date} · ${MOOD_MAP[d.moodId].name}` : `9月${this.selected}日`
			},
			selectedList() {
				return this.diaries.filter((d) => d.day === this.selected)
			},
			groups() {
				return this.diaries.map((d) => ({
					date: d.date,
					summaryMood: MOOD_MAP[d.moodId].emoji + ' ' + MOOD_MAP[d.moodId].name,
					items: [d]
				}))
			}
		},
		methods: {
			moodColor(id) {
				return MOOD_MAP[id] ? MOOD_MAP[id].color : 'transparent'
			},
			shiftMonth(step) {
				uni.showToast({ title: step < 0 ? '已经是第一个月了' : '暂未开放未来月份', icon: 'none' })
			},
			pick(day) {
				this.selected = day
			},
			goDetail(d) {
				uni.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${d.id}` })
			},
			goChat() {
				uni.switchTab({ url: '/pages/chat/index' })
			},
			onSearch(e) {
				uni.showToast({ title: e.detail.value ? `搜索：${e.detail.value}` : '输入关键词试试', icon: 'none' })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
