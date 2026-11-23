<template>
	<!-- 编辑日记：可修改标题/天气/心情/事件标签/正文，底部支持 AI 重新生成与保存 -->
	<view class="dl-page edit">
		<view class="dl-pad">
			<!-- 顶部浅黄提示条 -->
			<view class="tip rise">
				<image class="tip__icon" src="/static/icons/icon-quote.png" mode="aspectFit" />
				<text class="tip__t">编辑会影响当天日记的事件，保存后同步更新</text>
			</view>

			<view v-if="loading" class="estate">
				<text class="estate__t">加载中…</text>
			</view>

			<template v-else>
				<!-- 标题 -->
				<view class="field dl-card rise rise-1">
					<input class="field__input" v-model="title" placeholder="给今天起个标题" placeholder-class="ph" />
				</view>

				<!-- 日期（后端不支持修改，仅展示）/ 天气 -->
				<view class="dl-card rise rise-2">
					<view class="row">
						<text class="row__label">日期</text>
						<text class="row__value row__value--ro">{{ dateText }}</text>
					</view>
					<view class="dl-split"></view>
					<picker :range="weathers" :value="weatherIndex" @change="onWeather">
						<view class="row">
							<text class="row__label">天气</text>
							<text class="row__value">{{ weather || '未设置' }}</text>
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
						maxlength="2000" />
				</view>
			</template>
		</view>

		<!-- 底部固定栏 -->
		<view v-if="!loading" class="efoot">
			<view class="dl-btn dl-btn--ghost efoot__regen" @tap="onRegen">
				<image class="efoot__icon" src="/static/icons/icon-reset.png" mode="aspectFit" />
				<text>AI 重新生成</text>
			</view>
			<view class="dl-btn dl-btn--primary efoot__save" @tap="onSave">
				<text>{{ saving ? '保存中…' : '保存' }}</text>
			</view>
		</view>
	</view>
</template>

