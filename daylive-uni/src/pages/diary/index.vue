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
						<text class="cal__title">{{ year }} 年 {{ month }} 月</text>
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
							<text v-if="cell.day" class="cal__day" :class="{ 'cal__day--today': cell.isToday }">{{ cell.day }}</text>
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
				<EmptyState v-if="!groups.length" title="还没有日记记录" desc="和 AI 小暖聊上几句，日记会自动生成"
					action-text="去聊聊" @action="goChat" />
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

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

	export default {
		components: { NavBar, DiaryCard, EmptyState },
		data() {
			const now = new Date()
			return {
				mode: 'calendar',
				weeks: ['日', '一', '二', '三', '四', '五', '六'],
				year: now.getFullYear(),
				month: now.getMonth() + 1,
				selected: now.getDate(),
				keyword: '',
				moods: MOODS,
				// 日记数据待后端 GET /api/diaries 上线后填充，字段：id/day/time/title/summary/moodId/tags/image
				diaries: []
			}
		},
		computed: {
			/** 今天所在的年月日，用于高亮与默认选中 */
			todayParts() {
				const d = new Date()
				return { year: d.getFullYear(), month: d.getMonth() + 1, day: d.getDate() }
			},
			/** 当月天数 */
			days() {
				return new Date(this.year, this.month, 0).getDate()
			},
			/** 当月 1 号是周几（0 = 周日），用于补齐首行空格 */
			firstWeekday() {
				return new Date(this.year, this.month - 1, 1).getDay()
			},
			/** 日 → 心情色点，由日记数据推导（当前无数据则为空） */
			marks() {
				const map = {}
				this.diaries.forEach((d) => {
					if (d.moodId) map[d.day] = d.moodId
				})
				return map
			},
			cells() {
				const total = Math.ceil((this.days + this.firstWeekday) / 7) * 7
				const out = []
				const isThisMonth = this.year === this.todayParts.year && this.month === this.todayParts.month
				for (let i = 0; i < total; i++) {
					const day = i - this.firstWeekday + 1
					const valid = day >= 1 && day <= this.days
					out.push({
						day: valid ? day : 0,
						mood: valid ? this.marks[day] : null,
						isToday: valid && isThisMonth && day === this.todayParts.day
					})
				}
				return out
			},
			/** 关键词过滤（后端未提供搜索接口前先做本地过滤） */
			filtered() {
				const k = this.keyword.trim()
				if (!k) return this.diaries
				return this.diaries.filter(
					(d) =>
						(d.title || '').indexOf(k) > -1 ||
						(d.summary || '').indexOf(k) > -1 ||
						(d.tags || []).some((t) => t.indexOf(k) > -1)
				)
			},
			selectedLabel() {
				const weekday = WEEK[new Date(this.year, this.month - 1, this.selected || 1).getDay()]
				const first = this.selectedList[0]
				const mood = first && MOOD_MAP[first.moodId] ? ` · ${MOOD_MAP[first.moodId].name}` : ''
				return `${this.month}月${this.selected}日 ${weekday}${mood}`
			},
			selectedList() {
				return this.filtered.filter((d) => d.day === this.selected)
			},
			groups() {
				const sorted = this.filtered.slice().sort((a, b) => b.day - a.day)
				const map = {}
				const out = []
				sorted.forEach((d) => {
					if (!map[d.day]) {
						const mood = MOOD_MAP[d.moodId]
						map[d.day] = {
							date: `${this.month}月${d.day}日 ${WEEK[new Date(this.year, this.month - 1, d.day).getDay()]}`,
							summaryMood: mood ? `${mood.emoji} ${mood.name}` : '',
							items: []
						}
						out.push(map[d.day])
					}
					map[d.day].items.push(d)
				})
				return out
			}
		},
		methods: {
			moodColor(id) {
				return MOOD_MAP[id] ? MOOD_MAP[id].color : 'transparent'
			},
			/** 翻月：不允许翻到未来月份 */
			shiftMonth(step) {
				let y = this.year
				let m = this.month + step
				if (m < 1) {
					m = 12
					y -= 1
				} else if (m > 12) {
					m = 1
					y += 1
				}
				const t = this.todayParts
				if (y > t.year || (y === t.year && m > t.month)) {
					return uni.showToast({ title: '暂未开放未来月份', icon: 'none' })
				}
				this.year = y
				this.month = m
				this.selected = y === t.year && m === t.month ? t.day : 1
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
				this.keyword = (e.detail.value || '').trim()
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
