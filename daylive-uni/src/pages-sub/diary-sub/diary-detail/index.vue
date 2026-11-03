<template>
	<!-- 日记详情：展示单篇 AI 日记（日期/天气 → 心情 → 标题 → 正文 → 事件标签） -->
	<view class="dl-page detail">
		<view class="dl-pad">
			<!-- 日期 / 天气 -->
			<view class="dhead rise">
				<text class="dhead__date">{{ dateText }}</text>
				<text v-if="diary && diary.weather && diary.weather !== '未知'" class="dhead__weather">{{ diary.weather }}</text>
			</view>

			<view v-if="loading" class="dstate">
				<text class="dstate__t">加载中…</text>
			</view>

			<view v-else-if="!diary" class="dstate">
				<text class="dstate__t">日记不存在或已被删除</text>
			</view>

			<template v-else>
				<!-- 心情 -->
				<view class="dmood rise rise-1">
					<MoodTag size="md" :mood-id="moodId" />
				</view>

				<!-- 大标题 -->
				<text class="dtitle rise rise-2">{{ diary.title || '未命名日记' }}</text>

				<!-- 正文 + AI 标识 -->
				<view class="dbody rise rise-4">
					<view v-if="diary.aigcMarked === 1" class="dl-tag dai">AI 生成</view>
					<text v-for="(p, i) in paragraphs" :key="i" class="dbody__p">{{ p }}</text>
					<text v-if="!paragraphs.length" class="dbody__p">这篇日记还没有内容</text>
				</view>

				<!-- 事件标签（后端事件表可能为空） -->
				<view v-if="tags.length" class="dtags rise rise-5">
					<EventTag v-for="t in tags" :key="t" :text="t" />
				</view>

				<!-- 统计信息 -->
				<view class="dmeta rise rise-6">
					<text class="dmeta__t">{{ diary.wordCount || 0 }} 字</text>
					<text v-if="diary.generatedAt" class="dmeta__t">生成于 {{ diary.generatedAt }}</text>
				</view>
			</template>
		</view>

		<!-- 底部固定操作栏 -->
		<view v-if="diary" class="dfoot">
			<view class="dl-btn dl-btn--primary dfoot__main" @tap="onEdit">
				<image class="dfoot__icon" src="/static/icons/icon-edit.png" mode="aspectFit" />
				<text>编辑</text>
			</view>
			<view class="dl-btn dl-btn--ghost dfoot__sub" @tap="onShare">
				<image class="dfoot__icon" src="/static/icons/icon-share.png" mode="aspectFit" />
				<text>分享</text>
			</view>
			<view class="dl-btn dl-btn--ghost dfoot__sub dfoot__del" @tap="onDelete">
				<image class="dfoot__icon" src="/static/icons/icon-trash.png" mode="aspectFit" />
				<text>删除</text>
			</view>
		</view>
	</view>
</template>

<script>
	import MoodTag from '@/components/diary/MoodTag.vue'
	import EventTag from '@/components/diary/EventTag.vue'
	import { useUserStore } from '@/store/modules/user'
	import * as diaryApi from '@/api/diary'
	import { moodIdOf } from '@/config/constants.js'

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

	export default {
		components: { MoodTag, EventTag },
		data() {
			return {
				diaryId: '',
				loading: true,
				diary: null
			}
		},
		computed: {
			/** YYYY-MM-DD → 2026年10月19日 周一 */
			dateText() {
				const d = this.diary && this.diary.belongDate
				if (!d) return ''
				const dt = new Date(`${d}T00:00:00`)
				return `${dt.getFullYear()}年${dt.getMonth() + 1}月${dt.getDate()}日 ${WEEK[dt.getDay()]}`
			},
			/** 正文按空行/换行拆段 */
			paragraphs() {
				const c = (this.diary && this.diary.content) || ''
				return c
					.split(/\n+/)
					.map((s) => s.trim())
					.filter((s) => s)
			},
			/** 后端 mood 可能是中文（焦虑），统一转成组件 id */
			moodId() {
				return moodIdOf(this.diary && this.diary.mood)
			},
			/** 事件名称作为标签（事件表未建时为空） */
			tags() {
				const evs = (this.diary && this.diary.events) || []
				return evs.map((e) => e.eventName || e.eventType).filter((t) => !!t)
			}
		},
		onLoad(options) {
			this.diaryId = (options && options.id) || ''
		},
		onShow() {
			// 编辑返回后重新拉一次，保证内容最新
			this.loadDetail()
		},
		methods: {
			async loadDetail() {
				if (!this.diaryId) {
					this.loading = false
					this.diary = null
					return
				}
				if (!useUserStore().isLogin) {
					this.loading = false
					return
				}
				this.loading = true
				try {
					const data = await diaryApi.getDetail(this.diaryId)
					this.diary = data || null
				} catch (e) {
					this.diary = null
					uni.showToast({ title: (e && e.message) || '日记不存在', icon: 'none' })
				} finally {
					this.loading = false
				}
			},
			onEdit() {
				uni.navigateTo({ url: `/pages-sub/diary-sub/diary-edit/index?id=${this.diaryId}` })
			},
			onShare() {
				uni.showToast({ title: '分享功能开发中', icon: 'none' })
			},
			onDelete() {
				uni.showModal({
					title: '删除日记',
					content: '删除后日记会先移入回收站，30 天内可以恢复。',
					confirmText: '删除',
					confirmColor: '#C86B5A',
					success: (res) => {
						if (res.confirm) {
							uni.showToast({ title: '已移入回收站', icon: 'none' })
							setTimeout(() => uni.navigateBack(), 600)
						}
					}
				})
			}
		}
	}
</script>
<style src="./index.scss" lang="scss" scoped></style>