<script>
	import SectionHeader from '@/components/common/SectionHeader.vue'
	import { MOODS, MOOD_MAP, EVENT_TAGS, WEATHERS, moodIdOf } from '@/config/constants.js'
	import { useUserStore } from '@/store/modules/user'
	import { useDiaryStore } from '@/store/modules/diary'
	import * as diaryApi from '@/api/diary'

	/** 标签 → diary_event.event_type（社交/工作/学习/休闲/健康/其他） */
	const TAG_TO_TYPE = {
		'朋友': 'social', '家人': 'social',
		'工作': 'work',
		'学习': 'study',
		'美食': 'leisure', '电影': 'leisure', '旅行': 'leisure',
		'运动': 'health',
		'开心': 'other', '情绪': 'other'
	}

	export default {
		components: { SectionHeader },
		data() {
			return {
				diaryId: '',
				loading: true,
				saving: false,
				belongDate: '',
				title: '',
				content: '',
				moodId: 'calm',
				weather: '',
				weathers: WEATHERS,
				moods: MOODS,
				eventTags: EVENT_TAGS.slice(),
				picked: [],
				// 事件标签基准快照：只在加载成功后赋值，用于脏检查
				originalTags: []
				/*
				 * TODO（事件抽取前置改造，必须先做完再上 AI 事件抽取）
				 * 1. picked（string[]，只有标签名）改为 selectedEvents（object[]），元素形如
				 *    { eventType, eventName, eventTime, location, emotion, summary }；
				 * 2. 新增「已有事件」展示区：把 detail.events 完整渲染成卡片
				 *    （时间/地点/情绪/摘要），而不是只保留 eventName；
				 * 3. originalTags 同步改为 originalEvents（深拷贝快照），
				 *    tagsChanged() 改为按事件内容做脏检查，真正变化时才提交 events。
				 * 现状只保留 eventName，AI 抽取到的时间/地点/摘要会在编辑保存时丢失。
				 */
			}
		},
		computed: {
			dateText() {
				if (!this.belongDate) return ''
				const p = this.belongDate.split('-')
				return `${p[0]}年${Number(p[1])}月${Number(p[2])}日`
			},
			weatherIndex() {
				const i = this.weathers.indexOf(this.weather)
				return i > -1 ? i : 0
			}
		},
		onLoad(options) {
			this.diaryId = (options && options.id) || ''
			this.loadDetail()
		},
		methods: {
			async loadDetail() {
				if (!this.diaryId) {
					this.loading = false
					return
				}
				if (!useUserStore().isLogin) {
					this.loading = false
					return
				}
				this.loading = true
				try {
					const d = await diaryApi.getDetail(this.diaryId)
					if (!d) throw new Error('日记不存在')
					this.belongDate = d.belongDate || ''
					this.title = d.title || ''
					this.content = d.content || ''
					this.moodId = moodIdOf(d.mood)
					this.weather = d.weather && d.weather !== '未知' ? d.weather : ''
					// 事件：提取标签作为基准快照
					const tags = (d.events || []).map((e) => e.eventName).filter(Boolean)
					this.originalTags = tags
					this.picked = tags.slice()
					// 后端可能返回 EVENT_TAGS 之外的标签，补进可选列表
					const extra = tags.filter((t) => EVENT_TAGS.indexOf(t) === -1)
					this.eventTags = extra.concat(EVENT_TAGS)
				} catch (e) {
					uni.showToast({ title: (e && e.message) || '加载失败', icon: 'none' })
				} finally {
					this.loading = false
				}
			},
			onWeather(e) {
				this.weather = this.weathers[Number(e.detail.value)] || ''
			},
			toggleTag(t) {
				const i = this.picked.indexOf(t)
				if (i > -1) this.picked.splice(i, 1)
				else this.picked.push(t)
			},
			/** 标签是否发生变化的脏检查（顺序无关） */
			tagsChanged() {
				const a = this.originalTags.slice().sort().join('|')
				const b = this.picked.slice().sort().join('|')
				return a !== b
			},
			async onSave() {
				if (this.saving || !this.diaryId) return
				this.saving = true
				try {
					const body = {
						title: (this.title || '').trim(),
						content: this.content || '',
						// 后端存中文心情名，与 AI 生成值保持一致
						mood: (MOOD_MAP[this.moodId] || {}).name || '平静'
					}
					if (this.weather) body.weather = this.weather
					// 只有标签变化才传 events（传了就全量替换，不传保持原样）
					if (this.tagsChanged()) {
						body.events = this.picked.map((tag) => ({
							eventType: TAG_TO_TYPE[tag] || 'other',
							eventName: tag
						}))
					}
					await diaryApi.update(this.diaryId, body)
					// 保存成功后更新基准，避免「改了又改回」被误判为未变
					this.originalTags = this.picked.slice()
					uni.showToast({ title: '已保存', icon: 'success' })
					setTimeout(() => uni.navigateBack(), 700)
				} catch (e) {
					uni.showToast({ title: (e && e.message) || '保存失败，请稍后重试', icon: 'none' })
				} finally {
					this.saving = false
				}
			},
			/** 重新生成会覆盖当前编辑内容，先二次确认 */
			onRegen() {
				uni.showModal({
					title: 'AI 重新生成',
					content: '会根据当天对话重新生成日记，并覆盖你当前编辑的内容，确定继续？',
					confirmText: '继续',
					cancelText: '取消',
					confirmColor: '#E0B22E',
					success: (res) => {
						if (res.confirm) this.doRegen()
					}
				})
			},
			async doRegen() {
				const store = useDiaryStore()
				try {
					const res = await store.startGenerate(this.belongDate, this.diaryId)
					if (!res || !res.taskId) throw new Error('任务提交失败')
					uni.showToast({ title: '正在重新生成…', icon: 'none' })
					const st = await store.watchTask(res.taskId)
					if (st.status === 'success') {
						store.clearSavedTask(this.belongDate)
						await this.loadDetail()
						uni.showToast({ title: '已重新生成', icon: 'success' })
					} else if (st.status !== 'cancelled') {
						uni.showModal({
							title: '生成失败',
							content: st.errorMessage || '请稍后重试',
							showCancel: false
						})
					}
				} catch (e) {
					uni.showToast({ title: (e && e.message) || '重新生成失败', icon: 'none' })
				}
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
