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

		<!-- 日期入口：一天一条时间线，可回看昨天 / 更早（只读） -->
		<view class="daybar">
			<view class="daybar__side" @tap="browseHistory('9月20日 周六')">
				<text class="daybar__side-t">9月20日</text>
			</view>
			<view class="daybar__now">
				<text class="daybar__now-t">今天 · 9月21日</text>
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
				messages: [
					{
						id: 1,
						role: 'ai',
						time: '09:18',
						content: '你好呀！我是你的 AI 小暖～\n今天过得怎么样？遇到了什么有趣的事，或者有什么烦恼想找个人说说？我会认真听，再慢慢帮你梳理成日记。'
					},
					{
						id: 2,
						role: 'user',
						time: '09:20',
						content: '我想和你说说今天发生的事情'
					},
					{
						id: 3,
						role: 'ai',
						time: '09:20',
						content: '我在听。今天感觉你有点累，是工作上的排期压得紧吗？先跟我说说最让你费心的那件事吧。'
					}
				]
			}
		},
		computed: {
			showQuick() {
				const last = this.messages[this.messages.length - 1]
				return !!last && last.role === 'ai' && !last.streaming
			}
		},
		onUnload() {
			clearInterval(this.timer)
		},
		methods: {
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
			browseHistory(date) {
				uni.showToast({ title: `${date} 的时间线（只读）`, icon: 'none' })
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
