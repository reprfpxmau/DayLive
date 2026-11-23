<template>
	<view class="dl-page chat-page">
		<NavBar align="left">
			<view class="who">
				<view class="who__ava">
					<image class="who__ava-img" src="/static/images/mascot-sm.png" mode="aspectFit" />
				</view>
				<view class="who__txt">
					<text class="who__name">AI 小暖</text>
					<view class="who__state">
						<view class="who__dot"></view>
						<text class="who__online">在线 · 正在陪你记录今天</text>
					</view>
				</view>
			</view>
		</NavBar>

		<!-- 日期入口：日历选择，有对话的日期可直接跳转 -->
		<view class="daybar">
			<view class="daybar__side" @tap="openCalendar">
				<image class="daybar__cal" src="/static/icons/icon-calendar.png" mode="aspectFit" />
				<text class="daybar__side-t">日历</text>
			</view>
			<view class="daybar__now">
				<text class="daybar__now-t">{{ viewLabel }}</text>
			</view>
			<view v-if="!readOnly" class="daybar__side daybar__side--right" @tap="resetContext">
				<image class="daybar__reset" src="/static/icons/icon-reset.png" mode="aspectFit" />
				<text class="daybar__side-t">清空</text>
			</view>
		</view>

		<!-- 当前查看日期的日记状态：可直接生成 / 重新生成 -->
		<view class="diarybar" :class="{ 'diarybar--done': activeDiary.hasDiary && activeDiary.status === 1 }">
			<image class="diarybar__icon" src="/static/icons/icon-doc.png" mode="aspectFit" />
			<text class="diarybar__t">{{ diaryText }}</text>
			<view class="dl-fill"></view>
			<text v-if="canViewDiary" class="diarybar__link" @tap="openDiaryDetail">查看</text>
			<view class="diarybar__btn" :class="{ 'diarybar__btn--muted': diaryAction === '生成中' }" @tap="onDiaryAction">
				<text class="diarybar__a">{{ diaryAction }}</text>
			</view>
		</view>

		<view v-if="!messages.length" class="guide dl-tab-page">
			<CloudMascot :size="280" />
			<text class="guide__title rise">今天想聊些什么呢？</text>
			<text class="guide__desc rise rise-1">你可以随便聊聊，我会帮你提取成日记哦～</text>
			<view class="guide__chips rise rise-2">
				<view v-for="g in guides" :key="g" class="guide__chip" @tap="onSend(g)">
					<text class="guide__chip-t">{{ g }}</text>
				</view>
			</view>
		</view>

		<!-- 消息时间线 -->
		<scroll-view v-else class="stream" scroll-y :scroll-into-view="anchor" scroll-with-animation>
			<view class="stream__inner">
				<view class="stream__day">
					<text class="stream__day-t">{{ readOnly ? viewLabel : '今天' }}</text>
				</view>
				<view v-for="m in messages" :key="m.id" @longpress="onMessageLongPress(m)">
					<ChatMessage :role="m.role" :content="m.content" :time="m.time" :streaming="m.streaming"
						:excluded="m.excluded" :interrupted="m.interrupted" />
				</view>

				<!-- 快捷回复 -->
				<view v-if="showQuick" class="quick-reply">
					<view v-for="q in quickReplies" :key="q" class="quick-reply__item" @tap="onSend(q)">
						<text class="quick-reply__t">{{ q }}</text>
					</view>
				</view>

				<!-- AIGC 合规提示 -->
				<view v-if="showQuick" class="aigc-note">
					<text class="aigc-note__t">内容由 AI 生成，仅供记录参考，可在长按消息后选择「不进日记」</text>
				</view>
				<view id="bottom" class="stream__bottom"></view>
			</view>
		</scroll-view>

		<ChatInput v-if="!readOnly" :value="draft" :disabled="typing" :typing="typing" placeholder="和我聊聊吧…"
			@input="draft = $event" @send="onSend" @voice="onVoice" @image="onImage" @stop="stopStream" />
		<!-- 历史日期：只读，不提供输入 -->
		<view v-else class="readonlybar">
			<text class="readonlybar__t">正在查看 {{ viewLabel }} 的对话（只读）</text>
			<view class="readonlybar__btn" @tap="backToToday">
				<text class="readonlybar__btn-t">回到今天</text>
			</view>
		</view>

		<!-- 日历：标出有对话的日期，点击跳转当天对话 -->
		<view v-if="showCal" class="calmask" @tap="showCal = false">
			<view class="calsheet" @tap.stop>
				<view class="calsheet__head">
					<view class="calsheet__nav" @tap="shiftCal(-1)">
						<view class="calsheet__arrow calsheet__arrow--l"></view>
					</view>
					<text class="calsheet__title">{{ calYear }} 年 {{ calMonth }} 月</text>
					<view class="calsheet__nav" @tap="shiftCal(1)">
						<view class="calsheet__arrow calsheet__arrow--r"></view>
					</view>
				</view>
				<view class="calsheet__week">
					<text v-for="w in calWeeks" :key="w" class="calsheet__week-t">{{ w }}</text>
				</view>
				<view class="calsheet__grid">
					<view v-for="(cell, i) in calCells" :key="i" class="calsheet__cell"
						:class="{ 'calsheet__cell--dim': !cell.day, 'calsheet__cell--empty': cell.day && !cell.hasChat && !cell.isToday, 'calsheet__cell--today': cell.isToday && !cell.isView, 'calsheet__cell--on': cell.isView }"
						@tap="pickCalCell(cell)">
						<text v-if="cell.day" class="calsheet__day">{{ cell.day }}</text>
						<view v-if="cell.hasChat" class="calsheet__dot"></view>
					</view>
				</view>
				<view class="calsheet__legend">
					<view class="calsheet__legend-dot"></view>
					<text class="calsheet__legend-t">有对话的日期，点击可回看</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import NavBar from '@/components/common/NavBar.vue'
	import CloudMascot from '@/components/common/CloudMascot.vue'
	import ChatMessage from '@/components/chat/ChatMessage.vue'
	import ChatInput from '@/components/chat/ChatInput.vue'
	import { GUIDE_QUESTIONS } from '@/config/constants.js'
	import * as chatApi from '@/api/chat'
	import * as diaryApi from '@/api/diary'
	import { createDeltaAccumulator } from '@/utils/ai'
	import { useUserStore } from '@/store/modules/user'
	import { useDiaryStore } from '@/store/modules/diary'

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
	const WEEK_SHORT = ['日', '一', '二', '三', '四', '五', '六']

	/** YYYY-MM-DD → M月D日 周X */
	function prettyDate(date) {
		if (!date) return ''
		const d = new Date(`${date}T00:00:00`)
		return `${d.getMonth() + 1}月${d.getDate()}日 ${WEEK[d.getDay()]}`
	}

	function pad(n) {
		return n < 10 ? '0' + n : '' + n
	}

	export default {
		components: { NavBar, CloudMascot, ChatMessage, ChatInput },
		data() {
			const now = new Date()
			return {
				draft: '',
				typing: false,
				anchor: 'bottom',
				seq: 0,
				guides: GUIDE_QUESTIONS,
				quickReplies: ['聊聊工作上的事', '说说今天的情绪', '分享今天的开心事'],
				task: null,
				belongDate: '',
				viewDate: '', // 非空表示正在只读查看某天的历史对话
				messageCount: 0,
				todayDiary: { hasDiary: false, status: 0, diaryId: null },
				// 历史日期的日记状态（/today/status 只覆盖今天，历史日期用列表反查）
				historyDiary: { hasDiary: false, status: 0, diaryId: null },
				messages: [],
				// 日历选择器
				showCal: false,
				calYear: now.getFullYear(),
				calMonth: now.getMonth() + 1,
				calWeeks: WEEK_SHORT,
				chatDays: {} // { 'YYYY-MM-DD': messageCount }
			}
		},
		computed: {
			todayLabel() {
				return this.belongDate ? `今天 · ${prettyDate(this.belongDate)}` : '今天'
			},
			/** 正在只读查看历史日期 */
			readOnly() {
				return !!this.viewDate
			},
			viewLabel() {
				return this.viewDate ? prettyDate(this.viewDate) : this.todayLabel
			},
			showQuick() {
				if (this.readOnly) return false
				const last = this.messages[this.messages.length - 1]
				return !!last && last.role === 'ai' && !last.streaming
			},
			todayStr() {
				const d = new Date()
				return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
			},
			/** 只读时的日期短语，如「11月2日」 */
			viewDateLabel() {
				if (!this.viewDate) return ''
				const d = new Date(`${this.viewDate}T00:00:00`)
				return `${d.getMonth() + 1}月${d.getDate()}日`
			},
			/** 当前状态条对应的日记对象：今天 / 正在回看的历史日期 */
			activeDiary() {
				return this.readOnly ? this.historyDiary : this.todayDiary
			},
			/** 日记状态文案（hasDiary=false 时 status 也为 0，必须分开判断） */
			diaryText() {
				const d = this.activeDiary
				const p = this.readOnly ? this.viewDateLabel : '今天'
				if (!d.hasDiary) return `${p}还没有日记`
				const map = {
					0: `${p}的日记生成中`,
					1: `${p}的日记已生成`,
					2: `${p}的日记生成失败`,
					3: `${p}的日记需要重算`
				}
				return map[d.status] || `${p}的日记`
			},
			diaryAction() {
				const d = this.activeDiary
				if (!d.hasDiary) return '生成'
				if (d.status === 0) return '生成中'
				return '重新生成'
			},
			canViewDiary() {
				const d = this.activeDiary
				// status=3 表示有新内容、建议重算，但旧版正文仍可查看
				return !!d.hasDiary && (d.status === 1 || d.status === 3) && !!d.diaryId
			},
			/** 日历格子：当月日期 + 是否今天 / 是否当前查看 / 是否有对话 */
			calCells() {
				const days = new Date(this.calYear, this.calMonth, 0).getDate()
				const first = new Date(this.calYear, this.calMonth - 1, 1).getDay()
				const total = Math.ceil((days + first) / 7) * 7
				const cur = this.viewDate || this.todayStr
				const out = []
				for (let i = 0; i < total; i++) {
					const day = i - first + 1
					const valid = day >= 1 && day <= days
					const date = `${this.calYear}-${pad(this.calMonth)}-${pad(day)}`
					out.push({
						day: valid ? day : 0,
						date: valid ? date : '',
						hasChat: valid && !!this.chatDays[date],
						isToday: valid && date === this.todayStr,
						isView: valid && date === cur
					})
				}
				return out
			}
		},
		onShow() {
			this.refresh()
		},
		onUnload() {
			// 离开页面时终止未完成的流，避免连接泄漏
			if (this.task && !this.task.isFinished()) this.task.abort()
			this.task = null
		},
		methods: {
			/** 进入页面 / 切回 tab 时：今日时间线 + 消息列表 + 当前日期的日记状态 */
			async refresh() {
				await this.loadToday()
				await this.loadMessages()
				this.refreshDiaryStatus()
			},
			/** 今日日记状态：是否已生成 / 生成中 / 失败 / 需重算 */
			async loadTodayDiaryStatus() {
				if (!useUserStore().isLogin) return
				try {
					const data = await diaryApi.getTodayStatus()
					if (data) this.todayDiary = data
				} catch (e) {
					/* 静默：状态条保持默认 */
				}
			},
			/** 历史日期的日记状态：/today/status 只覆盖今天，用当天列表反查 */
			async loadDiaryStatusFor(date) {
				if (!date) return
				try {
					const data = await diaryApi.getList({ startDate: date, endDate: date, pageNum: 1, pageSize: 1 })
					const d = (data && data.list && data.list[0]) || null
					this.historyDiary = d
						? { hasDiary: true, status: d.status, diaryId: d.id }
						: { hasDiary: false, status: 0, diaryId: null }
				} catch (e) {
					this.historyDiary = { hasDiary: false, status: 0, diaryId: null }
				}
			},
			/** 按当前查看的日期刷新状态：只读看历史日期，否则看今天 */
			refreshDiaryStatus() {
				if (this.readOnly) return this.loadDiaryStatusFor(this.viewDate)
				return this.loadTodayDiaryStatus()
			},
			/** 查看当前日期的日记详情 */
			openDiaryDetail() {
				const d = this.activeDiary
				if (!d.diaryId) return
				uni.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${d.diaryId}` })
			},
			/** 生成 / 重新生成当前查看日期的日记 */
			onDiaryAction() {
				const d = this.activeDiary
				const date = this.viewDate || this.belongDate
				if (!date) return uni.showToast({ title: '还没有可生成日记的日期', icon: 'none' })

				// 没有日记：走生成接口
				if (!d.hasDiary || !d.diaryId) return this.generateDiary(date)

				// 生成中：不能再操作
				if (d.status === 0) return uni.showToast({ title: '日记正在生成中，请稍候', icon: 'none' })

				// 已有日记（1/2/3）：走 regenerate，generate 会返回 40043
				uni.showModal({
					title: '重新生成日记',
					content: `会覆盖${this.readOnly ? this.viewDateLabel : '今天'}已有的日记内容，确定继续？`,
					confirmText: '继续',
					cancelText: '取消',
					confirmColor: '#E0B22E',
					success: (res) => {
						if (res.confirm) this.generateDiary(date, d.diaryId)
					}
				})
			},
			/** 今日时间线：拿服务端的归属日期与消息数 */
			async loadToday() {
				try {
					const data = await chatApi.getToday()
					if (!data) return
					this.belongDate = data.belongDate || this.belongDate
					this.messageCount = data.messageCount || 0
				} catch (e) {
					/* 未登录时静默，页面保持空状态 */
				}
			},
			/**
			 * 当天消息列表（GET /api/chat/messages）
			 * 文档按时间倒序返回，这里反转成聊天流顺序；接口未部署时静默保留本地消息
			 */
			async loadMessages(date) {
				if (!useUserStore().isLogin) return
				const target = date || this.viewDate || this.belongDate
				try {
					const data = await chatApi.getMessages({
						belongDate: target,
						pageNum: 1,
						pageSize: 20
					})
					const list = (data && data.list) || (Array.isArray(data) ? data : [])
					if (!list.length) return
					this.messages = list
						.filter((m) => m.role === 'user' || m.role === 'assistant')
						.slice()
						.reverse()
						.map((m) => ({
							id: m.id,
							msgId: m.msgId || m.id,
							role: m.role === 'assistant' ? 'ai' : 'user',
							content: m.content || m.asrText || '',
							time: m.createdAt ? String(m.createdAt).slice(11, 16) : '',
							streaming: m.generateStatus === 0,
							excluded: m.excludeFromDiary === 1
						}))
					this.touch()
					// 生成中的消息用详情接口补全（断流续传 / ASR 结果轮询）
					this.messages.filter((m) => m.streaming).forEach((m) => this.fetchDetail(m.msgId))
				} catch (e) {
					/* 拉取失败时保留当前页面已有消息，不清空 */
				}
			},
			/**
			 * 消息详情（GET /api/chat/messages/{msgId}）
			 * 用于断流续传：连接中断或页面重进时补齐 AI 内容
			 * @param {string} msgId 服务端返回的 msgId
			 * @param {boolean} [retry] 服务端可能尚未落库，允许重试一次
			 */
			async fetchDetail(msgId, retry) {
				if (!msgId) return
				try {
					const d = await chatApi.getMessage(msgId)
					if (!d) return
					const idx = this.messages.findIndex((m) => m.msgId === msgId)
					if (idx === -1) return
					this.messages[idx].content = d.content || d.asrText || this.messages[idx].content
					this.messages[idx].streaming = d.generateStatus === 0
					this.touch()
				} catch (e) {
					if (retry) setTimeout(() => this.fetchDetail(msgId, false), 1500)
				}
			},
			now() {
				const d = new Date()
				const p = (n) => (n < 10 ? '0' + n : '' + n)
				return `${p(d.getHours())}:${p(d.getMinutes())}`
			},
			/** 客户端消息 / 轮次 id：时间戳 + 随机串，满足后端非空校验 */
			uid() {
				return Date.now().toString(36) + Math.random().toString(36).slice(2, 10)
			},
			onSend(text) {
				if (this.readOnly) {
					return uni.showToast({ title: '历史对话只读，不能发送', icon: 'none' })
				}
				if (this.typing) return
				const content = String(text || '').trim()
				if (!content) return
				if (!useUserStore().isLogin) {
					return uni.navigateTo({ url: '/pages/login/index' })
				}
				this.typing = true
				this.seq += 1
				const msgId = this.uid()
				const turnId = this.uid()
				// msgId 必须挂在消息上，删除接口按它定位
				this.messages.push({ id: `u${this.seq}`, msgId, role: 'user', content, time: this.now(), belongDate: this.belongDate })
				this.draft = ''
				this.touch()
				this.streamReply(content, msgId, turnId)
			},
			/** 长按消息：不进/恢复日记、删除（生成中的消息后端会拒绝） */
			onMessageLongPress(m) {
				if (!m || !m.msgId) return
				if (m.streaming) {
					return uni.showToast({ title: '生成中，暂不能操作', icon: 'none' })
				}
				const items = [m.excluded ? '恢复写入日记' : '不写入日记', '删除这条消息']
				uni.showActionSheet({
					itemList: items,
					success: (res) => {
						const label = items[res.tapIndex]
						if (label === '删除这条消息') this.confirmDelete(m)
						else this.toggleDiaryInclusion(m)
					}
				})
			},
			/** 切换是否写入日记：消息都保留，只改变是否参与日记/摘要/记忆生成 */
			toggleDiaryInclusion(m) {
				const toExclude = !m.excluded
				uni.showModal({
					title: toExclude ? '不写入日记' : '恢复写入日记',
					content: toExclude
						? '这条消息会保留在对话里，但不会进入今天的日记、摘要与记忆。'
						: '这条消息将重新参与今天日记、摘要与记忆的生成。',
					confirmText: '确定',
					confirmColor: '#E0B22E',
					success: async (res) => {
						if (!res.confirm) return
						uni.showLoading({ title: '处理中', mask: true })
						try {
							const r = toExclude
								? await chatApi.excludeFromDiary(m.msgId)
								: await chatApi.includeInDiary(m.msgId)
							uni.hideLoading()
							if (r && r.ok === false) {
								return uni.showToast({ title: '操作失败，请稍后重试', icon: 'none' })
							}
							const idx = this.messages.findIndex((x) => x.msgId === m.msgId)
							if (idx > -1) this.messages[idx].excluded = toExclude
							this.touch()
							const need = r && r.diaryStatus === 3
							uni.showToast({
								title: need
									? toExclude
										? '已标记，日记将重新生成'
										: '已恢复，日记将重新生成'
									: toExclude
										? '已标记，不计入日记'
										: '已恢复写入日记',
								icon: 'none'
							})
						} catch (e) {
							uni.hideLoading()
							uni.showToast({ title: (e && e.message) || '操作失败，请稍后重试', icon: 'none' })
						}
					}
				})
			},
			confirmDelete(m) {
				uni.showModal({
					title: '删除消息',
					content: '删除后不可恢复，确定删除这条消息吗？',
					confirmText: '删除',
					confirmColor: '#D9534F',
					success: async (res) => {
						if (!res.confirm) return
						uni.showLoading({ title: '删除中', mask: true })
						try {
							const r = await chatApi.removeMessage(m.msgId)
							this.messages = this.messages.filter((x) => x.msgId !== m.msgId)
							this.messageCount = Math.max(0, this.messageCount - 1)
							this.touch()
							uni.hideLoading()
							if (r && r.needRegenerateDiary) {
								// 原消息参与过当天日记，需由用户决定是否立即重算
								uni.showModal({
									title: '日记需要重新生成',
									content: '这条消息原本已写入当天日记，删除后日记内容会不一致。要现在重新生成吗？',
									confirmText: '立即生成',
									cancelText: '稍后',
									confirmColor: '#E0B22E',
									success: (mr) => {
										if (mr.confirm) this.generateDiary(m.belongDate || this.belongDate)
									}
								})
							} else {
								uni.showToast({ title: '已删除', icon: 'none' })
							}
						} catch (e) {
							uni.hideLoading()
							uni.showToast({ title: (e && e.message) || '删除失败，请稍后重试', icon: 'none' })
						}
					}
				})
			},
			/** 真实 SSE：meta → 建 AI 占位；delta → 按 seq 拼增量；done → 收尾 */
			streamReply(content, msgId, turnId) {
				const acc = createDeltaAccumulator()
				// 必须通过数组下标改内容：闭包里直接改原始对象不会触发 Vue3 响应式
				let aiIndex = -1
				let doneReceived = false
				let aborted = false
				// 供「停止」按钮标记本次任务被用户中断
				this.activeAbort = () => {
					aborted = true
				}
				const myTask = chatApi.sendMessage(
					{ msgId, turnId, content, messageType: 'text' },
					{
						onMeta: (meta) => {
							if (meta.belongDate) this.belongDate = meta.belongDate
							aiIndex = this.messages.length
							this.messages.push({
								id: meta.msgId || msgId,
								msgId: meta.msgId || msgId,
								role: 'ai',
								content: '',
								time: this.now(),
								belongDate: meta.belongDate || this.belongDate,
								streaming: true
							})
							this.touch()
						},
						onDelta: (delta) => {
							acc.push(delta)
							if (aiIndex > -1) {
								this.messages[aiIndex].content = acc.content
								this.touch()
							}
						},
						onDone: () => {
							doneReceived = true
							this.typing = false
							if (aiIndex > -1) this.messages[aiIndex].streaming = false
							// 生成完成后回读一次，用服务端 id / 内容对齐本地消息
							this.refresh()
							this.touch()
						},
						onError: (err) => {
							if (aborted) return // 用户主动停止，不算失败
							this.typing = false
							if (aiIndex > -1) {
								if (this.messages[aiIndex].content) {
									this.messages[aiIndex].streaming = false
								} else {
									this.messages.splice(aiIndex, 1)
									aiIndex = -1
								}
							}
							this.touch()
							const retryable = err && err.data && err.data.retryable
							if (retryable) {
								uni.showModal({
									title: '回复失败',
									content: `${(err && err.message) || 'AI 服务暂不可用'}，可以重试一次。`,
									confirmText: '重试',
									cancelText: '取消',
									confirmColor: '#E0B22E',
									success: (r) => {
										if (r.confirm) this.streamReply(content, msgId, turnId)
									}
								})
							} else {
								uni.showToast({ title: (err && err.message) || 'AI 暂时无法回复', icon: 'none' })
							}
						},
						onFinish: () => {
							if (this.task !== myTask) return // 已被新任务接管
							this.typing = false
							this.task = null
							this.activeAbort = null
							if (aiIndex > -1 && this.messages[aiIndex]) {
								const m = this.messages[aiIndex]
								m.streaming = false
								if (aborted) {
									m.interrupted = true
								} else if (!doneReceived && m.msgId) {
									// 未收到 done（断流 / 超时）：用详情接口补回服务端已保存的内容
									this.fetchDetail(m.msgId, true)
								}
							}
						}
					}
				)
				this.task = myTask
			},
			/** 用户中途停止：保留已收到的内容并标记「已中断」 */
			stopStream() {
				if (this.activeAbort) this.activeAbort()
				if (this.task && !this.task.isFinished()) this.task.abort()
				this.task = null
				this.activeAbort = null
				this.typing = false
				const idx = this.messages.length - 1
				if (idx > -1 && this.messages[idx].role === 'ai') {
					this.messages[idx].streaming = false
					this.messages[idx].interrupted = true
				}
				this.touch()
			},
			/**
			 * 触发指定日期日记生成 / 重新生成并轮询，成功后跳详情
			 * @param {string} [date] YYYY-MM-DD，默认今天
			 * @param {number} [diaryId] 已有日记 id，传入则走重新生成
			 */
			async generateDiary(date, diaryId) {
				const d = date || this.belongDate
				if (!d) return uni.showToast({ title: '还没有可生成日记的日期', icon: 'none' })
				const diaryStore = useDiaryStore()
				try {
					const res = await diaryStore.startGenerate(d, diaryId)
					if (!res || (!res.taskId && !res.diaryId)) {
						return uni.showToast({ title: '任务提交失败', icon: 'none' })
					}
					// 没有任务说明后端直接返回了已有日记，直接看详情
					if (!res.taskId) {
						return uni.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${res.diaryId}` })
					}
					uni.showToast({ title: diaryId ? '正在重新生成日记…' : '正在生成日记…', icon: 'none' })
					this.refreshDiaryStatus()
					const st = await diaryStore.watchTask(res.taskId)
					this.refreshDiaryStatus()
					if (st.status === 'success') {
						diaryStore.clearSavedTask(d)
						if (st.diaryId) {
							uni.navigateTo({ url: `/pages-sub/diary-sub/diary-detail/index?id=${st.diaryId}` })
						} else {
							uni.showToast({ title: '日记已生成', icon: 'success' })
						}
					} else if (st.status !== 'cancelled') {
						uni.showModal({
							title: '生成失败',
							content: st.errorMessage || '请稍后重试',
							showCancel: false
						})
					}
				} catch (e) {
					uni.showToast({ title: (e && e.message) || '生成失败，请稍后重试', icon: 'none' })
				}
			},
			touch() {
				this.anchor = ''
				this.$nextTick(() => {
					this.anchor = 'bottom'
				})
			},
			resetContext() {
				uni.showModal({
					title: '清空上下文',
					content: '只清空 AI 的记忆上下文，已生成的日记会保留。要重新开始今天的对话吗？',
					confirmText: '重新开始',
					confirmColor: '#E0B22E',
					success: (res) => {
						if (!res.confirm) return
						if (this.task && !this.task.isFinished()) this.task.abort()
						this.task = null
						this.typing = false
						this.messages = []
						this.touch()
					}
				})
			},
			/** 打开日历选择器：定位到当前查看的日期所在月份 */
			openCalendar() {
				const base = this.viewDate || this.todayStr
				this.calYear = Number(base.slice(0, 4))
				this.calMonth = Number(base.slice(5, 7))
				this.showCal = true
				this.loadChatDays()
			},
			/** 有对话的日期：拉最近 100 条会话，按 belongDate 建标记 */
			async loadChatDays() {
				if (!useUserStore().isLogin) return
				try {
					const data = await chatApi.getSessions({ pageNum: 1, pageSize: 100 })
					const map = {}
					const list = (data && data.list) || []
					list.forEach((s) => {
						if (s && s.belongDate && (s.messageCount || 0) > 0) map[s.belongDate] = s.messageCount
					})
					this.chatDays = map
				} catch (e) {
					/* 拉取失败时保留上一次的标记 */
				}
			},
			/** 翻月：不允许翻到未来月份 */
			shiftCal(step) {
				let y = this.calYear
				let m = this.calMonth + step
				if (m < 1) {
					m = 12
					y -= 1
				} else if (m > 12) {
					m = 1
					y += 1
				}
				const now = new Date()
				if (y > now.getFullYear() || (y === now.getFullYear() && m > now.getMonth() + 1)) return
				this.calYear = y
				this.calMonth = m
			},
			/** 选中日历某天：今天退出只读，有对话的日期回看，其余给出提示 */
			pickCalCell(cell) {
				if (!cell || !cell.day) return
				if (!cell.hasChat && !cell.isToday) {
					return uni.showToast({ title: '这一天还没有对话', icon: 'none' })
				}
				this.showCal = false
				if (cell.isToday) {
					if (this.readOnly) this.backToToday()
					return
				}
				this.openHistory(cell.date)
			},
			/** 打开某天的历史对话（只读，不显示输入框） */
			async openHistory(date) {
				if (!date) return
				this.viewDate = date
				this.historyDiary = { hasDiary: false, status: 0, diaryId: null }
				this.messages = []
				this.touch()
				await this.loadMessages(date)
				this.refreshDiaryStatus()
				if (!this.messages.length) {
					uni.showToast({ title: '这一天还没有对话', icon: 'none' })
				}
			},
			/** 退出历史只读，回到今天 */
			backToToday() {
				this.viewDate = ''
				this.historyDiary = { hasDiary: false, status: 0, diaryId: null }
				this.messages = []
				this.touch()
				this.refresh()
			},
			onVoice() {
				uni.showToast({ title: '长按开始语音输入', icon: 'none' })
			},
			onImage() {
				uni.showToast({ title: '选择图片并写下想法', icon: 'none' })
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
