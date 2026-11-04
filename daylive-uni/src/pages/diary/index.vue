<template>
	<view class="dl-page dl-flex-page">
		<NavBar title="日记" />

		<scroll-view class="dl-scroll" scroll-y @scrolltolower="loadMore">
		<!-- 日历 / 时间线 切换 -->
		<view class="dl-pad dl-tab-page">
			<view class="seg">
				<view class="seg__item" :class="{ 'seg__item--on': mode === 'calendar' }" @tap="setMode('calendar')">
					<text class="seg__t">日历</text>
				</view>
				<view class="seg__item" :class="{ 'seg__item--on': mode === 'timeline' }" @tap="setMode('timeline')">
					<text class="seg__t">时间线</text>
				</view>
			</view>

			<!-- 生成日记：选中日期没有日记且不是未来日期 -->
			<view v-if="mode === 'calendar' && (canGenerate || gen.active || gen.status === 'failed')" class="gen dl-card rise">
				<view class="gen__head">
					<text class="gen__title">{{ month }}月{{ selected }}日</text>
					<text class="gen__state">{{ genText }}</text>
				</view>
				<progress v-if="gen.active" class="gen__bar" :percent="gen.progress" stroke-width="6"
					activeColor="#F7CE45" backgroundColor="#F6F0E1" border-radius="6" />
				<text v-if="gen.errorMessage" class="gen__err">{{ gen.errorMessage }}</text>
				<view v-if="!gen.active" class="gen__btn" @tap="startGenerate">
					<text class="gen__btn-t">{{ gen.status === 'failed' ? '重新生成' : '生成日记' }}</text>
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
				<DiaryCard v-for="d in selectedList" :key="d.id" :date="d.dateLabel" :title="d.title"
					:summary="d.summary" :mood-id="d.moodId" @tap="goDetail(d)" />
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
					<DiaryCard v-for="d in g.items" :key="d.id" :date="d.dateLabel" :title="d.title" :summary="d.summary"
						:mood-id="d.moodId" @tap="goDetail(d)" />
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
	import { MOODS, MOOD_MAP, moodIdOf } from '@/config/constants.js'
	import { useUserStore } from '@/store/modules/user'
	import { useDiaryStore } from '@/store/modules/diary'
	import * as diaryApi from '@/api/diary'

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
	const STATUS = { 0: '生成中', 2: '生成失败', 3: '需重算' }

	function pad(n) {
		return n < 10 ? '0' + n : '' + n
	}

	/** 后端 DiaryVO → 页面卡片模型 */
	function toModel(d) {
		const belong = String(d.belongDate || '')
		const day = parseInt(belong.slice(8, 10), 10)
		const dt = new Date(`${belong}T00:00:00`)
		const statusText = STATUS[d.status] || ''
		const thisYear = new Date().getFullYear()
		const head = dt.getFullYear() === thisYear ? '' : `${dt.getFullYear()}年`
		return {
			id: d.id,
			belongDate: belong,
			day,
			dateLabel: `${head}${dt.getMonth() + 1}月${dt.getDate()}日 ${WEEK[dt.getDay()]}`,
			title: d.title || '未命名日记',
			moodId: moodIdOf(d.mood),
			// eventCount 后端恒为 0（事件表未建），不参与展示
			summary: statusText || `${d.wordCount || 0} 字`
		}
	}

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
				diaries: [],
				// 日历标记：来自 GET /api/diaries/calendar，与列表分页无关
				calendarMarks: {},
				loading: false,
				pageNum: 1,
				total: 0,
				gen: { active: false, status: '', progress: 0, errorMessage: '' }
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
			/** 日 → 心情，来自日历接口（不受列表分页影响） */
			marks() {
				return this.calendarMarks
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
			selectedLabel() {
				const weekday = WEEK[new Date(this.year, this.month - 1, this.selected || 1).getDay()]
				const first = this.selectedList[0]
				const mood = first && MOOD_MAP[first.moodId] ? ` · ${MOOD_MAP[first.moodId].name}` : ''
				return `${this.month}月${this.selected}日 ${weekday}${mood}`
			},
			selectedList() {
				return this.diaries.filter((d) => d.day === this.selected)
			},
			/** 选中日期（YYYY-MM-DD） */
			selectedDate() {
				return `${this.year}-${pad(this.month)}-${pad(this.selected || 1)}`
			},
			todayStr() {
				const t = this.todayParts
				return `${t.year}-${pad(t.month)}-${pad(t.day)}`
			},
			/** 可生成：选中日期不晚于今天、当天还没有日记、且没有任务在跑 */
			canGenerate() {
				return !this.gen.active && this.selectedList.length === 0 && this.selectedDate <= this.todayStr
			},
			genText() {
				if (this.gen.active) {
					const map = { pending: '排队中', processing: '生成中', success: '已完成' }
					return map[this.gen.status] || '处理中'
				}
				if (this.gen.status === 'failed') return '生成失败'
				return '还没有日记'
			},
			groups() {
				const sorted = this.diaries.slice().sort((a, b) => b.belongDate.localeCompare(a.belongDate))
				const map = {}
				const out = []
				sorted.forEach((d) => {
					if (!map[d.day]) {
						const mood = MOOD_MAP[d.moodId]
						map[d.day] = {
							date: d.dateLabel,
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
		onShow() {
			this.loadDiaries(true)
			this.loadCalendar()
			this.resumeTask()
		},
		onUnload() {
			// 离开页面只停止轮询，后端任务继续；下次进入可用保存的 taskId 续查
			useDiaryStore().cancelWatch()
		},
		methods: {
			moodColor(id) {
				return MOOD_MAP[id] ? MOOD_MAP[id].color : '#DDD'
			},
			/** 拉取当月日记：默认 pageSize=20，滚动到底继续加载 */
			async loadDiaries(reset) {
				if (!useUserStore().isLogin) return
				if (reset) {
					this.pageNum = 1
				}
				this.loading = true
				try {
					// 不要带 undefined 进 query；日历视图限定当月，时间线拉全部
					const params = { pageNum: this.pageNum, pageSize: 20 }
					if (this.keyword) params.keyword = this.keyword
					if (this.mode === 'calendar') {
						params.startDate = `${this.year}-${pad(this.month)}-01`
						params.endDate = `${this.year}-${pad(this.month)}-${pad(this.days)}`
					}
					const data = await diaryApi.getList(params)
					const list = ((data && data.list) || []).map(toModel)
					this.total = (data && data.total) || 0
					if (reset) {
						this.diaries = list
					} else {
						const ids = {}
						this.diaries.forEach((d) => {
							ids[d.id] = true
						})
						list.forEach((d) => {
							if (!ids[d.id]) this.diaries.push(d)
						})
					}
				} catch (e) {
					if (reset) {
						this.diaries = []
						this.total = 0
					}
				} finally {
					this.loading = false
				}
			},
			/** 日历标记：GET /api/diaries/calendar?yearMonth=YYYY-MM（每天一条 hasDiary + mood） */
			async loadCalendar() {
				if (!useUserStore().isLogin) return
				try {
					const data = await diaryApi.getCalendar({ yearMonth: `${this.year}-${pad(this.month)}` })
					const map = {}
					const days = (data && data.days) || []
					days.forEach((d) => {
						if (!d || !d.hasDiary) return
						const day = parseInt(String(d.date || '').slice(8, 10), 10)
						if (day) map[day] = moodIdOf(d.mood)
					})
					this.calendarMarks = map
				} catch (e) {
					/* 拉取失败保留上一次的标记，避免日历突然清空 */
				}
			},
			/** 切换视图：日历只看当月，时间线看全部日记 */
			setMode(m) {
				if (this.mode === m) return
				this.mode = m
				this.diaries = []
				this.total = 0
				if (m === 'calendar') {
					this.loadCalendar()
				}
				this.loadDiaries(true)
			},
			/** 滚动到底加载下一页（后端 pageSize 上限 100，这里按 20 分页） */
			loadMore() {
				if (this.loading || this.diaries.length >= this.total) return
				this.pageNum += 1
				this.loadDiaries(false)
			},
			/** 提交生成任务并开始轮询 */
			async startGenerate() {
				if (this.gen.active) return
				const date = this.selectedDate
				const store = useDiaryStore()
				this.gen = { active: true, status: 'pending', progress: 0, errorMessage: '' }
				try {
					const res = await store.startGenerate(date)
					if (res && res.diaryId) {
						this.gen.active = false
						return this.goDetail({ id: res.diaryId })
					}
					if (!res || !res.taskId) throw new Error('任务提交失败')
					this.runWatch(res.taskId, date)
				} catch (e) {
					this.gen = { active: false, status: 'failed', progress: 0, errorMessage: (e && e.message) || '提交失败' }
				}
			},
			async runWatch(taskId, date) {
				const store = useDiaryStore()
				const st = await store.watchTask(taskId, (s) => {
					this.gen.status = s.status || ''
					this.gen.progress = s.progress || 0
					this.gen.errorMessage = s.errorMessage || ''
				})
				this.gen.active = false
				if (st.status === 'success') {
					store.clearSavedTask(date)
					await this.loadDiaries(true)
					this.loadCalendar()
					uni.showToast({ title: '日记已生成', icon: 'success' })
					const id = st.diaryId || (this.diaries.find((d) => d.belongDate === date) || {}).id
					if (id) this.goDetail({ id })
				} else if (st.status === 'failed') {
					this.gen.status = 'failed'
					this.gen.errorMessage = st.errorMessage || '生成失败，请稍后重试'
				} else {
					this.gen.status = ''
				}
			},
			/** 重新进入页面时续查上次的任务 */
			resumeTask() {
				const date = this.selectedDate
				const taskId = useDiaryStore().savedTaskId(date)
				if (!taskId || this.gen.active) return
				this.gen = { active: true, status: 'pending', progress: 0, errorMessage: '' }
				this.runWatch(taskId, date)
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
				this.gen = { active: false, status: '', progress: 0, errorMessage: '' }
				this.calendarMarks = {}
				this.loadDiaries(true)
				this.loadCalendar()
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
			/** 关键词交给服务端过滤 */
			onSearch(e) {
				this.keyword = (e.detail.value || '').trim()
				this.selected = 1
				this.loadDiaries(true)
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
