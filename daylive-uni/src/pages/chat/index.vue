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

		<!-- 日期入口：一天一条时间线，可回看更早（只读） -->
		<view class="daybar">
			<view class="daybar__side" @tap="browseHistory">
				<text class="daybar__side-t">{{ prevLabel }}</text>
			</view>
			<view class="daybar__now">
				<text class="daybar__now-t">{{ todayLabel }}</text>
			</view>
			<view class="daybar__side daybar__side--right" @tap="resetContext">
				<image class="daybar__reset" src="/static/icons/icon-reset.png" mode="aspectFit" />
				<text class="daybar__side-t">清空</text>
			</view>
		</view>

		<!-- 空状态：今天还没聊过 -->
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
					<text class="stream__day-t">今天</text>
				</view>
				<ChatMessage v-for="m in messages" :key="m.id" :role="m.role" :content="m.content"
					:time="m.time" :streaming="m.streaming" />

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

		<ChatInput :value="draft" :disabled="typing" placeholder="和我聊聊吧…" @input="draft = $event"
			@send="onSend" @voice="onVoice" @image="onImage" />
	</view>
</template>

<script>
	import NavBar from '@/components/common/NavBar.vue'
	import CloudMascot from '@/components/common/CloudMascot.vue'
	import ChatMessage from '@/components/chat/ChatMessage.vue'
	import ChatInput from '@/components/chat/ChatInput.vue'
	import { GUIDE_QUESTIONS } from '@/config/constants.js'
	import * as chatApi from '@/api/chat'

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
	const DIARY_STATUS = { 0: '生成中', 1: '已生成', 2: '生成失败', 3: '需重算' }

	/** YYYY-MM-DD → M月D日 周X */
	function prettyDate(date) {
		if (!date) return ''
		const d = new Date(`${date}T00:00:00`)
		return `${d.getMonth() + 1}月${d.getDate()}日 ${WEEK[d.getDay()]}`
	}

	export default {
		components: { NavBar, CloudMascot, ChatMessage, ChatInput },
		data() {
			return {
				draft: '',
				typing: false,
				anchor: 'bottom',
				seq: 0,
				guides: GUIDE_QUESTIONS,
				quickReplies: ['聊聊工作上的事', '说说今天的情绪', '分享今天的开心事'],
				timer: null,
				belongDate: '',
				messageCount: 0,
				messages: []
			}
		},
		computed: {
			todayLabel() {
				return this.belongDate ? `今天 · ${prettyDate(this.belongDate)}` : '今天'
			},
			prevLabel() {
				if (!this.belongDate) return '历史'
				const d = new Date(`${this.belongDate}T00:00:00`)
				d.setDate(d.getDate() - 1)
				const p = (n) => (n < 10 ? '0' + n : '' + n)
				return `${d.getMonth() + 1}月${d.getDate()}日`
			},
			showQuick() {
				const last = this.messages[this.messages.length - 1]
				return !!last && last.role === 'ai' && !last.streaming
			}
		},
		onShow() {
			this.loadToday()
		},
		onUnload() {
			clearInterval(this.timer)
		},
		methods: {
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
			now() {
				const d = new Date()
				const p = (n) => (n < 10 ? '0' + n : '' + n)
				return `${p(d.getHours())}:${p(d.getMinutes())}`
			},
			onSend(text) {
				if (this.typing) return
				this.seq += 1
				this.messages.push({ id: `u${this.seq}`, role: 'user', content: text, time: this.now() })
				this.draft = ''
				this.stream(this.replyFor(text))
			},
			/** 本地模拟流式返回（真实项目由 utils/stream.js 解析 SSE 分片） */
			stream(full) {
				this.seq += 1
				const msg = { id: `a${this.seq}`, role: 'ai', content: '', time: this.now(), streaming: true }
				this.messages.push(msg)
				this.typing = true
				let i = 0
				clearInterval(this.timer)
				this.timer = setInterval(() => {
					i += 2
					msg.content = full.slice(0, i)
					this.touch()
					if (i >= full.length) {
						msg.content = full
						msg.streaming = false
						this.typing = false
						clearInterval(this.timer)
						this.touch()
					}
				}, 60)
			},
			/** 关键字匹配 → 演示 AI 回复与日记提取口吻 */
			replyFor(text) {
				if (/累|压力|烦|焦虑|难过/.test(text)) {
					return '听起来今天确实不容易。能跟我说说，是哪件事最占心力吗？我会把它记下来，过段时间再回头看，也许就没那么沉了。'
				}
				if (/开心|高兴|好吃|朋友|聚会/.test(text)) {
					return '真好呀！这种暖乎乎的瞬间最值得存下来。还有别的细节吗？比如当时谁在场、说了什么让你笑出来的话。'
				}
				if (/工作|项目|加班|会议/.test(text)) {
					return '工作的部分我先记下了。你希望把它作为「待跟进」的事，还是当成今天的一个小进展来记录？'
				}
				return '我记住啦。你说的这段会归进今天的日记，等晚上我再帮你整理成一篇完整的记录。'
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
						clearInterval(this.timer)
						this.typing = false
						this.messages = []
						this.touch()
					}
				})
			},
			/** 历史时间线：拉服务端会话列表，选中查看当天概况（只读） */
			async browseHistory() {
				uni.showLoading({ title: '加载中', mask: true })
				try {
					const data = await chatApi.getSessions({ pageNum: 1, pageSize: 20 })
					const list = (data && data.list) || []
					uni.hideLoading()
					if (!list.length) {
						return uni.showToast({ title: '还没有更早的记录', icon: 'none' })
					}
					uni.showActionSheet({
						itemList: list.slice(0, 6).map((s) => `${prettyDate(s.belongDate)} · ${s.messageCount || 0} 条`),
						success: (res) => {
							const s = list[res.tapIndex]
							uni.showModal({
								title: prettyDate(s.belongDate),
								content: `消息 ${s.messageCount || 0} 条 · 日记${DIARY_STATUS[s.diaryStatus] || '未知'}`,
								showCancel: false,
								confirmText: '知道了',
								confirmColor: '#E0B22E'
							})
						}
					})
				} catch (e) {
					uni.hideLoading()
					uni.showToast({ title: (e && e.message) || '历史记录加载失败', icon: 'none' })
				}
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
